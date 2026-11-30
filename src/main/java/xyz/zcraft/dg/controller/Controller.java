package xyz.zcraft.dg.controller;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.MethodNotAllowedResponse;
import io.javalin.http.UnauthorizedResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import xyz.zcraft.dg.controller.backend.BackendClient;
import xyz.zcraft.dg.controller.data.Intensities;
import xyz.zcraft.dg.controller.handler.EventHandler;
import xyz.zcraft.dg.controller.handler.EventParser;
import xyz.zcraft.dg.controller.handler.MinecraftHandler;
import xyz.zcraft.dg.controller.handler.OsuHandler;
import xyz.zcraft.dg.controller.server.EventEndpoint;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public class Controller {
    private static final List<EventHandler> HANDLERS = List.of(new MinecraftHandler(), new OsuHandler());
    private static final Logger LOG = LoggerFactory.getLogger(Controller.class);

    static void main() throws Exception {
        var config = new Properties();
        try (var reader = Files.newBufferedReader(Path.of("config.properties"))) {
            config.load(reader);
        }
        String host = required(config, "host");
        int portA = Integer.parseInt(required(config, "port.A"));
        int portB = Integer.parseInt(required(config, "port.B"));
        String authorization = "Bearer " + required(config, "token");

        var json = new ObjectMapper();

        var backend = new BackendClient(URI.create(required(config, "backend.url")), required(config, "backend.token"), json);

        int minIntensity = Integer.parseInt(required(config, "intensity.min"));
        int baseIntensity = Integer.parseInt(required(config, "intensity.base"));
        int maxIntensity = Integer.parseInt(required(config, "intensity.max"));
        final Intensities intensities = new Intensities(minIntensity, baseIntensity, maxIntensity);

        var endpointA = new EventEndpoint(new EventParser(json, intensities, "A", HANDLERS), backend);
        var endpointB = new EventEndpoint(new EventParser(json, intensities, "B", HANDLERS), backend);

        Javalin.create(server -> {
            server.routes.before("/events", ctx -> authorize(ctx, authorization));
            server.routes.post("/events", ctx -> {
                endpointA.handle(ctx);
                if (portB == portA) {
                    endpointB.handle(ctx);
                }
            });
        }).start(host, portA);
        LOG.info("Started event listener for slot A on {}", portA);

        if (portB != portA && portB > 0) {
            Javalin.create(server -> {
                server.routes.before("/events", ctx -> authorize(ctx, authorization));
                server.routes.post("/events", endpointB::handle);
            }).start(host, portB);
            LOG.info("Started event listener for slot B on {}", portB);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(backend::close));

        LOG.info("Controller started, listening on {}: A={} B={}", host, portA, portB);
    }

    private static void authorize(Context ctx, String authorization) {
        if (!authorization.equals(ctx.header("Authorization"))) throw new UnauthorizedResponse();
        if (!ctx.req().getMethod().equals("POST")) {
            ctx.header("Allow", "POST");
            throw new MethodNotAllowedResponse();
        }
    }

    private static String required(Properties config, String key) {
        String value = config.getProperty(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + key);
        return value;
    }
}
