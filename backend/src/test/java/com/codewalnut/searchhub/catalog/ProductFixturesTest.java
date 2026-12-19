package com.codewalnut.searchhub.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class ProductFixturesTest {

  @Test
  void fixturesMatchTheExerciseExactly() {
    assertThat(ProductFixtures.all())
        .extracting(
            Product::getId,
            Product::getName,
            Product::getCategory,
            Product::isActive,
            Product::getPriceCents,
            Product::getNameKey)
        .containsExactly(
            tuple("FIX-001", "Alpha Drill", Category.TOOLS, true, 10_000, "alpha drill"),
            tuple("FIX-002", "Alpha Drill", Category.TOOLS, true, 12_000, "alpha drill"),
            tuple("FIX-003", "Alpha Driver", Category.TOOLS, true, 15_000, "alpha driver"),
            tuple("FIX-004", "Alpha Hidden", Category.TOOLS, false, 9_900, "alpha hidden"),
            tuple("FIX-005", "A+B Adapter", Category.ELECTRONICS, true, 2_500, "a+b adapter"),
            tuple("FIX-006", "AB Adapter", Category.ELECTRONICS, true, 2_000, "ab adapter"),
            tuple("FIX-007", "Alpha Notebook", Category.OFFICE, true, 1_250, "alpha notebook"));
  }

  @Test
  void nameKeyUsesRootLocale() {
    Product product = Product.create("X", "ALPHA", Category.TOOLS, 1, true);
    assertThat(product.getNameKey()).isEqualTo("ALPHA".toLowerCase(Locale.ROOT));
  }
}
