package dev.hectorvent.fraud.resource;

import dev.hectorvent.fraud.simulator.TransferSimulator;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/simulator")
@Produces(MediaType.APPLICATION_JSON)
public class SimulatorResource {

    @Inject TransferSimulator simulator;

    @POST
    @Path("/start")
    public Response start() {
        simulator.start();
        return Response.ok(new StatusResponse(true)).build();
    }

    @POST
    @Path("/stop")
    public Response stop() {
        simulator.stop();
        return Response.ok(new StatusResponse(false)).build();
    }

    @GET
    @Path("/status")
    public StatusResponse status() {
        return new StatusResponse(simulator.isRunning());
    }

    public record StatusResponse(boolean running) {}
}
