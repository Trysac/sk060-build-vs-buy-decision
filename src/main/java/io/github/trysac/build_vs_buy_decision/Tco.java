package io.github.trysac.build_vs_buy_decision;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Exact decimal TCO arithmetic and sensitivity analysis. */
final class Tco {
  static final int MAX_YEARS = 30;

  /** TCO figures of one option. */
  record OptionTco(
      String name,
      String kind,
      BigDecimal upfront,
      BigDecimal nominal,
      BigDecimal tco,
      BigDecimal exitCost) {}

  /** One sensitivity scenario. */
  record Scenario(
      String variable,
      String change,
      List<OptionTco> tco,
      List<String> ranking,
      boolean rankingChanged,
      boolean winnerChanged) {}

  private Tco() {}

  static List<String> memoVariables() {
    return List.of("upfront", "recurring", "maintenance", "discount_rate");
  }

  static BigDecimal rate(Model.Doc doc) {
    return doc.discountRate() == null ? BigDecimal.ZERO : doc.discountRate();
  }

  static OptionTco compute(Model.Option option, int years, BigDecimal rate) {
    BigDecimal annual = option.recurring();
    if (option.maintenance() != null) {
      annual = annual.add(option.maintenance());
    }
    BigDecimal growth = BigDecimal.ONE.add(rate);
    BigDecimal factor = BigDecimal.ONE;
    BigDecimal upfront = option.upfront().setScale(2, RoundingMode.HALF_UP);
    BigDecimal total = upfront;
    for (int year = 1; year <= years; year++) {
      factor = factor.multiply(growth);
      total = total.add(annual.divide(factor, 2, RoundingMode.HALF_UP));
    }
    BigDecimal span = annual.multiply(BigDecimal.valueOf(years));
    BigDecimal nominal = option.upfront().add(span).setScale(2, RoundingMode.HALF_UP);
    BigDecimal exit = null;
    if (option.exitCost() != null) {
      exit = option.exitCost().setScale(2, RoundingMode.HALF_UP);
    }
    return new OptionTco(option.name(), option.kind(), upfront, nominal, total, exit);
  }

  static List<OptionTco> computeAll(Model.Doc doc, int years) {
    BigDecimal rate = rate(doc);
    List<OptionTco> result = new ArrayList<>();
    for (Model.Option option : doc.options()) {
      result.add(compute(option, years, rate));
    }
    return List.copyOf(result);
  }

  static List<OptionTco> sorted(List<OptionTco> list) {
    List<OptionTco> copy = new ArrayList<>(list);
    copy.sort(Comparator.comparing(OptionTco::tco).thenComparing(OptionTco::name));
    return copy;
  }

  static List<String> ranking(List<OptionTco> list) {
    List<String> names = new ArrayList<>();
    for (OptionTco item : sorted(list)) {
      names.add(item.name());
    }
    return names;
  }

  static List<Scenario> sensitivity(Model.Doc doc, int years, String variable, BigDecimal pct) {
    List<String> base = ranking(computeAll(doc, years));
    BigDecimal delta = pct.movePointLeft(2);
    String label = pct.stripTrailingZeros().toPlainString();
    List<Scenario> result = new ArrayList<>();
    for (int sign = -1; sign <= 1; sign += 2) {
      BigDecimal factor = BigDecimal.ONE.add(delta.multiply(BigDecimal.valueOf(sign)));
      Model.Doc scaled = scale(doc, variable, factor);
      List<OptionTco> tco = computeAll(scaled, years);
      List<String> rank = ranking(tco);
      String change = (sign < 0 ? "-" : "+") + label + "%";
      boolean order = !rank.equals(base);
      boolean winner = !rank.get(0).equals(base.get(0));
      result.add(new Scenario(variable, change, tco, rank, order, winner));
    }
    return List.copyOf(result);
  }

  static Model.Doc scale(Model.Doc doc, String variable, BigDecimal factor) {
    int colon = variable.lastIndexOf(':');
    String target = colon < 0 ? null : variable.substring(0, colon);
    String field = colon < 0 ? variable : variable.substring(colon + 1);
    if (!memoVariables().contains(field)) {
      throw new BvbException("usage", "unknown variable: " + BvbException.clip(variable));
    }
    if (field.equals("discount_rate")) {
      BigDecimal rate = doc.discountRate() == null ? null : doc.discountRate().multiply(factor);
      return new Model.Doc(rate, doc.uncertaintyPct(), doc.assumptions(), doc.options());
    }
    List<Model.Option> options = new ArrayList<>();
    boolean found = target == null;
    for (Model.Option option : doc.options()) {
      if (target == null || option.name().equals(target)) {
        found = true;
        options.add(scaleOption(option, field, factor));
      } else {
        options.add(option);
      }
    }
    if (!found) {
      throw new BvbException("usage", "unknown option in --var: " + BvbException.clip(target));
    }
    return new Model.Doc(
        doc.discountRate(), doc.uncertaintyPct(), doc.assumptions(), List.copyOf(options));
  }

  private static Model.Option scaleOption(Model.Option option, String field, BigDecimal factor) {
    BigDecimal up = option.upfront();
    BigDecimal rec = option.recurring();
    BigDecimal mai = option.maintenance();
    if (field.equals("upfront")) {
      up = up.multiply(factor);
    } else if (field.equals("recurring")) {
      rec = rec.multiply(factor);
    } else if (mai != null) {
      mai = mai.multiply(factor);
    }
    return option.withCosts(up, rec, mai);
  }
}
