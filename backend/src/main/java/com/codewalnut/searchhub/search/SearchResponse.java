package com.codewalnut.searchhub.search;

import java.util.List;

public record SearchResponse(
    List<SearchHit> items, int page, int size, long total, int totalPages) {}
