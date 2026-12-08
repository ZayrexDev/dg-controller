package xyz.zcraft.dg.controller.data;

public record Intensities(
        double min,
        double base,
        double max
) {
    public Intensities {
        if (!(0 <= min && min <= base && base <= max && max <= 100))
            throw new IllegalArgumentException("Expected 0 <= intensity.min <= intensity.base <= intensity.max <= 100");
    }

    public int clamp(double value) {
        return (int) Math.clamp(value, min, max);
    }
}
