package com.codewalnut.catalog.seed;

import com.codewalnut.catalog.product.Product;
import org.bson.Document;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.CompoundIndexDefinition;
import org.springframework.stereotype.Component;

/**
 * Indexes follow the query shape: equality fields first (active, category),
 * then the range/sort field nameKey, then _id for the tie-breaker. That lets Mongo
 * walk the index in sort order and stop after skip+limit instead of sorting in memory.
 */
@Component
@Order(1)
public class CatalogIndexes implements ApplicationRunner {

    private final MongoTemplate mongo;

    public CatalogIndexes(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void run(ApplicationArguments args) {
        var indexOps = mongo.indexOps(Product.class);
        indexOps.ensureIndex(new CompoundIndexDefinition(
                new Document("active", 1).append("nameKey", 1).append("_id", 1))
                .named("active_nameKey_id"));
        indexOps.ensureIndex(new CompoundIndexDefinition(
                new Document("active", 1).append("category", 1).append("nameKey", 1).append("_id", 1))
                .named("active_category_nameKey_id"));
    }
}
