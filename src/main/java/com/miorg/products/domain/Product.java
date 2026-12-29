package com.miorg.products.domain;

import com.miorg.commons.Skus;
import com.miorg.commons.Slugs;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Product(UUID id, String sku, String name, String slug, BigDecimal price, int stock, Instant updatedAt) {

    public Product withData(ProductRequest request) {
        return new Product(id, Skus.normalize(request.sku()), request.name(), Slugs.slugify(request.name()),
                request.price(), request.stock(), Instant.now());
    }

    public static Product from(ProductRequest request) {
        return new Product(UUID.randomUUID(), Skus.normalize(request.sku()), request.name(),
                Slugs.slugify(request.name()), request.price(), request.stock(), Instant.now());
    }
}
