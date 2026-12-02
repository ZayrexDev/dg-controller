package xyz.zcraft.dg.controller.handler;

import tools.jackson.databind.JsonNode;
import xyz.zcraft.dg.controller.data.*;

import java.util.List;

public class UniversalHandler implements EventHandler{
    @Override
    public String source() {
        return "universal";
    }

    @Override
    public List<Operation> handle(String eventType, JsonNode data, Intensities intensities, String targetChannel) {
        return switch (eventType) {
            case "once" -> {
                final int intensity = intensities.clamp(data.path("intensity").asInt(0));
                yield List.of(
                        new Operation(OperationType.SET_TEMP_INTENSITY, new TemporaryIntensity(intensity, 500, targetChannel)),
                        new Operation(OperationType.SEND_PULSE, new Pulse(Pulses.EXTRUSTION, 500, targetChannel))
                );
            }
            default -> List.of();
        };
    }
}
