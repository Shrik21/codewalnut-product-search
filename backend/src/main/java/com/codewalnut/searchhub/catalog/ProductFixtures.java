package com.codewalnut.searchhub.catalog;

import java.util.List;

public final class ProductFixtures {

  private ProductFixtures() {}

  public static List<Product> all() {
    return List.of(
        Product.create("FIX-001", "Alpha Drill", Category.TOOLS, 10_000, true),
        Product.create("FIX-002", "Alpha Drill", Category.TOOLS, 12_000, true),
        Product.create("FIX-003", "Alpha Driver", Category.TOOLS, 15_000, true),
        Product.create("FIX-004", "Alpha Hidden", Category.TOOLS, 9_900, false),
        Product.create("FIX-005", "A+B Adapter", Category.ELECTRONICS, 2_500, true),
        Product.create("FIX-006", "AB Adapter", Category.ELECTRONICS, 2_000, true),
        Product.create("FIX-007", "Alpha Notebook", Category.OFFICE, 1_250, true));
  }
}
