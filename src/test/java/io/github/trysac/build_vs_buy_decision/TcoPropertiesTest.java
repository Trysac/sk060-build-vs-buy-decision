package io.github.trysac.build_vs_buy_decision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Size;

/** Property tests of the TCO arithmetic and the JSON writer. */
class TcoPropertiesTest {

  private static Model.Option option(String name, int amount) {
    BigDecimal value = BigDecimal.valueOf(amount);
    return new Model.Option(name, "build", value, value, null, null, null, List.of());
  }

  @Property
  void zeroRateTcoEqualsNominal(@ForAll @IntRange(min = 0, max = 100_000) int amount) {
    int years = amount % 30 + 1;
    Tco.OptionTco result = Tco.compute(option("o", amount), years, BigDecimal.ZERO);
    BigDecimal expected = BigDecimal.valueOf((long) amount * (years + 1)).setScale(2);
    assertEquals(expected, result.tco());
    assertEquals(expected, result.nominal());
  }

  @Property
  void discountingNeverRaisesTheTco(@ForAll @IntRange(min = 0, max = 100_000) int amount) {
    BigDecimal rate = new BigDecimal("0.05");
    Tco.OptionTco discounted = Tco.compute(option("o", amount), 3, rate);
    assertTrue(discounted.tco().compareTo(discounted.nominal()) <= 0);
  }

  @Property
  void rankingIsAscending(
      @ForAll @Size(min = 1, max = 5) List<@IntRange(max = 1000) Integer> amounts) {
    List<Tco.OptionTco> items = new ArrayList<>();
    for (int i = 0; i < amounts.size(); i++) {
      items.add(Tco.compute(option("o" + i, amounts.get(i)), 3, BigDecimal.ZERO));
    }
    List<Tco.OptionTco> sorted = Tco.sorted(items);
    for (int i = 1; i < sorted.size(); i++) {
      assertTrue(sorted.get(i - 1).tco().compareTo(sorted.get(i).tco()) <= 0);
    }
    assertEquals(items.size(), Tco.ranking(items).size());
  }

  @Property
  void jsonStringsHaveNoRawControlCharacters(@ForAll String text) {
    String quoted = Render.str(text);
    assertTrue(quoted.startsWith("\"") && quoted.endsWith("\""));
    for (int i = 0; i < quoted.length(); i++) {
      assertFalse(quoted.charAt(i) < 0x20);
    }
  }
}
