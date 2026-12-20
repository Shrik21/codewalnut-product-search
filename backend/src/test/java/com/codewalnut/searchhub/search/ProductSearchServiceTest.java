package com.codewalnut.searchhub.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codewalnut.searchhub.catalog.Category;
import com.codewalnut.searchhub.catalog.Product;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductSearchServiceTest {

  private RecordingCatalog catalog;
  private ProductSearchService service;

  @BeforeEach
  void setUp() {
    catalog = new RecordingCatalog();
    service = new ProductSearchService(catalog);
  }

  @Test
  void appliesDefaultsWhenParametersAreMissing() {
    service.search(null, null, null, null);

    assertThat(catalog.filter.prefix()).isEmpty();
    assertThat(catalog.filter.category()).isNull();
    assertThat(catalog.page).isZero();
    assertThat(catalog.size).isEqualTo(20);
  }

  @Test
  void blankParametersBehaveLikeMissingOnes() {
    service.search("   ", "  ", " ", "");

    assertThat(catalog.filter.prefix()).isEmpty();
    assertThat(catalog.filter.category()).isNull();
    assertThat(catalog.page).isZero();
    assertThat(catalog.size).isEqualTo(20);
  }

  @Test
  void trimsAndLowercasesTheQueryWithLocaleRoot() {
    service.search("  ÄPFEL Pie  ", null, null, null);

    assertThat(catalog.filter.prefix()).isEqualTo("äpfel pie");
  }

  @Test
  void passesRegexCharactersThroughAsLiterals() {
    service.search(".*", null, null, null);

    assertThat(catalog.filter.prefix()).isEqualTo(".*");
  }

  @Test
  void parsesTrimmedCategoryAndNumbers() {
    service.search("a", " OFFICE ", " 3 ", " 50 ");

    assertThat(catalog.filter.category()).isEqualTo(Category.OFFICE);
    assertThat(catalog.page).isEqualTo(3);
    assertThat(catalog.size).isEqualTo(50);
  }

  @Test
  void acceptsBoundaryValues() {
    service.search("a".repeat(80), null, "0", "1");
    assertThat(catalog.size).isEqualTo(1);
    service.search(null, null, "1000", "100");
    assertThat(catalog.page).isEqualTo(1000);
    assertThat(catalog.size).isEqualTo(100);
  }

  @Test
  void queryLengthIsMeasuredAfterTrimming() {
    String padded = "  " + "a".repeat(80) + "  ";
    service.search(padded, null, null, null);

    assertThat(catalog.filter.prefix()).hasSize(80);
  }

  @Test
  void rejectsQueryOverEightyCharacters() {
    assertThatThrownBy(() -> service.search("a".repeat(81), null, null, null))
        .isInstanceOf(SearchValidationException.class)
        .extracting(e -> ((SearchValidationException) e).getErrors())
        .isEqualTo(List.of(ProductSearchService.QUERY_MESSAGE));
    assertThat(catalog.calls).isZero();
  }

  @ParameterizedTest
  @ValueSource(strings = {"TO", "tools", "Tools", "BOOKS", "TOOLS,OFFICE"})
  void rejectsUnknownOrWrongCaseCategories(String category) {
    assertThatThrownBy(() -> service.search(null, category, null, null))
        .isInstanceOf(SearchValidationException.class)
        .hasMessage(ProductSearchService.CATEGORY_MESSAGE);
  }

  @ParameterizedTest
  @ValueSource(strings = {"-1", "1001", "abc", "1.5", "99999999999"})
  void rejectsInvalidPages(String page) {
    assertThatThrownBy(() -> service.search(null, null, page, null))
        .isInstanceOf(SearchValidationException.class)
        .hasMessage(ProductSearchService.PAGE_MESSAGE);
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-5", "101", "abc", "2.0", "99999999999"})
  void rejectsInvalidSizes(String size) {
    assertThatThrownBy(() -> service.search(null, null, null, size))
        .isInstanceOf(SearchValidationException.class)
        .hasMessage(ProductSearchService.SIZE_MESSAGE);
  }

  @Test
  void reportsEveryInvalidParameterAtOnce() {
    assertThatThrownBy(() -> service.search("a".repeat(81), "nope", "-1", "0"))
        .isInstanceOf(SearchValidationException.class)
        .extracting(e -> ((SearchValidationException) e).getErrors())
        .isEqualTo(
            List.of(
                ProductSearchService.QUERY_MESSAGE,
                ProductSearchService.CATEGORY_MESSAGE,
                ProductSearchService.PAGE_MESSAGE,
                ProductSearchService.SIZE_MESSAGE));
  }

  @Test
  void mapsProductsToPublicHitsOnly() {
    catalog.result =
        new ProductPage(
            List.of(Product.create("FIX-001", "Alpha Drill", Category.TOOLS, 10000, true)),
            2,
            5,
            11,
            3);

    SearchResponse response = service.search(null, null, "2", "5");

    assertThat(response.items()).containsExactly(new SearchHit("FIX-001", "Alpha Drill", "TOOLS", 10000));
    assertThat(response.page()).isEqualTo(2);
    assertThat(response.size()).isEqualTo(5);
    assertThat(response.total()).isEqualTo(11);
    assertThat(response.totalPages()).isEqualTo(3);
  }

  private static final class RecordingCatalog implements ProductCatalog {
    ProductFilter filter;
    int page;
    int size;
    int calls;
    ProductPage result = new ProductPage(List.of(), 0, 20, 0, 0);

    @Override
    public ProductPage find(ProductFilter filter, int page, int size) {
      this.filter = filter;
      this.page = page;
      this.size = size;
      this.calls++;
      return result;
    }

    @Override
    public void saveAll(List<Product> products) {}

    @Override
    public long count() {
      return 0;
    }
  }
}
