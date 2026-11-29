package xyz.zcraft.dg.controller.handler;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.zcraft.dg.controller.data.Operation;
import xyz.zcraft.dg.controller.data.OperationType;
import xyz.zcraft.dg.controller.data.Pulse;
import xyz.zcraft.dg.controller.data.TemporaryIntensity;

import java.util.List;

public class OsuHandler implements EventHandler {
    private static final Logger LOG = LoggerFactory.getLogger(OsuHandler.class);

    @Override
    public String source() {
        return "osu-v1";
    }

    @Override
    public List<Operation> handle(String eventType, JsonNode data, int baseIntensity, int maxIntensity) {
        return switch (eventType) {
            case "hit_miss", "combo_break" -> {
                var comboLoss = data.path("comboLoss").asInt(0);
                var maxCombo = data.path("maxCombo").asInt(0);
                var ppLoss = data.path("ppLoss").asDouble(0);
                var maxPp = data.path("maxPp").asDouble(0);
                if (comboLoss <= 0 && ppLoss <= 0) yield List.of();

                int intensity = (int) Math.min(maxIntensity, ((double) comboLoss / maxCombo) * baseIntensity);

                LOG.info("intensity: {}", intensity);

                yield List.of(
                        new Operation(OperationType.SET_TEMP_INTENSITY, new TemporaryIntensity(intensity, 500)),
                        new Operation(OperationType.SEND_PULSE, new Pulse("BUBBLE", 500))
                );
            }
            default -> List.of();
        };
    }
}
