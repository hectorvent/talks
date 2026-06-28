package dev.hectorvent.fraud.simulator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;

/**
 * Simulates bank transfers by inserting rows into the {@code transfers} table via JDBC.
 *
 * Two concurrent threads:
 *   1. Normal traffic — random account, random city, $100–$5,000, every 3 seconds.
 *   2. Fraud injector — injects pre-planned fraud scenarios with deliberate timing.
 *
 * Fraud scenarios:
 *   Scenario A  — HIGH AMOUNT: ACC-FRAUD-001 sends $50,000 from New York.
 *   Scenario A' — IMPOSSIBLE TRAVEL: same account in Tokyo 5 seconds later.
 *   Scenario B  — IMPOSSIBLE TRAVEL: ACC-FRAUD-002 London → Sydney in 3 seconds.
 *   Scenario C  — HIGH AMOUNT + IMPOSSIBLE TRAVEL: ACC-FRAUD-003 $12k Miami, then Dubai in 5s.
 */
public class TransferSimulator {

    private static final String JDBC_URL = "jdbc:postgresql://localhost:5432/frauddb";
    private static final String DB_USER  = "debezium";
    private static final String DB_PASS  = "debezium";

    private static final String INSERT_SQL =
            "INSERT INTO transfers " +
            "  (account_id, amount, currency, location, latitude, longitude, transferred_at) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

    // ── City catalog ─────────────────────────────────────────────────────────

    record City(String name, double lat, double lon) {}

    private static final List<City> ALL_CITIES = List.of(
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

    private static final List<String> NORMAL_ACCOUNTS = List.of(
            "ACC-1001", "ACC-1002", "ACC-1003", "ACC-1004", "ACC-1005"
    );

    // ── State ─────────────────────────────────────────────────────────────────

    private final Random rng = new Random();
    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(2, r -> {
                Thread t = new Thread(r, "simulator");
                t.setDaemon(true);
                return t;
            });

    public void start() throws SQLException {
        Connection conn = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASS);
        System.out.println("[SIMULATOR] Connected — normal traffic every 3s, fraud scenarios in 5s");

        // Thread 1: normal traffic
        scheduler.scheduleAtFixedRate(
                () -> insertNormal(conn), 0, 3, TimeUnit.SECONDS);

        // Thread 2: fraud scenarios (start after 5 seconds)
        scheduler.schedule(
                () -> injectFraudScenarios(conn), 5, TimeUnit.SECONDS);
    }

    public void stop() {
        scheduler.shutdown();
    }

    // ── Normal traffic ────────────────────────────────────────────────────────

    private void insertNormal(Connection conn) {
        try {
            String account = NORMAL_ACCOUNTS.get(rng.nextInt(NORMAL_ACCOUNTS.size()));
            City   city    = ALL_CITIES.get(rng.nextInt(ALL_CITIES.size()));
            double amount  = 100 + rng.nextDouble() * 4_900; // $100 – $5,000
            insert(conn, account, amount, "USD", city);
        } catch (Exception e) {
            System.err.println("[SIMULATOR] Normal insert error: " + e.getMessage());
        }
    }

    // ── Fraud scenarios ───────────────────────────────────────────────────────

    private void injectFraudScenarios(Connection conn) {
        try {
            // ── Scenario A: HIGH AMOUNT ──────────────────────────────────────
            System.out.println("\n[SIMULATOR] >>> Injecting Scenario A: HIGH AMOUNT ($50,000 from New York)");
            insert(conn, "ACC-FRAUD-001", 50_000.00, "USD", city("New York"));

            sleep(5);

            // ── Scenario A': IMPOSSIBLE TRAVEL (New York → Tokyo in 5s) ──────
            System.out.println("[SIMULATOR] >>> Injecting Scenario A': IMPOSSIBLE TRAVEL (New York → Tokyo in 5s)");
            insert(conn, "ACC-FRAUD-001", 500.00, "USD", city("Tokyo"));

            sleep(12);

            // ── Scenario B: IMPOSSIBLE TRAVEL (London → Sydney in 3s) ────────
            System.out.println("\n[SIMULATOR] >>> Injecting Scenario B: Setup — normal transfer from London");
            insert(conn, "ACC-FRAUD-002", 200.00, "USD", city("London"));

            sleep(3);

            System.out.println("[SIMULATOR] >>> Injecting Scenario B: IMPOSSIBLE TRAVEL (London → Sydney in 3s)");
            insert(conn, "ACC-FRAUD-002", 150.00, "USD", city("Sydney"));

            sleep(14);

            // ── Scenario C: HIGH AMOUNT + IMPOSSIBLE TRAVEL ───────────────────
            System.out.println("\n[SIMULATOR] >>> Injecting Scenario C: HIGH AMOUNT ($12,000 from Miami)");
            insert(conn, "ACC-FRAUD-003", 12_000.00, "USD", city("Miami"));

            sleep(5);

            System.out.println("[SIMULATOR] >>> Injecting Scenario C: IMPOSSIBLE TRAVEL (Miami → Dubai in 5s)");
            insert(conn, "ACC-FRAUD-003", 300.00, "USD", city("Dubai"));

            System.out.println("\n[SIMULATOR] All fraud scenarios injected. Normal traffic continues...");

        } catch (Exception e) {
            System.err.println("[SIMULATOR] Fraud injection error: " + e.getMessage());
        }
    }

    // ── JDBC helpers ──────────────────────────────────────────────────────────

    private void insert(Connection conn, String accountId, double amount,
                        String currency, City city) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
            ps.setString(    1, accountId);
            ps.setBigDecimal(2, BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP));
            ps.setString(    3, currency);
            ps.setString(    4, city.name());
            ps.setDouble(    5, city.lat());
            ps.setDouble(    6, city.lon());
            ps.setTimestamp( 7, Timestamp.from(Instant.now()));
            ps.executeUpdate();
        }
    }

    private City city(String name) {
        return ALL_CITIES.stream()
                .filter(c -> c.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown city: " + name));
    }

    private void sleep(int seconds) throws InterruptedException {
        Thread.sleep(seconds * 1_000L);
    }
}
