package com.miorg.products.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("products")
public record ProductsProperties(@DefaultValue("5") @Min(0) @Max(1_000_000) int lowStockThreshold) {
}
