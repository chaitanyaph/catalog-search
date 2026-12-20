package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Product;
import com.codewalnut.catalog.product.ProductDto;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductSearchService {

    // Sort key matches the compound indexes created in CatalogIndexes, _id breaks ties
    // between products that share a name so paging stays stable.
    static final Sort SORT = Sort.by(Sort.Order.asc("nameKey"), Sort.Order.asc("_id"));

    private final MongoTemplate mongo;

    public ProductSearchService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public SearchResult search(SearchRequest request) {
        Criteria criteria = buildCriteria(request);

        Query pageQuery = new Query(criteria)
                .with(SORT)
                .skip(request.offset())
                .limit(request.size());
        List<ProductDto> items = mongo.find(pageQuery, Product.class).stream()
                .map(ProductDto::from)
                .toList();

        // separate query without skip/limit so total is the full match count
        long total = mongo.count(new Query(criteria), Product.class);

        return SearchResult.of(items, request, total);
    }

    /**
     * Prefix match is done as a range on nameKey instead of a regex:
     * "alp" becomes nameKey >= "alp" and nameKey < "alp￿". The user's text is only
     * ever compared as a string, so ".*" or "A+B" can't turn into a pattern.
     */
    static Criteria buildCriteria(SearchRequest request) {
        Criteria criteria = Criteria.where("active").is(true);
        if (request.category() != null) {
            criteria = criteria.and("category").is(request.category());
        }
        if (!request.prefix().isEmpty()) {
            criteria = criteria.and("nameKey").gte(request.prefix()).lt(upperBound(request.prefix()));
        }
        return criteria;
    }

    static String upperBound(String prefix) {
        return prefix + Character.MAX_VALUE;
    }
}
