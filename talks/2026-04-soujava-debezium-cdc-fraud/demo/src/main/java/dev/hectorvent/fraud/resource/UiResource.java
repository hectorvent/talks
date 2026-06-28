package dev.hectorvent.fraud.resource;

import dev.hectorvent.fraud.model.FraudAlertEntity;
import dev.hectorvent.fraud.model.Person;
import dev.hectorvent.fraud.util.CityRepository;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/")
public class UiResource {

    @Inject
    Template dashboard;

    @GET
    @Produces(MediaType.TEXT_HTML)
    @Transactional
    public TemplateInstance dashboard() {
        return dashboard
                .data("persons", Person.findRecent(10))
                .data("recentAlerts", java.util.Collections.emptyList())
                .data("cities", CityRepository.ALL);
    }
}
