package io.floci.fraud;

import java.util.List;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/** Serves the city list so the UI dropdown and the Lambda share one source. */
@Path("/api/cities")
public class CitiesResource {

    private final CitiesService cities;

    public CitiesResource(CitiesService cities) {
        this.cities = cities;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<CitiesService.City> list() {
        return cities.all();
    }
}
