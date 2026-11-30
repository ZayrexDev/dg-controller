package xyz.zcraft.dg.controller.handler;

import tools.jackson.databind.JsonNode;
import xyz.zcraft.dg.controller.data.*;

import java.util.List;

public class MinecraftHandler implements EventHandler {
    @Override
    public String source() {
        return "minecraft-v1";
    }

    @Override
    public List<Operation> handle(String eventType, JsonNode data, Intensities intensities, String targetChannel) {
        return switch (eventType) {
            case "player_damage_take" -> {
                var value = data.path("damage");
                double damage = value.asDouble();
                if (!value.isNumber() || !Double.isFinite(damage) || damage < 0)
                    throw new IllegalArgumentException("Invalid damage");
                int intensity = (int) Math.clamp(Math.floor(damage) * intensities.base(), intensities.min(), intensities.max());
                yield List.of(
                        new Operation(OperationType.SET_TEMP_INTENSITY, new TemporaryIntensity(intensity, 500, targetChannel)),
                        new Operation(OperationType.SEND_PULSE, new Pulse("BUBBLE", 500, targetChannel))
                );
            }
            case "player_death" ->
                    List.of(new Operation(OperationType.SEND_PULSE, new Pulse("BUBBLE", 3000, targetChannel)));
            default -> throw new IllegalArgumentException("Unknown event");
        };
    }
}
