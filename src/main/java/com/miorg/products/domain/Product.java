package com.miorg.products.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Producto del catálogo. Inmutable. */
public record Product(UUID id, String sku, String name, BigDecimal price, int stock, Instant updatedAt) {

    public Product withData(ProductRequest request) {
        return new Product(id, request.sku(), request.name(), request.price(), request.stock(), Instant.now());
    }

    public static Product from(ProductRequest request) {
        return new Product(UUID.randomUUID(), request.sku(), request.name(), request.price(), request.stock(), Instant.now());
    }
}
