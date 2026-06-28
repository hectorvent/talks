package dev.hectorvent.fraud.resource;

import dev.hectorvent.fraud.model.TransferEntity;
import dev.hectorvent.fraud.service.TransferService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/transfers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransferResource {

    @Inject TransferService transferService;

    @POST
    public Response makeTransfer(TransferRequest req) {
        TransferEntity t = transferService.create(req.personId(), req.amount(), req.city());
        return Response.ok(new TransferResponse(t.id, t.location, t.amount.doubleValue())).build();
    }

    public record TransferRequest(Long personId, double amount, String city) {}
    public record TransferResponse(Long id, String city, double amount) {}
}
