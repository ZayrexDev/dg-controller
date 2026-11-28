package xyz.zcraft.dg.controller.data;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record Pulse(String type, int duration, String channel, List<String> frames) implements OperationData {
    public Pulse {
        if (type == null || type.isBlank()) {
            if (frames == null || frames.isEmpty())
                throw new IllegalArgumentException("Expected preset type or custom frames");
            frames = Waveform.of(frames);
        } else if (frames != null) {
            throw new IllegalArgumentException("Expected either preset type or custom frames");
        }
    }

    public Pulse(String type, int duration) {
        this(type, duration, "A", null);
    }

    public Pulse(String type, int duration, String channel) {
        this(type, duration, channel, null);
    }

    public static Pulse custom(List<String> frames, int duration) {
        return new Pulse(null, duration, "A", frames);
    }

    public static Pulse custom(List<String> frames, int duration, String channel) {
        return new Pulse(null, duration, channel, frames);
    }
}
