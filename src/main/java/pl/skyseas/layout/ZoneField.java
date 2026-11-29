package pl.skyseas.layout;

import pl.skyseas.config.WorldParams;
import pl.skyseas.shape.ShapeMath;

public final class ZoneField {
    private ZoneField() {
    }

    public static double factor(WorldParams p, int x, int z, double jitter) {
        double d = Math.sqrt((double) x * x + (double) z * z);
        return factorAtDistance(p, d + p.zoneJitterAmplitude() * jitter);
    }

    public static double factorAtDistance(WorldParams p, double distance) {
        return ShapeMath.smoothstep(distance / p.zoneMaxRadius());
    }
}
