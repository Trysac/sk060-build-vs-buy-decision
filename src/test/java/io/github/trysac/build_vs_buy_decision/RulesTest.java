package io.github.trysac.build_vs_buy_decision;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the rule checks. */
class RulesTest {

  private static List<String> ids(String... lines) {
    Model.Doc doc = Loader.load(String.join("\n", lines) + "\n");
    List<Rules.Finding> found = Rules.check(doc, Tco.computeAll(doc, 3));
    return found.stream().map(Rules.Finding::rule).toList();
  }

  @Test
  void cataloguesSevenRules() {
    List<Rules.Rule> rules = Rules.all();
    assertEquals(7, rules.size());
    assertEquals("SK060-R01", rules.get(0).id());
    assertEquals("SK060-R07", rules.get(6).id());
  }

  @Test
  void cleanFixtureHasNoFinding() throws IOException {
    String yaml = Files.readString(Path.of("src/test/resources/fixtures/clean.yaml"));
    Model.Doc doc = Loader.load(yaml);
    assertEquals(List.of(), Rules.check(doc, Tco.computeAll(doc, 3)));
  }

  @Test
  void flagsAnExactTie() {
    List<String> found =
        ids(
            "discount_rate: 0",
            "options:",
            "  - name: A",
            "    kind: build",
            "    recurring: 10",
            "    maintenance: 1",
            "    exit_cost: 1",
            "  - name: B",
            "    kind: buy",
            "    recurring: 10",
            "    maintenance: 1",
            "    exit_cost: 1",
            "  - name: Nothing",
            "    kind: do-nothing",
            "    recurring: 100");
    assertEquals(List.of("SK060-R04"), found);
  }

  @Test
  void singleOptionHasNoGap() {
    List<String> found =
        ids(
            "discount_rate: 0",
            "options:",
            "  - name: A",
            "    kind: build",
            "    recurring: 10",
            "    maintenance: 1",
            "    exit_cost: 1");
    assertEquals(List.of("SK060-R06"), found);
  }

  @Test
  void everyRuleCanFire() {
    List<String> found =
        ids(
            "assumptions:",
            "  - Team is stable",
            "options:",
            "  - name: A",
            "    kind: build",
            "    recurring: 10",
            "    risks:",
            "      - name: Slip",
            "        severity: high",
            "  - name: B",
            "    kind: buy",
            "    recurring: 10");
    assertEquals(7, new HashSet<>(found).size());
  }
}
