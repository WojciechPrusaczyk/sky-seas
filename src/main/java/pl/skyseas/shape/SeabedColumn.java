package pl.skyseas.shape;

import pl.skyseas.config.WorldParams;

public final class SeabedColumn {
    private SeabedColumn() {
    }

    public static double density(WorldParams p, double height, int y) {
        return (height - y) / p.seabedDensityScale();
    }

    public static double rockThickness(WorldParams p, double height) {
        return height - p.worldMinY();
    }

    // Matches the bottom slide in oceanic.json.
    private static final double CAVE_FLOOR_Y = -56.0;
    // With less room caves squeeze into flat one-block sheets.
    private static final double CAVE_BAND_MIN = 18.0;
    private static final double CAVE_BAND_FULL = 30.0;

    public static double caveMask(WorldParams p, double height, int y) {
        double roof = height - p.caveRoofThickness();
        double room = ShapeMath.smoothstep(CAVE_BAND_MIN, CAVE_BAND_FULL, roof - CAVE_FLOOR_Y);
        return room * ShapeMath.clamp((roof - y) / p.caveMaskRamp(), 0.0, 1.0);
    }

    public static boolean inRoof(WorldParams p, double seabedDensity) {
        double depth = seabedDensity * p.seabedDensityScale();
        return depth > 0.0 && depth <= p.caveRoofThickness();
    }

    public static double caveCheeseBias(WorldParams p, double height) {
        double t = (p.caveThickRock() - rockThickness(p, height)) / (p.caveThickRock() - p.caveThinRock());
        return p.caveThicknessScale() * p.caveMaxCheeseBias() * ShapeMath.clamp(t, 0.0, 1.0);
    }

    // Without it a dry aquifer cell under the seabed leaves an air pocket above it.
    public static double aquiferFloodFloor(WorldParams p, double height, int y) {
        return 1.0 - 2.0 * caveMask(p, height, y);
    }

    private static final int SEA_LEVEL = 63;

    // Cancels vanilla's flooding of caves under water (Aquifer.computeSurfaceLevel lowers thresholds by 1.1 * d2).
    public static double aquiferDryBias(WorldParams p, double height, int y) {
        if (height + 8.0 >= SEA_LEVEL) {
            return 0.0;
        }
        double d2 = ShapeMath.clamp(1.0 - (height + 8.0 - y) / 64.0, 0.0, 1.0);
        return -1.1 * d2 * caveMask(p, height, y);
    }

    public static double biomeDepth(WorldParams p, double height, int y) {
        return Math.max(0.0, height - y) / p.climateDepthScale();
    }
}
