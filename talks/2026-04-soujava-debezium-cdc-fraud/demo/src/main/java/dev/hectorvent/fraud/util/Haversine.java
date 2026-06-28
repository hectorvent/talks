package dev.hectorvent.fraud.util;

/**
 * Great-circle distance between two GPS coordinates using the Haversine formula.
 * No external dependencies — pure Java math.
 *
 * Sanity checks:
 *   New York  (40.71, -74.01) → Tokyo   (35.68, 139.65) ≈ 10,838 km
 *   London    (51.51,  -0.13) → Sydney  (-33.87, 151.21) ≈ 16,993 km
 *   Dallas    (32.78, -96.80) → Miami   ( 25.76, -80.19) ≈  1,678 km
 */
public final class Haversine {

    private static final double EARTH_RADIUS_KM = 6_371.0;

    private Haversine() {}

    /**
     * Returns the distance in kilometres between two WGS-84 coordinates.
     */
    public static double distanceKm(double lat1, double lon1,
                                    double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
