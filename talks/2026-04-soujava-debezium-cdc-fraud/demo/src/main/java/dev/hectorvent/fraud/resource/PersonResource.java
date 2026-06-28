package dev.hectorvent.fraud.resource;

import dev.hectorvent.fraud.model.Person;
import dev.hectorvent.fraud.service.PersonService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/api/persons")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PersonResource {

    @Inject PersonService personService;

    @GET
    @Transactional
    public List<Person> listAll() {
        return Person.listAll();
    }

    @POST
    @Path("/random")
    public Response createRandom() {
        Person p = personService.createRandom();
        return Response.ok(p).build();
    }

    @PUT
    @Path("/{id}/city")
    public Response changeCity(@PathParam("id") Long id, ChangeCityRequest req) {
        Person p = personService.changeCity(id, req.city());
        return Response.ok(p).build();
    }

    public record ChangeCityRequest(String city) {}
}
