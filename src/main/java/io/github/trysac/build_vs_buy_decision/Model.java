package io.github.trysac.build_vs_buy_decision;

import java.math.BigDecimal;
import java.util.List;

/** Immutable data model of an options file. */
final class Model {
  private Model() {}

  /** A risk of an option; the mitigation is null when absent. */
  record Risk(String name, String severity, String mitigation) {}

  /** An assumption; the source is null when absent. */
  record Assumption(String text, String source) {}

  /** One option to compare; maintenance and exitCost are null when absent. */
  record Option(
      String name,
      String kind,
      BigDecimal upfront,
      BigDecimal recurring,
      BigDecimal maintenance,
      BigDecimal exitCost,
      String exitCriteria,
      List<Risk> risks) {
    Option withCosts(BigDecimal up, BigDecimal rec, BigDecimal mai) {
      return new Option(name, kind, up, rec, mai, exitCost, exitCriteria, risks);
    }
  }

  /** A whole options file; discountRate is null when absent. */
  record Doc(
      BigDecimal discountRate,
      BigDecimal uncertaintyPct,
      List<Assumption> assumptions,
      List<Option> options) {}
}
