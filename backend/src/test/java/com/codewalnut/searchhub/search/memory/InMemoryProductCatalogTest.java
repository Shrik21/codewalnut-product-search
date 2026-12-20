package com.codewalnut.searchhub.search.memory;

import static org.assertj.core.api.Assertions.assertThat;

import com.codewalnut.searchhub.catalog.Category;
import com.codewalnut.searchhub.catalog.Product;
import com.codewalnut.searchhub.search.ProductFilter;
import com.codewalnut.searchhub.search.ProductPage;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryProductCatalogTest {

  private InMemoryProductCatalog catalog;

  @BeforeEach
  void setUp() {
    catalog = new InMemoryProductCatalog();
    catalog.saveAll(
        List.of(
            Product.create("B-2", "Beta Saw", Category.TOOLS, 500, true),
            Product.create("A-2", "Alpha Drill", Category.TOOLS, 200, true),
            Product.create("A-1", "alpha drill", Category.TOOLS, 100, true),
            Product.create("A-3", "Alpha Hidden", Category.TOOLS, 300, false),
            Product.create("A-4", "Alpha Notebook", Category.OFFICE, 400, true)));
  }

  @Test
  void countsEveryStoredProductIncludingInactiveOnes() {
    assertThat(catalog.count()).isEqualTo(5);
  }

  @Test
  void returnsOnlyActiveProductsOrderedByNameKeyThenId() {
    ProductPage page = catalog.find(new ProductFilter(null, ""), 0, 20);

    assertThat(page.items()).extracting(Product::getId).containsExactly("A-1", "A-2", "A-4", "B-2");
    assertThat(page.total()).isEqualTo(4);
    assertThat(page.totalPages()).isEqualTo(1);
  }

  @Test
  void filtersByCategoryAndPrefix() {
    ProductPage page = catalog.find(new ProductFilter(Category.TOOLS, "alpha"), 0, 20);

    assertThat(page.items()).extracting(Product::getId).containsExactly("A-1", "A-2");
  }

  @Test
  void prefixMatchesTheStartOfTheNameOnly() {
    assertThat(catalog.find(new ProductFilter(null, "drill"), 0, 20).items()).isEmpty();
    assertThat(catalog.find(new ProductFilter(null, "alpha d"), 0, 20).total()).isEqualTo(2);
  }

  @Test
  void pagesThroughResultsAndKeepsTotalsOnTheLastPartialPage() {
    ProductPage first = catalog.find(new ProductFilter(null, ""), 0, 3);
    ProductPage second = catalog.find(new ProductFilter(null, ""), 1, 3);

    assertThat(first.items()).extracting(Product::getId).containsExactly("A-1", "A-2", "A-4");
    assertThat(second.items()).extracting(Product::getId).containsExactly("B-2");
    assertThat(second.total()).isEqualTo(4);
    assertThat(second.totalPages()).isEqualTo(2);
  }

  @Test
  void pageBeyondTheEndIsEmptyWithUnchangedTotals() {
    ProductPage page = catalog.find(new ProductFilter(null, ""), 1000, 100);

    assertThat(page.items()).isEmpty();
    assertThat(page.total()).isEqualTo(4);
    assertThat(page.totalPages()).isEqualTo(1);
    assertThat(page.page()).isEqualTo(1000);
  }

  @Test
  void noMatchesGiveZeroTotals() {
    ProductPage page = catalog.find(new ProductFilter(Category.ELECTRONICS, ""), 0, 20);

    assertThat(page.items()).isEmpty();
    assertThat(page.total()).isZero();
    assertThat(page.totalPages()).isZero();
  }
}
