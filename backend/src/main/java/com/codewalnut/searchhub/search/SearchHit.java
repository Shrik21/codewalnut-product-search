package com.codewalnut.searchhub.search;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A product in the search results")
public record SearchHit(
    @Schema(example = "FIX-001") String id,
    @Schema(example = "Alpha Drill") String name,
    @Schema(allowableValues = {"TOOLS", "OFFICE", "ELECTRONICS"}, example = "TOOLS")
        String category,
    @Schema(description = "Price in USD cents", example = "10000") int priceCents) {}
