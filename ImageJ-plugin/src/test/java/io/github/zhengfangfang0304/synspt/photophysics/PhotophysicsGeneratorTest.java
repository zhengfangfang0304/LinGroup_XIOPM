package io.github.zhengfangfang0304.synspt.photophysics;

import io.github.zhengfangfang0304.synspt.config.PhotophysicsConfig;

import org.junit.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class PhotophysicsGeneratorTest {

    private static final double WAIT_POINT_ONE = Math.exp(-0.1);
    private static final double WAIT_TWO = Math.exp(-2.0);

    @Test
    public void zeroRatesRemainOnForEveryFrame() {
        FluorescenceTrace trace = trace(
                6,
                1.0,
                config(0.0, 0.0, 0.0, FluorescenceState.ON),
                new SequenceRandom(0.5)
        );

        for (FluorescenceState state : trace.copyStates()) {
            assertEquals(FluorescenceState.ON, state);
        }
    }

    @Test
    public void onCanEnterOffAndOffCanRecoverOn() {
        FluorescenceTrace off = trace(
                2,
                1.0,
                config(1.0, 1.0, 0.0, FluorescenceState.ON),
                new SequenceRandom(WAIT_POINT_ONE, 0.5, WAIT_TWO)
        );
        assertEquals(FluorescenceState.ON, off.getState(0));
        assertEquals(FluorescenceState.OFF, off.getState(1));

        FluorescenceTrace recovered = trace(
                2,
                1.0,
                config(0.0, 1.0, 0.0, FluorescenceState.OFF),
                new SequenceRandom(WAIT_POINT_ONE)
        );
        assertEquals(FluorescenceState.OFF, recovered.getState(0));
        assertEquals(FluorescenceState.ON, recovered.getState(1));
    }

    @Test
    public void processesMultipleTransitionsWithinOneFrameInterval() {
        FluorescenceTrace trace = trace(
                2,
                1.0,
                config(1.0, 1.0, 0.0, FluorescenceState.ON),
                new SequenceRandom(
                        WAIT_POINT_ONE,
                        0.5,
                        WAIT_POINT_ONE,
                        WAIT_TWO
                )
        );

        assertEquals(FluorescenceState.ON, trace.getState(0));
        // ON->OFF at t=0.1 and OFF->ON at t=0.2 both precede frame 1.
        assertEquals(FluorescenceState.ON, trace.getState(1));
    }

    @Test
    public void bleachingIsPermanentAndNeverEmitsAgain() {
        FluorescenceTrace trace = trace(
                5,
                1.0,
                config(0.0, 0.0, 1.0, FluorescenceState.ON),
                new SequenceRandom(WAIT_POINT_ONE, 0.5)
        );

        assertEquals(FluorescenceState.ON, trace.getState(0));
        for (int frame = 1; frame < trace.length(); frame++) {
            assertEquals(FluorescenceState.BLEACHED, trace.getState(frame));
            assertFalse(trace.getState(frame).isEmitting());
        }
    }

    @Test
    public void fixedSeedsReproduceAndIndependentSeedsCanDiffer() {
        PhotophysicsGenerator generator = new PhotophysicsGenerator();
        PhotophysicsConfig config = PhotophysicsConfig.defaultConfig();
        FluorescenceTrace first = generator.generateTrace(
                1, 300, 1.0 / 30.0, config, new Random(1234L)
        );
        FluorescenceTrace repeated = generator.generateTrace(
                1, 300, 1.0 / 30.0, config, new Random(1234L)
        );
        FluorescenceTrace independent = generator.generateTrace(
                2, 300, 1.0 / 30.0, config, new Random(5678L)
        );

        assertArrayEquals(first.copyStates(), repeated.copyStates());
        assertFalse(Arrays.equals(
                first.copyStates(),
                independent.copyStates()
        ));
    }

    @Test(expected = IllegalArgumentException.class)
    public void fluorescenceTraceRejectsRecoveryAfterBleaching() {
        new FluorescenceTrace(
                1,
                new FluorescenceState[] {
                        FluorescenceState.ON,
                        FluorescenceState.BLEACHED,
                        FluorescenceState.ON
                }
        );
    }

    private FluorescenceTrace trace(
            int frames,
            double frameInterval,
            PhotophysicsConfig config,
            Random random
    ) {
        return new PhotophysicsGenerator().generateTrace(
                1,
                frames,
                frameInterval,
                config,
                random
        );
    }

    private PhotophysicsConfig config(
            double kOff,
            double kOn,
            double kBleach,
            FluorescenceState initial
    ) {
        return new PhotophysicsConfig(kOff, kOn, kBleach, initial);
    }

    private static final class SequenceRandom extends Random {

        private final double[] values;
        private int index;

        private SequenceRandom(double... values) {
            this.values = values;
        }

        @Override
        public double nextDouble() {
            if (index >= values.length) {
                throw new AssertionError("Controlled random sequence exhausted.");
            }
            return values[index++];
        }
    }
}
