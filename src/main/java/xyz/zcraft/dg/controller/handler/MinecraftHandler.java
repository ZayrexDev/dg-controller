package xyz.zcraft.dg.controller.handler;

import com.fasterxml.jackson.databind.JsonNode;
import xyz.zcraft.dg.controller.data.Operation;
import xyz.zcraft.dg.controller.data.OperationType;
import xyz.zcraft.dg.controller.data.Pulse;
import xyz.zcraft.dg.controller.data.TemporaryIntensity;

import java.util.List;

public class MinecraftHandler implements EventHandler {
    @Override
    public String source() {
        return "minecraft-v1";
    }

    @Override
    public List<Operation> handle(String eventType, JsonNode data, int baseIntensity, int maxIntensity) {
        return switch (eventType) {
            case "player_damage_take" -> {
                var value = data.path("damage");
                double damage = value.asDouble();
                if (!value.isNumber() || !Double.isFinite(damage) || damage < 0)
                    throw new IllegalArgumentException("Invalid damage");
                int intensity = (int) Math.min(100, Math.floor(damage) * 10);
                yield List.of(
                        new Operation(OperationType.SET_TEMP_INTENSITY, new TemporaryIntensity(intensity, 500)),
                        new Operation(OperationType.SEND_PULSE, new Pulse("BUBBLE", 500))
                );
            }
            case "player_death" -> List.of(new Operation(OperationType.SEND_PULSE, new Pulse("BUBBLE", 3000)));
            default -> throw new IllegalArgumentException("Unknown event");
        };
    }
}
