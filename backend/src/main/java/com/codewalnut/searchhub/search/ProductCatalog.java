package com.codewalnut.searchhub.search;

import com.codewalnut.searchhub.catalog.Product;
import java.util.List;

public interface ProductCatalog {

  ProductPage find(ProductFilter filter, int page, int size);

  void saveAll(List<Product> products);

  long count();
}
