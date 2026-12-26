package io.github.zhengfangfang0304.synspt.engine;

import io.github.zhengfangfang0304.synspt.config.SimulationConfig;
import io.github.zhengfangfang0304.synspt.config.PhotophysicsConfig;
import io.github.zhengfangfang0304.synspt.motion.MotionType;
import io.github.zhengfangfang0304.synspt.photophysics.FluorescenceState;
import io.github.zhengfangfang0304.synspt.particle.ParticleTrack;
import io.github.zhengfangfang0304.synspt.motion.StateSegment;

import org.junit.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class DefaultSimulationEngineTest {

    @Test
    public void generatesSceneUsingAllSelectedModelsAsParticleAssignments() {
        SimulationConfig config = allModelsConfig();
        SimulationResult result = new DefaultSimulationEngine().generate(
                config,
                SimulationProgressListener.NONE
        );
        EnumSet<MotionType> realized = EnumSet.noneOf(MotionType.class);
        assertSame(config, result.getPlan().getRequestConfig());
        assertEquals(17, result.getScene().getParticleTracks().size());
        assertEquals(64, result.getScene().getFrameCount());
        assertEquals(10, result.getPlan().getMotionComposition()
                .getComposition().size());
        assertEquals(17, result.getPhotophysicsPlan().getParticleCount());
        assertEquals(64, result.getPhotophysicsPlan().getFrameCount());
        for (ParticleTrack track : result.getScene().getParticleTracks()) {
            realized.add(track.getParticle().getMotionType());
            assertEquals(
                    FluorescenceState.ON,
                    result.getPhotophysicsPlan().getState(
                            track.getParticle().getParticleId(),
                            0
                    )
            );
        }
        assertEquals(EnumSet.allOf(MotionType.class), realized);
    }

    @Test
    public void completeEngineRunIsExactlySeedReproducible() {
        SimulationConfig config = allModelsConfig();
        DefaultSimulationEngine engine = new DefaultSimulationEngine();
        SimulationResult first = engine.generate(
                config,
                SimulationProgressListener.NONE
        );
        SimulationResult second = engine.generate(
                config,
                SimulationProgressListener.NONE
        );

        for (int index = 0;
                index < first.getScene().getParticleTracks().size(); index++) {
            ParticleTrack left = first.getScene().getParticleTracks().get(index);
            ParticleTrack right = second.getScene().getParticleTracks().get(index);
            assertEquals(left.getParticle().getMotionType(),
                    right.getParticle().getMotionType());
            assertSegmentsEqual(
                    left.getParticle().getStateSegments(),
                    right.getParticle().getStateSegments()
            );
            assertArrayEquals(
                    left.getTrajectory().copyXUm(),
                    right.getTrajectory().copyXUm(),
                    0.0
            );
            assertArrayEquals(
                    left.getTrajectory().copyYUm(),
                    right.getTrajectory().copyYUm(),
                    0.0
            );
            assertArrayEquals(
                    first.getPhotophysicsPlan().getTrace(
                            left.getParticle().getParticleId()
                    ).copyStates(),
                    second.getPhotophysicsPlan().getTrace(
                            right.getParticle().getParticleId()
                    ).copyStates()
            );
        }
    }

    @Test
    public void changingPhotophysicsDoesNotChangeTrueTrajectories() {
        SimulationConfig defaultPhotophysics = trajectoryIsolationConfig(
                PhotophysicsConfig.defaultConfig()
        );
        SimulationConfig alwaysOn = trajectoryIsolationConfig(
                new PhotophysicsConfig(
                        0.0,
                        0.0,
                        0.0,
                        FluorescenceState.ON
                )
        );
        DefaultSimulationEngine engine = new DefaultSimulationEngine();
        SimulationResult first = engine.generate(
                defaultPhotophysics,
                SimulationProgressListener.NONE
        );
        SimulationResult second = engine.generate(
                alwaysOn,
                SimulationProgressListener.NONE
        );

        for (int index = 0;
                index < first.getScene().getParticleTracks().size(); index++) {
            assertArrayEquals(
                    first.getScene().getParticleTracks().get(index)
                            .getTrajectory().copyXUm(),
                    second.getScene().getParticleTracks().get(index)
                            .getTrajectory().copyXUm(),
                    0.0
            );
            assertArrayEquals(
                    first.getScene().getParticleTracks().get(index)
                            .getTrajectory().copyYUm(),
                    second.getScene().getParticleTracks().get(index)
                            .getTrajectory().copyYUm(),
                    0.0
            );
        }
    }

    @Test
    public void reportsMonotonicProgressFromZeroToOneHundred() {
        final List<Integer> percentages = new ArrayList<Integer>();
        new DefaultSimulationEngine().generate(
                allModelsConfig(),
                new SimulationProgressListener() {
                    @Override
                    public void onProgress(int percent, String message) {
                        percentages.add(percent);
                        assertTrue(message != null && !message.isEmpty());
                    }
                }
        );

        assertEquals(0, percentages.get(0).intValue());
        assertEquals(100, percentages.get(percentages.size() - 1).intValue());
        for (int index = 1; index < percentages.size(); index++) {
            assertTrue(percentages.get(index) >= percentages.get(index - 1));
        }
    }

    @Test(expected = SimulationCancelledException.class)
    public void stopsCooperativelyBeforeTheFirstTrackWhenCancelled() {
        final boolean[] cancelled = new boolean[] {false};
        new DefaultSimulationEngine().generate(
                allModelsConfig(),
                new SimulationProgressListener() {
                    @Override
                    public void onProgress(int percent, String message) {
                        if (percent >= 5) {
                            cancelled[0] = true;
                        }
                    }
                },
                new SimulationCancellationToken() {
                    @Override
                    public boolean isCancellationRequested() {
                        return cancelled[0];
                    }
                }
        );
    }

    private SimulationConfig allModelsConfig() {
        return SimulationConfig.builder()
                .imageWidth(64)
                .imageHeight(48)
                .frames(64)
                .particleNumber(17)
                .selectedMotionTypes(EnumSet.allOf(MotionType.class))
                .randomSeed(20260819L)
                .build();
    }

    private SimulationConfig trajectoryIsolationConfig(
            PhotophysicsConfig photophysicsConfig
    ) {
        return SimulationConfig.builder()
                .imageWidth(32)
                .imageHeight(24)
                .frames(50)
                .particleNumber(3)
                .selectedMotionTypes(EnumSet.of(MotionType.BROWNIAN))
                .randomSeed(445566L)
                .photophysicsConfig(photophysicsConfig)
                .build();
    }

    private void assertSegmentsEqual(
            List<StateSegment> left,
            List<StateSegment> right
    ) {
        assertEquals(left.size(), right.size());
        for (int index = 0; index < left.size(); index++) {
            assertEquals(left.get(index).getStartFrame(),
                    right.get(index).getStartFrame());
            assertEquals(left.get(index).getEndFrame(),
                    right.get(index).getEndFrame());
            assertEquals(left.get(index).getMotionType(),
                    right.get(index).getMotionType());
            assertEquals(left.get(index).getMotionParameters().toMetadata(),
                    right.get(index).getMotionParameters().toMetadata());
        }
    }
}
