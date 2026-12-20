package com.codewalnut.searchhub.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.codewalnut.searchhub.catalog.Category;
import com.codewalnut.searchhub.catalog.Product;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductFilterAndOrderingTest {

  @Test
  void nullPrefixBecomesEmpty() {
    assertThat(new ProductFilter(null, null).prefix()).isEmpty();
    assertThat(new ProductFilter(Category.TOOLS, "al").prefix()).isEqualTo("al");
  }

  @Test
  void orderingSortsByNameKeyThenId() {
    List<Product> products =
        new ArrayList<>(
            List.of(
                Product.create("B", "beta", Category.TOOLS, 1, true),
                Product.create("A2", "Alpha", Category.TOOLS, 1, true),
                Product.create("A1", "ALPHA", Category.TOOLS, 1, true)));

    products.sort(ProductOrdering.BY_NAME_KEY_THEN_ID);

    assertThat(products).extracting(Product::getId).containsExactly("A1", "A2", "B");
  }
}
