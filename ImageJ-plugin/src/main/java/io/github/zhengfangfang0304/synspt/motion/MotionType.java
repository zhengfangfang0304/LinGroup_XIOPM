package io.github.zhengfangfang0304.synspt.motion;

import java.util.EnumSet;

/**
 * User-selectable basic motion models and the composite multi-state model.
 */
public enum MotionType {

    BROWNIAN("Brownian Motion"),
    DIRECTED("Directed Motion"),
    CONFINED("Confined Diffusion"),
    FBM("Fractional Brownian Motion"),
    CTRW("Continuous-Time Random Walk"),
    LEVY_WALK("Lévy Walk"),
    SBM("Scaled Brownian Motion"),
    ATTM("Annealed Transient Time Motion"),
    IMMOBILE("Immobile Motion"),
    MULTI_STATE("Multi-state Motion");

    private static final EnumSet<MotionType> BASE_TYPES = EnumSet.range(
            BROWNIAN,
            IMMOBILE
    );
    private static final EnumSet<MotionType> MULTI_STATE_TYPES = EnumSet.of(
            BROWNIAN,
            DIRECTED,
            CONFINED,
            FBM,
            CTRW,
            LEVY_WALK,
            SBM,
            ATTM
    );
    
    private final String displayName;

    MotionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isComposite() {
        return this == MULTI_STATE;
    }

    public static EnumSet<MotionType> baseTypes() {
        return EnumSet.copyOf(BASE_TYPES);
    }

    /**
     * Returns the explicit set allowed inside a Multi-state trajectory.
     * Immobile and composite models are intentionally excluded.
     */
    public static EnumSet<MotionType> multiStateTypes() {
        return EnumSet.copyOf(MULTI_STATE_TYPES);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
