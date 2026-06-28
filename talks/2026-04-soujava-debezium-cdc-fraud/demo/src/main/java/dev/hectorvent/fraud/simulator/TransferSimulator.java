package dev.hectorvent.fraud.simulator;

import dev.hectorvent.fraud.model.Person;
import dev.hectorvent.fraud.model.TransferEntity;
import dev.hectorvent.fraud.util.CityRepository;
import dev.hectorvent.fraud.util.CityRepository.City;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Simulates bank transfers to demonstrate Debezium CDC in real-time.
 *
 * Exposed via SimulatorResource — start/stop from the UI or REST endpoint.
 * Uses QuarkusTransaction.requiringNew() because scheduler threads are not
 * Quarkus-managed and have no active JTA transaction context.
 */
@ApplicationScoped
public class TransferSimulator {

    private static final Logger LOG = Logger.getLogger(TransferSimulator.class);

    private final Random rng = new Random();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private ScheduledExecutorService scheduler;

    public synchronized void start() {
        if (running.get()) {
            LOG.info("Simulator already running");
            return;
        }
        scheduler = Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r, "simulator");
            t.setDaemon(true);
            return t;
        });
        running.set(true);
        scheduler.scheduleAtFixedRate(this::insertNormal, 0, 3, TimeUnit.SECONDS);
        scheduler.schedule(this::injectFraudScenarios, 8, TimeUnit.SECONDS);
        LOG.info("Simulator started — normal traffic every 3s, fraud scenarios in 8s");
    }

    public synchronized void stop() {
        if (!running.get()) return;
        running.set(false);
        if (scheduler != null) {
            scheduler.shutdown();
            scheduler = null;
        }
        LOG.info("Simulator stopped");
    }

    public boolean isRunning() {
        return running.get();
    }

    // ── Normal traffic ────────────────────────────────────────────────────────

    private void insertNormal() {
        try {
            QuarkusTransaction.requiringNew().run(() -> {
                List<Person> persons = Person.listAll();
                if (persons.isEmpty()) return;
                Person person = persons.get(rng.nextInt(persons.size()));
                City city = CityRepository.ALL.get(rng.nextInt(CityRepository.ALL.size()));
                double amount = 100 + rng.nextDouble() * 4_900;
                insert(person, amount, "USD", city);
            });
        } catch (Exception e) {
            LOG.errorf("Normal insert error: %s", e.getMessage());
        }
    }

    // ── Fraud scenarios ───────────────────────────────────────────────────────

    private void injectFraudScenarios() {
        // Load person IDs first, then use them in separate transactions
        List<Long> ids = new ArrayList<>();
        try {
            QuarkusTransaction.requiringNew().run(() -> {
                    List<Person> persons = Person.<Person>listAll();
                    for (Person p : persons) ids.add(p.id);
            });
        } catch (Exception e) {
            LOG.errorf("Could not load persons for fraud scenarios: %s", e.getMessage());
            return;
        }

        if (ids.isEmpty()) {
            LOG.warn("No persons in DB — skipping fraud scenarios. Create some persons first!");
            return;
        }

        Long id1 = ids.get(0);
        Long id2 = ids.size() > 1 ? ids.get(1) : ids.get(0);
        Long id3 = ids.size() > 2 ? ids.get(2) : ids.get(0);

        try {
            // Scenario A: HIGH AMOUNT
            LOG.info(">>> Scenario A: HIGH AMOUNT ($50,000 from New York)");
            insertById(id1, 50_000.00, "USD", CityRepository.get("New York"));
            sleep(5);

            // Scenario A': IMPOSSIBLE TRAVEL (New York → Tokyo in 5s)
            LOG.info(">>> Scenario A': IMPOSSIBLE TRAVEL (New York → Tokyo in 5s)");
            insertById(id1, 500.00, "USD", CityRepository.get("Tokyo"));
            sleep(12);

            // Scenario B: setup transfer
            LOG.info(">>> Scenario B: setup transfer from London");
            insertById(id2, 200.00, "USD", CityRepository.get("London"));
            sleep(3);

            // Scenario B: IMPOSSIBLE TRAVEL (London → Sydney in 3s)
            LOG.info(">>> Scenario B: IMPOSSIBLE TRAVEL (London → Sydney in 3s)");
            insertById(id2, 150.00, "USD", CityRepository.get("Sydney"));
            sleep(14);

            // Scenario C: HIGH AMOUNT + IMPOSSIBLE TRAVEL
            LOG.info(">>> Scenario C: HIGH AMOUNT ($12,000 from Miami)");
            insertById(id3, 12_000.00, "USD", CityRepository.get("Miami"));
            sleep(5);

            LOG.info(">>> Scenario C: IMPOSSIBLE TRAVEL (Miami → Dubai in 5s)");
            insertById(id3, 300.00, "USD", CityRepository.get("Dubai"));

            LOG.info("All fraud scenarios injected. Normal traffic continues...");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOG.errorf("Fraud injection error: %s", e.getMessage());
        }
    }

    // ── JDBC helpers ──────────────────────────────────────────────────────────

    private void insertById(Long personId, double amount, String currency, City city) {
        QuarkusTransaction.requiringNew().run(() -> {
            Person person = Person.findById(personId);
            if (person != null) insert(person, amount, currency, city);
        });
    }

    private void insert(Person person, double amount, String currency, City city) {
        TransferEntity t = new TransferEntity();
        t.person    = person;
        t.amount    = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
        t.currency  = currency;
        t.location  = city.name();
        t.latitude  = city.lat();
        t.longitude = city.lon();
        t.persist();
    }

    private void sleep(int seconds) throws InterruptedException {
        Thread.sleep(seconds * 1_000L);
    }
}
