package pl.skyseas.world;

import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import pl.skyseas.density.SeabedHeightFunction;

// OCEAN_FLOOR_WG finds a sky island above instead of the seabed.
public final class SeabedPlacement extends PlacementModifier {
    public static final SeabedPlacement INSTANCE = new SeabedPlacement();
    public static final MapCodec<SeabedPlacement> CODEC = MapCodec.unit(INSTANCE);
    private static final int SEARCH = 8;

    private SeabedPlacement() {
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext ctx, RandomSource random, BlockPos pos) {
        WorldGenLevel level = ctx.getLevel();
        SeabedHeightFunction seabed = WorldAccess.seabed(level);
        int x = pos.getX();
        int z = pos.getZ();
        if (seabed == null) {
            return Stream.empty();
        }
        int y = floor(level, x, z, WorldAccess.seabedHeight(seabed, x, z));
        return y == Integer.MIN_VALUE ? Stream.empty() : Stream.of(new BlockPos(x, y, z));
    }

    public static int floor(WorldGenLevel level, int x, int z, double height) {
        int top = Math.min((int) Math.floor(height) + SEARCH, level.getSeaLevel() - 1);
        int bottom = Math.max((int) Math.floor(height) - SEARCH, level.getMinBuildHeight());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top, z);
        boolean above = level.getBlockState(p).blocksMotion();
        for (int y = top - 1; y >= bottom; y--) {
            p.setY(y);
            boolean solid = level.getBlockState(p).blocksMotion();
            if (solid && !above) {
                return y + 1;
            }
            above = solid;
        }
        return Integer.MIN_VALUE;
    }

    @Override
    public PlacementModifierType<?> type() {
        return SkySeasWorldgen.SEABED.get();
    }
}
