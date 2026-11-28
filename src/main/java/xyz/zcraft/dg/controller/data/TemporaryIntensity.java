package xyz.zcraft.dg.controller.data;

public record TemporaryIntensity(int intensity, int duration, String channel) implements OperationData {
    public TemporaryIntensity(int intensity, int duration) {
        this(intensity, duration, "A");
    }
}
