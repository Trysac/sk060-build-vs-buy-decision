package io.github.trysac.build_vs_buy_decision;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests of the base error. */
class BvbExceptionTest {

  @Test
  void exposesCodeAndMessage() {
    BvbException error = new BvbException("usage", "bad");
    assertEquals("usage", error.getCode());
    assertEquals("bad", error.getMessage());
  }

  @Test
  void clipsLongText() {
    assertEquals("short", BvbException.clip("short"));
    String clipped = BvbException.clip("x".repeat(500));
    assertEquals(83, clipped.length());
  }
}
