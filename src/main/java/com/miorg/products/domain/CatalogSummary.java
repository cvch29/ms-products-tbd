package com.miorg.products.domain;

import java.math.BigDecimal;
import java.util.Map;

public record CatalogSummary(long totalProducts, long totalUnits, BigDecimal inventoryValue, int lowStockThreshold,
        long lowStockProducts, Map<String, Long> productsByCategory) {
}
