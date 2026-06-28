package dev.hectorvent.fraud.util;

import java.util.List;
import java.util.Optional;

public final class CityRepository {

    public record City(String name, double lat, double lon) {}

    public static final List<City> ALL = List.of(
            new City("New York",    40.7128,  -74.0060),
            new City("Miami",       25.7617,  -80.1918),
            new City("Los Angeles", 34.0522, -118.2437),
            new City("Chicago",     41.8781,  -87.6298),
            new City("Dallas",      32.7767,  -96.7970),
            new City("London",      51.5074,   -0.1278),
            new City("Tokyo",       35.6762,  139.6503),
            new City("Sydney",     -33.8688,  151.2093),
            new City("Sao Paulo",  -23.5505,  -46.6333),
            new City("Dubai",       25.2048,   55.2708)
    );

    public static Optional<City> find(String name) {
        return ALL.stream()
                .filter(c -> c.name().equalsIgnoreCase(name))
                .findFirst();
    }

    public static City get(String name) {
        return find(name).orElseThrow(() ->
                new IllegalArgumentException("Unknown city: " + name));
    }

    private CityRepository() {}
}
