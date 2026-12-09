package com.corales.webdev2;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VetVisitResponse(
        Long id,
        Long petId,
        String petName,
        Long ownerId,
        String ownerName,
        LocalDateTime visitAt,
        String visitType,
        String notes,
        BigDecimal fee) {
}
