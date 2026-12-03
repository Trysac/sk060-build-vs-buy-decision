package io.github.trysac.build_vs_buy_decision;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The SK060 rules and their checks. */
final class Rules {
  /** A rule of the catalogue. */
  record Rule(String id, String title) {}

  /** A finding; option is empty when the finding concerns the whole file. */
  record Finding(String rule, String option, String message) {}

  private Rules() {}

  static List<Rule> all() {
    List<Rule> rules = new ArrayList<>();
    rules.add(new Rule("SK060-R01", "Option without maintenance cost"));
    rules.add(new Rule("SK060-R02", "Option without exit cost"));
    rules.add(new Rule("SK060-R03", "Assumption without source"));
    rules.add(new Rule("SK060-R04", "TCO gap below the uncertainty"));
    rules.add(new Rule("SK060-R05", "High risk without mitigation"));
    rules.add(new Rule("SK060-R06", "No do-nothing option"));
    rules.add(new Rule("SK060-R07", "Discount rate missing"));
    return List.copyOf(rules);
  }

  static List<Finding> check(Model.Doc doc, List<Tco.OptionTco> tco) {
    List<Finding> out = new ArrayList<>();
    boolean nothing = false;
    for (Model.Option option : doc.options()) {
      boolean idle = option.kind().equals("do-nothing");
      nothing = nothing || idle;
      if (!idle && option.maintenance() == null) {
        add(out, "SK060-R01", option.name(), "no maintenance cost stated");
      }
      if (!idle && option.exitCost() == null) {
        add(out, "SK060-R02", option.name(), "no exit cost stated");
      }
      for (Model.Risk risk : option.risks()) {
        if (risk.severity().equals("high") && risk.mitigation() == null) {
          String what = "high risk without mitigation: " + BvbException.clip(risk.name());
          add(out, "SK060-R05", option.name(), what);
        }
      }
    }
    for (Model.Assumption assumption : doc.assumptions()) {
      if (assumption.source() == null) {
        String what = "assumption without source: " + BvbException.clip(assumption.text());
        add(out, "SK060-R03", "", what);
      }
    }
    if (!nothing) {
      add(out, "SK060-R06", "", "no do-nothing option");
    }
    if (doc.discountRate() == null) {
      add(out, "SK060-R07", "", "discount rate missing, 0 is applied");
    }
    gap(out, doc, tco);
    Comparator<Finding> order = Comparator.comparing(Finding::rule);
    order = order.thenComparing(Finding::option).thenComparing(Finding::message);
    out.sort(order);
    return List.copyOf(out);
  }

  private static void gap(List<Finding> out, Model.Doc doc, List<Tco.OptionTco> tco) {
    if (tco.size() < 2) {
      return;
    }
    List<Tco.OptionTco> sorted = Tco.sorted(tco);
    Tco.OptionTco first = sorted.get(0);
    Tco.OptionTco second = sorted.get(1);
    BigDecimal gap = second.tco().subtract(first.tco());
    BigDecimal limit = first.tco().multiply(doc.uncertaintyPct()).movePointLeft(2);
    if (gap.signum() == 0 || gap.compareTo(limit) < 0) {
      String gapText = gap.toPlainString();
      String limitText = limit.setScale(2, RoundingMode.HALF_UP).toPlainString();
      String names = BvbException.clip(first.name()) + " vs " + BvbException.clip(second.name());
      add(out, "SK060-R04", "", names + ": gap " + gapText + " below " + limitText);
    }
  }

  private static void add(List<Finding> out, String rule, String option, String message) {
    out.add(new Finding(rule, BvbException.clip(option), message));
  }
}
