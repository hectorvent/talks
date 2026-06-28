package dev.hectorvent.fraud.service;

import dev.hectorvent.fraud.model.Person;
import dev.hectorvent.fraud.model.TransferEntity;
import dev.hectorvent.fraud.util.CityRepository;
import dev.hectorvent.fraud.util.CityRepository.City;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;

@ApplicationScoped
public class TransferService {

    @Transactional
    public TransferEntity create(Long personId, double amount, String cityName) {
        Person person = Person.findById(personId);
        if (person == null) throw new NotFoundException("Person not found: " + personId);
        City city = CityRepository.get(cityName);

        TransferEntity t = new TransferEntity();
        t.person    = person;
        t.amount    = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
        t.currency  = "USD";
        t.location  = city.name();
        t.latitude  = city.lat();
        t.longitude = city.lon();
        t.persist();
        return t;
    }
}
