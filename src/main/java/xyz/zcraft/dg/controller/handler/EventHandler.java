package xyz.zcraft.dg.controller.handler;

import tools.jackson.databind.JsonNode;
import xyz.zcraft.dg.controller.data.Intensities;
import xyz.zcraft.dg.controller.data.Operation;

import java.util.List;

public interface EventHandler {
    String source();

    List<Operation> handle(String eventType, JsonNode data, Intensities intensities, String targetChannel);
}
