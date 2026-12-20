package com.codewalnut.searchhub.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ProductTest {

  @Test
  void derivesNameKeyAsLowercaseName() {
    Product product = Product.create("X-1", "A+B Adapter", Category.ELECTRONICS, 2500, true);

    assertThat(product.getName()).isEqualTo("A+B Adapter");
    assertThat(product.getNameKey()).isEqualTo("a+b adapter");
    assertThat(product.getCategory()).isEqualTo(Category.ELECTRONICS);
    assertThat(product.getPriceCents()).isEqualTo(2500);
    assertThat(product.isActive()).isTrue();
  }

  @Test
  void rejectsMissingRequiredFields() {
    assertThatThrownBy(() -> Product.create(null, "n", Category.TOOLS, 1, true))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> Product.create("id", null, Category.TOOLS, 1, true))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> Product.create("id", "n", null, 1, true))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void equalityCoversEveryField() {
    Product base = Product.create("X-1", "Name", Category.TOOLS, 100, true);

    assertThat(Product.create("X-1", "Name", Category.TOOLS, 100, true))
        .isEqualTo(base)
        .hasSameHashCodeAs(base);
    assertThat(Product.create("X-2", "Name", Category.TOOLS, 100, true)).isNotEqualTo(base);
    assertThat(Product.create("X-1", "Other", Category.TOOLS, 100, true)).isNotEqualTo(base);
    assertThat(Product.create("X-1", "Name", Category.OFFICE, 100, true)).isNotEqualTo(base);
    assertThat(Product.create("X-1", "Name", Category.TOOLS, 101, true)).isNotEqualTo(base);
    assertThat(Product.create("X-1", "Name", Category.TOOLS, 100, false)).isNotEqualTo(base);
  }
}
