package xyz.zcraft.dg.controller;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import xyz.zcraft.dg.controller.data.Intensities;
import xyz.zcraft.dg.controller.data.Operation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public final class ControllerClient implements AutoCloseable {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http;
    private final HttpRequest template;
    private final Settings settings;

    public ControllerClient(Path configFile) throws IOException {
        settings = Settings.load(configFile);
        template = HttpRequest.newBuilder(settings.backendUrl()).timeout(Duration.ofSeconds(7))
                .header("Authorization", "Bearer " + settings.backendToken())
                .header("Content-Type", "application/json").build();
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    }

    public String channel() {
        return settings.channel();
    }

    public Intensities intensities() {
        return settings.intensities();
    }

    public Optional<HttpResponse<byte[]>> send(List<Operation> operations) throws IOException, InterruptedException {
        HttpResponse<byte[]> response = null;
        for (var operation : operations) {
            var body = HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(operation));
            var request = HttpRequest.newBuilder(template, (_, _) -> true).POST(body).build();
            response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) break;
        }
        return Optional.ofNullable(response);
    }

    @Override
    public void close() {
        http.close();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Settings(URI backendUrl, String backendToken, String channel, Intensities intensities) {
        Settings {
            if (backendUrl == null || backendUrl.getHost() == null ||
                    !("http".equalsIgnoreCase(backendUrl.getScheme()) || "https".equalsIgnoreCase(backendUrl.getScheme())))
                throw new IllegalArgumentException("Expected an HTTP(S) Backend URL");
            if (backendToken == null || backendToken.isBlank()) throw new IllegalArgumentException("Missing Backend token");
            if (!"A".equals(channel) && !"B".equals(channel)) throw new IllegalArgumentException("Expected channel A or B");
            if (intensities == null) throw new IllegalArgumentException("Missing intensity settings");
        }

        static Settings load(Path path) throws IOException {
            if (!path.toString().endsWith(".properties")) {
                return new ObjectMapper(new YAMLFactory()).enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                        .readValue(path.toFile(), Settings.class);
            }
            var props = new Properties();
            try (var reader = Files.newBufferedReader(path)) {
                props.load(reader);
            }
            var intensities = new Intensities(Integer.parseInt(props.getProperty("intensity.min", "10")),
                    Integer.parseInt(props.getProperty("intensity.base", "15")),
                    Integer.parseInt(props.getProperty("intensity.max", "20")));
            return new Settings(URI.create(props.getProperty("backend.url", "")), props.getProperty("backend.token"),
                    props.getProperty("channel", "A"), intensities);
        }
    }
}
