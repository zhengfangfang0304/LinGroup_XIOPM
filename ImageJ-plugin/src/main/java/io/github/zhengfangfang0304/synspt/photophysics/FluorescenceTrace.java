package io.github.zhengfangfang0304.synspt.photophysics;

/** Immutable per-frame fluorescence ground truth for one particle. */
public final class FluorescenceTrace {

    private static final FluorescenceState[] STATE_VALUES =
            FluorescenceState.values();

    private final int particleId;
    private final byte[] stateCodes;

    public FluorescenceTrace(
            int particleId,
            FluorescenceState[] states
    ) {
        if (particleId <= 0) {
            throw new IllegalArgumentException("Particle ID must be positive.");
        }
        if (states == null || states.length == 0) {
            throw new IllegalArgumentException(
                    "Fluorescence states cannot be null or empty."
            );
        }
        this.particleId = particleId;
        this.stateCodes = new byte[states.length];
        boolean bleached = false;
        for (int frame = 0; frame < states.length; frame++) {
            FluorescenceState state = states[frame];
            if (state == null) {
                throw new IllegalArgumentException(
                        "Fluorescence states cannot contain null."
                );
            }
            if (bleached && state != FluorescenceState.BLEACHED) {
                throw new IllegalArgumentException(
                        "A bleached fluorescence trace cannot recover."
                );
            }
            stateCodes[frame] = (byte) state.ordinal();
            bleached = bleached || state == FluorescenceState.BLEACHED;
        }
    }

    public int getParticleId() {
        return particleId;
    }

    public int length() {
        return stateCodes.length;
    }

    public FluorescenceState getState(int frame) {
        if (frame < 0 || frame >= stateCodes.length) {
            throw new IndexOutOfBoundsException(
                    "Frame is outside the fluorescence trace."
            );
        }
        return STATE_VALUES[stateCodes[frame]];
    }

    public FluorescenceState[] copyStates() {
        FluorescenceState[] copy = new FluorescenceState[stateCodes.length];
        for (int frame = 0; frame < stateCodes.length; frame++) {
            copy[frame] = getState(frame);
        }
        return copy;
    }
}
