package io.floci.fraud;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.jboss.logging.Logger;

import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * Accepts a transaction from the UI and enqueues it to SQS. The app does NOT
 * score fraud — the Lambda does, off the queue.
 */
@Path("/api/transactions")
public class TransactionResource {

    private static final Logger LOG = Logger.getLogger(TransactionResource.class);

    public record TxRequest(String userId, Double amount, String city) {}

    private final SqsClient sqs;
    private final CitiesService cities;
    private final ObjectMapper mapper;
    private final String queueName;

    public TransactionResource(SqsClient sqs, CitiesService cities, ObjectMapper mapper, AppConfig config) {
        this.sqs = sqs;
        this.cities = cities;
        this.mapper = mapper;
        this.queueName = config.queueName();
    }

    private volatile String queueUrl;

    private String queueUrl() {
        if (queueUrl == null) {
            synchronized (this) {
                if (queueUrl == null) {
                    queueUrl = sqs.getQueueUrl(b -> b.queueName(queueName)).queueUrl();
                }
            }
        }
        return queueUrl;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response submit(TxRequest req) throws Exception {
        if (req == null || req.userId() == null || req.userId().isBlank()) {
            LOG.warn("POST /api/transactions rejected: userId is required");
            throw new BadRequestException("userId is required");
        }
        if (req.amount() == null || req.amount() <= 0) {
            LOG.warnf("POST /api/transactions rejected: bad amount=%s (user=%s)", req.amount(), req.userId());
            throw new BadRequestException("amount must be positive");
        }
        CitiesService.City city = cities.byName(req.city());
        if (city == null) {
            LOG.warnf("POST /api/transactions rejected: unknown city='%s' (user=%s)", req.city(), req.userId());
            throw new BadRequestException("unknown city: " + req.city());
        }

        String txId = "tx-" + UUID.randomUUID().toString().substring(0, 8);
        // LinkedHashMap to keep the JSON envelope readable in logs/receipts
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("tx_id", txId);
        envelope.put("user_id", req.userId());
        envelope.put("amount", req.amount());
        envelope.put("city", city.name());
        envelope.put("lat", city.lat());
        envelope.put("lng", city.lng());
        envelope.put("ts", System.currentTimeMillis());

        String body = mapper.writeValueAsString(envelope);
        sqs.sendMessage(b -> b.queueUrl(queueUrl()).messageBody(body));
        LOG.infof("TX queued %s -> SQS  user=%s amount=$%.2f city=%s", txId, req.userId(), req.amount(), city.name());

        return Response.accepted(Map.of("txId", txId, "status", "QUEUED")).build();
    }
}
