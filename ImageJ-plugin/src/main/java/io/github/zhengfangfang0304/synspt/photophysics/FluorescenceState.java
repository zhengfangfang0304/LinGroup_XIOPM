package io.github.zhengfangfang0304.synspt.photophysics;

/** Fluorescence state sampled at the start of one camera exposure. */
public enum FluorescenceState {

    ON(true),
    OFF(false),
    BLEACHED(false);

    private final boolean emitting;

    FluorescenceState(boolean emitting) {
        this.emitting = emitting;
    }

    public boolean isEmitting() {
        return emitting;
    }
}
