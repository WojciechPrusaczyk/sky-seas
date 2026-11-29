package pl.skyseas.layout;

import pl.skyseas.shape.ShapeMath;

// Thresholds follow the 1.21.1 OverworldBiomeBuilder.
public final class Climate {
    private static final int SEA_LEVEL = 63;
    private static final double ROCK = 8.0;
    private static final double CONTINENT = 0.5;
    private static final double SKY_FORM = 0.15;
    private static final double CHAIN = 0.0;
    private static final double UNDERGROUND_MIN = 0.1;
    private static final double OCEAN_LAND = -0.05;
    private static final double BEACH_HEIGHT = 4.0;
    private static final double COAST = -0.15;
    private static final double OCEAN = -0.3;
    private static final double DEEP_OCEAN = -0.7;
    private static final double DEEP_WATER = 30.0;
    private static final double MUSHROOM_BELOW = -1.05;
    private static final double MUSHROOM = -1.1;
    private static final double PULL = 0.8;
    private static final double PEAK_EROSION = -0.85;
    // Deep dark: erosion below -0.375 at depth 1.1.
    private static final double SHALLOW_ROCK_DEPTH = 0.3;
    private static final double DEEP_DARK_DEPTH = 0.9;
    private static final double NO_DEEP_DARK_EROSION = -0.3;
    private static final double DEEP_DARK_EROSION = -0.6;
    private static final double COOL_FROM_Y = 220.0;
    private static final double COOL_PER_BLOCK = 0.1 / 40.0;
    private static final double SKY_WARM = 0.1;
    private static final double COLD_FROM = -0.25;
    private static final double COLD_SQUEEZE = 0.6;
    private static final double WARM = 0.7;
    private static final double WARM_MAX_Y = 100.0;

    private Climate() {
    }

    public static boolean inSky(double island, double bottom, int y) {
        return island >= 0.0 && y >= bottom;
    }

    // A biome cell is sampled at its lowest block: count the sky from one cell under the island.
    private static final int BIOME_CELL = 4;

    private static boolean inSkyCell(double island, double bottom, int y) {
        return island >= 0.0 && y >= bottom - BIOME_CELL;
    }

    public static boolean belowSplit(double split, double lower, int y) {
        return lower > Layout.NO_TOP && y < split - BIOME_CELL;
    }

    public static double continents(double island, double bottom, double top, double height, int y, double vanilla) {
        if (inSkyCell(island, bottom, y)) {
            if (y < top - ROCK) {
                return Math.max(vanilla, UNDERGROUND_MIN);
            }
            int t = (int) island;
            return t == RegionLayout.CONTINENT ? CONTINENT : (t == RegionLayout.CHAIN ? CHAIN : SKY_FORM);
        }
        if (y < height - ROCK) {
            return Math.max(vanilla, UNDERGROUND_MIN);
        }
        if (height >= SEA_LEVEL) {
            if (vanilla < MUSHROOM_BELOW) {
                return MUSHROOM;
            }
            return height - SEA_LEVEL < BEACH_HEIGHT ? COAST : OCEAN_LAND;
        }
        return SEA_LEVEL - height > DEEP_WATER ? DEEP_OCEAN : OCEAN;
    }

    // With inland continentalness under rock vanilla picks deep dark already at depth ~0.5.
    public static double erosion(double island, double bottom, double top, double height, int y, double point,
                                 double mountain, double vanilla, double scale) {
        double e = vanilla;
        if (inSkyCell(island, bottom, y)) {
            e = point > Layout.NO_CLIMATE ? ShapeMath.lerp(vanilla, point, PULL)
                    : ShapeMath.lerp(vanilla, PEAK_EROSION, ShapeMath.smoothstep(10.0, 45.0, mountain));
        }
        double d = depth(island, bottom, top, height, y, scale);
        if (d >= DEEP_DARK_DEPTH && height >= SEA_LEVEL && !inSkyCell(island, bottom, y)) {
            return DEEP_DARK_EROSION;
        }
        return d >= SHALLOW_ROCK_DEPTH && d < DEEP_DARK_DEPTH ? Math.max(e, NO_DEEP_DARK_EROSION) : e;
    }

    private static final double CHERRY_FROM = 0.55;
    private static final double CHERRY_MAX_MOUNTAIN = 20.0;
    // The vanilla cherry grove cell.
    public static final double CHERRY_CONTINENTS = 0.5;
    public static final double CHERRY_EROSION = -0.55;
    public static final double CHERRY_TEMPERATURE = -0.1;
    public static final double CHERRY_VEGETATION = -0.5;
    public static final double CHERRY_RIDGES = 0.33;

    public static boolean inCherry(double island, double bottom, double top, int y, double point, double mountain,
            double cherry) {
        return cherry > CHERRY_FROM && inSkyCell(island, bottom, y) && y >= top - ROCK && point <= Layout.NO_CLIMATE
                && mountain < CHERRY_MAX_MOUNTAIN;
    }

    private static final double FROZEN = -0.45;

    // Vanilla temperature bands are thousands of blocks wide: without patches whole seas freeze.
    public static double temperature(double island, double bottom, int y, double point, double warm, double base,
            double patch) {
        if (inSkyCell(island, bottom, y)) {
            if (point > Layout.NO_CLIMATE) {
                return ShapeMath.lerp(base, point, PULL) - Math.max(0.0, y - COOL_FROM_Y) * COOL_PER_BLOCK;
            }
            double t = base + SKY_WARM - Math.max(0.0, y - COOL_FROM_Y) * COOL_PER_BLOCK;
            return t < COLD_FROM ? COLD_FROM + (t - COLD_FROM) * COLD_SQUEEZE : t;
        }
        if (warm > 0.0 && y < WARM_MAX_Y) {
            return ShapeMath.lerp(base, Math.max(base, WARM), warm);
        }
        return base < FROZEN && patch < 0.0 ? FROZEN + 0.01 : base; // -0.45 is the border
    }

    public static double vegetation(double island, double bottom, int y, double point, double base) {
        return inSkyCell(island, bottom, y) && point > Layout.NO_CLIMATE ? ShapeMath.lerp(base, point, PULL) : base;
    }

    private static final double RIDGES_MID = 0.35;
    private static final double RIDGES_PEAK = 2.0 / 3.0;

    // Fixed magnitude: vanilla ridge lines would cut river valleys across islands.
    public static double ridges(double island, double bottom, int y, double mountain, double vanilla) {
        if (!inSkyCell(island, bottom, y)) {
            return vanilla;
        }
        double m = ShapeMath.lerp(RIDGES_MID, RIDGES_PEAK, ShapeMath.smoothstep(10.0, 45.0, mountain));
        return vanilla < 0.0 ? -m : m;
    }

    public static double depth(double island, double bottom, double top, double height, int y, double scale) {
        if (inSkyCell(island, bottom, y)) {
            return y < top ? (top - y) / scale : 0.0;
        }
        return Math.max(0.0, height - y) / scale;
    }
}
