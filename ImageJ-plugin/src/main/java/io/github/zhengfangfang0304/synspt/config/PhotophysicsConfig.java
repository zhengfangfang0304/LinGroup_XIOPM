package io.github.zhengfangfang0304.synspt.config;

import io.github.zhengfangfang0304.synspt.photophysics.FluorescenceState;

/** Hidden three-state blinking and photobleaching configuration. */
public final class PhotophysicsConfig {

    public static final double DEFAULT_K_OFF_PER_SECOND = 2.0;
    public static final double DEFAULT_K_ON_PER_SECOND = 5.0;
    public static final double DEFAULT_K_BLEACH_PER_SECOND = 0.01;
    public static final FluorescenceState DEFAULT_INITIAL_STATE =
            FluorescenceState.ON;

    private final double kOffPerSecond;
    private final double kOnPerSecond;
    private final double kBleachPerSecond;
    private final FluorescenceState initialState;

    public PhotophysicsConfig(
            double kOffPerSecond,
            double kOnPerSecond,
            double kBleachPerSecond,
            FluorescenceState initialState
    ) {
        requireNonNegativeFinite(kOffPerSecond, "k_off");
        requireNonNegativeFinite(kOnPerSecond, "k_on");
        requireNonNegativeFinite(kBleachPerSecond, "k_bleach");
        if (Double.isInfinite(kOffPerSecond + kBleachPerSecond)) {
            throw new IllegalArgumentException(
                    "The combined ON-state exit rate must be finite."
            );
        }
        if (initialState == null) {
            throw new IllegalArgumentException(
                    "Initial fluorescence state cannot be null."
            );
        }
        this.kOffPerSecond = kOffPerSecond;
        this.kOnPerSecond = kOnPerSecond;
        this.kBleachPerSecond = kBleachPerSecond;
        this.initialState = initialState;
    }

    public static PhotophysicsConfig defaultConfig() {
        return new PhotophysicsConfig(
                DEFAULT_K_OFF_PER_SECOND,
                DEFAULT_K_ON_PER_SECOND,
                DEFAULT_K_BLEACH_PER_SECOND,
                DEFAULT_INITIAL_STATE
        );
    }

    public double getKOffPerSecond() {
        return kOffPerSecond;
    }

    public double getKOnPerSecond() {
        return kOnPerSecond;
    }

    public double getKBleachPerSecond() {
        return kBleachPerSecond;
    }

    public FluorescenceState getInitialState() {
        return initialState;
    }

    private static void requireNonNegativeFinite(double value, String name) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0) {
            throw new IllegalArgumentException(
                    name + " must be finite and non-negative."
            );
        }
    }
}
