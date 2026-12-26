package io.github.zhengfangfang0304.synspt.config;

import io.github.zhengfangfang0304.synspt.photophysics.FluorescenceState;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PhotophysicsConfigTest {

    @Test
    public void defaultsMatchTheHiddenEngineeringConfiguration() {
        PhotophysicsConfig config = PhotophysicsConfig.defaultConfig();

        assertEquals(2.0, config.getKOffPerSecond(), 0.0);
        assertEquals(5.0, config.getKOnPerSecond(), 0.0);
        assertEquals(0.01, config.getKBleachPerSecond(), 0.0);
        assertEquals(FluorescenceState.ON, config.getInitialState());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativeRates() {
        new PhotophysicsConfig(-1.0, 1.0, 0.0, FluorescenceState.ON);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonFiniteRates() {
        new PhotophysicsConfig(
                1.0,
                Double.NaN,
                0.0,
                FluorescenceState.ON
        );
    }
}
