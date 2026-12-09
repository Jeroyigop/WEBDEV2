package com.corales.webdev2.catalog.dto;

import java.math.BigDecimal;

import com.corales.webdev2.catalog.model.ProductStatus;

public record ProductResponseDTO(
        Long id,
        String name,
        String sku,
        BigDecimal price,
        Integer stockQuantity,
        ProductStatus status,
        Long categoryId,
        String categoryName) {
}
