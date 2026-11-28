package xyz.zcraft.dg.controller.handler;

import com.fasterxml.jackson.databind.JsonNode;
import xyz.zcraft.dg.controller.data.Operation;

public interface EventHandler {
    String source();

    Operation handle(String eventType, JsonNode data);
}
