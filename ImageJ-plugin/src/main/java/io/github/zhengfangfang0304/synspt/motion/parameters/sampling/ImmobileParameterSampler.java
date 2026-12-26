package io.github.zhengfangfang0304.synspt.motion.parameters.sampling;

import io.github.zhengfangfang0304.synspt.config.MotionParameterDistributionConfig;
import io.github.zhengfangfang0304.synspt.motion.MotionType;
import io.github.zhengfangfang0304.synspt.motion.parameters.ImmobileParameters;
import io.github.zhengfangfang0304.synspt.motion.parameters.MotionParameters;

import java.util.Random;

/** Supplies the fixed D=0 parameters of an independent immobile particle. */
public final class ImmobileParameterSampler implements MotionParameterSampler {

    @Override
    public MotionType getMotionType() {
        return MotionType.IMMOBILE;
    }

    @Override
    public MotionParameters sample(
            MotionParameterDistributionConfig distributionConfig,
            double frameIntervalSeconds,
            Random random
    ) {
        SamplingSupport.validateInputs(
                distributionConfig,
                frameIntervalSeconds,
                random
        );
        return new ImmobileParameters();
    }
}
