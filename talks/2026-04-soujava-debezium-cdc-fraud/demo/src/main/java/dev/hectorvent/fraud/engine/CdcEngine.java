package dev.hectorvent.fraud.engine;

import dev.hectorvent.fraud.fraud.FraudDetector;
import io.debezium.engine.ChangeEvent;
import io.debezium.engine.DebeziumEngine;
import io.debezium.engine.format.Json;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.io.File;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Wraps the Debezium Embedded Engine lifecycle as a Quarkus CDI bean.
 *
 * Startup ordering guarantee: Flyway runs during runtime init → all tables and
 * the dbz_pub publication exist → StartupEvent fires → engine starts connecting.
 *
 * Key design choices (preserved from original):
 *  - No Kafka: file-based offset and schema history storage
 *  - snapshot.mode=never: only stream live inserts, no historical scan
 *  - slot.drop.on.stop=true: no orphan replication slots after restart
 *  - Fresh state on each run (deletes offset/schema files at startup)
 */
@ApplicationScoped
public class CdcEngine {

    private static final Logger LOG = Logger.getLogger(CdcEngine.class);

    private static final String OFFSET_FILE         = "/tmp/fraud-demo-offsets.dat";
    private static final String SCHEMA_HISTORY_FILE = "/tmp/fraud-demo-schema-history.dat";

    @Inject
    FraudDetector fraudDetector;

    private DebeziumEngine<ChangeEvent<String, String>> engine;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "debezium-engine");
        t.setDaemon(false);
        return t;
    });

    void onStart(@Observes StartupEvent ev) {
        LOG.info("Starting Debezium embedded engine...");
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
                        LOG.errorf("Debezium engine stopped with error: %s", message);
                        if (error != null) LOG.error("Engine error detail", error);
                    }
                })
                .build();

        executor.submit(engine);
        LOG.info("Debezium engine submitted — connecting to PostgreSQL WAL...");
    }

    void onStop(@Observes ShutdownEvent ev) {
        LOG.info("Stopping Debezium engine...");
        try {
            if (engine != null) engine.close();
            executor.shutdown();
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (Exception e) {
            executor.shutdownNow();
        }
        LOG.info("Debezium engine stopped.");
    }

    private Properties buildConfig() {
        Properties p = new Properties();

        p.setProperty("name",            "fraud-detection-engine");
        p.setProperty("connector.class", "io.debezium.connector.postgresql.PostgresConnector");

        // File-based offset storage — no Kafka required
        p.setProperty("offset.storage",               "org.apache.kafka.connect.storage.FileOffsetBackingStore");
        p.setProperty("offset.storage.file.filename", OFFSET_FILE);
        p.setProperty("offset.flush.interval.ms",     "1000");

        // Database connection (mirrors application.properties datasource)
        p.setProperty("database.hostname", "localhost");
        p.setProperty("database.port",     "5432");
        p.setProperty("database.user",     "debezium");
        p.setProperty("database.password", "debezium");
        p.setProperty("database.dbname",   "frauddb");

        p.setProperty("topic.prefix",      "fraud-demo");
        p.setProperty("plugin.name",       "pgoutput");
        p.setProperty("publication.name",  "dbz_pub");
        p.setProperty("slot.name",         "debezium_fraud");
        p.setProperty("slot.drop.on.stop", "true");

        p.setProperty("table.include.list", "public.transfers");
        p.setProperty("snapshot.mode",      "never");
        p.setProperty("decimal.handling.mode", "double");
        p.setProperty("heartbeat.interval.ms", "5000");

        // File-based schema history — no Kafka required
        p.setProperty("schema.history.internal",                  "io.debezium.storage.file.history.FileSchemaHistory");
        p.setProperty("schema.history.internal.file.filename",    SCHEMA_HISTORY_FILE);

        return p;
    }
}
