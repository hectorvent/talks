package dev.hectorvent.fraud.sse;

import dev.hectorvent.fraud.resource.FraudAlertDto;
import io.quarkus.scheduler.Scheduled;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.operators.multi.processors.BroadcastProcessor;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

@ApplicationScoped
public class FraudSseBroadcaster {

    private static final Logger LOG = Logger.getLogger(FraudSseBroadcaster.class);

    private final BroadcastProcessor<FraudAlertDto> processor = BroadcastProcessor.create();

    public void publish(FraudAlertDto alert) {
        LOG.infof("Broadcasting fraud alert: type=%s person=%s", alert.alertType(), alert.personName());
        processor.onNext(alert);
    }

    public Multi<FraudAlertDto> stream() {
        return processor.onOverflow().drop();
    }

    // Keepalive: prevents browser SSE connections from timing out during quiet periods
    @Scheduled(every = "20s")
    void heartbeat() {
        processor.onNext(new FraudAlertDto(
                null, "HEARTBEAT", null, null,
                null, null, null,
                null, null, null,
                "keepalive", null));
    }
}
