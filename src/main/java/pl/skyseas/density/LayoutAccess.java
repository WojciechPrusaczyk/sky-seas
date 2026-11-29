package pl.skyseas.density;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.levelgen.RandomState;
import pl.skyseas.layout.Layout;

// Remembered per RandomState, "not Sky Seas" included: the router walk is expensive.
public final class LayoutAccess {
    private record Entry(Layout layout, SeabedHeightFunction seabed, ZoneFactorFunction zone) {
    }

    private static final Entry NONE = new Entry(null, null, null);
    private static final Map<RandomState, Entry> CACHE = new WeakHashMap<>();
    private static volatile Last last;
    static int lookups;

    private record Last(RandomState random, Entry entry) {
    }

    private LayoutAccess() {
    }

    public static Layout get(RandomState random) {
        return entry(random).layout;
    }

    public static ZoneFactorFunction zone(RandomState random) {
        return entry(random).zone;
    }

    public static SeabedHeightFunction seabed(RandomState random) {
        return entry(random).seabed;
    }

    public static synchronized int lookups() {
        return lookups;
    }

    private static Entry entry(RandomState random) {
        Last l = last;
        if (l != null && l.random == random) {
            return l.entry;
        }
        Entry e;
        synchronized (LayoutAccess.class) {
            e = CACHE.get(random);
            if (e == null) {
                lookups++;
                var router = random.router().finalDensity();
                LayoutRootFunction root = RouterLookup.find(router, LayoutRootFunction.class);
                e = root == null ? NONE : new Entry(root.layout(),
                        RouterLookup.find(router, SeabedHeightFunction.class), RouterLookup.find(router, ZoneFactorFunction.class));
                CACHE.put(random, e);
            }
        }
        last = new Last(random, e);
        return e;
    }
}
