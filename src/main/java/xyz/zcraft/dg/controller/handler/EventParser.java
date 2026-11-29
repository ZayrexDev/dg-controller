package xyz.zcraft.dg.controller.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import xyz.zcraft.dg.controller.data.Operation;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EventParser {
    private final ObjectMapper json;
    private final Map<String, EventHandler> handlers = new HashMap<>();
    private final int baseIntensity;
    private final int maxIntensity;

    public EventParser(ObjectMapper json, int baseIntensity, int maxIntensity, EventHandler... sources) {
        this.json = json;
        this.baseIntensity = baseIntensity;
        this.maxIntensity = maxIntensity;
        for (var handler : sources) {
            if (handlers.putIfAbsent(handler.source(), handler) != null)
                throw new IllegalArgumentException("Duplicate source: " + handler.source());
        }
    }

    public List<Operation> parse(byte[] input) throws IOException {
        var event = json.readValue(input, Event.class);
        if (event == null || event.e() == null || event.e().isBlank() || event.d() == null || !event.d().isObject())
            throw new IllegalArgumentException("Expected event type and data object");
        var handler = handlers.get(event.t());
        if (handler == null) throw new IllegalArgumentException("Unknown source");
        return handler.handle(event.e(), event.d(), baseIntensity, maxIntensity);
    }

    public record Event(String t, String e, JsonNode d) {
    }
}
