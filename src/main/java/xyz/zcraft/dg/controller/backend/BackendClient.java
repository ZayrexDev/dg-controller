package xyz.zcraft.dg.controller.backend;

import tools.jackson.databind.ObjectMapper;
import xyz.zcraft.dg.controller.data.Operation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class BackendClient {
    private final HttpClient http;
    private final HttpRequest template;
    private final ObjectMapper json;

    public BackendClient(HttpClient http, URI url, String token, ObjectMapper json) {
        this.http = http;
        template = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(7))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json").build();
        this.json = json;
    }

    public HttpResponse<byte[]> send(Operation operation, String traceId, String traceT0) throws IOException, InterruptedException {
        var body = HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(operation));
        var builder = HttpRequest.newBuilder(template, (_, _) -> true).POST(body);
        if (traceId != null) {
            builder.header("X-Trace-Id", traceId);
            if (traceT0 != null) builder.header("X-Trace-T0", traceT0);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
    }
}
