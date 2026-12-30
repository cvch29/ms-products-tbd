package com.miorg.products.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockMovementRequest(
        @NotNull @Min(-1_000_000) @Max(1_000_000) Integer delta,
        @Size(max = 120) String reason) {
}
