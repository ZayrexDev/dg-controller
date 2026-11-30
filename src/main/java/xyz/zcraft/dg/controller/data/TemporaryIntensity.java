package xyz.zcraft.dg.controller.data;

public record TemporaryIntensity(int intensity, int duration, String channel) implements OperationData {
}
