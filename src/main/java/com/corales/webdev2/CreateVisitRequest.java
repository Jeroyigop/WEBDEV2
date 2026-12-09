package com.corales.webdev2;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateVisitRequest(
        @NotNull(message = "Pet is required.")
        @Positive(message = "Pet ID must be positive.")
        Long petId,
        @NotNull(message = "Owner is required.")
        @Positive(message = "Owner ID must be positive.")
        Long ownerId,
        @NotNull(message = "Visit date and time are required.")
        LocalDateTime visitAt,
        @NotBlank(message = "Visit type is required.")
        @Size(max = 80, message = "Visit type must be at most 80 characters.")
        String visitType,
        @Size(max = 500, message = "Notes must be at most 500 characters.")
        String notes,
        @NotNull(message = "Fee is required.")
        @DecimalMin(value = "0.00", message = "Fee must not be negative.")
        @Digits(integer = 6, fraction = 2, message = "Fee must have at most 6 integer and 2 decimal digits.")
        BigDecimal fee) {
}
