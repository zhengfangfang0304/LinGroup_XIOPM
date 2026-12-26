package io.github.zhengfangfang0304.synspt.motion;

import io.github.zhengfangfang0304.synspt.motion.parameters.ImmobileParameters;
import io.github.zhengfangfang0304.synspt.motion.parameters.MotionParameters;
import io.github.zhengfangfang0304.synspt.particle.Trajectory;

/** Strictly stationary two-dimensional motion with D=0 and zero MSD. */
public final class ImmobileMotion implements MotionModel {

    private final ImmobileParameters parameters;

    public ImmobileMotion(ImmobileParameters parameters) {
        if (parameters == null) {
            throw new IllegalArgumentException(
                    "Immobile parameters cannot be null."
            );
        }
        this.parameters = parameters;
    }

    @Override
    public MotionType getType() {
        return MotionType.IMMOBILE;
    }

    @Override
    public MotionParameters getParameters() {
        return parameters;
    }

    @Override
    public Trajectory generate(MotionContext context) {
        if (context == null) {
            throw new IllegalArgumentException("Motion context cannot be null.");
        }
        return new Trajectory(
                new double[context.getFrames()],
                new double[context.getFrames()]
        );
    }
}
