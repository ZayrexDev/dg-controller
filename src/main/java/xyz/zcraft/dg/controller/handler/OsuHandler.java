package xyz.zcraft.dg.controller.handler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import xyz.zcraft.dg.controller.data.*;

import java.util.List;

public class OsuHandler implements EventHandler {
    private static final Logger LOG = LoggerFactory.getLogger(OsuHandler.class);

    @Override
    public String source() {
        return "osu-v1";
    }

    @Override
    public List<Operation> handle(String eventType, JsonNode data, Intensities intensities, String targetChannel) {
        return switch (eventType) {
            case "hit_miss", "combo_break" -> {
                var comboLoss = data.path("comboLoss").asInt(0);
                var maxCombo = data.path("maxCombo").asInt(0);
                var ppLoss = data.path("ppLoss").asDouble(0);
                var maxPp = data.path("maxPp").asDouble(0);
                if (comboLoss <= 0 && ppLoss <= 0) yield List.of();

                int intensity = (int) Math.clamp(
                        ((double) comboLoss / maxCombo) * 2 * intensities.base(),
                        intensities.min(), intensities.max()
                );

                LOG.info("intensity: {}", intensity);

                yield List.of(
                        new Operation(OperationType.SET_TEMP_INTENSITY, new TemporaryIntensity(intensity, 500, targetChannel)),
                        new Operation(OperationType.SEND_PULSE, new Pulse(Pulses.EXTRUSTION, 500, targetChannel))
                );
            }
            default -> List.of();
        };
    }
}
