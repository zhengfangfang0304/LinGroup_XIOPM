package io.github.zhengfangfang0304.synspt.photophysics;

import io.github.zhengfangfang0304.synspt.config.PhotophysicsConfig;
import io.github.zhengfangfang0304.synspt.config.SimulationConfig;
import io.github.zhengfangfang0304.synspt.particle.ParticleTrack;
import io.github.zhengfangfang0304.synspt.util.SeedDerivation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Simulates independent continuous-time blinking and bleaching trajectories. */
public final class PhotophysicsGenerator {

    public PhotophysicsPlan generate(
            SimulationConfig config,
            List<ParticleTrack> particleTracks
    ) {
        if (config == null || particleTracks == null) {
            throw new IllegalArgumentException(
                    "Simulation config and particle tracks cannot be null."
            );
        }
        if (particleTracks.size() != config.getParticleNumber()) {
            throw new IllegalArgumentException(
                    "Photophysics particle count must match the simulation."
            );
        }
        List<FluorescenceTrace> traces =
                new ArrayList<FluorescenceTrace>(particleTracks.size());
        for (int index = 0; index < particleTracks.size(); index++) {
            ParticleTrack track = particleTracks.get(index);
            int particleId = index + 1;
            if (track == null
                    || track.getParticle().getParticleId() != particleId
                    || track.getTrajectory().length() != config.getFrames()) {
                throw new IllegalArgumentException(
                        "Particle tracks must be sequential and complete."
                );
            }
            traces.add(generateTrace(
                    particleId,
                    config.getFrames(),
                    config.getMicroscopeConfig().getFrameIntervalSeconds(),
                    config.getPhotophysicsConfig(),
                    new Random(SeedDerivation.photophysicsSeed(
                            config.getRandomSeed(),
                            particleId
                    ))
            ));
        }
        return new PhotophysicsPlan(config.getFrames(), traces);
    }

    FluorescenceTrace generateTrace(
            int particleId,
            int frameCount,
            double frameIntervalSeconds,
            PhotophysicsConfig config,
            Random random
    ) {
        if (particleId <= 0 || frameCount <= 0
                || Double.isNaN(frameIntervalSeconds)
                || Double.isInfinite(frameIntervalSeconds)
                || frameIntervalSeconds <= 0.0
                || config == null || random == null) {
            throw new IllegalArgumentException(
                    "Photophysics trace inputs are invalid."
            );
        }

        FluorescenceState[] states = new FluorescenceState[frameCount];
        FluorescenceState state = config.getInitialState();
        double nextTransitionTime = nextTransitionTime(
                0.0,
                state,
                config,
                random
        );
        for (int frame = 0; frame < frameCount; frame++) {
            double sampleTime = frame * frameIntervalSeconds;
            while (nextTransitionTime <= sampleTime) {
                double transitionTime = nextTransitionTime;
                state = transition(state, config, random);
                nextTransitionTime = nextTransitionTime(
                        transitionTime,
                        state,
                        config,
                        random
                );
            }
            // Frame-start approximation: the exposure uses this sampled state
            // for the full frame; partial-frame ON time is not integrated.
            states[frame] = state;
        }
        return new FluorescenceTrace(particleId, states);
    }

    private FluorescenceState transition(
            FluorescenceState state,
            PhotophysicsConfig config,
            Random random
    ) {
        if (state == FluorescenceState.OFF) {
            return FluorescenceState.ON;
        }
        if (state == FluorescenceState.BLEACHED) {
            return FluorescenceState.BLEACHED;
        }
        double totalRate = config.getKOffPerSecond()
                + config.getKBleachPerSecond();
        double offProbability = config.getKOffPerSecond() / totalRate;
        return random.nextDouble() < offProbability
                ? FluorescenceState.OFF
                : FluorescenceState.BLEACHED;
    }

    private double nextTransitionTime(
            double currentTime,
            FluorescenceState state,
            PhotophysicsConfig config,
            Random random
    ) {
        double rate;
        if (state == FluorescenceState.ON) {
            rate = config.getKOffPerSecond()
                    + config.getKBleachPerSecond();
        } else if (state == FluorescenceState.OFF) {
            rate = config.getKOnPerSecond();
        } else {
            return Double.POSITIVE_INFINITY;
        }
        if (rate == 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        double candidate = currentTime + sampleExponential(rate, random);
        return candidate > currentTime ? candidate : Math.nextUp(currentTime);
    }

    private double sampleExponential(double rate, Random random) {
        double uniform;
        do {
            uniform = random.nextDouble();
        } while (uniform == 0.0);
        return -Math.log(uniform) / rate;
    }
}
