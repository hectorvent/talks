package dev.hectorvent.fraud.service;

import dev.hectorvent.fraud.model.Person;
import dev.hectorvent.fraud.util.CityRepository;
import dev.hectorvent.fraud.util.CityRepository.City;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

import java.util.List;
import java.util.Random;

@ApplicationScoped
public class PersonService {

    private static final List<String> FIRST_NAMES = List.of(
            "Alice", "Bob", "Carlos", "Diana", "Eve", "Frank", "Grace",
            "Hector", "Isabella", "James", "Karen", "Luis", "Maria",
            "Nathan", "Olivia", "Pedro", "Quinn", "Rachel", "Samuel", "Tina"
    );
    private static final List<String> LAST_NAMES = List.of(
            "Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia",
            "Miller", "Davis", "Wilson", "Martinez", "Anderson", "Taylor",
            "Thomas", "Jackson", "White", "Lopez", "Lee", "Harris", "Clark"
    );

    private final Random rng = new Random();

    @Transactional
    public Person createRandom() {
        String firstName = FIRST_NAMES.get(rng.nextInt(FIRST_NAMES.size()));
        String lastName  = LAST_NAMES.get(rng.nextInt(LAST_NAMES.size()));
        City   city      = CityRepository.ALL.get(rng.nextInt(CityRepository.ALL.size()));

        Person p = new Person();
        p.name     = firstName + " " + lastName;
        p.email    = (firstName + "." + lastName + rng.nextInt(9999) + "@demo.com").toLowerCase();
        p.location  = city.name();
        p.latitude  = city.lat();
        p.longitude = city.lon();
        p.persist();
        return p;
    }

    @Transactional
    public Person changeCity(Long personId, String cityName) {
        Person p = Person.findById(personId);
        if (p == null) throw new NotFoundException("Person not found: " + personId);
        City city = CityRepository.get(cityName);
        p.location  = city.name();
        p.latitude  = city.lat();
        p.longitude = city.lon();
        p.persist();
        return p;
    }
}
