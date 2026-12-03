package io.github.trysac.build_vs_buy_decision;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End-to-end tests of the command line. */
class CliTest {

  private record Result(int code, String out, String err) {}

  private static Result run(String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    PrintStream outStream = new PrintStream(out, true, UTF_8);
    PrintStream errStream = new PrintStream(err, true, UTF_8);
    int code = Cli.run(List.of(args), outStream, errStream);
    return new Result(code, out.toString(UTF_8), err.toString(UTF_8));
  }

  private static String fx(String name) {
    return "src/test/resources/fixtures/" + name;
  }

  private static boolean has(Result result, String text) {
    return result.out().contains(text.replace('\'', '"'));
  }

  private static String variant(Path dir, String from, String to) throws IOException {
    String clean = Files.readString(Path.of(fx("clean.yaml")));
    String changed = clean.replace(from, to);
    assertNotEquals(clean, changed);
    Path file = dir.resolve("options.yaml");
    Files.writeString(file, changed, UTF_8);
    return file.toString();
  }

  private static void assertRule(String file, String rule) {
    Result json = run("tco", file, "--format", "json");
    assertEquals(1, json.code());
    assertTrue(has(json, "'rule':'" + rule + "'"));
    Result md = run("tco", file, "--format", "md");
    assertEquals(1, md.code());
    assertTrue(md.out().contains(rule));
  }

  private static void assertUsage(String... args) {
    Result result = run(args);
    assertEquals(2, result.code());
    assertTrue(result.err().startsWith("error["));
    assertEquals("", result.out());
  }

  @Test
  void tcoJsonMatchesReferenceFigures() {
    Result r = run("tco", fx("clean.yaml"), "--format", "json");
    assertEquals(0, r.code());
    assertTrue(has(r, "'tco':174605.56"));
    assertTrue(has(r, "'tco':181645.38"));
    assertTrue(has(r, "'tco':223816.68"));
    assertTrue(has(r, "'ranking':['Build','Buy','Do nothing']"));
    assertTrue(has(r, "'findings':[]"));
  }

  @Test
  void tcoDefaultsToJson() {
    Result r = run("tco", fx("clean.yaml"));
    assertTrue(r.out().startsWith("{"));
  }

  @Test
  void tcoMarkdownMatchesGolden() throws IOException {
    Result r = run("tco", fx("clean.yaml"), "--format", "md");
    assertEquals(0, r.code());
    assertEquals(Files.readString(Path.of(fx("clean.tco.md"))), r.out());
  }

  @Test
  void r01Positive(@TempDir Path dir) throws IOException {
    assertRule(variant(dir, "    maintenance: 20000\n", ""), "SK060-R01");
  }

  @Test
  void r02Positive(@TempDir Path dir) throws IOException {
    assertRule(variant(dir, "    exit_cost: 40000\n", ""), "SK060-R02");
  }

  @Test
  void r03Positive(@TempDir Path dir) throws IOException {
    assertRule(variant(dir, "    source: Staffing plan 2025\n", ""), "SK060-R03");
  }

  @Test
  void r04Positive(@TempDir Path dir) throws IOException {
    assertRule(variant(dir, "uncertainty_pct: 3", "uncertainty_pct: 5"), "SK060-R04");
  }

  @Test
  void r05Positive(@TempDir Path dir) throws IOException {
    assertRule(variant(dir, "        mitigation: Phased delivery\n", ""), "SK060-R05");
  }

  @Test
  void r06Positive(@TempDir Path dir) throws IOException {
    String nothing = "  - name: Do nothing\n    kind: do-nothing\n    recurring: 90000\n";
    assertRule(variant(dir, nothing, ""), "SK060-R06");
  }

  @Test
  void r07Positive(@TempDir Path dir) throws IOException {
    assertRule(variant(dir, "discount_rate: 0.10\n", ""), "SK060-R07");
  }

  @Test
  void cleanFixtureTriggersNoRule() {
    for (Rules.Rule rule : Rules.all()) {
      Result json = run("tco", fx("clean.yaml"), "--format", "json");
      Result md = run("memo", fx("clean.yaml"));
      assertEquals(0, json.code());
      assertEquals(0, md.code());
      assertFalse(json.out().contains(rule.id()));
      assertFalse(md.out().contains(rule.id()));
    }
  }

  @Test
  void outputIsByteIdenticalAcrossRuns() {
    Result first = run("memo", fx("clean.yaml"), "--format", "json");
    Result second = run("memo", fx("clean.yaml"), "--format", "json");
    assertEquals(first.out(), second.out());
    Result third = run("tco", fx("clean.yaml"), "--format", "md");
    Result fourth = run("tco", fx("clean.yaml"), "--format", "md");
    assertEquals(third.out(), fourth.out());
  }

  @Test
  void decimalsStayExact() {
    Result r = run("tco", fx("decimals.yaml"), "--years", "1");
    assertEquals(0, r.code());
    assertTrue(has(r, "'tco':0.30"));
    assertTrue(has(r, "'years':1"));
  }

  @Test
  void sensitivityShowsARankingChange() {
    Result r = run("sensitivity", fx("flip.yaml"), "--var", "Beta:recurring", "--pct", "10");
    assertEquals(0, r.code());
    assertTrue(has(r, "'change':'+10%'"));
    assertTrue(has(r, "'tco':1470.00"));
    assertTrue(has(r, "'winner_changed':true"));
    assertTrue(has(r, "'ranking_changed':true"));
    assertTrue(has(r, "'robust':false"));
  }

  @Test
  void sensitivityMarkdown() {
    Result r =
        run(
            "sensitivity",
            fx("flip.yaml"),
            "--var",
            "Beta:recurring",
            "--pct",
            "10",
            "--format",
            "md");
    assertEquals(0, r.code());
    assertTrue(r.out().contains("# Sensitivity"));
    assertTrue(r.out().contains("Decision is NOT robust"));
    assertTrue(r.out().contains("the winner changes when Beta:recurring +10%"));
  }

  @Test
  void sensitivityAcceptsEveryVariable(@TempDir Path dir) throws IOException {
    for (String variable : List.of("upfront", "discount_rate", "Build:upfront", "maintenance")) {
      Result r = run("sensitivity", fx("clean.yaml"), "--var", variable, "--pct", "5");
      assertEquals(0, r.code());
      assertTrue(has(r, "'variable':'" + variable + "'"));
      assertTrue(has(r, "'robust':true"));
    }
    String file = variant(dir, "discount_rate: 0.10\n", "");
    Result noRate = run("sensitivity", file, "--var", "discount_rate", "--pct", "10");
    assertEquals(1, noRate.code());
  }

  @Test
  void memoMarkdownStatesEveryAssumption() {
    Result r = run("memo", fx("clean.yaml"));
    assertEquals(0, r.code());
    assertTrue(r.out().contains("Recommended: Build (lowest 3-year TCO: 174605.56)."));
    assertTrue(r.out().contains("Decision is robust"));
    assertTrue(r.out().contains("- Team of three engineers (source: Staffing plan 2025)"));
    assertTrue(r.out().contains("Discount rate: 0.10."));
    assertTrue(r.out().contains("Uncertainty threshold: 3 percent."));
    assertTrue(r.out().contains("- Build: Schedule slip (high), mitigation: Phased delivery"));
    assertTrue(r.out().contains("- Build: exit cost 30000.00; criteria: Migrate when"));
    assertTrue(r.out().contains("- Buy: exit cost 40000.00; criteria: not stated"));
    assertFalse(r.out().contains("- Do nothing: exit cost"));
    assertTrue(r.out().contains("No findings."));
  }

  @Test
  void memoJsonListsAssumptions() {
    Result r = run("memo", fx("clean.yaml"), "--format", "json");
    assertEquals(0, r.code());
    assertTrue(has(r, "'assumptions':{'model':["));
    assertTrue(has(r, "{'text':'Team of three engineers','source':'Staffing plan 2025'}"));
    assertTrue(has(r, "'robust':true"));
  }

  @Test
  void memoWithoutSourceAndRateIsFlagged(@TempDir Path dir) throws IOException {
    String file = variant(dir, "    source: Staffing plan 2025\n", "");
    Result r = run("memo", file);
    assertEquals(1, r.code());
    assertTrue(r.out().contains("(source: none)"));
    Result json = run("memo", file, "--format", "json");
    assertTrue(has(json, "'source':null"));
  }

  @Test
  void memoReportsAFragileDecision(@TempDir Path dir) throws IOException {
    String file = variant(dir, "uncertainty_pct: 3", "uncertainty_pct: 5");
    Result r = run("memo", file);
    assertEquals(1, r.code());
    assertTrue(r.out().contains("Decision is NOT robust"));
    assertTrue(r.out().contains("the TCO gap is below the uncertainty (SK060-R04)"));
  }

  @Test
  void memoWithoutRiskOrRateSaysSo(@TempDir Path dir) throws IOException {
    String file = variant(dir, "discount_rate: 0.10\n", "");
    Result r = run("memo", file);
    assertTrue(r.out().contains("No discount rate was provided; 0 is applied."));
    Result flip = run("memo", fx("flip.yaml"));
    assertEquals(0, flip.code());
    assertTrue(flip.out().contains("Decision is robust"));
    assertTrue(flip.out().contains("No risks recorded."));
  }

  @Test
  void rulesListsEverySk060Rule() {
    Result md = run("rules");
    Result json = run("rules", "--format", "json");
    assertEquals(0, md.code());
    assertEquals(0, json.code());
    for (int i = 1; i <= 7; i++) {
      assertTrue(md.out().contains("SK060-R0" + i));
      assertTrue(json.out().contains("SK060-R0" + i));
    }
  }

  @Test
  void helpPrintsUsage() {
    Result r = run("--help");
    assertEquals(0, r.code());
    assertTrue(r.out().contains("usage: bvb tco"));
  }

  @Test
  void invalidInputExitsWithTwo() {
    Result yaml = run("tco", fx("invalid.yaml"));
    assertEquals(2, yaml.code());
    assertTrue(yaml.err().contains("error[invalid_yaml]"));
    Result options = run("memo", fx("invalid_options.yaml"));
    assertEquals(2, options.code());
    assertTrue(options.err().contains("error[invalid_options]"));
    Result missing = run("tco", fx("missing.yaml"));
    assertEquals(2, missing.code());
    assertTrue(missing.err().contains("error[io]"));
  }

  @Test
  void oversizedFileExitsWithTwo(@TempDir Path dir) throws IOException {
    Path big = dir.resolve("big.yaml");
    Files.writeString(big, "a: " + "x".repeat(Yaml.MAX_CHARS), UTF_8);
    Result r = run("tco", big.toString());
    assertEquals(2, r.code());
    assertTrue(r.err().contains("error[input_too_large]"));
  }

  @Test
  void usageErrorsExitWithTwo() {
    String clean = fx("clean.yaml");
    assertUsage();
    assertUsage("frobnicate");
    assertUsage("tco");
    assertUsage("tco", clean, "--bogus", "x");
    assertUsage("tco", clean, "--format");
    assertUsage("tco", clean, "--format", "xml");
    assertUsage("tco", clean, "--years", "0");
    assertUsage("tco", clean, "--years", "31");
    assertUsage("tco", clean, "--years", "x");
    assertUsage("tco", clean, "extra");
    assertUsage("tco", clean, "--var", "upfront");
    assertUsage("sensitivity", clean);
    assertUsage("sensitivity", clean, "--var", "upfront", "--pct", "0");
    assertUsage("sensitivity", clean, "--var", "upfront", "--pct", "101");
    assertUsage("sensitivity", clean, "--var", "upfront", "--pct", "abc");
    assertUsage("sensitivity", clean, "--var", "nope", "--pct", "10");
    assertUsage("sensitivity", clean, "--var", "Missing:upfront", "--pct", "10");
    assertUsage("rules", clean);
  }
}
