package com.codewalnut.searchhub.search;

import com.codewalnut.searchhub.catalog.Category;
import com.codewalnut.searchhub.catalog.Product;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ProductSearchService {

  static final String QUERY_MESSAGE = "q must be at most 80 characters";
  static final String CATEGORY_MESSAGE = "category must be one of TOOLS, OFFICE, ELECTRONICS";
  static final String PAGE_MESSAGE = "page must be an integer between 0 and 1000";
  static final String SIZE_MESSAGE = "size must be an integer between 1 and 100";

  private final ProductCatalog catalog;

  public ProductSearchService(ProductCatalog catalog) {
    this.catalog = catalog;
  }

  public SearchResponse search(String q, String category, String pageRaw, String sizeRaw) {
    List<String> errors = new ArrayList<>();
    String prefix = normalizeQuery(q, errors);
    Category parsedCategory = parseCategory(category, errors);
    int page = parsePage(pageRaw, errors);
    int size = parseSize(sizeRaw, errors);
    if (!errors.isEmpty()) {
      throw new SearchValidationException(errors);
    }
    ProductPage result = catalog.find(new ProductFilter(parsedCategory, prefix), page, size);
    List<SearchHit> items =
        result.items().stream()
            .map(ProductSearchService::toHit)
            .toList();
    return new SearchResponse(items, result.page(), result.size(), result.total(), result.totalPages());
  }

  private static SearchHit toHit(Product product) {
    return new SearchHit(
        product.getId(),
        product.getName(),
        product.getCategory().name(),
        product.getPriceCents());
  }

  private static String normalizeQuery(String q, List<String> errors) {
    String trimmed = q == null ? "" : q.trim();
    if (trimmed.length() > 80) {
      errors.add(QUERY_MESSAGE);
    }
    return trimmed.toLowerCase(Locale.ROOT);
  }

  private static Category parseCategory(String category, List<String> errors) {
    if (category == null || category.isBlank()) {
      return null;
    }
    String trimmed = category.trim();
    try {
      return Category.valueOf(trimmed);
    } catch (IllegalArgumentException ex) {
      errors.add(CATEGORY_MESSAGE);
      return null;
    }
  }

  private static int parsePage(String raw, List<String> errors) {
    if (raw == null || raw.isBlank()) {
      return 0;
    }
    try {
      int page = Integer.parseInt(raw.trim());
      if (page < 0 || page > 1000) {
        errors.add(PAGE_MESSAGE);
        return 0;
      }
      return page;
    } catch (NumberFormatException ex) {
      errors.add(PAGE_MESSAGE);
      return 0;
    }
  }

  private static int parseSize(String raw, List<String> errors) {
    if (raw == null || raw.isBlank()) {
      return 20;
    }
    try {
      int size = Integer.parseInt(raw.trim());
      if (size < 1 || size > 100) {
        errors.add(SIZE_MESSAGE);
        return 20;
      }
      return size;
    } catch (NumberFormatException ex) {
      errors.add(SIZE_MESSAGE);
      return 20;
    }
  }
}
