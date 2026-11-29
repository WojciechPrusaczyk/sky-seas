package pl.skyseas.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

// Vanilla runs the root through air down to Y 50: an ice pillar under sky islands.
public final class IceSpikeFeature extends net.minecraft.world.level.levelgen.feature.IceSpikeFeature {
    public IceSpikeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    protected void setBlock(LevelWriter writer, BlockPos pos, BlockState state) {
        if (writer instanceof WorldGenLevel level && WorldAccess.layout(level) != null && level.isEmptyBlock(pos)
                && pos.getY() < level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ())) {
            return;
        }
        super.setBlock(writer, pos, state);
    }
}
