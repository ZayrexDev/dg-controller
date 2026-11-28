package xyz.zcraft.dg.controller.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import xyz.zcraft.dg.controller.data.Operation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class BackendClient implements AutoCloseable {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final HttpRequest template;
    private final ObjectMapper json;

    public BackendClient(URI url, String token, ObjectMapper json) {
        template = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(7))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json").build();
        this.json = json;
    }

    public HttpResponse<byte[]> send(Operation operation) throws IOException, InterruptedException {
        var body = HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(operation));
        var request = HttpRequest.newBuilder(template, (name, value) -> true).POST(body).build();
        return http.send(request, HttpResponse.BodyHandlers.ofByteArray());
    }

    @Override
    public void close() {
        http.close();
    }
}
