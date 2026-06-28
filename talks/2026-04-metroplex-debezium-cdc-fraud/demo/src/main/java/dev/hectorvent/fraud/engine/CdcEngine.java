package dev.hectorvent.fraud.engine;

import dev.hectorvent.fraud.fraud.FraudDetector;
import io.debezium.engine.ChangeEvent;
import io.debezium.engine.DebeziumEngine;
import io.debezium.engine.format.Json;

import java.io.File;
import java.io.IOException;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Wraps the Debezium Embedded Engine lifecycle.
 *
 * Design decisions:
 *  - Uses Json.class format so each event arrives as a plain JSON string.
 *    No Kafka Connect Struct / Schema API knowledge required.
 *  - snapshot.mode=never — skip initial table scan; only stream live inserts.
 *    Perfect for a live demo where we insert everything ourselves.
 *  - slot.drop.on.stop=true — drops the replication slot on shutdown so
 *    a clean restart (docker compose down -v) never leaves orphan slots.
 *  - State files (offsets + schema history) are deleted on startup so each
 *    run starts fresh. Appropriate for demo; remove for production.
 *
 * Do NOT name this class DebeziumEngine — that collides with the library class.
 */
public class CdcEngine {

    private static final String OFFSET_FILE         = "/tmp/fraud-demo-offsets.dat";
    private static final String SCHEMA_HISTORY_FILE = "/tmp/fraud-demo-schema-history.dat";

    private final FraudDetector fraudDetector;

    private DebeziumEngine<ChangeEvent<String, String>> engine;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "debezium-engine");
        t.setDaemon(false);
        return t;
    });

    public CdcEngine(FraudDetector fraudDetector) {
        this.fraudDetector = fraudDetector;
    }

    public void start() throws IOException {
        // Fresh state on every run — avoids LSN / slot mismatch after restarts
        new File(OFFSET_FILE).delete();
        new File(SCHEMA_HISTORY_FILE).delete();

        engine = DebeziumEngine.create(Json.class)
                .using(buildConfig())
                .notifying(event -> {
                    if (event.value() != null) {
                        fraudDetector.process(event.value());
                    }
                })
                .using((success, message, error) -> {
                    if (!success) {
                        System.err.println("[ENGINE] Stopped with error: " + message);
                        if (error != null) error.printStackTrace();
                    }
                })
                .build();

        executor.submit(engine);
        System.out.println("[ENGINE] Debezium embedded engine starting...");
    }

    public void stop() {
        try {
            if (engine != null) engine.close();
            executor.shutdown();
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
            System.out.println("[ENGINE] Stopped.");
        } catch (Exception e) {
            executor.shutdownNow();
        }
    }

    // ── Connector configuration ───────────────────────────────────────────────

    private Properties buildConfig() {
        Properties p = new Properties();

        // ── Engine identity ───────────────────────────────────────────────
        p.setProperty("name", "fraud-detection-engine");
        p.setProperty("connector.class",
                "io.debezium.connector.postgresql.PostgresConnector");

        // ── Offset storage: file-based (no Kafka) ─────────────────────────
        p.setProperty("offset.storage",
                "org.apache.kafka.connect.storage.FileOffsetBackingStore");
        p.setProperty("offset.storage.file.filename", OFFSET_FILE);
        p.setProperty("offset.flush.interval.ms", "1000");

        // ── Database connection ───────────────────────────────────────────
        p.setProperty("database.hostname", "localhost");
        p.setProperty("database.port",     "5432");
        p.setProperty("database.user",     "debezium");
        p.setProperty("database.password", "debezium");
        p.setProperty("database.dbname",   "frauddb");

        // ── Connector identity ────────────────────────────────────────────
        // topic.prefix replaces database.server.name in Debezium 2+
        p.setProperty("topic.prefix",      "fraud-demo");
        p.setProperty("plugin.name",       "pgoutput");
        p.setProperty("publication.name",  "dbz_pub");   // must match init.sql
        p.setProperty("slot.name",         "debezium_fraud");
        p.setProperty("slot.drop.on.stop", "true");      // no orphan slots on exit

        // ── Capture scope ─────────────────────────────────────────────────
        p.setProperty("table.include.list", "public.transfers");

        // snapshot.mode=never → skip initial scan, stream from the current WAL tip.
        // Use "initial" if you want to snapshot existing rows on first run.
        p.setProperty("snapshot.mode", "never");

        // ── Type handling ─────────────────────────────────────────────────
        // Makes NUMERIC columns appear as JSON doubles instead of byte arrays.
        p.setProperty("decimal.handling.mode", "double");
        p.setProperty("heartbeat.interval.ms", "5000");

        // ── Schema history: file-based (no Kafka) ─────────────────────────
        // PostgreSQL connector requires this even for embedded use.
        // Without it the connector throws a startup error.
        p.setProperty("schema.history.internal",
                "io.debezium.storage.file.history.FileSchemaHistory");
        p.setProperty("schema.history.internal.file.filename", SCHEMA_HISTORY_FILE);

        return p;
    }
}
