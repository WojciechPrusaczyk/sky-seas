package pl.skyseas.shape;

import pl.skyseas.config.WorldParams;
import pl.skyseas.layout.ZoneField;

public final class SeabedShape {
    private SeabedShape() {
    }

    public static double height(WorldParams p, double zone, double temperature, double relief, double roughness,
                                double dunes, double canyon, double trench) {
        double h = ShapeMath.lerp(p.seabedBaseYNear(), p.seabedBaseYFar(), zone);

        double strength = ShapeMath.lerp(p.seabedReliefMinStrength(), 1.0, ShapeMath.smoothstep(-0.5, 0.5, roughness));
        double sat = p.seabedReliefSaturation();
        h += sat * Math.tanh(relief / sat) * strength * p.seabedReliefAmplitude();
        h += p.seabedDuneAmplitude() * ShapeMath.clamp(dunes, -1.0, 1.0);

        double canyonStrength = canyonStrength(p, temperature);
        if (canyonStrength > 0.0) {
            double profile = ridgeProfile(canyon, p.seabedCanyonWidth());
            h -= ShapeMath.lerp(p.seabedCanyonDepthNear(), p.seabedCanyonDepthFar(), zone) * profile * canyonStrength;
        }

        double trenchStrength = trenchStrength(p, zone, temperature);
        if (trenchStrength > 0.0) {
            double profile = ridgeProfile(trench, p.seabedTrenchWidth());
            h -= (h - p.seabedTrenchMinY()) * profile * trenchStrength;
        }
        return Math.max(h, p.seabedTrenchMinY());
    }

    private static double ridgeProfile(double noise, double width) {
        double ridge = 1.0 - Math.abs(noise) / width;
        return ridge > 0.0 ? ShapeMath.smoothstep(ridge) : 0.0;
    }

    static double canyonStrength(WorldParams p, double temperature) {
        double fade = p.seabedCanyonTemperatureFade();
        return ShapeMath.smoothstep(p.seabedCanyonMinTemperature(), p.seabedCanyonMinTemperature() + fade, temperature)
                * ShapeMath.smoothstep(p.seabedCanyonMaxTemperature(), p.seabedCanyonMaxTemperature() - fade, temperature);
    }

    static double trenchStrength(WorldParams p, double zone, double temperature) {
        double cold = ShapeMath.smoothstep(p.seabedTrenchMaxTemperature(),
                p.seabedTrenchMaxTemperature() - p.seabedTrenchTemperatureFade(), temperature);
        if (cold <= 0.0) {
            return 0.0;
        }
        double start = ZoneField.factorAtDistance(p, p.zoneRadii()[0]);
        double far = ShapeMath.clamp((zone - start) / (1.0 - start), 0.0, 1.0);
        return cold * far;
    }

    public static double minHeight(WorldParams p) {
        return SeabedProvinces.lowest(p);
    }

    public static double maxHeight(WorldParams p) {
        return p.seabedForms().maxY();
    }
}
