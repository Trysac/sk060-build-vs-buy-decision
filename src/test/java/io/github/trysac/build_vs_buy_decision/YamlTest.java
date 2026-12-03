package io.github.trysac.build_vs_buy_decision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests of the YAML subset parser. */
class YamlTest {

  private static void assertInvalid(String yaml, String code) {
    BvbException error = assertThrows(BvbException.class, () -> Yaml.parse(yaml));
    assertEquals(code, error.getCode());
  }

  @Test
  void parsesNestedStructures() {
    Object parsed = Yaml.parse("a: 1\nb:\n  - x\n  - y: 2\n    z: 3\n");
    Object expected = Map.of("a", "1", "b", List.of("x", Map.of("y", "2", "z", "3")));
    assertEquals(expected, parsed);
  }

  @Test
  void parsesListsAtTheSameIndentAsTheKey() {
    assertEquals(Map.of("a", List.of("x", "y")), Yaml.parse("a:\n- x\n- y\n"));
  }

  @Test
  void parsesCommentsAndQuotes() {
    Object parsed = Yaml.parse("# top\na: 'x # y' # comment\nb: x#y\nc: \"q\"\n");
    assertEquals(Map.of("a", "x # y", "b", "x#y", "c", "q"), parsed);
  }

  @Test
  void parsesEmptyContainersAndNulls() {
    Object parsed = Yaml.parse("a: []\nb: {}\nc: ~\nd: null\ne:\n");
    assertEquals(Map.of(), ((Map<?, ?>) parsed).get("b"));
    assertEquals(List.of(), ((Map<?, ?>) parsed).get("a"));
    assertNull(((Map<?, ?>) parsed).get("c"));
    assertNull(((Map<?, ?>) parsed).get("d"));
    assertNull(((Map<?, ?>) parsed).get("e"));
  }

  @Test
  void parsesEmptyListItems() {
    Object parsed = Yaml.parse("a:\n  -\n  - x\nb:\n  -\n    k: v\n");
    Map<?, ?> map = (Map<?, ?>) parsed;
    assertEquals(Arrays.asList(null, "x"), map.get("a"));
    assertEquals(List.of(Map.of("k", "v")), map.get("b"));
  }

  @Test
  void rejectsMalformedDocuments() {
    assertInvalid("", "invalid_yaml");
    assertInvalid("# only a comment\n", "invalid_yaml");
    assertInvalid("a: 1\na: 2\n", "invalid_yaml");
    assertInvalid("\ta: 1\n", "invalid_yaml");
    assertInvalid("a: 'x\n", "invalid_yaml");
    assertInvalid("a: [1, 2]\n", "invalid_yaml");
    assertInvalid("just text\n", "invalid_yaml");
    assertInvalid("a: 1\n  b: 2\n", "invalid_yaml");
    assertInvalid("- a\n  b: 1\n", "invalid_yaml");
    assertInvalid("a: 1\n- b\n", "invalid_yaml");
    assertInvalid("- x\nb: 1\n", "invalid_yaml");
  }

  @Test
  void rejectsDeepNesting() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 20; i++) {
      sb.append(" ".repeat(i)).append("k:\n");
    }
    sb.append(" ".repeat(20)).append("v: 1\n");
    assertInvalid(sb.toString(), "invalid_yaml");
  }

  @Test
  void rejectsDeepListNesting() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 20; i++) {
      sb.append(" ".repeat(i)).append("-\n");
    }
    sb.append(" ".repeat(20)).append("v\n");
    assertInvalid(sb.toString(), "invalid_yaml");
  }

  @Test
  void rejectsOversizedInput() {
    assertInvalid("a: " + "x".repeat(Yaml.MAX_CHARS), "input_too_large");
    assertInvalid("a: 1\n".repeat(Yaml.MAX_LINES + 1), "input_too_large");
  }
}
