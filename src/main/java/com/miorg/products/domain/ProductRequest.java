package com.miorg.products.domain;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Pattern(regexp = "^[A-Z0-9-]{3,15}$", message = "debe tener 3-15 caracteres A-Z, 0-9 o '-'") String sku,
        @NotBlank @Size(max = 120) String name,
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @Min(0) @Max(1_000_000) int stock,
        @Size(max = 40) String category) {

    public ProductRequest(String sku, String name, BigDecimal price, int stock) {
        this(sku, name, price, stock, null);
    }
}
