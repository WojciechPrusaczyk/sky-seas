package pl.skyseas.density;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import pl.skyseas.config.WorldParams;
import pl.skyseas.layout.Climate;
import pl.skyseas.layout.Layout;

public record ClimateFunction(Kind kind, DensityFunction input, DensityFunction height, DensityFunction island,
                              DensityFunction bottom, DensityFunction top, DensityFunction point,
                              DensityFunction mountain, DensityFunction warm, DensityFunction patch,
                              DensityFunction cherry, DensityFunction split, DensityFunction lower,
                              DensityFunction islandBelow, DensityFunction pointBelow,
                              DensityFunction mountainBelow) implements DensityFunction {

    public enum Kind {
        CONTINENTS("climate_continents", -1.2, 1.0),
        EROSION("climate_erosion", -1.0, 1.0),
        TEMPERATURE("climate_temperature", -2.0, 1.0),
        VEGETATION("climate_vegetation", -1.0, 1.0),
        DEPTH("climate_depth", 0.0, 10.0),
        RIDGES("climate_ridges", -1.0, 1.0);

        public final String id;
        final double min;
        final double max;
        public final MapCodec<ClimateFunction> dataCodec;
        final KeyDispatchDataCodec<ClimateFunction> codec;

        Kind(String id, double min, double max) {
            this.id = id;
            this.min = min;
            this.max = max;
            this.dataCodec = RecordCodecBuilder.mapCodec(i -> i.group(
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(ClimateFunction::input),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("height").forGetter(ClimateFunction::height),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("island").forGetter(ClimateFunction::island),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("bottom").forGetter(ClimateFunction::bottom),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("top").forGetter(ClimateFunction::top),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("point").forGetter(ClimateFunction::point),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("mountain").forGetter(ClimateFunction::mountain),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("warm").forGetter(ClimateFunction::warm),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("patch", DensityFunctions.zero()).forGetter(ClimateFunction::patch),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("cherry", DensityFunctions.zero()).forGetter(ClimateFunction::cherry),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("split", DensityFunctions.constant(Layout.NO_BOTTOM)).forGetter(ClimateFunction::split),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("lower", DensityFunctions.constant(Layout.NO_TOP)).forGetter(ClimateFunction::lower),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("island_below", DensityFunctions.constant(Layout.NO_CLIMATE)).forGetter(ClimateFunction::islandBelow),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("point_below", DensityFunctions.constant(Layout.NO_CLIMATE)).forGetter(ClimateFunction::pointBelow),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("mountain_below", DensityFunctions.zero()).forGetter(ClimateFunction::mountainBelow)
            ).apply(i, (in, h, is, b, t, p, m, w, pa, c, sp, lo, ib, pb, mb) -> new ClimateFunction(this, in, h, is, b, t, p, m, w, pa, c, sp, lo, ib, pb, mb)));
            this.codec = KeyDispatchDataCodec.of(dataCodec);
        }
    }

    @Override
    public double compute(FunctionContext ctx) {
        int y = ctx.blockY();
        double lo = lower.compute(ctx);
        boolean below = Climate.belowSplit(split.compute(ctx), lo, y);
        double is = below ? islandBelow.compute(ctx) : island.compute(ctx);
        double b = bottom.compute(ctx);
        double tp = below ? lo : top.compute(ctx);
        double pt = below ? pointBelow.compute(ctx) : point.compute(ctx);
        double mt = below ? mountainBelow.compute(ctx) : mountain.compute(ctx);
        if (kind != Kind.DEPTH && Climate.inCherry(is, b, tp, y, pt, mt, cherry.compute(ctx))) {
            return switch (kind) {
                case CONTINENTS -> Climate.CHERRY_CONTINENTS;
                case EROSION -> Climate.CHERRY_EROSION;
                case TEMPERATURE -> Climate.CHERRY_TEMPERATURE;
                case VEGETATION -> Climate.CHERRY_VEGETATION;
                default -> Climate.CHERRY_RIDGES; // cherry grove is a plateau variant
            };
        }
        return switch (kind) {
            case CONTINENTS -> Climate.continents(is, b, tp, height.compute(ctx), y, input.compute(ctx));
            case EROSION -> Climate.erosion(is, b, tp, height.compute(ctx), y, pt, mt, input.compute(ctx),
                    WorldParams.current().climateDepthScale());
            case TEMPERATURE -> Climate.temperature(is, b, y, pt, warm.compute(ctx), input.compute(ctx), patch.compute(ctx));
            case VEGETATION -> Climate.vegetation(is, b, y, pt, input.compute(ctx));
            case DEPTH -> Climate.depth(is, b, tp, height.compute(ctx), y, WorldParams.current().climateDepthScale());
            case RIDGES -> Climate.ridges(is, b, y, mt, input.compute(ctx));
        };
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ClimateFunction(kind, input.mapAll(visitor), height.mapAll(visitor), island.mapAll(visitor),
                bottom.mapAll(visitor), top.mapAll(visitor), point.mapAll(visitor), mountain.mapAll(visitor),
                warm.mapAll(visitor), patch.mapAll(visitor), cherry.mapAll(visitor), split.mapAll(visitor), lower.mapAll(visitor),
                islandBelow.mapAll(visitor), pointBelow.mapAll(visitor), mountainBelow.mapAll(visitor)));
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
