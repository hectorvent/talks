package dev.hectorvent.fraud.model;

import java.time.Instant;

/**
 * Immutable snapshot of a row from the {@code transfers} table,
 * parsed from a Debezium CDC change event.
 */
public record Transfer(
        long    id,
        String  accountId,
        double  amount,
        String  currency,
        String  location,
        double  latitude,
        double  longitude,
        Instant transferredAt
) {}
