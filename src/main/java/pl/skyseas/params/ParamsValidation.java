package pl.skyseas.params;

import java.lang.reflect.Array;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.List;
import pl.skyseas.config.WorldParams;

public final class ParamsValidation {
    private ParamsValidation() {
    }

    public static List<String> problems(WorldParams p) {
        List<String> out = new ArrayList<>();
        lengths("", p, WorldParams.DEFAULTS, out);
        if (p.layoutBucketSize() <= 0 || p.layoutRegionSize() <= 0 || p.layoutRegionSize() % p.layoutBucketSize() != 0) {
            out.add("layoutRegionSize (" + p.layoutRegionSize() + ") must be a positive multiple of layoutBucketSize ("
                    + p.layoutBucketSize() + ")");
        }
        double scale = p.skyForms().hallelujahClusterScale();
        if (!(scale > 0.0 && scale <= 1.0)) {
            out.add("skyForms.hallelujahClusterScale must be in (0, 1], got " + scale);
        }
        double spread = p.skyForms().hallelujahBandSpread();
        if (!(spread >= 0.0 && spread <= 1.0)) {
            out.add("skyForms.hallelujahBandSpread must be in [0, 1], got " + spread);
        }
        if (p.layoutCacheRegions() <= 0) {
            out.add("layoutCacheRegions must be positive, got " + p.layoutCacheRegions());
        }
        return out;
    }

    public static WorldParams require(WorldParams p, String source) {
        List<String> problems = problems(p);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("[Sky Seas] invalid parameters in " + source + ": " + String.join("; ", problems));
        }
        return p;
    }

    private static void lengths(String prefix, Record r, Record defaults, List<String> out) {
        for (RecordComponent c : r.getClass().getRecordComponents()) {
            Object v = get(c, r);
            Object d = get(c, defaults);
            String key = prefix + c.getName();
            if (v instanceof Record nested) {
                lengths(key + ".", nested, (Record) d, out);
            } else if (d != null && d.getClass().isArray()) {
                int want = Array.getLength(d);
                int have = v == null ? -1 : Array.getLength(v);
                if (have != want) {
                    out.add(key + " must have " + want + " values, got " + Math.max(have, 0));
                }
            }
        }
    }

    private static Object get(RecordComponent c, Record r) {
        try {
            return c.getAccessor().invoke(r);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
