package io.github.trysac.build_vs_buy_decision;

import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Command-line interface of the library; the command is {@code bvb}. */
public final class Cli {
  private static final Set<String> FORMATS = Set.of("json", "md");
  private static final Set<String> COMMANDS = Set.of("tco", "sensitivity", "memo", "rules");

  private Cli() {}

  private static final class Args {
    String file;
    String format;
    String var;
    BigDecimal pct;
    int years = 3;
  }

  /**
   * Command-line entry point; exits with the code returned by {@link #run}.
   *
   * @param args the command-line arguments
   */
  public static void main(String[] args) {
    int code = run(List.of(args), System.out, System.err);
    System.out.flush();
    System.exit(code);
  }

  /**
   * Runs one command.
   *
   * @param args the arguments, starting with the command
   * @param out receives the report
   * @param err receives usage and input errors
   * @return 0 without findings, 1 with findings, 2 on a usage or input error
   */
  public static int run(List<String> args, PrintStream out, PrintStream err) {
    try {
      return dispatch(args, out);
    } catch (BvbException e) {
      err.print("error[" + e.getCode() + "]: " + e.getMessage() + "\n");
      return 2;
    }
  }

  private static BvbException usage(String message) {
    return new BvbException("usage", message);
  }

  private static int dispatch(List<String> args, PrintStream out) {
    if (args.isEmpty()) {
      throw usage("missing command");
    }
    String command = args.get(0);
    if (command.equals("--help") || command.equals("-h")) {
      out.print(usageText());
      return 0;
    }
    if (!COMMANDS.contains(command)) {
      throw usage("unknown command: " + BvbException.clip(command));
    }
    Args parsed = parseArgs(args.subList(1, args.size()), command);
    String format = parsed.format == null ? defaultFormat(command) : parsed.format;
    if (command.equals("rules")) {
      out.print(Render.rules(Rules.all(), format.equals("json")));
      return 0;
    }
    Model.Doc doc = Loader.load(read(parsed.file));
    Analysis analysis = analyze(command, doc, parsed);
    String text = format.equals("json") ? Render.json(analysis) : Render.markdown(analysis);
    out.print(text);
    return analysis.findings().isEmpty() ? 0 : 1;
  }

  private static String defaultFormat(String command) {
    return command.equals("tco") || command.equals("sensitivity") ? "json" : "md";
  }

  private static String usageText() {
    StringBuilder sb = new StringBuilder();
    sb.append("usage: bvb tco <options.yaml> [--years N] [--format json|md]\n");
    sb.append("       bvb sensitivity <options.yaml> --var NAME --pct N\n");
    sb.append("       bvb memo <options.yaml> [--format json|md]\n");
    sb.append("       bvb rules [--format json|md]\n");
    return sb.toString();
  }

  private static Args parseArgs(List<String> rest, String command) {
    Args args = new Args();
    for (int i = 0; i < rest.size(); i++) {
      String token = rest.get(i);
      if (token.startsWith("--")) {
        if (i + 1 >= rest.size()) {
          throw usage("missing value for " + BvbException.clip(token));
        }
        i++;
        String value = rest.get(i);
        switch (token) {
          case "--format" -> args.format = value;
          case "--years" -> args.years = parseYears(value);
          case "--var" -> args.var = value;
          case "--pct" -> args.pct = parsePct(value);
          default -> throw usage("unknown flag: " + BvbException.clip(token));
        }
      } else if (args.file == null) {
        args.file = token;
      } else {
        throw usage("unexpected argument: " + BvbException.clip(token));
      }
    }
    boolean badFormat = args.format != null && !FORMATS.contains(args.format);
    if (badFormat) {
      throw usage("format must be json or md");
    }
    boolean rules = command.equals("rules");
    if (rules && args.file != null) {
      throw usage("rules takes no file");
    }
    if (!rules && args.file == null) {
      throw usage("missing options file");
    }
    boolean sens = command.equals("sensitivity");
    if (sens && (args.var == null || args.pct == null)) {
      throw usage("sensitivity needs --var and --pct");
    }
    if (!sens && (args.var != null || args.pct != null)) {
      throw usage("--var and --pct are only for sensitivity");
    }
    return args;
  }

  private static int parseYears(String value) {
    boolean plain = Loader.isDecimal(value) && value.indexOf('.') < 0;
    int years = plain && value.length() <= 3 ? Integer.parseInt(value) : 0;
    if (years < 1 || years > Tco.MAX_YEARS) {
      throw usage("--years must be between 1 and 30");
    }
    return years;
  }

  private static BigDecimal parsePct(String value) {
    if (!Loader.isDecimal(value)) {
      throw usage("--pct must be a decimal number");
    }
    BigDecimal pct = new BigDecimal(value);
    if (pct.signum() <= 0 || pct.compareTo(BigDecimal.valueOf(100)) > 0) {
      throw usage("--pct must be above 0 and at most 100");
    }
    return pct;
  }

  private static String read(String file) {
    try {
      Path path = Path.of(file);
      if (Files.size(path) > Yaml.MAX_CHARS) {
        throw new BvbException("input_too_large", "options file is too large");
      }
      return Files.readString(path, StandardCharsets.UTF_8);
    } catch (IOException | InvalidPathException e) {
      throw new BvbException("io", "cannot read file: " + BvbException.clip(file));
    }
  }

  private static Analysis analyze(String command, Model.Doc doc, Args args) {
    List<Tco.OptionTco> tco = Tco.computeAll(doc, args.years);
    List<Rules.Finding> findings = Rules.check(doc, tco);
    List<Tco.Scenario> scenarios = new ArrayList<>();
    if (command.equals("sensitivity")) {
      scenarios.addAll(Tco.sensitivity(doc, args.years, args.var, args.pct));
    } else if (command.equals("memo")) {
      for (String variable : Tco.memoVariables()) {
        scenarios.addAll(Tco.sensitivity(doc, args.years, variable, doc.uncertaintyPct()));
      }
    }
    boolean flipped = scenarios.stream().anyMatch(Tco.Scenario::winnerChanged);
    boolean close = findings.stream().anyMatch(f -> f.rule().equals("SK060-R04"));
    List<String> ranking = Tco.ranking(tco);
    boolean robust = !flipped && !close;
    return new Analysis(command, doc, args.years, tco, ranking, findings, scenarios, robust);
  }
}
