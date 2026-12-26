package io.github.zhengfangfang0304.synspt.photophysics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable fluorescence state plan for every particle in one simulation. */
public final class PhotophysicsPlan {

    private final int frameCount;
    private final List<FluorescenceTrace> traces;

    public PhotophysicsPlan(
            int frameCount,
            List<FluorescenceTrace> traces
    ) {
        if (frameCount <= 0) {
            throw new IllegalArgumentException("Frame count must be positive.");
        }
        if (traces == null || traces.isEmpty()) {
            throw new IllegalArgumentException(
                    "Fluorescence traces cannot be null or empty."
            );
        }
        List<FluorescenceTrace> copy =
                new ArrayList<FluorescenceTrace>(traces.size());
        for (int index = 0; index < traces.size(); index++) {
            FluorescenceTrace trace = traces.get(index);
            if (trace == null
                    || trace.getParticleId() != index + 1
                    || trace.length() != frameCount) {
                throw new IllegalArgumentException(
                        "Fluorescence traces must use sequential particle IDs "
                                + "and the configured frame count."
                );
            }
            copy.add(trace);
        }
        this.frameCount = frameCount;
        this.traces = Collections.unmodifiableList(copy);
    }

    public int getFrameCount() {
        return frameCount;
    }

    public int getParticleCount() {
        return traces.size();
    }

    public List<FluorescenceTrace> getTraces() {
        return traces;
    }

    public FluorescenceTrace getTrace(int particleId) {
        if (particleId <= 0 || particleId > traces.size()) {
            throw new IllegalArgumentException(
                    "Particle ID is outside the photophysics plan."
            );
        }
        return traces.get(particleId - 1);
    }

    public FluorescenceState getState(int particleId, int frame) {
        return getTrace(particleId).getState(frame);
    }

    public boolean isEmitting(int particleId, int frame) {
        return getState(particleId, frame).isEmitting();
    }
}
