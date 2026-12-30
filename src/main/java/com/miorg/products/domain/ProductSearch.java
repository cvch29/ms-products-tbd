package com.miorg.products.domain;

import java.math.BigDecimal;

public record ProductSearch(String q, String category, BigDecimal minPrice, BigDecimal maxPrice, Boolean inStock) {
}
