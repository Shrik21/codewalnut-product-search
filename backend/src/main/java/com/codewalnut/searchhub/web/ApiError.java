package com.codewalnut.searchhub.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Error body returned for invalid requests")
public record ApiError(
    @Schema(example = "400") int status,
    @Schema(example = "Bad Request") String error,
    @Schema(example = "size must be an integer between 1 and 100") String message,
    List<String> errors) {}
