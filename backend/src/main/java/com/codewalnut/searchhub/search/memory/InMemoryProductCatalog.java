package com.codewalnut.searchhub.search.memory;

import com.codewalnut.searchhub.catalog.Product;
import com.codewalnut.searchhub.search.PageMath;
import com.codewalnut.searchhub.search.PrefixBounds;
import com.codewalnut.searchhub.search.ProductCatalog;
import com.codewalnut.searchhub.search.ProductFilter;
import com.codewalnut.searchhub.search.ProductOrdering;
import com.codewalnut.searchhub.search.ProductPage;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
public class InMemoryProductCatalog implements ProductCatalog {

  private final List<Product> products = new ArrayList<>();

  @Override
  public ProductPage find(ProductFilter filter, int page, int size) {
    List<Product> matched =
        products.stream()
            .filter(Product::isActive)
            .filter(
                product -> filter.category() == null || product.getCategory() == filter.category())
            .filter(product -> PrefixBounds.inRange(product.getNameKey(), filter.prefix()))
            .sorted(ProductOrdering.BY_NAME_KEY_THEN_ID)
            .toList();
    long total = matched.size();
    long from = (long) page * (long) size;
    List<Product> items;
    if (from >= matched.size()) {
      items = List.of();
    } else {
      int start = (int) from;
      int end = (int) Math.min(from + size, matched.size());
      items = List.copyOf(matched.subList(start, end));
    }
    return new ProductPage(items, page, size, total, PageMath.totalPages(total, size));
  }

  @Override
  public void saveAll(List<Product> products) {
    this.products.addAll(products);
  }

  @Override
  public long count() {
    return products.size();
  }
}
