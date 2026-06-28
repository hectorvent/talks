package dev.hectorvent.fraud.fraud;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.hectorvent.fraud.model.Transfer;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Consumes raw JSON payloads from the Debezium CDC engine and applies fraud rules.
 *
 * Threading note: Debezium's embedded engine calls the consumer from a single thread,
 * so the in-memory state map requires no synchronization.
 */
public class FraudDetector {

    // ── ANSI colors for console output ───────────────────────────────────────
    private static final String RESET   = "\033[0m";
    private static final String BOLD    = "\033[1m";
    private static final String RED     = "\033[31m";
    private static final String GREEN   = "\033[32m";
    private static final String YELLOW  = "\033[33;1m";
    private static final String CYAN    = "\033[36m";
    private static final String BG_RED  = "\033[41m";
    private static final String WHITE   = "\033[97m";

    private final ObjectMapper          mapper        = new ObjectMapper();
    private final HighAmountRule        amountRule    = new HighAmountRule();
    private final ImpossibleTravelRule  travelRule    = new ImpossibleTravelRule();

    /**
     * Last known transfer per account_id.
     * Single-threaded access guaranteed by Debezium's embedded engine design.
     */
    private final Map<String, Transfer> lastByAccount = new HashMap<>();

    /**
     * Entry point called by {@link dev.hectorvent.fraud.engine.CdcEngine} for each event.
     *
     * @param json the raw JSON string produced by DebeziumEngine in Json format
     */
    public void process(String json) {
        try {
            JsonNode root    = mapper.readTree(json);
            // Debezium Json format wraps everything under a "payload" key
            JsonNode payload = root.has("payload") ? root.get("payload") : root;

            String op = payload.path("op").asText();
            // "c" = create (INSERT) — skip r(ead/snapshot), u(pdate), d(elete)
            if (!"c".equals(op)) return;

            JsonNode after = payload.get("after");
            if (after == null || after.isNull()) return;

            Transfer transfer = parseTransfer(after);
            printTransfer(transfer);

            // ── Rule 1: High Amount ───────────────────────────────────────
            amountRule.check(transfer).ifPresent(this::printAlert);

            // ── Rule 2: Impossible Travel ─────────────────────────────────
            Transfer previous = lastByAccount.get(transfer.accountId());
            if (previous != null) {
                travelRule.check(transfer, previous).ifPresent(this::printAlert);
            }

            // Update in-memory state with the latest transfer for this account
            lastByAccount.put(transfer.accountId(), transfer);

        } catch (Exception e) {
            System.err.println("[DETECTOR] Failed to process event: " + e.getMessage());
        }
    }

    // ── Parsing ──────────────────────────────────────────────────────────────

    private Transfer parseTransfer(JsonNode after) {
        // TIMESTAMPTZ → Debezium ZonedTimestamp → ISO-8601 string in Json format
        Instant transferredAt;
        try {
            transferredAt = Instant.parse(after.path("transferred_at").asText());
        } catch (Exception e) {
            transferredAt = Instant.now(); // fallback; should not happen
        }

        return new Transfer(
                after.path("id").asLong(),
                after.path("account_id").asText(),
                after.path("amount").asDouble(),   // decimal.handling.mode=double
                after.path("currency").asText("USD"),
                after.path("location").asText(),
                after.path("latitude").asDouble(),
                after.path("longitude").asDouble(),
                transferredAt);
    }

    // ── Console output ───────────────────────────────────────────────────────

    private void printTransfer(Transfer t) {
        System.out.printf(
                CYAN + "[TRANSFER]" + RESET +
                " id=%-5d account=%-16s " +
                "amount=" + GREEN + "$%,10.2f %s" + RESET +
                "  location=%s%n",
                t.id(), t.accountId(), t.amount(), t.currency(), t.location());
    }

    private void printAlert(FraudAlert alert) {
        String label = switch (alert.type()) {
            case HIGH_AMOUNT       -> "HIGH AMOUNT";
            case IMPOSSIBLE_TRAVEL -> "IMPOSSIBLE TRAVEL";
        };

        System.out.println();
        System.out.println(BG_RED + WHITE + BOLD
                + "  ⚠  FRAUD ALERT — " + label + "  " + RESET);
        System.out.println(RED + BOLD + "  " + alert.detail() + RESET);
        System.out.println();
    }
}
