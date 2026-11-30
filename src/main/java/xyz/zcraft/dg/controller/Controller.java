package xyz.zcraft.dg.controller;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.MethodNotAllowedResponse;
import io.javalin.http.UnauthorizedResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;
import xyz.zcraft.dg.controller.backend.BackendClient;
import xyz.zcraft.dg.controller.data.Intensities;
import xyz.zcraft.dg.controller.handler.EventHandler;
import xyz.zcraft.dg.controller.handler.EventParser;
import xyz.zcraft.dg.controller.handler.MinecraftHandler;
import xyz.zcraft.dg.controller.handler.OsuHandler;
import xyz.zcraft.dg.controller.server.EventEndpoint;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

public class Controller {
    private static final List<EventHandler> HANDLERS = List.of(new MinecraftHandler(), new OsuHandler());
    private static final Logger LOG = LoggerFactory.getLogger(Controller.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    static void main() throws Exception {
        var initial = load();
        var current = new AtomicReference<>(initial);
        boolean shared = initial.portA == initial.portB;
        listen(initial.host, initial.portA, current, true, shared);
        if (!shared && initial.portB > 0) listen(initial.host, initial.portB, current, false, true);
        Runtime.getRuntime().addShutdownHook(new Thread(CLIENT::close));
        Thread.startVirtualThread(() -> runConsole(current, initial));
    }

    private static void runConsole(AtomicReference<Settings> current, Settings initial) {
        Console.run(() -> current.get().backend, () -> {
            try {
                Settings next = load();

                if (!initial.host.equals(next.host) || initial.portA != next.portA || initial.portB != next.portB) {
                    throw new IllegalArgumentException("Listener changes require restart");
                }

                current.set(next);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static void listen(String host, int port, AtomicReference<Settings> current, boolean a, boolean b) {
        Javalin.create(server -> {
            server.routes.before("/events", ctx -> {
                var settings = current.get();
                authorize(ctx, settings.authorization);
                ctx.attribute("settings", settings);
            });
            server.routes.post("/events", ctx -> {
                Settings settings = ctx.attribute("settings");
                byte[] body = ctx.req().getInputStream().readNBytes(EventEndpoint.MAX_BODY + 1);
                if (a && settings != null) {
                    settings.endpointA.handle(ctx, body);
                }
                if (b && ctx.statusCode() < 400 && settings != null) {
                    settings.endpointB.handle(ctx, body);
                }
            });
        }).start(host, port);
        LOG.info("Started event listener on {}:{}", host, port);
    }

    private static Settings load() throws java.io.IOException {
        var config = new Properties();
        try (var reader = Files.newBufferedReader(Path.of("config.properties"))) {
            config.load(reader);
        }
        String host = required(config, "host");
        int portA = Integer.parseInt(required(config, "port.A"));
        int portB = Integer.parseInt(required(config, "port.B"));
        String authorization = "Bearer " + required(config, "token");

        var backend = new BackendClient(CLIENT, URI.create(required(config, "backend.url")), required(config, "backend.token"), Controller.JSON);

        int minIntensity = Integer.parseInt(required(config, "intensity.min"));
        int baseIntensity = Integer.parseInt(required(config, "intensity.base"));
        int maxIntensity = Integer.parseInt(required(config, "intensity.max"));
        if (minIntensity < 0 || minIntensity > baseIntensity || baseIntensity > maxIntensity || maxIntensity > 100)
            throw new IllegalArgumentException("Expected 0 <= intensity.min <= intensity.base <= intensity.max <= 100");
        final Intensities intensities = new Intensities(minIntensity, baseIntensity, maxIntensity);

        var endpointA = new EventEndpoint(new EventParser(Controller.JSON, intensities, "A", HANDLERS), backend);
        var endpointB = new EventEndpoint(new EventParser(Controller.JSON, intensities, "B", HANDLERS), backend);

        return new Settings(host, portA, portB, authorization, backend, endpointA, endpointB);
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

    private record Settings(String host, int portA, int portB, String authorization, BackendClient backend,
                            EventEndpoint endpointA, EventEndpoint endpointB) {
    }
}
