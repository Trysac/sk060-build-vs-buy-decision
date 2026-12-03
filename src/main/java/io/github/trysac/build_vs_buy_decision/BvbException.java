package io.github.trysac.build_vs_buy_decision;

/** Base error of the library, carrying a stable machine-readable code. */
public final class BvbException extends IllegalArgumentException {
  private static final long serialVersionUID = 1L;

  private final String code;

  /**
   * Creates an error.
   *
   * @param code stable machine-readable code
   * @param message human-readable message, never more than 200 characters of input
   */
  public BvbException(String code, String message) {
    super(message);
    this.code = code;
  }

  /**
   * Returns the stable code of this error.
   *
   * @return the code, such as {@code usage} or {@code invalid_yaml}
   */
  public String getCode() {
    return code;
  }

  static String clip(String text) {
    return text.length() <= 80 ? text : text.substring(0, 80) + "...";
  }
}
