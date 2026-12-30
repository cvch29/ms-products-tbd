package com.miorg.products.domain;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductPatch(
        @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "no puede estar vacío") String name,
        @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @Min(0) @Max(1_000_000) Integer stock,
        @Size(max = 40) String category) {

    public boolean hasNoChanges() {
        return name == null && price == null && stock == null && category == null;
    }
}
