package io.github.trysac.build_vs_buy_decision;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests of the JSON string writer. */
class RenderTest {

  @Test
  void escapesSpecialCharacters() {
    assertEquals("\"a\\\"b\\\\c\\n\\r\\t\"", Render.str("a\"b\\c\n\r\t"));
  }

  @Test
  void escapesControlCharacters() {
    assertEquals("\"x\\u0001\"", Render.str("x" + (char) 1));
  }

  @Test
  void keepsNonAsciiText() {
    assertEquals("\"caf\u00e9\"", Render.str("caf\u00e9"));
  }
}
