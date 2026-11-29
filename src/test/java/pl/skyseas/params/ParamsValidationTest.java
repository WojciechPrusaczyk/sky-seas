package pl.skyseas.params;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import pl.skyseas.config.WorldParams;

class ParamsValidationTest {
    private static final Gson GSON = new Gson();

    private static WorldParams with(Consumer<JsonObject> edit) {
        JsonObject tree = GSON.toJsonTree(WorldParams.DEFAULTS).getAsJsonObject();
        edit.accept(tree);
        return GSON.fromJson(tree, WorldParams.class);
    }

    @Test
    void defaultsAreValid() {
        assertEquals(List.of(), ParamsValidation.problems(WorldParams.DEFAULTS));
    }

    @Test
    void regionNotWholeBuckets() {
        WorldParams p = with(t -> t.addProperty("layoutRegionSize", WorldParams.DEFAULTS.layoutBucketSize() * 3 + 1));
        List<String> problems = ParamsValidation.problems(p);
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).startsWith("layoutRegionSize"), problems.toString());
    }

    @Test
    void listOfWrongLength() {
        WorldParams p = with(t -> {
            JsonArray a = new JsonArray();
            a.add(1.0);
            a.add(2.0);
            t.add("oceanIslandRadius", a);
            t.add("zoneRadii", new JsonArray());
        });
        List<String> problems = ParamsValidation.problems(p);
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.contains("oceanIslandRadius must have 4 values, got 2"), problems.toString());
        assertTrue(problems.contains("zoneRadii must have 3 values, got 0"), problems.toString());
    }

    @Test
    void nonPositiveCache() {
        WorldParams p = with(t -> t.addProperty("layoutCacheRegions", 0));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ParamsValidation.require(p, "test.toml"));
        assertTrue(e.getMessage().contains("layoutCacheRegions") && e.getMessage().contains("test.toml"), e.getMessage());
    }

    @Test
    void hallelujahScaleAboveOne() {
        WorldParams p = with(t -> t.getAsJsonObject("skyForms").addProperty("hallelujahClusterScale", 1.5));
        assertEquals(List.of("skyForms.hallelujahClusterScale must be in (0, 1], got 1.5"), ParamsValidation.problems(p));
    }
}
