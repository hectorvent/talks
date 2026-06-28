package dev.hectorvent.fraud.fraud;

import dev.hectorvent.fraud.model.Transfer;

/**
 * A detected fraud event with its type, the triggering transfer, and a human-readable detail.
 */
public record FraudAlert(Type type, Transfer transfer, String detail) {

    public enum Type {
        HIGH_AMOUNT,
        IMPOSSIBLE_TRAVEL
    }
}
