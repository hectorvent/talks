import dev.hectorvent.fraud.simulator.TransferSimulator;

public class MainSimulator {

    public static void main(String[] args) throws Exception {

        TransferSimulator simulator = new TransferSimulator();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n[MAIN] Shutting down...");
            simulator.stop();
        }, "shutdown-hook"));

        System.out.println("[MAIN] Starting transfer simulator...\n");
        simulator.start();

        Thread.currentThread().join();
    }
}
