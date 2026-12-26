package io.github.zhengfangfang0304.synspt.motion;

import io.github.zhengfangfang0304.synspt.motion.parameters.ImmobileParameters;
import io.github.zhengfangfang0304.synspt.particle.Trajectory;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ImmobileMotionTest {

    @Test
    public void factoryCreatesStrictlyStationaryZeroDiffusionMotion() {
        ImmobileParameters parameters = new ImmobileParameters();
        MotionModel model = MotionModelFactory.create(parameters);
        Trajectory trajectory = model.generate(new MotionContext(
                64,
                1.0 / 30.0,
                918273L
        ));

        assertEquals(MotionType.IMMOBILE, model.getType());
        assertEquals(0.0, parameters.getDiffusionUm2PerSecond(), 0.0);
        assertEquals("0.0", parameters.toMetadata().get("D_um2_per_s"));
        assertEquals(64, trajectory.length());
        for (int frame = 0; frame < trajectory.length(); frame++) {
            assertEquals(0.0, trajectory.getXUm(frame), 0.0);
            assertEquals(0.0, trajectory.getYUm(frame), 0.0);
        }
        for (int lag = 1; lag < trajectory.length(); lag++) {
            double dx = trajectory.getXUm(lag) - trajectory.getXUm(0);
            double dy = trajectory.getYUm(lag) - trajectory.getYUm(0);
            assertEquals(0.0, dx * dx + dy * dy, 0.0);
        }
    }

    @Test
    public void trajectoryIsIndependentOfSeedBecauseNoRandomStepExists() {
        ImmobileMotion motion = new ImmobileMotion(new ImmobileParameters());
        Trajectory first = motion.generate(new MotionContext(20, 0.01, 1L));
        Trajectory second = motion.generate(new MotionContext(20, 0.01, 2L));

        for (int frame = 0; frame < first.length(); frame++) {
            assertEquals(first.getXUm(frame), second.getXUm(frame), 0.0);
            assertEquals(first.getYUm(frame), second.getYUm(frame), 0.0);
        }
    }
}
