package io.github.trysac.build_vs_buy_decision;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Renders analyses as JSON or Markdown, always in the same order. */
final class Render {
  private static final String R04 = "SK060-R04";

  private Render() {}

  static String str(String s) {
    StringBuilder sb = new StringBuilder("\"");
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '"' -> sb.append("\\\"");
        case '\\' -> sb.append("\\\\");
        case '\n' -> sb.append("\\n");
        case '\r' -> sb.append("\\r");
        case '\t' -> sb.append("\\t");
        default -> {
          if (c < 0x20) {
            String hex = Integer.toHexString(c);
            sb.append('\\').append('u').append("0".repeat(4 - hex.length())).append(hex);
          } else {
            sb.append(c);
          }
        }
      }
    }
    return sb.append('"').toString();
  }

  private static String num(BigDecimal value) {
    return value == null ? "null" : value.toPlainString();
  }

  static String rules(List<Rules.Rule> rules, boolean json) {
    StringBuilder sb = new StringBuilder();
    if (json) {
      sb.append("{\"rules\":[");
      for (int i = 0; i < rules.size(); i++) {
        if (i > 0) {
          sb.append(',');
        }
        sb.append("{\"id\":").append(str(rules.get(i).id()));
        sb.append(",\"title\":").append(str(rules.get(i).title())).append('}');
      }
      return sb.append("]}\n").toString();
    }
    sb.append("# Rules\n\n");
    for (Rules.Rule rule : rules) {
      sb.append("- ").append(rule.id()).append(": ").append(rule.title()).append('\n');
    }
    return sb.toString();
  }

  static String json(Analysis a) {
    StringBuilder sb = new StringBuilder();
    sb.append("{\"command\":").append(str(a.command()));
    sb.append(",\"years\":").append(a.years());
    sb.append(",\"discount_rate\":").append(num(a.doc().discountRate()));
    sb.append(",\"discount_rate_applied\":").append(num(Tco.rate(a.doc())));
    sb.append(",\"tco\":");
    tcoJson(sb, a.tco());
    sb.append(",\"ranking\":");
    namesJson(sb, a.ranking());
    if (!a.command().equals("tco")) {
      sb.append(",\"robust\":").append(a.robust());
      sb.append(",\"sensitivity\":");
      scenariosJson(sb, a.sensitivity());
    }
    if (a.command().equals("memo")) {
      sb.append(",\"assumptions\":");
      assumptionsJson(sb, a.doc());
    }
    sb.append(",\"findings\":");
    findingsJson(sb, a.findings());
    return sb.append("}\n").toString();
  }

  private static void namesJson(StringBuilder sb, List<String> names) {
    sb.append('[');
    for (int i = 0; i < names.size(); i++) {
      if (i > 0) {
        sb.append(',');
      }
      sb.append(str(names.get(i)));
    }
    sb.append(']');
  }

  private static void tcoJson(StringBuilder sb, List<Tco.OptionTco> list) {
    sb.append('[');
    for (int i = 0; i < list.size(); i++) {
      Tco.OptionTco t = list.get(i);
      if (i > 0) {
        sb.append(',');
      }
      sb.append("{\"name\":").append(str(t.name()));
      sb.append(",\"kind\":").append(str(t.kind()));
      sb.append(",\"upfront\":").append(num(t.upfront()));
      sb.append(",\"nominal\":").append(num(t.nominal()));
      sb.append(",\"tco\":").append(num(t.tco()));
      sb.append(",\"exit_cost\":").append(num(t.exitCost()));
      sb.append('}');
    }
    sb.append(']');
  }

  private static void scenariosJson(StringBuilder sb, List<Tco.Scenario> list) {
    sb.append('[');
    for (int i = 0; i < list.size(); i++) {
      Tco.Scenario s = list.get(i);
      if (i > 0) {
        sb.append(',');
      }
      sb.append("{\"variable\":").append(str(s.variable()));
      sb.append(",\"change\":").append(str(s.change()));
      sb.append(",\"tco\":");
      tcoJson(sb, s.tco());
      sb.append(",\"ranking\":");
      namesJson(sb, s.ranking());
      sb.append(",\"ranking_changed\":").append(s.rankingChanged());
      sb.append(",\"winner_changed\":").append(s.winnerChanged()).append('}');
    }
    sb.append(']');
  }

  private static void assumptionsJson(StringBuilder sb, Model.Doc doc) {
    sb.append("{\"model\":");
    namesJson(sb, modelAssumptions(doc));
    sb.append(",\"user\":[");
    List<Model.Assumption> user = doc.assumptions();
    for (int i = 0; i < user.size(); i++) {
      if (i > 0) {
        sb.append(',');
      }
      String source = user.get(i).source() == null ? "null" : str(user.get(i).source());
      sb.append("{\"text\":").append(str(user.get(i).text()));
      sb.append(",\"source\":").append(source).append('}');
    }
    sb.append("]}");
  }

  private static void findingsJson(StringBuilder sb, List<Rules.Finding> list) {
    sb.append('[');
    for (int i = 0; i < list.size(); i++) {
      Rules.Finding f = list.get(i);
      if (i > 0) {
        sb.append(',');
      }
      sb.append("{\"rule\":").append(str(f.rule()));
      sb.append(",\"option\":").append(str(f.option()));
      sb.append(",\"message\":").append(str(f.message())).append('}');
    }
    sb.append(']');
  }

  static List<String> modelAssumptions(Model.Doc doc) {
    List<String> items = new ArrayList<>();
    items.add(
        "Amounts are exact decimals; each discounted yearly cost is rounded half-up to cents.");
    items.add("The upfront cost is paid in year 0 and is not discounted.");
    items.add("Recurring and maintenance costs are paid at the end of years 1 to N.");
    items.add("Yearly costs are discounted by dividing by (1 + rate) raised to the year.");
    items.add("The exit cost is reported separately and is not part of the TCO.");
    if (doc.discountRate() == null) {
      items.add("No discount rate was provided; 0 is applied.");
    } else {
      items.add("Discount rate: " + doc.discountRate().toPlainString() + ".");
    }
    items.add("Uncertainty threshold: " + doc.uncertaintyPct().toPlainString() + " percent.");
    return items;
  }

  static String markdown(Analysis a) {
    StringBuilder sb = new StringBuilder();
    switch (a.command()) {
      case "memo" -> memo(sb, a);
      case "sensitivity" -> sensitivity(sb, a);
      default -> tco(sb, a);
    }
    return sb.toString();
  }

  private static String rateText(Model.Doc doc) {
    return doc.discountRate() == null ? "none (0 applied)" : doc.discountRate().toPlainString();
  }

  private static String cell(String s) {
    return s.replace("|", "\\|");
  }

  private static String money(BigDecimal value) {
    return value == null ? "n/a" : value.toPlainString();
  }

  private static void table(StringBuilder sb, List<Tco.OptionTco> list) {
    sb.append("| Option | Kind | Upfront | Nominal | TCO | Exit cost |\n");
    sb.append("|---|---|---|---|---|---|\n");
    for (Tco.OptionTco t : list) {
      sb.append("| ").append(cell(t.name())).append(" | ").append(t.kind());
      sb.append(" | ").append(money(t.upfront())).append(" | ").append(money(t.nominal()));
      sb.append(" | ").append(money(t.tco())).append(" | ").append(money(t.exitCost()));
      sb.append(" |\n");
    }
  }

  private static void header(StringBuilder sb, String title, Analysis a) {
    sb.append("# ").append(title).append("\n\n");
    sb.append("Years: ").append(a.years()).append(" | Discount rate: ");
    sb.append(rateText(a.doc())).append("\n\n");
  }

  private static void findingLines(StringBuilder sb, List<Rules.Finding> list) {
    if (list.isEmpty()) {
      sb.append("No findings.\n");
      return;
    }
    for (Rules.Finding f : list) {
      sb.append("- ").append(f.rule()).append(' ');
      if (!f.option().isEmpty()) {
        sb.append(f.option()).append(": ");
      }
      sb.append(f.message()).append('\n');
    }
  }

  private static void tco(StringBuilder sb, Analysis a) {
    header(sb, "TCO comparison", a);
    table(sb, a.tco());
    sb.append("\nRanking: ").append(String.join(", ", a.ranking())).append("\n\n");
    if (!a.findings().isEmpty()) {
      sb.append("Findings:\n\n");
    }
    findingLines(sb, a.findings());
  }

  private static void scenarioTable(StringBuilder sb, List<Tco.Scenario> list) {
    sb.append("| Variable | Change | Ranking | Winner changed |\n");
    sb.append("|---|---|---|---|\n");
    for (Tco.Scenario s : list) {
      sb.append("| ").append(cell(s.variable())).append(" | ").append(s.change());
      sb.append(" | ").append(cell(String.join(", ", s.ranking()))).append(" | ");
      sb.append(s.winnerChanged() ? "yes" : "no").append(" |\n");
    }
  }

  private static boolean hasRule(List<Rules.Finding> list, String rule) {
    return list.stream().anyMatch(f -> f.rule().equals(rule));
  }

  private static void verdict(StringBuilder sb, Analysis a) {
    if (a.robust()) {
      sb.append("Decision is robust: the winner holds under every tested change.\n\n");
      return;
    }
    sb.append("Decision is NOT robust:\n\n");
    for (Tco.Scenario s : a.sensitivity()) {
      if (s.winnerChanged()) {
        sb.append("- the winner changes when ").append(s.variable()).append(' ');
        sb.append(s.change()).append('\n');
      }
    }
    if (hasRule(a.findings(), R04)) {
      sb.append("- the TCO gap is below the uncertainty (").append(R04).append(")\n");
    }
    sb.append('\n');
  }

  private static void sensitivity(StringBuilder sb, Analysis a) {
    header(sb, "Sensitivity", a);
    table(sb, a.tco());
    sb.append("\nRanking: ").append(String.join(", ", a.ranking())).append("\n\n");
    scenarioTable(sb, a.sensitivity());
    sb.append('\n');
    verdict(sb, a);
    if (!a.findings().isEmpty()) {
      sb.append("Findings:\n\n");
    }
    findingLines(sb, a.findings());
  }

  private static void risks(StringBuilder sb, Model.Doc doc) {
    boolean any = false;
    for (Model.Option option : doc.options()) {
      for (Model.Risk risk : option.risks()) {
        any = true;
        String mitigation = risk.mitigation() == null ? "none" : risk.mitigation();
        sb.append("- ").append(option.name()).append(": ").append(risk.name());
        sb.append(" (").append(risk.severity()).append("), mitigation: ");
        sb.append(mitigation).append('\n');
      }
    }
    if (!any) {
      sb.append("No risks recorded.\n");
    }
  }

  private static void exits(StringBuilder sb, Analysis a) {
    List<Model.Option> options = a.doc().options();
    for (int i = 0; i < options.size(); i++) {
      Model.Option option = options.get(i);
      if (option.kind().equals("do-nothing")) {
        continue;
      }
      BigDecimal exit = a.tco().get(i).exitCost();
      String cost = exit == null ? "not stated" : exit.toPlainString();
      String criteria = option.exitCriteria() == null ? "not stated" : option.exitCriteria();
      sb.append("- ").append(option.name()).append(": exit cost ").append(cost);
      sb.append("; criteria: ").append(criteria).append('\n');
    }
  }

  private static void memo(StringBuilder sb, Analysis a) {
    String winner = a.ranking().get(0);
    BigDecimal best = null;
    for (Tco.OptionTco t : a.tco()) {
      if (t.name().equals(winner)) {
        best = t.tco();
      }
    }
    sb.append("# Decision memo\n\n## Recommendation\n\n");
    sb.append("Recommended: ").append(winner).append(" (lowest ").append(a.years());
    sb.append("-year TCO: ").append(money(best)).append(").\n\n");
    verdict(sb, a);
    sb.append("## Options\n\n");
    sb.append("Years: ").append(a.years()).append(" | Discount rate: ");
    sb.append(rateText(a.doc())).append("\n\n");
    table(sb, a.tco());
    sb.append("\nRanking: ").append(String.join(", ", a.ranking())).append("\n\n");
    sb.append("## Assumptions\n\n");
    for (String item : modelAssumptions(a.doc())) {
      sb.append("- ").append(item).append('\n');
    }
    for (Model.Assumption item : a.doc().assumptions()) {
      String source = item.source() == null ? "none" : item.source();
      sb.append("- ").append(item.text()).append(" (source: ").append(source).append(")\n");
    }
    sb.append("\n## Sensitivity\n\n");
    scenarioTable(sb, a.sensitivity());
    sb.append("\n## Risks\n\n");
    risks(sb, a.doc());
    sb.append("\n## Exit criteria\n\n");
    exits(sb, a);
    sb.append("\n## Findings\n\n");
    findingLines(sb, a.findings());
  }
}
