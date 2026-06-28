package dev.hectorvent.fraud;

import dev.hectorvent.fraud.engine.CdcEngine;
import dev.hectorvent.fraud.fraud.FraudDetector;
import dev.hectorvent.fraud.simulator.TransferSimulator;

/**
 * Entry point for the Fraud Detection demo.
 *
 * Run order:
 *   1. Start the Debezium embedded engine (background thread).
 *   2. Wait 3 seconds for the engine to connect and create its replication slot.
 *   3. Start the transfer simulator (normal traffic + fraud scenarios).
 *   4. Block the main thread — let the JVM shutdown hook handle clean exit.
 *
 * To run:
 *   docker compose up -d
 *   mvn exec:java
 *
 * To reset cleanly:
 *   docker compose down -v
 *   mvn exec:java          (offset/schema files are deleted automatically on start)
 */
public class Main {

    private static final String RESET = "\033[0m";
    private static final String CYAN  = "\033[36m";
    private static final String BOLD  = "\033[1m";
    private static final String GREEN = "\033[32m";

    public static void main(String[] args) throws Exception {
        printBanner();

        FraudDetector    detector  = new FraudDetector();
        CdcEngine        engine    = new CdcEngine(detector);
//        TransferSimulator simulator = new TransferSimulator();

        // ── Shutdown hook — triggered by Ctrl+C ──────────────────────────────
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n[MAIN] Shutting down...");
//            simulator.stop();
            engine.stop();
        }, "shutdown-hook"));

        // ── Start CDC engine ──────────────────────────────────────────────────
        engine.start();

        System.out.println("[MAIN] Waiting 3s for engine to connect to PostgreSQL...");
        Thread.sleep(3_000);

        // ── Start simulator ───────────────────────────────────────────────────
//        System.out.println("[MAIN] Starting transfer simulator...\n");
//        simulator.start();

        // ── Block main thread ─────────────────────────────────────────────────
        Thread.currentThread().join();
    }

    private static void printBanner() {
        System.out.println(BOLD + CYAN);
        System.out.println("  ╔══════════════════════════════════════════════════════════════╗");
        System.out.println("  ║   FRAUD DETECTION ENGINE                                     ║");
        System.out.println("  ║   Embedded Debezium  +  PostgreSQL  —  No Kafka Required      ║");
        System.out.println("  ║                                                              ║");
        System.out.println("  ║   Rules:  1) High Amount  ( > $10,000 )                     ║");
        System.out.println("  ║           2) Impossible Travel  ( > 900 km/h )               ║");
        System.out.println("  ╚══════════════════════════════════════════════════════════════╝");
        System.out.println(RESET);
    }
}
