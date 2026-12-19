package com.codewalnut.searchhub.search;

public final class PageMath {

  private PageMath() {}

  public static int totalPages(long total, int size) {
    if (total < 0) {
      throw new IllegalArgumentException("total must be >= 0");
    }
    if (size < 1) {
      throw new IllegalArgumentException("size must be >= 1");
    }
    if (total == 0) {
      return 0;
    }
    return (int) ((total + size - 1) / size);
  }
}
