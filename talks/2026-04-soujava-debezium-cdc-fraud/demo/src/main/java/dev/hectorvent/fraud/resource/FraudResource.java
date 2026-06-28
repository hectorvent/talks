package dev.hectorvent.fraud.resource;

import dev.hectorvent.fraud.model.FraudAlertEntity;
import dev.hectorvent.fraud.sse.FraudSseBroadcaster;
import io.smallrye.mutiny.Multi;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestSseElementType;

import java.util.List;

@Path("/api/fraud")
public class FraudResource {

    @Inject FraudSseBroadcaster broadcaster;

    @GET
    @Path("/stream")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestSseElementType(MediaType.APPLICATION_JSON)
    public Multi<FraudAlertDto> stream() {
        return broadcaster.stream();
    }

    @GET
    @Path("/alerts")
    @Produces(MediaType.APPLICATION_JSON)
    @Transactional
    public List<FraudAlertEntity> recentAlerts(
            @QueryParam("limit") @DefaultValue("50") int limit) {
        return FraudAlertEntity.findRecent(limit);
    }
}
