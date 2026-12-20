package com.codewalnut.catalog.search;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs against a real (embedded) mongod seeded with the spec fixtures,
 * so filtering, sorting and paging are all done by Mongo here, not mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductSearchApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    MongoTemplate mongo;

    private ResultActions search(String... params) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/products/search");
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mvc.perform(request);
    }

    @Test
    void prefixSearchIsCaseInsensitiveAndSkipsInactive() throws Exception {
        // A3
        search("q", " ALPHA ", "category", "TOOLS")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains("FIX-001", "FIX-002", "FIX-003")))
                .andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void specialCharactersAreMatchedLiterally() throws Exception {
        // A4
        search("q", "A+B")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains("FIX-005")));

        search("q", ".*")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").value(empty()))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void filtersByCategory() throws Exception {
        // A5
        search("q", "alpha", "category", "OFFICE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains("FIX-007")));

        search("category", "TO").andExpect(status().isBadRequest());
    }

    @Test
    void pagesThroughResultsInStableOrder() throws Exception {
        // A6
        search("q", "alpha", "category", "TOOLS", "size", "2", "page", "0")
                .andExpect(jsonPath("$.items[*].id").value(contains("FIX-001", "FIX-002")))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        search("q", "alpha", "category", "TOOLS", "size", "2", "page", "1")
                .andExpect(jsonPath("$.items[*].id").value(contains("FIX-003")));

        search("q", "alpha", "category", "TOOLS", "size", "2", "page", "2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").value(empty()))
                .andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void rejectsInvalidParameters() throws Exception {
        // A7
        search("page", "-1").andExpect(status().isBadRequest());
        search("page", "1001").andExpect(status().isBadRequest());
        search("size", "0").andExpect(status().isBadRequest());
        search("size", "101").andExpect(status().isBadRequest());
        search("size", "abc").andExpect(status().isBadRequest());
        search("q", "x".repeat(81))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void onlyPublicFieldsAreReturned() throws Exception {
        search("q", "alpha drill")
                .andExpect(jsonPath("$.items[0]").value(not(hasKey("nameKey"))))
                .andExpect(jsonPath("$.items[0]").value(not(hasKey("active"))))
                .andExpect(jsonPath("$.items[0].priceCents").value(10000));
    }

    @Test
    void searchUsesIndexWithoutInMemorySort() {
        // A8 - the winning plan should walk an index in sort order (no SORT stage)
        SearchRequest request = SearchRequest.of("alpha", "TOOLS", "0", "20");
        Document filter = ProductSearchService.buildCriteria(request).getCriteriaObject();

        Document explain = mongo.getCollection("products")
                .find(filter)
                .sort(new Document("nameKey", 1).append("_id", 1))
                .limit(20)
                .explain();

        String plan = explain.get("queryPlanner", Document.class).get("winningPlan", Document.class).toJson();
        assertThat(plan).contains("IXSCAN").doesNotContain("\"SORT\"");
    }
}
