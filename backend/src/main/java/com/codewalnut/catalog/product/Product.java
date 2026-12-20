package com.codewalnut.catalog.product;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Catalog document. nameKey is the lowercased name and is what search runs against,
 * so it has to be kept in sync with name whenever a product is written.
 */
@Document("products")
public record Product(
        @Id String id,
        String name,
        String nameKey,
        Category category,
        long priceCents,
        boolean active) {
}
