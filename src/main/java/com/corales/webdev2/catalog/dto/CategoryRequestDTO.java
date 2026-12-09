package com.corales.webdev2.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequestDTO(
        @NotBlank @Size(min = 2, max = 50) String name,
        @Size(max = 255) String description) {
}
