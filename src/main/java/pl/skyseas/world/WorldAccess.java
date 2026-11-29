package pl.skyseas.world;

import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import pl.skyseas.density.LayoutAccess;
import pl.skyseas.density.SeabedHeightFunction;
import pl.skyseas.layout.Layout;

public final class WorldAccess {
    private WorldAccess() {
    }

    public static RandomState randomState(WorldGenLevel level) {
        return level.getLevel().getChunkSource().randomState();
    }

    public static Layout layout(WorldGenLevel level) {
        return LayoutAccess.get(randomState(level));
    }

    public static SeabedHeightFunction seabed(WorldGenLevel level) {
        return LayoutAccess.seabed(randomState(level));
    }

    public static double zone(WorldGenLevel level, int x, int z) {
        var f = LayoutAccess.zone(randomState(level));
        return f == null ? -1.0 : f.compute(new DensityFunction.SinglePointContext(x, 0, z));
    }

    public static double seabedHeight(SeabedHeightFunction seabed, int x, int z) {
        return seabed.compute(new DensityFunction.SinglePointContext(x, 0, z));
    }

    public static final class Column implements DensityFunction.FunctionContext {
        private int x;
        private int z;

        public Column at(int x, int z) {
            this.x = x;
            this.z = z;
            return this;
        }

        @Override
        public int blockX() {
            return x;
        }

        @Override
        public int blockY() {
            return 0;
        }

        @Override
        public int blockZ() {
            return z;
        }
    }
}
