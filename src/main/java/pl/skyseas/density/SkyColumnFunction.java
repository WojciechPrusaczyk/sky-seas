package pl.skyseas.density;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import pl.skyseas.layout.Layout;

public record SkyColumnFunction(Kind kind, DensityFunction root, Layout layout) implements DensityFunction {

    public enum Kind {
        EDGE("sky_edge", Layout.EDGE, Layout.NO_EDGE, 2000.0),
        TOP("sky_top", Layout.TOP, Layout.NO_TOP, 320.0),
        BOTTOM("sky_bottom", Layout.BOTTOM, 0.0, Layout.NO_BOTTOM),
        DETAIL("sky_detail", Layout.DETAIL, 0.0, 1.0),
        SPIRE_FLOOR("sky_spire_floor", -1, -64.0, Layout.NO_SPIRE),
        DETAIL_CEILING("sky_detail_ceiling", -2, Layout.NO_TOP, 400.0),
        CLIMATE_TYPE("sky_climate_type", -10 - Layout.CLIMATE_TYPE, Layout.NO_CLIMATE, 20.0),
        CLIMATE_BOTTOM("sky_climate_bottom", -10 - Layout.CLIMATE_BOTTOM, -64.0, Layout.NO_BOTTOM),
        CLIMATE_TOP("sky_climate_top", -10 - Layout.CLIMATE_TOP, Layout.NO_TOP, 400.0),
        CLIMATE_TEMPERATURE("sky_climate_temperature", -10 - Layout.CLIMATE_TEMPERATURE, Layout.NO_CLIMATE, 2.0),
        CLIMATE_VEGETATION("sky_climate_vegetation", -10 - Layout.CLIMATE_VEGETATION, Layout.NO_CLIMATE, 2.0),
        CLIMATE_EROSION("sky_climate_erosion", -10 - Layout.CLIMATE_EROSION, Layout.NO_CLIMATE, 2.0),
        CLIMATE_MOUNTAIN("sky_climate_mountain", -10 - Layout.CLIMATE_MOUNTAIN, 0.0, 400.0),
        CLIMATE_TYPE_BELOW("sky_climate_type_below", -10 - (Layout.CLIMATE_TYPE | Layout.CLIMATE_BELOW), Layout.NO_CLIMATE, 20.0),
        CLIMATE_TEMPERATURE_BELOW("sky_climate_temperature_below", -10 - (Layout.CLIMATE_TEMPERATURE | Layout.CLIMATE_BELOW), Layout.NO_CLIMATE, 2.0),
        CLIMATE_VEGETATION_BELOW("sky_climate_vegetation_below", -10 - (Layout.CLIMATE_VEGETATION | Layout.CLIMATE_BELOW), Layout.NO_CLIMATE, 2.0),
        CLIMATE_EROSION_BELOW("sky_climate_erosion_below", -10 - (Layout.CLIMATE_EROSION | Layout.CLIMATE_BELOW), Layout.NO_CLIMATE, 2.0),
        CLIMATE_MOUNTAIN_BELOW("sky_climate_mountain_below", -10 - (Layout.CLIMATE_MOUNTAIN | Layout.CLIMATE_BELOW), 0.0, 400.0),
        CLIMATE_SPLIT("sky_climate_split", -10 - Layout.CLIMATE_SPLIT, -64.0, Layout.NO_BOTTOM),
        CLIMATE_LOWER_TOP("sky_climate_lower_top", -10 - Layout.CLIMATE_LOWER_TOP, Layout.NO_TOP, 400.0),
        WARM_BIAS("warm_bias", -3, 0.0, 1.0);

        public final String id;
        final int column;
        final double min;
        final double max;
        public final MapCodec<SkyColumnFunction> dataCodec;
        final KeyDispatchDataCodec<SkyColumnFunction> codec;

        Kind(String id, int column, double min, double max) {
            this.id = id;
            this.column = column;
            this.min = min;
            this.max = max;
            this.dataCodec = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("root")
                    .xmap(r -> SkyColumnFunction.of(this, r), SkyColumnFunction::root);
            this.codec = KeyDispatchDataCodec.of(dataCodec);
        }
    }

    // Outside a NoiseChunk flat_cache is inert; uncached biome sampling asks the same column for every climate parameter.
    private static final ThreadLocal<Memo> MEMO = ThreadLocal.withInitial(Memo::new);

    private static final class Memo {
        final Layout[] layout = new Layout[Kind.values().length];
        final int[] x = new int[Kind.values().length];
        final int[] z = new int[Kind.values().length];
        final double[] value = new double[Kind.values().length];
    }

    static SkyColumnFunction of(Kind kind, DensityFunction root) {
        return new SkyColumnFunction(kind, root, LayoutRootFunction.layoutOf(root));
    }

    @Override
    public double compute(FunctionContext ctx) {
        if (layout == null) {
            return switch (kind) {
                case EDGE -> Layout.NO_EDGE;
                case BOTTOM -> Layout.NO_BOTTOM;
                case TOP -> Layout.NO_TOP;
                case DETAIL -> 0.0;
                case SPIRE_FLOOR -> Layout.NO_SPIRE;
                case DETAIL_CEILING, CLIMATE_TOP, CLIMATE_LOWER_TOP -> Layout.NO_TOP;
                case CLIMATE_BOTTOM, CLIMATE_SPLIT -> Layout.NO_BOTTOM;
                case CLIMATE_MOUNTAIN, CLIMATE_MOUNTAIN_BELOW, WARM_BIAS -> 0.0;
                case CLIMATE_TYPE, CLIMATE_TEMPERATURE, CLIMATE_VEGETATION, CLIMATE_EROSION, CLIMATE_TYPE_BELOW,
                        CLIMATE_TEMPERATURE_BELOW, CLIMATE_VEGETATION_BELOW, CLIMATE_EROSION_BELOW -> Layout.NO_CLIMATE;
            };
        }
        int x = ctx.blockX();
        int z = ctx.blockZ();
        Memo m = MEMO.get();
        int k = kind.ordinal();
        if (m.layout[k] == layout && m.x[k] == x && m.z[k] == z) {
            return m.value[k];
        }
        double v = sample(x, z);
        m.layout[k] = layout;
        m.x[k] = x;
        m.z[k] = z;
        m.value[k] = v;
        return v;
    }

    private double sample(int x, int z) {
        if (kind == Kind.WARM_BIAS) {
            return layout.warmBias(x, z);
        }
        if (kind.column <= -10) {
            return layout.climateColumn(x, z, -10 - kind.column);
        }
        if (kind == Kind.SPIRE_FLOOR) {
            return layout.detailFloor(x, z);
        }
        if (kind == Kind.DETAIL_CEILING) {
            return layout.detailCeiling(x, z);
        }
        return layout.column(x, z, kind.column);
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(of(kind, root.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return kind.min;
    }

    @Override
    public double maxValue() {
        return kind.max;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return kind.codec;
    }
}
