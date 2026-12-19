package com.codewalnut.searchhub.search;

import com.codewalnut.searchhub.catalog.Product;
import java.util.List;

public record ProductPage(
    List<Product> items, int page, int size, long total, int totalPages) {}
