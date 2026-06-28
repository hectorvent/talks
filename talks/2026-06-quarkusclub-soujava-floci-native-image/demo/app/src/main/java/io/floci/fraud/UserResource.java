package io.floci.fraud;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.jboss.logging.Logger;

/** Creates an ephemeral, throwaway user/session id. No real auth. */
@Path("/api/users")
public class UserResource {

    private static final Logger LOG = Logger.getLogger(UserResource.class);

    public record CreateUser(String name) {}

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Map<String, Object> create(CreateUser req) {
        String userId = "usr-" + UUID.randomUUID().toString().substring(0, 8);
        String name = (req != null && req.name() != null && !req.name().isBlank())
                ? req.name().trim() : userId;
        LOG.infof("USER created %s (name=%s)", userId, name);
        return Map.of("userId", userId, "name", name, "createdAt", Instant.now().toString());
    }
}
