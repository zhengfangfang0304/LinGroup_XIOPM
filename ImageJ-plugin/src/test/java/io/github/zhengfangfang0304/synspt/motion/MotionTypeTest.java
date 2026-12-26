package io.github.zhengfangfang0304.synspt.motion;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MotionTypeTest {

    @Test
    public void exposesNineBasicModelsAndOneCompositeModel() {
        assertEquals(10, MotionType.values().length);
        assertEquals(9, MotionType.baseTypes().size());
        assertEquals(8, MotionType.multiStateTypes().size());
        assertEquals(
                "Brownian Motion",
                MotionType.BROWNIAN.getDisplayName()
        );
        assertEquals(
                "Directed Motion",
                MotionType.DIRECTED.getDisplayName()
        );
        assertEquals(
                "Confined Diffusion",
                MotionType.CONFINED.getDisplayName()
        );
        assertEquals(
                "Fractional Brownian Motion",
                MotionType.FBM.getDisplayName()
        );
        assertEquals(
                "Continuous-Time Random Walk",
                MotionType.CTRW.getDisplayName()
        );
        assertEquals(
                "Lévy Walk",
                MotionType.LEVY_WALK.getDisplayName()
        );
        assertEquals(
                "Scaled Brownian Motion",
                MotionType.SBM.getDisplayName()
        );
        assertEquals(
                "Annealed Transient Time Motion",
                MotionType.ATTM.getDisplayName()
        );
        assertEquals(
                "Immobile Motion",
                MotionType.IMMOBILE.getDisplayName()
        );
        assertEquals(
                "Multi-state Motion",
                MotionType.MULTI_STATE.getDisplayName()
        );
        assertTrue(MotionType.baseTypes().contains(MotionType.IMMOBILE));
        assertFalse(MotionType.multiStateTypes().contains(MotionType.IMMOBILE));
        assertFalse(MotionType.multiStateTypes().contains(MotionType.MULTI_STATE));
    }
}
