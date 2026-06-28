package dev.hectorvent.fraud.fraud;

import dev.hectorvent.fraud.model.Transfer;
import dev.hectorvent.fraud.util.Haversine;

import java.util.Optional;

/**
 * Detects impossible travel: the same account appears in two locations that are
 * too far apart for the elapsed time to be physically possible.
 *
 * The speed threshold is set to 900 km/h (roughly a commercial jet). Anything
 * faster is flagged — e.g. New York → Tokyo in 5 seconds implies ~7,800,000 km/h.
 *
 * Stateless: caller is responsible for passing the previous transfer for the same account.
 */
public class ImpossibleTravelRule {

    /** Fastest realistic human travel: ~900 km/h (commercial aircraft). */
    private static final double MAX_SPEED_KMH = 900.0;

    /** Ignore location changes under 1 km (same city, rounding noise). */
    private static final double MIN_DISTANCE_KM = 1.0;

    public Optional<FraudAlert> check(Transfer current, Transfer previous) {
        double distanceKm = Haversine.distanceKm(
                previous.latitude(), previous.longitude(),
                current.latitude(),  current.longitude());

        if (distanceKm < MIN_DISTANCE_KM) return Optional.empty();

        long   elapsedMs    = current.transferredAt().toEpochMilli()
                            - previous.transferredAt().toEpochMilli();
        double elapsedHours = elapsedMs / 3_600_000.0;

        if (elapsedHours <= 0) return Optional.empty();

        double speedKmh = distanceKm / elapsedHours;

        if (speedKmh > MAX_SPEED_KMH) {
            String detail = String.format(
                    "Account %-15s | %s → %s | %.0f km in %.1f sec | speed = %,.0f km/h (max %,.0f km/h)",
                    current.accountId(),
                    previous.location(),
                    current.location(),
                    distanceKm,
                    elapsedMs / 1_000.0,
                    speedKmh,
                    MAX_SPEED_KMH);
            return Optional.of(new FraudAlert(FraudAlert.Type.IMPOSSIBLE_TRAVEL, current, detail));
        }
        return Optional.empty();
    }
}
