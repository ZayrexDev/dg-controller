package xyz.zcraft.dg.controller.data;

public record Intensities(
        double min,
        double base,
        double max
) {
    public int clamp(double value) {
        return (int) Math.clamp(value, min, max);
    }
}
