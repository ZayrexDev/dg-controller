package xyz.zcraft.dg.controller.data;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public final class Waveform {
    private static final int FRAME_BYTES = 8;
    private static final Pattern HEX_FRAME = Pattern.compile("[0-9a-fA-F]{16}");

    private Waveform() {
    }

    public static String frame(int... bytes) {
        if (bytes.length != FRAME_BYTES) throw new IllegalArgumentException("Expected 8 bytes");
        var frame = new StringBuilder(FRAME_BYTES * 2);
        for (int value : bytes) {
            if (value < 0 || value > 255) throw new IllegalArgumentException("Byte out of range");
            frame.append(String.format("%02X", value));
        }
        return frame.toString();
    }

    public static List<String> constant(int value) {
        return List.of(frame(value, value, value, value, value, value, value, value));
    }

    public static List<String> of(String... frames) {
        if (frames == null) throw new IllegalArgumentException("Expected frames");
        return of(Arrays.asList(frames));
    }

    public static List<String> of(List<String> frames) {
        if (frames == null || frames.isEmpty()) throw new IllegalArgumentException("Expected frames");
        for (String frame : frames) {
            if (frame == null || !HEX_FRAME.matcher(frame).matches())
                throw new IllegalArgumentException("Invalid waveform frame");
        }
        return List.copyOf(frames);
    }
}
