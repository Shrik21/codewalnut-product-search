package com.codewalnut.searchhub.web;

import com.codewalnut.searchhub.search.ProductSearchService;
import com.codewalnut.searchhub.search.SearchResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Products", description = "Catalog product search")
@RestController
@RequestMapping(path = "/api/products", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProductSearchController {

  private final ProductSearchService productSearchService;

  public ProductSearchController(ProductSearchService productSearchService) {
    this.productSearchService = productSearchService;
  }

  @Operation(
      summary = "Search products",
      description =
          "Literal, case-insensitive prefix match on the product name (trimmed, lowercased,"
              + " regex characters are literal). Only active products are returned, ordered by"
              + " normalized name then id. A valid page past the end returns an empty items"
              + " array with total and totalPages unchanged.")
  @ApiResponse(responseCode = "200", description = "A page of matching products")
  @ApiResponse(
      responseCode = "400",
      description = "Invalid q, category, page or size",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @GetMapping("/search")
  public SearchResponse search(
      @Parameter(
              description =
                  "Name prefix. Trimmed and lowercased; blank matches every active product.",
              schema = @Schema(type = "string", maxLength = 80, example = "alpha"))
          @RequestParam(name = "q", required = false)
          String q,
      @Parameter(
              description = "Exact category (case-sensitive). Empty means all categories.",
              schema = @Schema(allowableValues = {"TOOLS", "OFFICE", "ELECTRONICS"}))
          @RequestParam(name = "category", required = false)
          String category,
      @Parameter(
              description = "Zero-based page number.",
              schema = @Schema(type = "integer", minimum = "0", maximum = "1000", defaultValue = "0"))
          @RequestParam(name = "page", required = false)
          String page,
      @Parameter(
              description = "Page size.",
              schema = @Schema(type = "integer", minimum = "1", maximum = "100", defaultValue = "20"))
          @RequestParam(name = "size", required = false)
          String size) {
    return productSearchService.search(q, category, page, size);
  }
}
