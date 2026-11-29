package pl.skyseas.shape;

public final class ShapeMath {
    private ShapeMath() {
    }

    public static double clamp(double v, double min, double max) {
        return v < min ? min : (v > max ? max : v);
    }

    // Not Math.hypot: its overflow guard cost 4.7% of pregeneration.
    public static double hypot(double dx, double dz) {
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    public static double smoothstep(double t) {
        double c = clamp(t, 0.0, 1.0);
        return c * c * (3.0 - 2.0 * c);
    }

    public static double smoothstep(double edge0, double edge1, double v) {
        return smoothstep((v - edge0) / (edge1 - edge0));
    }
}
