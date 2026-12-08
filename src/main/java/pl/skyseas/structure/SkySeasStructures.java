package pl.skyseas.structure;

import com.mojang.serialization.MapCodec;
import dev.worldgen.lithostitched.api.registry.LithostitchedRegistries;
import dev.worldgen.lithostitched.api.worldgen.placementcondition.PlacementCondition;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.skyseas.SkySeas;

public final class SkySeasStructures {
    private static final DeferredRegister<MapCodec<? extends PlacementCondition>> CONDITIONS =
            DeferredRegister.create(LithostitchedRegistries.PLACEMENT_CONDITION_TYPE, SkySeas.MOD_ID);

    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, SkySeas.MOD_ID);

    static {
        PLACEMENTS.register("sky_island", () -> SkyIslandPlacement.TYPE);
        CONDITIONS.register("island_interior", () -> IslandInterior.CODEC);
        CONDITIONS.register("rock_above", () -> RockAbove.CODEC);
        CONDITIONS.register("flat_seabed", () -> FlatSeabed.CODEC);
    }

    private SkySeasStructures() {
    }

    public static void register(IEventBus modBus) {
        CONDITIONS.register(modBus);
        PLACEMENTS.register(modBus);
    }
}
