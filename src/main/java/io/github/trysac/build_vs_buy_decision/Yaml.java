package io.github.trysac.build_vs_buy_decision;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parser of the small YAML subset used by options files: mappings, lists and plain scalars. */
final class Yaml {
  static final int MAX_CHARS = 1_048_576;
  static final int MAX_LINES = 20_000;
  static final int MAX_DEPTH = 16;

  private final List<Line> lines = new ArrayList<>();
  private int pos;

  private record Line(int indent, String text, int no) {}

  private Yaml() {}

  static Object parse(String source) {
    if (source.length() > MAX_CHARS) {
      throw new BvbException("input_too_large", "options file is too large");
    }
    Yaml yaml = new Yaml();
    yaml.load(source);
    return yaml.document();
  }

  private void load(String source) {
    List<String> raw = source.lines().toList();
    if (raw.size() > MAX_LINES) {
      throw new BvbException("input_too_large", "options file has too many lines");
    }
    for (int i = 0; i < raw.size(); i++) {
      String line = stripComment(raw.get(i));
      String body = line.strip();
      if (body.isEmpty()) {
        continue;
      }
      int indent = 0;
      while (line.charAt(indent) == ' ') {
        indent++;
      }
      if (line.charAt(indent) == '\t') {
        throw new BvbException("invalid_yaml", "line " + (i + 1) + ": tabs are not allowed");
      }
      lines.add(new Line(indent, body, i + 1));
    }
  }

  private static String stripComment(String s) {
    char quote = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (quote != 0) {
        if (c == quote) {
          quote = 0;
        }
      } else if ((c == '"' || c == '\'') && startsValue(s, i)) {
        quote = c;
      } else if (c == '#' && (i == 0 || Character.isWhitespace(s.charAt(i - 1)))) {
        return s.substring(0, i);
      }
    }
    return s;
  }

  private static boolean startsValue(String s, int i) {
    String before = s.substring(0, i).strip();
    return before.isEmpty() || before.endsWith(":") || before.endsWith("-");
  }

  private static BvbException fail(Line line, String message) {
    return new BvbException("invalid_yaml", "line " + line.no() + ": " + message);
  }

  private Object document() {
    if (lines.isEmpty()) {
      throw new BvbException("invalid_yaml", "the document is empty");
    }
    Object value = block(lines.get(0).indent(), 0);
    if (pos < lines.size()) {
      throw fail(lines.get(pos), "unexpected content");
    }
    return value;
  }

  private static boolean isItem(String text) {
    return text.equals("-") || text.startsWith("- ");
  }

  private Object block(int indent, int depth) {
    if (isItem(lines.get(pos).text())) {
      return list(indent, depth);
    }
    return map(indent, depth);
  }

  private static int keyEnd(String text) {
    if (text.startsWith("\"") || text.startsWith("'")) {
      return -1;
    }
    int idx = text.indexOf(": ");
    if (idx >= 0) {
      return idx;
    }
    return text.endsWith(":") ? text.length() - 1 : -1;
  }

  private Map<String, Object> map(int indent, int depth) {
    if (depth > MAX_DEPTH) {
      throw new BvbException("invalid_yaml", "nesting is too deep");
    }
    Map<String, Object> result = new LinkedHashMap<>();
    while (pos < lines.size()) {
      Line line = lines.get(pos);
      if (line.indent() != indent || isItem(line.text())) {
        break;
      }
      int colon = keyEnd(line.text());
      if (colon < 0) {
        throw fail(line, "expected key: value");
      }
      String key = line.text().substring(0, colon).strip();
      String rest = line.text().substring(colon + 1).strip();
      if (result.containsKey(key)) {
        throw fail(line, "duplicate key");
      }
      pos++;
      result.put(key, rest.isEmpty() ? nested(indent, depth) : scalar(rest, line));
    }
    if (pos < lines.size() && lines.get(pos).indent() > indent) {
      throw fail(lines.get(pos), "unexpected indentation");
    }
    return result;
  }

  private Object nested(int indent, int depth) {
    if (pos < lines.size()) {
      Line next = lines.get(pos);
      if (next.indent() > indent) {
        return block(next.indent(), depth + 1);
      }
      if (next.indent() == indent && isItem(next.text())) {
        return list(indent, depth + 1);
      }
    }
    return null;
  }

  private List<Object> list(int indent, int depth) {
    if (depth > MAX_DEPTH) {
      throw new BvbException("invalid_yaml", "nesting is too deep");
    }
    List<Object> result = new ArrayList<>();
    while (pos < lines.size()) {
      Line line = lines.get(pos);
      if (line.indent() != indent || !isItem(line.text())) {
        break;
      }
      String rest = line.text().substring(1).strip();
      if (rest.isEmpty()) {
        pos++;
        if (pos < lines.size() && lines.get(pos).indent() > indent) {
          result.add(block(lines.get(pos).indent(), depth + 1));
        } else {
          result.add(null);
        }
      } else if (keyEnd(rest) >= 0) {
        int shift = line.text().length() - rest.length();
        lines.set(pos, new Line(indent + shift, rest, line.no()));
        result.add(map(indent + shift, depth + 1));
      } else {
        pos++;
        result.add(scalar(rest, line));
      }
    }
    if (pos < lines.size() && lines.get(pos).indent() > indent) {
      throw fail(lines.get(pos), "unexpected indentation");
    }
    return result;
  }

  private static Object scalar(String rest, Line line) {
    if (rest.equals("[]")) {
      return List.of();
    }
    if (rest.equals("{}")) {
      return Map.of();
    }
    if (rest.equals("~") || rest.equals("null")) {
      return null;
    }
    char first = rest.charAt(0);
    if (first == '"' || first == '\'') {
      if (rest.length() < 2 || rest.charAt(rest.length() - 1) != first) {
        throw fail(line, "unterminated quoted string");
      }
      return rest.substring(1, rest.length() - 1);
    }
    if ("[{&*|>".indexOf(first) >= 0) {
      throw fail(line, "unsupported YAML syntax");
    }
    return rest;
  }
}
