package com.codewalnut.searchhub.web;

import com.codewalnut.searchhub.search.SearchResponse;
import com.codewalnut.searchhub.search.ProductSearchService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/products", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProductSearchController {

  private final ProductSearchService productSearchService;

  public ProductSearchController(ProductSearchService productSearchService) {
    this.productSearchService = productSearchService;
  }

  @GetMapping("/search")
  public SearchResponse search(
      @RequestParam(name = "q", required = false) String q,
      @RequestParam(name = "category", required = false) String category,
      @RequestParam(name = "page", required = false) String page,
      @RequestParam(name = "size", required = false) String size) {
    return productSearchService.search(q, category, page, size);
  }
}
