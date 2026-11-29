package pl.skyseas.params;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import pl.skyseas.config.WorldParams;

class SnapshotMergeTest {
    private static final Gson GSON = new Gson();

    @Test
    void missingKeysGetDefaultsAndAreReported() {
        JsonObject saved = GSON.toJsonTree(WorldParams.DEFAULTS).getAsJsonObject();
        saved.remove("seaSpireTopMax");
        saved.getAsJsonObject("skyForms").remove("towerHeightMax");
        saved.addProperty("removedLongAgo", 3);
        saved.addProperty("seaSpireChance", 0.123);

        SnapshotMerge.Result r = SnapshotMerge.merge(GSON, saved, WorldParams.DEFAULTS);

        assertEquals(WorldParams.DEFAULTS.seaSpireTopMax(), r.params().seaSpireTopMax());
        assertEquals(WorldParams.DEFAULTS.skyForms().towerHeightMax(), r.params().skyForms().towerHeightMax());
        assertEquals(0.123, r.params().seaSpireChance(), "saved values win over defaults");
        assertEquals(3, r.notes().size(), r.notes().toString());
        assertTrue(r.notes().stream().anyMatch(n -> n.startsWith("added seaSpireTopMax")), r.notes().toString());
        assertTrue(r.notes().stream().anyMatch(n -> n.startsWith("added skyForms.towerHeightMax")), r.notes().toString());
        assertTrue(r.notes().stream().anyMatch(n -> n.startsWith("ignored removedLongAgo")), r.notes().toString());
    }

    @Test
    void completeSnapshotHasNoNotes() {
        SnapshotMerge.Result r = SnapshotMerge.merge(GSON, GSON.toJsonTree(WorldParams.DEFAULTS), WorldParams.DEFAULTS);
        assertTrue(r.notes().isEmpty(), r.notes().toString());
        assertEquals(GSON.toJsonTree(WorldParams.DEFAULTS), GSON.toJsonTree(r.params()));
    }
}
