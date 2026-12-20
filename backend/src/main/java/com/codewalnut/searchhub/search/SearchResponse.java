package com.codewalnut.searchhub.search;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "One page of search results")
public record SearchResponse(
    List<SearchHit> items,
    @Schema(description = "Zero-based page number", example = "0") int page,
    @Schema(description = "Requested page size", example = "20") int size,
    @Schema(description = "Exact number of matching active products before paging", example = "3")
        long total,
    @Schema(description = "ceil(total / size); 0 when there are no matches", example = "1")
        int totalPages) {}
