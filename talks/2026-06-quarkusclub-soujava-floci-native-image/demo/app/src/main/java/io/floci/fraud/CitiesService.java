package io.floci.fraud;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

/** Loads cities.json once at startup; shared source of truth with the Lambda. */
@ApplicationScoped
public class CitiesService {

    public record City(String name, double lat, double lng) {}

    private List<City> cities = List.of();
    private Map<String, City> byName = Map.of();

    @PostConstruct
    void load() {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("cities.json")) {
            if (in == null) {
                throw new IllegalStateException("cities.json not found on classpath");
            }
            City[] arr = new ObjectMapper().readValue(in, City[].class);
            cities = List.of(arr);
            byName = cities.stream().collect(Collectors.toMap(c -> c.name().toLowerCase(), c -> c));
        } catch (Exception e) {
            throw new RuntimeException("Failed to load cities.json", e);
        }
    }

    public List<City> all() {
        return cities;
    }

    public City byName(String name) {
        return name == null ? null : byName.get(name.toLowerCase());
    }
}
