package com.codewalnut.searchhub.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SampleProductGeneratorTest {

  @Test
  void generationIsDeterministicAndDoesNotCollideWithFixtures() {
    assertThat(SampleProductGenerator.generate(100)).isEqualTo(SampleProductGenerator.generate(100));
    assertThat(SampleProductGenerator.idFor(1)).isEqualTo("GEN-000001");
    assertThat(SampleProductGenerator.idFor(50_000)).isEqualTo("GEN-050000");

    List<Product> products = SampleProductGenerator.generate(50_000);
    assertThat(products).hasSize(50_000);
    assertThat(products.get(0).getId()).isEqualTo("GEN-000001");
    assertThat(products.get(49_999).getId()).isEqualTo("GEN-050000");

    Set<String> ids = new HashSet<>();
    for (Product product : products) {
      assertThat(ids.add(product.getId())).isTrue();
      assertThat(product.getId()).doesNotStartWith("FIX-");
      assertThat(product.getNameKey()).isEqualTo(product.getName().toLowerCase(Locale.ROOT));
      assertThat(product.getNameKey()).doesNotStartWith("alpha");
      assertThat(product.getPriceCents()).isPositive();
      assertThat(product.getCategory()).isIn(Category.TOOLS, Category.OFFICE, Category.ELECTRONICS);
    }
  }

  @Test
  void everySeventeenthGeneratedProductIsInactive() {
    assertThat(SampleProductGenerator.generate(16)).allMatch(Product::isActive);
    assertThat(SampleProductGenerator.generate(17)).anyMatch(product -> !product.isActive());
    assertThat(SampleProductGenerator.generate(17).get(16).isActive()).isFalse();
  }

  @Test
  void categoriesCycleInDeclarationOrder() {
    List<Product> products = SampleProductGenerator.generate(3);
    assertThat(products)
        .extracting(Product::getCategory)
        .containsExactly(Category.TOOLS, Category.OFFICE, Category.ELECTRONICS);
  }
}
