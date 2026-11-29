package pl.skyseas.layout;

import pl.skyseas.config.WorldParams;
import pl.skyseas.shape.ContinentShape;
import pl.skyseas.shape.OceanShape;
import pl.skyseas.shape.ShaftShape;
import pl.skyseas.shape.ShapeMath;
import pl.skyseas.shape.SimplexNoise;
import pl.skyseas.shape.SkyFormShape;

public final class Layout {
    public static final int EDGE = ContinentShape.EDGE;
    public static final int TOP = ContinentShape.TOP;
    public static final int BOTTOM = ContinentShape.BOTTOM;
    public static final int MOUNTAIN = ContinentShape.MOUNTAIN;
    public static final int DETAIL = ContinentShape.DETAIL;
    public static final double NO_EDGE = -1000.0;
    public static final double NO_TOP = -1000.0;
    public static final double NO_BOTTOM = 1000.0;
    public static final double NO_SPIRE = 1000.0;
    public static final double DETAIL_SPAN = 96.0;

    private final long seed;
    private final WorldParams params;
    private final LayoutCache cache;

    public Layout(long seed, WorldParams params) {
        this(seed, params, ClimateProbe.TEMPERATE);
    }

    public Layout(long seed, WorldParams params, ClimateProbe climate) {
        this.seed = seed;
        this.params = params;
        this.cache = new LayoutCache(seed, params, climate);
    }

    public Layout detached() {
        return new Layout(seed, params, cache.climate());
    }

    public long seed() {
        return seed;
    }

    public WorldParams params() {
        return params;
    }

    public LayoutCache cache() {
        return cache;
    }

    public long detailSeed() {
        return Hash.hash(seed, 0x3D);
    }

    public long seabedSeed() {
        return Hash.hash(seed, 0x5EABEDL);
    }

    public RegionLayout region(int rx, int rz) {
        return cache.get(rx, rz);
    }

    public RegionLayout regionAt(int x, int z) {
        int size = params.layoutRegionSize();
        return cache.get(Math.floorDiv(x, size), Math.floorDiv(z, size));
    }

    public int nearestIsland(RegionLayout r, int x, int z) {
        int b = r.bucket(x, z);
        int best = -1;
        double bestEdge = NO_EDGE;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            if ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0) {
                continue;
            }
            double e = edge(r, i, x, z);
            if (e > bestEdge) {
                bestEdge = e;
                best = i;
            }
        }
        return best;
    }

    public double edge(RegionLayout r, int i, double x, double z) {
        return switch (r.type[i]) {
            case RegionLayout.CONTINENT -> ContinentShape.edge(params, r.params, r.paramOffset[i], r.shapeSeed[i], x, z);
            case RegionLayout.SKY_BRIDGE -> NO_EDGE;
            default -> SkyFormShape.edge(r.params, r.paramOffset[i], r.shapeSeed[i], x, z);
        };
    }

    public int islandAt(RegionLayout r, int x, int z) {
        int i = nearestIsland(r, x, z);
        return i >= 0 && edge(r, i, x, z) > 0.0 ? i : -1;
    }

    public double column(int x, int z, int kind) {
        RegionLayout r = regionAt(x, z);
        int i = nearestIsland(r, x, z);
        if (i < 0) {
            return switch (kind) {
                case EDGE -> NO_EDGE;
                case TOP -> NO_TOP;
                case BOTTOM -> NO_BOTTOM;
                default -> 0.0;
            };
        }
        if (r.type[i] != RegionLayout.CONTINENT) {
            return SkyFormShape.column(r.params, r.paramOffset[i], r.shapeSeed[i], x, z, kind);
        }
        return ContinentShape.column(params, r.params, r.paramOffset[i], r.shapeSeed[i], x, z, kind);
    }

    private static int spire0(RegionLayout r, int i) {
        return r.paramOffset[i] + (r.type[i] == RegionLayout.CONTINENT ? ContinentShape.SPIRE0 : SkyFormShape.SPIRE0);
    }

    private static int spireCount(RegionLayout r, int i) {
        if (r.type[i] == RegionLayout.SKY_BRIDGE) {
            return 0;
        }
        int off = r.paramOffset[i];
        return (int) r.params[off + (r.type[i] == RegionLayout.CONTINENT ? ContinentShape.SPIRE_COUNT : SkyFormShape.SPIRE_COUNT)];
    }

    // flat_cache samples one corner per 4x4 cell, so this covers the whole cell.
    public double detailFloor(int x, int z) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        double floor = NO_SPIRE;
        double reach = ContinentShape.SPIRE_REACH + 6.0;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            int off = r.paramOffset[i];
            int o0 = spire0(r, i);
            for (int s = 0, n = spireCount(r, i); s < n; s++) {
                int o = o0 + ContinentShape.SPIRE_STRIDE * s;
                double dx = x - r.params[o];
                double dz = z - r.params[o + 1];
                if (dx * dx + dz * dz < reach * reach) {
                    floor = Math.min(floor, r.params[o + 2] - r.params[o + 3]);
                }
            }
            byte t = r.type[i];
            if (t == RegionLayout.CONTINENT) {
                floor = ContinentShape.bridgeFloor(params, r.params, off, r.shapeSeed[i], x, z, floor);
            } else if (t == RegionLayout.SKY_BRIDGE) {
                if (SkyFormShape.bridgeNear(r.params, off, x + 2.0, z + 2.0, 6.0)) {
                    floor = Math.min(floor, SkyFormShape.bridgeMinY(r.params, off));
                }
            } else if ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0 && near(r, i, x + 2.0, z + 2.0, 6.0)) {
                floor = Math.min(floor, SkyFormShape.bodyBottom(r.params, off));
            }
        }
        return floor;
    }

    public double detailCeiling(int x, int z) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        double ceiling = NO_TOP;
        double reach = ContinentShape.SPIRE_REACH + 6.0;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            int off = r.paramOffset[i];
            int o0 = spire0(r, i);
            for (int s = 0, n = spireCount(r, i); s < n; s++) {
                int o = o0 + ContinentShape.SPIRE_STRIDE * s;
                double dx = x - r.params[o];
                double dz = z - r.params[o + 1];
                if (dx * dx + dz * dz < reach * reach) {
                    ceiling = Math.max(ceiling, r.params[o + 2] + 2.0);
                }
            }
            byte t = r.type[i];
            if (t == RegionLayout.CONTINENT) {
                double floor = ContinentShape.bridgeFloor(params, r.params, off, r.shapeSeed[i], x, z, NO_SPIRE);
                if (floor < NO_SPIRE) {
                    ceiling = Math.max(ceiling, floor + DETAIL_SPAN);
                }
            } else if (t == RegionLayout.SKY_BRIDGE) {
                if (SkyFormShape.bridgeNear(r.params, off, x + 2.0, z + 2.0, 6.0)) {
                    ceiling = Math.max(ceiling, r.maxY[i]);
                }
            } else if ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0 && near(r, i, x + 2.0, z + 2.0, 6.0)) {
                ceiling = Math.max(ceiling, r.maxY[i]);
            }
        }
        return ceiling;
    }

    public static final int CLIMATE_TYPE = 0;
    public static final int CLIMATE_BOTTOM = 1;
    public static final int CLIMATE_TOP = 2;
    public static final int CLIMATE_TEMPERATURE = 3;
    public static final int CLIMATE_VEGETATION = 4;
    public static final int CLIMATE_EROSION = 5;
    public static final int CLIMATE_MOUNTAIN = 6;
    public static final int CLIMATE_SPLIT = 7;
    public static final int CLIMATE_LOWER_TOP = 8;
    public static final int CLIMATE_BELOW = 16;
    public static final double NO_CLIMATE = -10.0;
    private static final double WARM_INNER = 40.0;
    private static final double WARM_OUTER = 160.0;
    private static final double WARM_RAGGED = 70.0;

    public double climateColumn(int x, int z, int kind) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        if (kind == CLIMATE_SPLIT || kind == CLIMATE_LOWER_TOP) {
            return stackColumn(r, b, x, z, kind);
        }
        double split = NO_BOTTOM;
        if ((kind & CLIMATE_BELOW) != 0) {
            kind &= ~CLIMATE_BELOW;
            split = stackColumn(r, b, x, z, CLIMATE_SPLIT);
            if (split == NO_BOTTOM) {
                return kind == CLIMATE_MOUNTAIN ? 0.0 : NO_CLIMATE;
            }
        }
        boolean below = split != NO_BOTTOM;
        int best = -1;
        double margin = below ? 0.0 : -params.islandReachMargin();
        double bestEdge = margin;
        double bottom = NO_BOTTOM;
        double top = NO_TOP;
        boolean column = false;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            if (r.type[i] == RegionLayout.SKY_BRIDGE) {
                continue;
            }
            double e = edge(r, i, x, z);
            if (e < margin || below && e <= 0.0) {
                continue;
            }
            if (below && ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0 ? detailColumn(r, i, x, z, ContinentShape.TOP)
                    : column(x, z, TOP)) >= split) {
                continue;
            }
            if (e >= bestEdge) {
                bestEdge = e;
                best = i;
            }
            if ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0) {
                bottom = Math.min(bottom, r.minY[i]);
                top = e > 0.0 ? Math.max(top, r.maxY[i]) : top;
            } else {
                column = true; // column() gives the best non-detail item in reach
            }
        }
        if (best < 0) {
            return switch (kind) {
                case CLIMATE_BOTTOM -> NO_BOTTOM;
                case CLIMATE_TOP -> NO_TOP;
                case CLIMATE_MOUNTAIN -> 0.0;
                default -> NO_CLIMATE;
            };
        }
        return switch (kind) {
            case CLIMATE_TYPE -> r.type[best];
            case CLIMATE_BOTTOM -> column ? Math.min(bottom, column(x, z, BOTTOM)) : bottom;
            case CLIMATE_TOP -> column && column(x, z, EDGE) > 0.0 ? Math.max(top, column(x, z, TOP)) : top;
            case CLIMATE_MOUNTAIN -> r.type[best] == RegionLayout.CONTINENT ? column(x, z, MOUNTAIN) : 0.0;
            default -> {
                float c = r.climate[3 * best + kind - CLIMATE_TEMPERATURE];
                yield Float.isNaN(c) ? NO_CLIMATE : c;
            }
        };
    }

    private double stackColumn(RegionLayout r, int b, int x, int z, int kind) {
        double colBottom = NO_BOTTOM;
        double colTop = NO_TOP;
        if (column(x, z, EDGE) > 0.0) {
            colBottom = column(x, z, BOTTOM);
            colTop = column(x, z, TOP);
        }
        // Local values: a per-block form's whole Y range is too coarse here.
        double top = colTop;
        double split = colBottom;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            if ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0 && r.maxY[i] > top && edge(r, i, x, z) > 0.0) {
                double t = detailColumn(r, i, x, z, ContinentShape.TOP);
                if (t > top) {
                    top = t;
                    split = detailColumn(r, i, x, z, ContinentShape.BOTTOM);
                }
            }
        }
        if (top == NO_TOP) {
            return kind == CLIMATE_SPLIT ? NO_BOTTOM : NO_TOP;
        }
        if (kind == CLIMATE_SPLIT) {
            return split;
        }
        double lower = colTop < split ? colTop : NO_TOP;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            if ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0 && r.minY[i] < split && edge(r, i, x, z) > 0.0) {
                double t = detailColumn(r, i, x, z, ContinentShape.TOP);
                if (t < split && t > lower) {
                    lower = t;
                }
            }
        }
        return lower;
    }

    private static double detailColumn(RegionLayout r, int i, int x, int z, int kind) {
        return SkyFormShape.column(r.params, r.paramOffset[i], r.shapeSeed[i], x, z, kind);
    }

    private volatile double[] warmSpot;

    public double warmBias(int x, int z) {
        double[] w = warmSpot;
        if (w == null) {
            w = findWarmSpot();
            warmSpot = w;
        }
        if (w.length == 0) {
            return 0.0;
        }
        double dx = x - w[0];
        double dz = z - w[1];
        if (dx * dx + dz * dz > (w[2] + WARM_OUTER + WARM_RAGGED) * (w[2] + WARM_OUTER + WARM_RAGGED)) {
            return 0.0;
        }
        // Ragged edge: warm ocean has its own water colour.
        double d = Math.sqrt(dx * dx + dz * dz) - w[2]
                + WARM_RAGGED * SimplexNoise.noise2(seed + 0x3A2L, x / 90.0, z / 90.0);
        return 1.0 - ShapeMath.smoothstep(WARM_INNER, WARM_OUTER, d);
    }

    private double[] findWarmSpot() {
        int size = params.layoutRegionSize();
        int r0 = Math.floorDiv(-1200, size);
        int r1 = Math.floorDiv(1200, size);
        for (int rx = r0; rx <= r1; rx++) {
            for (int rz = r0; rz <= r1; rz++) {
                RegionLayout r = region(rx, rz);
                for (int i = 0; i < r.count; i++) {
                    if (r.type[i] == RegionLayout.OCEAN_ISLAND && (r.flags[i] & RegionLayout.FLAG_GUARANTEED) != 0) {
                        return new double[]{r.cx[i], r.cz[i], r.radius[i]};
                    }
                }
            }
        }
        return new double[0];
    }

    private static boolean near(RegionLayout r, int i, double x, double z, double margin) {
        double dx = x - r.cx[i];
        double dz = z - r.cz[i];
        double d = r.radius[i] + margin;
        return dx * dx + dz * dz < d * d;
    }

    public double detailDensity(int x, int y, int z) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        double best = -100.0;
        double reach = ContinentShape.SPIRE_REACH;
        long noiseSeed = detailSeed() + 7;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            if (y < r.minY[i] || y > r.maxY[i]) {
                continue;
            }
            int off = r.paramOffset[i];
            int o0 = spire0(r, i);
            for (int s = 0, n = spireCount(r, i); s < n; s++) {
                int o = o0 + ContinentShape.SPIRE_STRIDE * s;
                double dx = x - r.params[o];
                double dz = z - r.params[o + 1];
                if (dx * dx + dz * dz < reach * reach) {
                    best = Math.max(best, ContinentShape.spireDensity(r.params, o, noiseSeed, x, y, z));
                }
            }
            byte t = r.type[i];
            if (t == RegionLayout.CONTINENT) {
                best = Math.max(best, ContinentShape.bridgeDensity(params, r.params, off, r.shapeSeed[i], x, y, z));
            } else if ((r.flags[i] & RegionLayout.FLAG_DETAIL) != 0 && near(r, i, x, z, 2.0)) {
                best = Math.max(best, t == RegionLayout.SKY_BRIDGE ? SkyFormShape.bridgeDensity(r.params, off, x, y, z)
                        : SkyFormShape.density(r.params, off, r.shapeSeed[i], x, y, z));
            }
        }
        return best;
    }

    public boolean skyVisible(int x, int z, double near, double far) {
        int size = params.layoutRegionSize();
        int rx0 = Math.floorDiv(x, size);
        int rz0 = Math.floorDiv(z, size);
        int span = (int) Math.ceil(far / size);
        int countNear = 0;
        int countFar = 0;
        for (int rx = rx0 - span; rx <= rx0 + span; rx++) {
            for (int rz = rz0 - span; rz <= rz0 + span; rz++) {
                RegionLayout r = region(rx, rz);
                for (int i = 0; i < r.count; i++) {
                    if (RegionLayout.isOcean(r.type[i]) || r.type[i] == RegionLayout.SKY_BRIDGE || !r.owns(i, size)
                            || ShapeMath.hypot(r.cx[i] - x, r.cz[i] - z) - r.radius[i] > far) {
                        continue;
                    }
                    double e = edge(r, i, x, z);
                    if (e > -far) {
                        countFar++;
                        if (e > -near) {
                            countNear++;
                        }
                        if (countNear >= 1 && countFar >= 3) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public double oceanHeight(int x, int z, double base) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        double h = base;
        for (int k = r.oceanStart(b), end = r.oceanEnd(b); k < end; k++) {
            int i = r.oceanItem(k);
            if (r.type[i] == RegionLayout.SHAFT) {
                continue;
            }
            double f = OceanShape.height(r.type[i] - RegionLayout.OCEAN_ISLAND, r.params, r.paramOffset[i],
                    r.shapeSeed[i], x, z, base);
            if (f > h) {
                h = f;
            }
        }
        return h;
    }

    // flat_cache gives a block its quart corner's value, up to 3 blocks away per axis.
    private static final double FLAT_CACHE_REACH = 3.0 * Math.sqrt(2.0);

    // Only a gate: a wider margin costs time, never blocks.
    public double shaftNear(int x, int z) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        for (int k = r.oceanStart(b), end = r.oceanEnd(b); k < end; k++) {
            int i = r.oceanItem(k);
            if (r.type[i] == RegionLayout.SHAFT) {
                double dx = x - r.cx[i];
                double dz = z - r.cz[i];
                double d = r.radius[i] + 1.0 + FLAT_CACHE_REACH;
                if (dx * dx + dz * dz < d * d) {
                    return 1.0;
                }
            }
        }
        return 0.0;
    }

    public double shaftDensity(int x, int y, int z) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        double best = ShaftShape.NONE;
        for (int k = r.oceanStart(b), end = r.oceanEnd(b); k < end; k++) {
            int i = r.oceanItem(k);
            if (r.type[i] == RegionLayout.SHAFT && y >= r.minY[i] && y <= r.maxY[i]) {
                best = Math.min(best, ShaftShape.density(r.params, r.paramOffset[i], r.shapeSeed[i], x, y, z));
            }
        }
        return best;
    }

    public double shaftFlood(int x, int y, int z, double input) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        for (int k = r.oceanStart(b), end = r.oceanEnd(b); k < end; k++) {
            int i = r.oceanItem(k);
            if (r.type[i] == RegionLayout.SHAFT && ShaftShape.inside(r.params, r.paramOffset[i], x, y, z)) {
                return ShaftShape.cenote(r.params, r.paramOffset[i]) ? -1.0 : 1.0;
            }
        }
        return input;
    }

    public double caveTop(int x, int z, double height) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        for (int k = r.oceanStart(b), end = r.oceanEnd(b); k < end; k++) {
            int i = r.oceanItem(k);
            if (r.type[i] == RegionLayout.SEA_SPIRE && OceanShape.insideSpire(r.params, r.paramOffset[i], x, z)) {
                return params.worldMinY();
            }
        }
        return height;
    }

    public int continentsInChunk(int x0, int z0, int[] out) {
        RegionLayout r = regionAt(x0, z0);
        int b = r.bucket(x0 + 8, z0 + 8);
        int n = 0;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end && n < out.length; k++) {
            int i = r.skyItem(k);
            if (r.type[i] == RegionLayout.CONTINENT) {
                out[n++] = r.paramOffset[i];
            }
        }
        return n;
    }

    public static final int SPIRE_X = 0;
    public static final int SPIRE_Z = 1;
    public static final int SPIRE_TOP = 2;
    public static final int SPIRE_LENGTH = 3;
    public static final int SPIRE_RADIUS = 4;
    public static final int SPIRE_FIELDS = 5;

    public int spiresInChunk(int x0, int z0, double[] out) {
        RegionLayout r = regionAt(x0, z0);
        int b = r.bucket(x0 + 8, z0 + 8);
        int n = 0;
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            int o0 = spire0(r, i);
            for (int s = 0, c = spireCount(r, i); s < c && (n + 1) * SPIRE_FIELDS <= out.length; s++) {
                int o = o0 + ContinentShape.SPIRE_STRIDE * s;
                double x = r.params[o];
                double z = r.params[o + 1];
                if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16) {
                    continue;
                }
                System.arraycopy(r.params, o, out, n * SPIRE_FIELDS, SPIRE_FIELDS);
                n++;
            }
        }
        return n;
    }

    public double volcanoHeat(int x, int z) {
        RegionLayout r = regionAt(x, z);
        int b = r.bucket(x, z);
        double best = -1.0;
        for (int k = r.oceanStart(b), end = r.oceanEnd(b); k < end; k++) {
            int i = r.oceanItem(k);
            if (r.type[i] != RegionLayout.VOLCANO) {
                continue;
            }
            int off = r.paramOffset[i];
            double d = ShapeMath.hypot(x - r.params[off + OceanShape.CX], z - r.params[off + OceanShape.CZ]);
            double radius = r.params[off + OceanShape.RADIUS];
            if (d >= radius) {
                continue;
            }
            double crater = r.params[off + OceanShape.CRATER_RADIUS];
            double rim = 1.0 - Math.abs(d - crater) / (0.3 * crater + 3.0);
            double floor = d < 0.6 * crater ? 0.7 : 0.0;
            best = Math.max(best, ShapeMath.clamp(Math.max(rim, floor), 0.0, 1.0));
        }
        return best;
    }

    public int oceanAt(RegionLayout r, int x, int z, double base) {
        int b = r.bucket(x, z);
        int best = -1;
        double h = base;
        for (int k = r.oceanStart(b), end = r.oceanEnd(b); k < end; k++) {
            int i = r.oceanItem(k);
            if (r.type[i] == RegionLayout.SHAFT) {
                continue;
            }
            double f = OceanShape.height(r.type[i] - RegionLayout.OCEAN_ISLAND, r.params, r.paramOffset[i],
                    r.shapeSeed[i], x, z, base);
            if (f > h) {
                h = f;
                best = i;
            }
        }
        return best;
    }
}
