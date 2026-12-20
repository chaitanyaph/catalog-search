package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchRequestTest {

    @Test
    void defaultsWhenNothingIsPassed() {
        SearchRequest request = SearchRequest.of(null, null, null, null);

        assertThat(request.prefix()).isEmpty();
        assertThat(request.category()).isNull();
        assertThat(request.page()).isZero();
        assertThat(request.size()).isEqualTo(20);
    }

    @Test
    void queryIsTrimmedAndLowercased() {
        assertThat(SearchRequest.of("  ALPHA ", null, null, null).prefix()).isEqualTo("alpha");
    }

    @Test
    void queryLengthIsCheckedAfterTrimming() {
        String eighty = "a".repeat(80);

        assertThat(SearchRequest.of("   " + eighty + "   ", null, null, null).prefix()).hasSize(80);
        assertThatThrownBy(() -> SearchRequest.of(eighty + "b", null, null, null))
                .isInstanceOf(InvalidSearchException.class);
    }

    @Test
    void categoryMustMatchEnumExactly() {
        assertThat(SearchRequest.of(null, " OFFICE ", null, null).category()).isEqualTo(Category.OFFICE);
        assertThat(SearchRequest.of(null, "   ", null, null).category()).isNull();

        assertThatThrownBy(() -> SearchRequest.of(null, "office", null, null))
                .isInstanceOf(InvalidSearchException.class);
        assertThatThrownBy(() -> SearchRequest.of(null, "TO", null, null))
                .isInstanceOf(InvalidSearchException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "-1, 20",
            "1001, 20",
            "0, 0",
            "0, 101",
            "abc, 20",
            "0, ten",
            "1.5, 20"
    })
    void rejectsOutOfRangeOrNonNumericPaging(String page, String size) {
        assertThatThrownBy(() -> SearchRequest.of(null, null, page, size))
                .isInstanceOf(InvalidSearchException.class);
    }

    @Test
    void acceptsPagingBoundaries() {
        SearchRequest request = SearchRequest.of(null, null, "1000", "100");

        assertThat(request.page()).isEqualTo(1000);
        assertThat(request.size()).isEqualTo(100);
        assertThat(request.offset()).isEqualTo(100_000L);
    }
}
