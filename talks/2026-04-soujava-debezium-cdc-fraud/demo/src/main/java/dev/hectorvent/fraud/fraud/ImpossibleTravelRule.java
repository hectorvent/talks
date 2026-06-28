package dev.hectorvent.fraud.fraud;

import dev.hectorvent.fraud.model.Transfer;
import dev.hectorvent.fraud.util.Haversine;

import java.util.Optional;

public class ImpossibleTravelRule {

    private static final double MAX_SPEED_KMH  = 900.0;
    private static final double MIN_DISTANCE_KM = 1.0;

    public Optional<FraudAlert> check(Transfer current, Transfer previous) {
        double distanceKm = Haversine.distanceKm(
                previous.latitude(), previous.longitude(),
                current.latitude(),  current.longitude());

        if (distanceKm < MIN_DISTANCE_KM) return Optional.empty();

        long   elapsedMs      = current.transferredAt().toEpochMilli()
                              - previous.transferredAt().toEpochMilli();
        double elapsedHours   = elapsedMs / 3_600_000.0;
        double elapsedSeconds = elapsedMs / 1_000.0;

        if (elapsedHours <= 0) return Optional.empty();

        double speedKmh = distanceKm / elapsedHours;

        if (speedKmh > MAX_SPEED_KMH) {
            String detail = String.format(
                    "Person #%d | %s → %s | %.0f km in %.1f sec | speed = %,.0f km/h",
                    current.personId(),
                    previous.location(),
                    current.location(),
                    distanceKm,
                    elapsedSeconds,
                    speedKmh);
            return Optional.of(FraudAlert.impossibleTravel(
                    current, detail, distanceKm, speedKmh, elapsedSeconds));
        }
        return Optional.empty();
    }
}
