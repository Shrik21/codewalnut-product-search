package com.codewalnut.searchhub.search;

import com.codewalnut.searchhub.catalog.Category;

public record ProductFilter(Category category, String prefix) {

  public ProductFilter {
    prefix = prefix == null ? "" : prefix;
  }
}
