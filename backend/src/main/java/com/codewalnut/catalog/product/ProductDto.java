package com.codewalnut.catalog.product;


public record ProductDto(String id, String name, Category category, long priceCents) {

    public static ProductDto from(Product product) {
        return new ProductDto(product.id(), product.name(), product.category(), product.priceCents());
    }
}
