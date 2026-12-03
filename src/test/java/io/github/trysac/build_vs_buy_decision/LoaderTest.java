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
import org.junit.jupiter.api.Test;

/** Tests of the options file validation. */
class LoaderTest {
  private static final String BASE = "options:\n  - name: A\n    kind: build\n";

  private static void assertInvalid(String yaml) {
    BvbException error = assertThrows(BvbException.class, () -> Loader.load(yaml));
    assertEquals("invalid_options", error.getCode());
  }

  @Test
  void loadsTheCleanFixture() throws IOException {
    String yaml = Files.readString(Path.of("src/test/resources/fixtures/clean.yaml"));
    Model.Doc doc = Loader.load(yaml);
    assertEquals(new BigDecimal("0.10"), doc.discountRate());
    assertEquals(new BigDecimal("3"), doc.uncertaintyPct());
    assertEquals(3, doc.options().size());
    assertEquals("Staffing plan 2025", doc.assumptions().get(0).source());
    Model.Option nothing = doc.options().get(2);
    assertNull(nothing.maintenance());
    assertEquals("Phased delivery", doc.options().get(0).risks().get(0).mitigation());
  }

  @Test
  void appliesDefaults() {
    Model.Doc doc = Loader.load(BASE);
    assertNull(doc.discountRate());
    assertEquals(BigDecimal.TEN, doc.uncertaintyPct());
    assertEquals(BigDecimal.ZERO, doc.options().get(0).upfront());
    assertTrue(doc.assumptions().isEmpty());
  }

  @Test
  void acceptsScalarAssumptions() {
    Model.Doc doc = Loader.load("assumptions:\n  - Stable team\n" + BASE);
    assertEquals("Stable team", doc.assumptions().get(0).text());
    assertNull(doc.assumptions().get(0).source());
  }

  @Test
  void rejectsBadTopLevel() {
    assertInvalid("x: 1\n");
    assertInvalid("- a\n");
    assertInvalid("options: text\n");
  }

  @Test
  void rejectsBadNumbers() {
    assertInvalid("discount_rate: 2\n" + BASE);
    assertInvalid("discount_rate: abc\n" + BASE);
    assertInvalid("discount_rate: -1\n" + BASE);
    assertInvalid("discount_rate: 1e5\n" + BASE);
    assertInvalid("discount_rate: .5\n" + BASE);
    assertInvalid("discount_rate: 5.\n" + BASE);
    assertInvalid("discount_rate: 1.2.3\n" + BASE);
    assertInvalid("discount_rate:\n  - x\n" + BASE);
    assertInvalid("uncertainty_pct: 101\n" + BASE);
  }

  @Test
  void rejectsBadOptions() {
    assertInvalid("options: []\n");
    assertInvalid("options:\n  - kind: build\n");
    assertInvalid("options:\n  - name: A\n");
    assertInvalid("options:\n  - name: A\n    kind: cloud\n");
    assertInvalid(BASE + "  - name: A\n    kind: buy\n");
    assertInvalid("options:\n  - name:\n      k: v\n    kind: build\n");
    assertInvalid("options:\n  - plain\n");
  }

  @Test
  void rejectsTooManyOptions() {
    StringBuilder sb = new StringBuilder("options:\n");
    for (int i = 0; i <= Loader.MAX_OPTIONS; i++) {
      sb.append("  - name: o").append(i).append("\n    kind: build\n");
    }
    assertInvalid(sb.toString());
  }

  @Test
  void rejectsBadRisksAndAssumptions() {
    assertInvalid(BASE + "    risks:\n      - name: R\n        severity: huge\n");
    assertInvalid(BASE + "    risks:\n      - severity: low\n");
    assertInvalid(BASE + "    risks: text\n");
    assertInvalid("assumptions:\n  - source: S\n" + BASE);
    assertInvalid("assumptions:\n  -\n" + BASE);
    assertInvalid("assumptions: text\n" + BASE);
  }

  @Test
  void rejectsTooManyItems() {
    StringBuilder risks = new StringBuilder(BASE).append("    risks:\n");
    StringBuilder assumptions = new StringBuilder("assumptions:\n");
    for (int i = 0; i <= Loader.MAX_ITEMS; i++) {
      risks.append("      - name: r\n        severity: low\n");
      assumptions.append("  - text: t\n    source: s\n");
    }
    assertInvalid(risks.toString());
    assertInvalid(assumptions + BASE);
  }

  @Test
  void decimalCheckIsStrict() {
    assertTrue(Loader.isDecimal("0.10"));
    assertTrue(Loader.isDecimal("15"));
    assertFalse(Loader.isDecimal(""));
    assertFalse(Loader.isDecimal("1".repeat(21)));
  }
}
