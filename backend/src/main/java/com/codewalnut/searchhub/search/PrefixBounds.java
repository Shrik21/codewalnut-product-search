package com.codewalnut.searchhub.search;

public final class PrefixBounds {

  private PrefixBounds() {}

  /**
   * Exclusive end of the half-open range {@code [prefix, upper)} for a literal prefix match.
   * Returns null only when every code point is already {@link Character#MAX_CODE_POINT}.
   */
  public static String upperExclusive(String prefix) {
    int[] codePoints = prefix.codePoints().toArray();
    if (codePoints.length == 0) {
      throw new IllegalArgumentException("prefix must not be empty");
    }
    int index = codePoints.length - 1;
    while (index >= 0 && codePoints[index] == Character.MAX_CODE_POINT) {
      index--;
    }
    if (index < 0) {
      return null;
    }
    codePoints[index] = codePoints[index] + 1;
    StringBuilder upper = new StringBuilder();
    for (int cursor = 0; cursor <= index; cursor++) {
      upper.appendCodePoint(codePoints[cursor]);
    }
    return upper.toString();
  }

  public static boolean inRange(String value, String prefix) {
    if (prefix.isEmpty()) {
      return true;
    }
    if (value.compareTo(prefix) < 0) {
      return false;
    }
    String upper = upperExclusive(prefix);
    return upper == null || value.compareTo(upper) < 0;
  }
}
