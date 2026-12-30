package com.miorg.products.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Product(UUID id, String sku, String name, String slug, String category, BigDecimal price, int stock,
        Instant updatedAt) {
}
