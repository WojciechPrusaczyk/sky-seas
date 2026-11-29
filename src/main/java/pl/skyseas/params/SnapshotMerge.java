package pl.skyseas.params;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import pl.skyseas.config.WorldParams;

// Gson leaves missing record fields at 0 or null: the saved JSON is laid over the defaults.
public final class SnapshotMerge {
    private SnapshotMerge() {
    }

    public record Result(WorldParams params, List<String> notes) {
    }

    public static Result merge(Gson gson, JsonElement saved, WorldParams defaults) {
        JsonObject tree = gson.toJsonTree(defaults).getAsJsonObject();
        List<String> notes = new ArrayList<>();
        overlay(tree, saved.getAsJsonObject(), "", notes);
        return new Result(gson.fromJson(tree, WorldParams.class), notes);
    }

    private static void overlay(JsonObject target, JsonObject saved, String path, List<String> notes) {
        for (Map.Entry<String, JsonElement> e : target.entrySet()) {
            if (!saved.has(e.getKey())) {
                notes.add("added " + path + e.getKey() + " = " + e.getValue() + " (default, not in the snapshot)");
            }
        }
        for (Map.Entry<String, JsonElement> e : saved.entrySet()) {
            String key = e.getKey();
            JsonElement have = target.get(key);
            if (have == null) {
                notes.add("ignored " + path + key + " (unknown to this version)");
            } else if (have.isJsonObject() && e.getValue().isJsonObject()) {
                overlay(have.getAsJsonObject(), e.getValue().getAsJsonObject(), path + key + ".", notes);
            } else {
                target.add(key, e.getValue());
            }
        }
    }
}
