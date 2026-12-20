package com.codewalnut.catalog.search;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchResultTest {

    @Test
    void totalPagesRoundsUp() {
        SearchRequest request = SearchRequest.of(null, null, "0", "2");

        assertThat(SearchResult.of(List.of(), request, 3).totalPages()).isEqualTo(2);
        assertThat(SearchResult.of(List.of(), request, 4).totalPages()).isEqualTo(2);
        assertThat(SearchResult.of(List.of(), request, 1).totalPages()).isEqualTo(1);
    }

    @Test
    void noResultsMeansZeroPages() {
        SearchRequest request = SearchRequest.of(null, null, null, null);

        assertThat(SearchResult.of(List.of(), request, 0).totalPages()).isZero();
    }
}
