package io.floci.fraud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.jboss.logging.Logger;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/** Reads the scored transactions out of DynamoDB for the shared board. */
@Path("/api")
public class BoardResource {

    private static final Logger LOG = Logger.getLogger(BoardResource.class);

    private final DynamoDbClient dynamo;
    private final String table;

    public BoardResource(DynamoDbClient dynamo, AppConfig config) {
        this.dynamo = dynamo;
        this.table = config.table();
    }

    @GET
    @Path("/board")
    @Produces(MediaType.APPLICATION_JSON)
    public List<Map<String, Object>> board() {
        List<Map<String, Object>> rows = scanAll();
        // DEBUG so the 2s poll doesn't flood the log; enable with
        // quarkus.log.category."io.floci".level=DEBUG
        LOG.debugf("GET /api/board -> %d rows", rows.size());
        return rows;
    }

    @GET
    @Path("/frauds")
    @Produces(MediaType.APPLICATION_JSON)
    public List<Map<String, Object>> frauds() {
        return scanAll().stream().filter(r -> "FRAUD".equals(r.get("verdict"))).toList();
    }

    private List<Map<String, Object>> scanAll() {
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, AttributeValue> startKey = null;
        do {
            var req = software.amazon.awssdk.services.dynamodb.model.ScanRequest.builder()
                    .tableName(table)
                    .exclusiveStartKey(startKey == null || startKey.isEmpty() ? null : startKey)
                    .build();
            var resp = dynamo.scan(req);
            for (Map<String, AttributeValue> item : resp.items()) {
                rows.add(toRow(item));
            }
            startKey = resp.lastEvaluatedKey();
        } while (startKey != null && !startKey.isEmpty());

        rows.sort(Comparator.comparingLong(r -> -((Number) r.getOrDefault("ts", 0L)).longValue()));
        return rows;
    }

    private Map<String, Object> toRow(Map<String, AttributeValue> item) {
        Map<String, Object> r = new java.util.LinkedHashMap<>();
        r.put("txId", s(item, "tx_id"));
        r.put("userId", s(item, "user_id"));
        r.put("amount", n(item, "amount"));
        r.put("city", s(item, "city"));
        r.put("verdict", s(item, "verdict"));
        r.put("reason", s(item, "reason"));
        r.put("ts", (long) n(item, "ts"));
        r.put("processedAt", s(item, "processed_at"));
        List<String> rules = new ArrayList<>();
        AttributeValue rv = item.get("rules");
        if (rv != null && rv.hasL()) {
            for (AttributeValue v : rv.l()) {
                if (v.s() != null) rules.add(v.s());
            }
        }
        r.put("rules", rules);
        return r;
    }

    private static String s(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v == null ? null : v.s();
    }

    private static double n(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        if (v == null || v.n() == null) return 0;
        try {
            return Double.parseDouble(v.n());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
