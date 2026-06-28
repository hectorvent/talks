package dev.hectorvent.fraud.resource;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record FraudAlertDto(
        Long id,
        String alertType,
        Long personId,
        String personName,
        BigDecimal amount,
        String fromLocation,
        String toLocation,
        Double distanceKm,
        Double speedKmh,
        Double elapsedSeconds,
        String detail,
        OffsetDateTime detectedAt
) {}
