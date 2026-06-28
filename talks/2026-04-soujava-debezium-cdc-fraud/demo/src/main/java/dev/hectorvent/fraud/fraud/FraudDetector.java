package dev.hectorvent.fraud.fraud;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.hectorvent.fraud.model.FraudAlertEntity;
import dev.hectorvent.fraud.model.Person;
import dev.hectorvent.fraud.model.Transfer;
import dev.hectorvent.fraud.resource.FraudAlertDto;
import dev.hectorvent.fraud.sse.FraudSseBroadcaster;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Processes Debezium CDC events and applies fraud detection rules.
 *
 * Called from the Debezium engine thread — NOT a Quarkus-managed thread.
 * DB operations use QuarkusTransaction.requiringNew() for programmatic JTA transactions.
 * CDI injection works normally (injected at bean creation time, not per-call).
 */
@ApplicationScoped
public class FraudDetector {

    private static final Logger LOG = Logger.getLogger(FraudDetector.class);

    @Inject
    FraudSseBroadcaster broadcaster;

    private final ObjectMapper         mapper     = new ObjectMapper();
    private final HighAmountRule       amountRule = new HighAmountRule();
    private final ImpossibleTravelRule travelRule = new ImpossibleTravelRule();

    // Keyed by personId — single-threaded access guaranteed by Debezium's embedded engine
    private final Map<Long, Transfer> lastByPerson = new HashMap<>();

    public void process(String json) {
        try {
            JsonNode root    = mapper.readTree(json);
            JsonNode payload = root.has("payload") ? root.get("payload") : root;

            String op = payload.path("op").asText();
            if (!"c".equals(op)) return;

            JsonNode after = payload.get("after");
            if (after == null || after.isNull()) return;

            Transfer transfer = parseTransfer(after);
            LOG.infof("CDC transfer id=%d person=%d location=%s amount=%.2f",
                    transfer.id(), transfer.personId(), transfer.location(), transfer.amount());

            amountRule.check(transfer)
                    .ifPresent(alert -> persistAndBroadcast(alert, null));

            Transfer previous = lastByPerson.get(transfer.personId());
            if (previous != null) {
                travelRule.check(transfer, previous)
                        .ifPresent(alert -> persistAndBroadcast(alert, previous));
            }

            lastByPerson.put(transfer.personId(), transfer);

        } catch (Exception e) {
            LOG.errorf("Failed to process CDC event: %s", e.getMessage());
        }
    }

    private void persistAndBroadcast(FraudAlert alert, Transfer previous) {
        try {
            QuarkusTransaction.requiringNew().run(() -> {
                Person person = Person.findById(alert.transfer().personId());
                String personName = (person != null) ? person.name : "Unknown";

                FraudAlertDto dto = new FraudAlertDto(
                        null, // no ID
                        alert.type().name(),
                        alert.transfer().personId(),
                        personName,
                        BigDecimal.valueOf(alert.transfer().amount()),
                        (alert.type() == FraudAlert.Type.IMPOSSIBLE_TRAVEL && previous != null) ? previous.location() : null,
                        alert.transfer().location(),
                        alert.distanceKm(),
                        alert.speedKmh(),
                        alert.elapsedSeconds(),
                        alert.detail(),
                        java.time.OffsetDateTime.now()
                );

                broadcaster.publish(dto);
            });
        } catch (Exception e) {
            LOG.errorf("Failed to broadcast fraud alert: %s", e.getMessage());
        }
    }

    private Transfer parseTransfer(JsonNode after) {
        Instant transferredAt;
        try {
            transferredAt = Instant.parse(after.path("transferred_at").asText());
        } catch (Exception e) {
            transferredAt = Instant.now();
        }
        return new Transfer(
                after.path("id").asLong(),
                after.path("person_id").asLong(),
                after.path("amount").asDouble(),
                after.path("currency").asText("USD"),
                after.path("location").asText(),
                after.path("latitude").asDouble(),
                after.path("longitude").asDouble(),
                transferredAt);
    }

    private FraudAlertDto toDto(FraudAlertEntity e) {
        return new FraudAlertDto(
                e.id, e.alertType, e.personId, e.personName,
                e.amount, e.fromLocation, e.toLocation,
                e.distanceKm, e.speedKmh, e.elapsedSeconds,
                e.detail, e.detectedAt);
    }
}
