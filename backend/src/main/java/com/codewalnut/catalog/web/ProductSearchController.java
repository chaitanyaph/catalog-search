package com.codewalnut.catalog.web;

import com.codewalnut.catalog.search.ProductSearchService;
import com.codewalnut.catalog.search.SearchRequest;
import com.codewalnut.catalog.search.SearchResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductSearchController {

    private final ProductSearchService searchService;

    public ProductSearchController(ProductSearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public SearchResult search(@RequestParam(required = false) String q,
                               @RequestParam(required = false) String category,
                               @RequestParam(required = false) String page,
                               @RequestParam(required = false) String size) {
        return searchService.search(SearchRequest.of(q, category, page, size));
    }
}
