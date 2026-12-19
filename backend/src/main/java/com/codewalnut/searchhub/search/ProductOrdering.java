package com.codewalnut.searchhub.search;

import com.codewalnut.searchhub.catalog.Product;
import java.util.Comparator;

public final class ProductOrdering {

  public static final Comparator<Product> BY_NAME_KEY_THEN_ID =
      Comparator.comparing(Product::getNameKey).thenComparing(Product::getId);

  private ProductOrdering() {}
}
