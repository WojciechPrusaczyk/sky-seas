package pl.skyseas.params;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import pl.skyseas.SkySeas;
import pl.skyseas.command.StagedChunkGen;
import pl.skyseas.config.WorldParams;

public final class ParamsSnapshot {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ParamsSnapshot() {
    }

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Path file = event.getServer().getWorldPath(LevelResource.ROOT).resolve("skyseas").resolve("params.json");
        WorldParams config = ParamsConfig.params();
        if (!isSkySeas(event.getServer())) {
            WorldParams.setCurrent(config);
            return;
        }
        try {
            WorldParams.setCurrent(resolve(file, config));
        } catch (IOException | RuntimeException e) {
            // No readable snapshot: refuse to start rather than silently change the world.
            throw new IllegalStateException("[Sky Seas] cannot read or write " + file, e);
        }
    }

    private static boolean isSkySeas(MinecraftServer server) {
        for (LevelStem stem : server.registryAccess().registryOrThrow(Registries.LEVEL_STEM)) {
            if (stem.generator() instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().is(StagedChunkGen.SKY_SEAS)) {
                return true;
            }
        }
        return false;
    }

    static WorldParams resolve(Path file, WorldParams config) throws IOException {
        if (Files.exists(file) && !ParamsConfig.ALLOW_PARAM_CHANGE.get()) {
            JsonObject saved = GSON.fromJson(Files.readString(file), JsonObject.class);
            JsonObject savedParams = saved.getAsJsonObject("params");
            // Performance only, not part of the world.
            savedParams.addProperty("layoutCacheRegions", config.layoutCacheRegions());
            SnapshotMerge.Result merged = SnapshotMerge.merge(GSON, savedParams, WorldParams.DEFAULTS);
            for (String note : merged.notes()) {
                SkySeas.LOGGER.warn("[Sky Seas] frozen parameters in {}: {}", file, note);
            }
            WorldParams frozen = ParamsValidation.require(merged.params(), file.toString());
            int version = saved.get("generatorVersion").getAsInt();
            if (version != WorldParams.GENERATOR_VERSION) {
                SkySeas.LOGGER.warn("[Sky Seas] world generated with generatorVersion {}, this mod has {}: new chunks may not match old ones",
                        version, WorldParams.GENERATOR_VERSION);
            }
            if (!GSON.toJsonTree(frozen).equals(GSON.toJsonTree(config))) {
                SkySeas.LOGGER.warn("[Sky Seas] config parameters differ from the world's frozen snapshot {}; using the snapshot"
                        + " (set allowParamChange = true to overwrite it)", file);
            }
            return frozen;
        }
        boolean overwrite = Files.exists(file);
        if (overwrite) {
            SkySeas.LOGGER.warn("[Sky Seas] allowParamChange: overwriting the frozen parameters in {}; allowParamChange is"
                    + " set back to false", file);
        }
        JsonObject out = new JsonObject();
        out.addProperty("modVersion", ModList.get().getModContainerById(SkySeas.MOD_ID)
                .map(m -> m.getModInfo().getVersion().toString()).orElse("?"));
        out.addProperty("generatorVersion", WorldParams.GENERATOR_VERSION);
        out.add("params", GSON.toJsonTree(config));
        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(out));
        if (overwrite) {
            // One-shot: left on, the snapshot would follow every config edit.
            ParamsConfig.ALLOW_PARAM_CHANGE.set(false);
            ParamsConfig.ALLOW_PARAM_CHANGE.save();
        }
        return config;
    }
}
