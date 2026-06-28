package dev.hectorvent.fraud.fraud;

import dev.hectorvent.fraud.model.Transfer;

public record FraudAlert(
        Type   type,
        Transfer transfer,
        String detail,
        Double distanceKm,
        Double speedKmh,
        Double elapsedSeconds
) {
    public enum Type {
        HIGH_AMOUNT,
        IMPOSSIBLE_TRAVEL
    }

    public static FraudAlert highAmount(Transfer t, String detail) {
        return new FraudAlert(Type.HIGH_AMOUNT, t, detail, null, null, null);
    }

    public static FraudAlert impossibleTravel(Transfer t, String detail,
            double distKm, double speedKmh, double elapsedSec) {
        return new FraudAlert(Type.IMPOSSIBLE_TRAVEL, t, detail, distKm, speedKmh, elapsedSec);
    }
}
