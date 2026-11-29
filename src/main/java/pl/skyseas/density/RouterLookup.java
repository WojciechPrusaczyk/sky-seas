package pl.skyseas.density;

import net.minecraft.world.level.levelgen.DensityFunction;

// Walks the router with mapAll (allocates): callers cache the result.
public final class RouterLookup {
    private RouterLookup() {
    }

    public static <T extends DensityFunction> T find(DensityFunction root, Class<T> type) {
        Object[] found = new Object[1];
        root.mapAll(f -> {
            if (found[0] == null && type.isInstance(f)) {
                found[0] = f;
            }
            return f;
        });
        return type.cast(found[0]);
    }
}
