package xyz.zcraft.dg.controller.handler;

import com.fasterxml.jackson.databind.JsonNode;
import xyz.zcraft.dg.controller.data.Operation;
import xyz.zcraft.dg.controller.data.Pulse;
import xyz.zcraft.dg.controller.data.TemporaryIntensity;

public class MinecraftHandler implements EventHandler {
    @Override
    public String source() {
        return "minecraft-v1";
    }

    @Override
    public Operation handle(String eventType, JsonNode data) {
        return switch (eventType) {
            case "player_damage_take" -> {
                var value = data.path("damage");
                double damage = value.asDouble();
                if (!value.isNumber() || !Double.isFinite(damage) || damage < 0)
                    throw new IllegalArgumentException("Invalid damage");
                int intensity = (int) Math.min(100, Math.floor(damage) * 10);
                yield new Operation("set_temp_intensity", new TemporaryIntensity(intensity, 3000));
            }
            case "player_death" -> new Operation("send_pulse", new Pulse("BUBBLE", 3000));
            default -> throw new IllegalArgumentException("Unknown event");
        };
    }
}
