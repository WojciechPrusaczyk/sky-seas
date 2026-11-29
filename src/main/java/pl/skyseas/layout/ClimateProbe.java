package pl.skyseas.layout;

// Must not depend on the layout itself.
@FunctionalInterface
public interface ClimateProbe {
    ClimateProbe TEMPERATE = (x, z) -> 0.0;

    double temperature(int x, int z);

    default double vegetation(int x, int z) {
        return 0.0;
    }

    default double erosion(int x, int z) {
        return 0.0;
    }
}
