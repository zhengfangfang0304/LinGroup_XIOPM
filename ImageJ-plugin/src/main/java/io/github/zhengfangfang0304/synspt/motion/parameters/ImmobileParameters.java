package io.github.zhengfangfang0304.synspt.motion.parameters;

import io.github.zhengfangfang0304.synspt.motion.MotionType;

import java.util.Map;

/** Fixed physical parameters for a strictly immobile particle. */
public final class ImmobileParameters implements MotionParameters {

    public static final double DIFFUSION_UM2_PER_SECOND = 0.0;

    @Override
    public MotionType getMotionType() {
        return MotionType.IMMOBILE;
    }

    public double getDiffusionUm2PerSecond() {
        return DIFFUSION_UM2_PER_SECOND;
    }

    @Override
    public Map<String, String> toMetadata() {
        return ParameterSupport.metadata(
                "D_um2_per_s",
                ParameterSupport.number(DIFFUSION_UM2_PER_SECOND)
        );
    }
}
