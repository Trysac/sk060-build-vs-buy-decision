package io.github.trysac.build_vs_buy_decision;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Validates a parsed options file and builds the data model. */
final class Loader {
  static final int MAX_OPTIONS = 50;
  static final int MAX_ITEMS = 200;
  private static final Set<String> KINDS = Set.of("build", "buy", "open-source", "do-nothing");
  private static final Set<String> SEVERITIES = Set.of("low", "medium", "high");

  private Loader() {}

  static Model.Doc load(String source) {
    Map<String, Object> root = asMap(Yaml.parse(source), "document");
    BigDecimal rate = number(root.get("discount_rate"), "discount_rate");
    if (rate != null && rate.compareTo(BigDecimal.ONE) > 0) {
      throw invalid("discount_rate must be between 0 and 1");
    }
    BigDecimal pct = number(root.get("uncertainty_pct"), "uncertainty_pct");
    if (pct == null) {
      pct = BigDecimal.TEN;
    }
    if (pct.compareTo(BigDecimal.valueOf(100)) > 0) {
      throw invalid("uncertainty_pct must be between 0 and 100");
    }
    List<Model.Assumption> assumptions = assumptions(root.get("assumptions"));
    List<Model.Option> options = options(root.get("options"));
    return new Model.Doc(rate, pct, assumptions, options);
  }

  static boolean isDecimal(String raw) {
    if (raw.isEmpty() || raw.length() > 20) {
      return false;
    }
    int dots = 0;
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      if (c == '.') {
        dots++;
        if (i == 0 || i == raw.length() - 1) {
          return false;
        }
      } else if (c < '0' || c > '9') {
        return false;
      }
    }
    return dots <= 1;
  }

  private static BvbException invalid(String message) {
    return new BvbException("invalid_options", message);
  }

  private static List<Model.Assumption> assumptions(Object node) {
    List<Object> items = asList(node, "assumptions");
    if (items.size() > MAX_ITEMS) {
      throw invalid("too many assumptions");
    }
    List<Model.Assumption> result = new ArrayList<>();
    for (Object item : items) {
      if (item instanceof String s) {
        result.add(new Model.Assumption(s.strip(), null));
      } else {
        Map<String, Object> map = asMap(item, "assumption");
        String body = text(map.get("text"), "text");
        if (body == null) {
          throw invalid("assumption needs text");
        }
        result.add(new Model.Assumption(body, text(map.get("source"), "source")));
      }
    }
    return List.copyOf(result);
  }

  private static List<Model.Option> options(Object node) {
    List<Object> items = asList(node, "options");
    if (items.isEmpty() || items.size() > MAX_OPTIONS) {
      throw invalid("options must hold between 1 and 50 entries");
    }
    List<Model.Option> result = new ArrayList<>();
    Set<String> names = new HashSet<>();
    for (Object item : items) {
      Model.Option option = option(asMap(item, "option"));
      if (!names.add(option.name())) {
        throw invalid("duplicate option name: " + BvbException.clip(option.name()));
      }
      result.add(option);
    }
    return List.copyOf(result);
  }

  private static Model.Option option(Map<String, Object> map) {
    String name = text(map.get("name"), "name");
    if (name == null) {
      throw invalid("option without name");
    }
    String kind = text(map.get("kind"), "kind");
    if (kind == null || !KINDS.contains(kind)) {
      throw invalid("option " + BvbException.clip(name) + " needs a valid kind");
    }
    BigDecimal upfront = orZero(number(map.get("upfront"), "upfront"));
    BigDecimal recurring = orZero(number(map.get("recurring"), "recurring"));
    BigDecimal maintenance = number(map.get("maintenance"), "maintenance");
    BigDecimal exit = number(map.get("exit_cost"), "exit_cost");
    String criteria = text(map.get("exit_criteria"), "exit_criteria");
    List<Model.Risk> risks = risks(map.get("risks"));
    return new Model.Option(name, kind, upfront, recurring, maintenance, exit, criteria, risks);
  }

  private static List<Model.Risk> risks(Object node) {
    List<Object> items = asList(node, "risks");
    if (items.size() > MAX_ITEMS) {
      throw invalid("too many risks");
    }
    List<Model.Risk> result = new ArrayList<>();
    for (Object item : items) {
      Map<String, Object> map = asMap(item, "risk");
      String name = text(map.get("name"), "risk name");
      String severity = text(map.get("severity"), "risk severity");
      if (name == null || severity == null || !SEVERITIES.contains(severity)) {
        throw invalid("risk needs a name and severity low, medium or high");
      }
      result.add(new Model.Risk(name, severity, text(map.get("mitigation"), "mitigation")));
    }
    return List.copyOf(result);
  }

  private static BigDecimal orZero(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  private static BigDecimal number(Object value, String field) {
    if (value == null) {
      return null;
    }
    String raw = value instanceof String s ? s : "";
    if (!isDecimal(raw)) {
      throw invalid(field + " must be a non-negative decimal number");
    }
    return new BigDecimal(raw);
  }

  private static String text(Object value, String field) {
    if (value == null) {
      return null;
    }
    if (value instanceof String s) {
      String stripped = s.strip();
      return stripped.isEmpty() ? null : stripped;
    }
    throw invalid(field + " must be text");
  }

  private static Map<String, Object> asMap(Object node, String what) {
    if (node instanceof Map<?, ?> map) {
      Map<String, Object> copy = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : map.entrySet()) {
        copy.put(String.valueOf(entry.getKey()), entry.getValue());
      }
      return copy;
    }
    throw invalid(what + " must be a mapping");
  }

  private static List<Object> asList(Object node, String what) {
    if (node == null) {
      return new ArrayList<>();
    }
    if (node instanceof List<?> list) {
      return new ArrayList<Object>(list);
    }
    throw invalid(what + " must be a list");
  }
}
