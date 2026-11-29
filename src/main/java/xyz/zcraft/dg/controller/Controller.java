package xyz.zcraft.dg.controller;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.http.MethodNotAllowedResponse;
import io.javalin.http.UnauthorizedResponse;
import xyz.zcraft.dg.controller.backend.BackendClient;
import xyz.zcraft.dg.controller.data.Intensities;
import xyz.zcraft.dg.controller.handler.EventParser;
import xyz.zcraft.dg.controller.handler.MinecraftHandler;
import xyz.zcraft.dg.controller.handler.OsuHandler;
import xyz.zcraft.dg.controller.server.EventEndpoint;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Controller {
    static void main() throws Exception {
        var config = new Properties();
        try (var reader = Files.newBufferedReader(Path.of("config.properties"))) {
            config.load(reader);
        }
        String host = required(config, "host");
        int port = Integer.parseInt(required(config, "port"));
        String authorization = "Bearer " + required(config, "token");

        var json = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

        var backend = new BackendClient(URI.create(required(config, "backend.url")), required(config, "backend.token"), json);

        int minIntensity = Integer.parseInt(required(config, "minIntensity"));
        int baseIntensity = Integer.parseInt(required(config, "baseIntensity"));
        int maxIntensity = Integer.parseInt(required(config, "maxIntensity"));
        final Intensities intensities = new Intensities(minIntensity, baseIntensity, maxIntensity);

        var endpoint = new EventEndpoint(new EventParser(json, intensities, new MinecraftHandler(), new OsuHandler()), backend);
        Javalin.create(server -> {
            server.router.ignoreTrailingSlashes = false;
            server.routes.before("/events", ctx -> {
                if (!authorization.equals(ctx.header("Authorization"))) throw new UnauthorizedResponse();
                if (!ctx.req().getMethod().equals("POST")) {
                    ctx.header("Allow", "POST");
                    throw new MethodNotAllowedResponse();
                }
            });
            server.routes.post("/events", endpoint::handle);
            server.events.serverStopped(backend::close);
        }).start(host, port);
    }

    private static String required(Properties config, String key) {
        String value = config.getProperty(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + key);
        return value;
    }
}
