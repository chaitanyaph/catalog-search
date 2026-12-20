package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.ProductDto;

import java.util.List;

public record SearchResult(List<ProductDto> items, int page, int size, long total, long totalPages) {

    public static SearchResult of(List<ProductDto> items, SearchRequest request, long total) {
        long totalPages = total == 0 ? 0 : (total + request.size() - 1) / request.size();
        return new SearchResult(items, request.page(), request.size(), total, totalPages);
    }
}
