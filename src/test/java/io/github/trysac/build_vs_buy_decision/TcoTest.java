package io.github.trysac.build_vs_buy_decision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the TCO arithmetic and the sensitivity analysis. */
class TcoTest {

  private static Model.Doc fixture(String name) throws IOException {
    return Loader.load(Files.readString(Path.of("src/test/resources/fixtures/" + name)));
  }

  @Test
  void computesReferenceTco() throws IOException {
    List<Tco.OptionTco> tco = Tco.computeAll(fixture("clean.yaml"), 3);
    assertEquals(new BigDecimal("174605.56"), tco.get(0).tco());
    assertEquals(new BigDecimal("190000.00"), tco.get(0).nominal());
    assertEquals(new BigDecimal("100000.00"), tco.get(0).upfront());
    assertEquals(new BigDecimal("30000.00"), tco.get(0).exitCost());
    assertEquals(new BigDecimal("181645.38"), tco.get(1).tco());
    assertEquals(new BigDecimal("223816.68"), tco.get(2).tco());
    assertNull(tco.get(2).exitCost());
    assertEquals(List.of("Build", "Buy", "Do nothing"), Tco.ranking(tco));
  }

  @Test
  void computesOneYear() throws IOException {
    List<Tco.OptionTco> tco = Tco.computeAll(fixture("clean.yaml"), 1);
    assertEquals(new BigDecimal("127272.73"), tco.get(0).tco());
  }

  @Test
  void keepsDecimalsExact() throws IOException {
    List<Tco.OptionTco> tco = Tco.computeAll(fixture("decimals.yaml"), 1);
    assertEquals(new BigDecimal("0.30"), tco.get(0).tco());
  }

  @Test
  void scalesAllOptionsAndOneOption() throws IOException {
    Model.Doc doc = fixture("clean.yaml");
    List<Tco.Scenario> all = Tco.sensitivity(doc, 3, "upfront", new BigDecimal("10"));
    assertEquals("-10%", all.get(0).change());
    assertEquals("+10%", all.get(1).change());
    assertEquals(new BigDecimal("184605.56"), all.get(1).tco().get(0).tco());
    assertTrue(all.get(1).winnerChanged());
    assertFalse(all.get(0).winnerChanged());
    List<Tco.Scenario> one = Tco.sensitivity(doc, 3, "Buy:recurring", new BigDecimal("10"));
    assertEquals(new BigDecimal("174605.56"), one.get(1).tco().get(0).tco());
    assertTrue(one.get(1).tco().get(1).tco().compareTo(new BigDecimal("181645.38")) > 0);
  }

  @Test
  void scalesTheDiscountRateAndMaintenance() throws IOException {
    Model.Doc doc = fixture("clean.yaml");
    assertEquals(2, Tco.sensitivity(doc, 3, "discount_rate", BigDecimal.TEN).size());
    assertEquals(2, Tco.sensitivity(doc, 3, "maintenance", BigDecimal.TEN).size());
    Model.Doc scaled = Tco.scale(doc, "discount_rate", new BigDecimal("1.5"));
    assertEquals(new BigDecimal("0.150"), scaled.discountRate());
  }

  @Test
  void keepsAbsentValuesAbsent() {
    Model.Doc doc = Loader.load("options:\n  - name: A\n    kind: build\n");
    Model.Doc scaled = Tco.scale(doc, "discount_rate", BigDecimal.TEN);
    assertNull(scaled.discountRate());
    Model.Doc other = Tco.scale(doc, "maintenance", BigDecimal.TEN);
    assertNull(other.options().get(0).maintenance());
  }

  @Test
  void detectsARankingChange() throws IOException {
    Model.Doc doc = fixture("flip.yaml");
    List<Tco.Scenario> scenarios = Tco.sensitivity(doc, 3, "Beta:recurring", BigDecimal.TEN);
    assertTrue(scenarios.get(1).winnerChanged());
    assertTrue(scenarios.get(1).rankingChanged());
    assertFalse(scenarios.get(0).winnerChanged());
    assertEquals(List.of("Alpha", "Beta", "Do nothing"), scenarios.get(1).ranking());
  }

  @Test
  void rejectsUnknownVariables() throws IOException {
    Model.Doc doc = fixture("clean.yaml");
    BvbException unknown =
        assertThrows(BvbException.class, () -> Tco.scale(doc, "colour", BigDecimal.ONE));
    assertEquals("usage", unknown.getCode());
    BvbException missing =
        assertThrows(BvbException.class, () -> Tco.scale(doc, "Nope:upfront", BigDecimal.ONE));
    assertEquals("usage", missing.getCode());
  }
}
