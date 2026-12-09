package com.corales.webdev2.catalog.dto;

import java.math.BigDecimal;

import com.corales.webdev2.catalog.model.ProductStatus;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductRequestDTO(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Size(max = 40) @Pattern(regexp = "^[A-Z0-9]+(?:-[A-Z0-9]+)*$") String sku,
        @NotNull @DecimalMin("1.00") BigDecimal price,
        @NotNull @Min(0) Integer stockQuantity,
        ProductStatus status,
        @NotNull Long categoryId) {
}
