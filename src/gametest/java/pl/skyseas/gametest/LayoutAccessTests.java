package pl.skyseas.gametest;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import pl.skyseas.SkySeas;
import pl.skyseas.command.StagedChunkGen;
import pl.skyseas.density.LayoutAccess;

@GameTestHolder(SkySeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LayoutAccessTests {
    private LayoutAccessTests() {
    }

    @GameTest(template = "empty")
    public static void layoutLookupIsRemembered(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        NoiseGeneratorSettings overworld = registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
        RandomState vanilla = RandomState.create(overworld, registries.lookupOrThrow(Registries.NOISE), 1L);
        int before = LayoutAccess.lookups();
        helper.assertTrue(LayoutAccess.get(vanilla) == null, "vanilla overworld has no Sky Seas layout");
        helper.assertTrue(LayoutAccess.seabed(vanilla) == null && LayoutAccess.zone(vanilla) == null, "vanilla overworld has no Sky Seas functions");
        helper.assertTrue(LayoutAccess.lookups() == before + 1, "one router lookup for a new RandomState, got " + (LayoutAccess.lookups() - before));

        RandomState skySeas = StagedChunkGen.create(helper.getLevel(), StagedChunkGen.SKY_SEAS, 1L).randomState();
        helper.assertTrue(LayoutAccess.get(skySeas) != null && LayoutAccess.seabed(skySeas) != null && LayoutAccess.zone(skySeas) != null,
                "Sky Seas world has its layout and functions");
        int after = LayoutAccess.lookups();
        for (int i = 0; i < 4; i++) {
            LayoutAccess.get(vanilla);
            LayoutAccess.get(skySeas);
        }
        helper.assertTrue(LayoutAccess.lookups() == after, "repeated calls do not look up again, got " + (LayoutAccess.lookups() - after));
        helper.succeed();
    }
}
