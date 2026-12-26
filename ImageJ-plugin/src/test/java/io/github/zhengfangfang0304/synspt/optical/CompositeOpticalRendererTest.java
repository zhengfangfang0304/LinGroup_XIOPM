package io.github.zhengfangfang0304.synspt.optical;

import io.github.zhengfangfang0304.synspt.TestFixtures;
import io.github.zhengfangfang0304.synspt.config.MicroscopeConfig;
import io.github.zhengfangfang0304.synspt.particle.Particle;
import io.github.zhengfangfang0304.synspt.particle.ParticleTrack;
import io.github.zhengfangfang0304.synspt.particle.Trajectory;
import io.github.zhengfangfang0304.synspt.scene.Scene;
import io.github.zhengfangfang0304.synspt.photophysics.FluorescenceState;
import io.github.zhengfangfang0304.synspt.photophysics.FluorescenceTrace;
import io.github.zhengfangfang0304.synspt.photophysics.PhotophysicsPlan;

import org.junit.Test;

import java.util.Collections;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class CompositeOpticalRendererTest {

    @Test
    public void convertsMicrometreCoordinatesUsingTheScenePixelSize() {
        RecordingRenderer circular = new RecordingRenderer(
                PsfShapeType.CIRCULAR_GAUSSIAN
        );
        RecordingRenderer elliptical = new RecordingRenderer(
                PsfShapeType.ELLIPTICAL_GAUSSIAN
        );
        CompositeOpticalRenderer renderer = new CompositeOpticalRenderer(
                new PsfKernelRenderer[] {circular, elliptical}
        );

        renderer.renderFrame(
                scene(0.1),
                plan(FluorescenceState.ON),
                0,
                microscopeConfig(0.1)
        );
        assertEquals(10.0, circular.centerX, 0.0);
        assertEquals(10.0, circular.centerY, 0.0);

        renderer.renderFrame(
                scene(0.2),
                plan(FluorescenceState.ON),
                0,
                microscopeConfig(0.2)
        );
        assertEquals(5.0, circular.centerX, 0.0);
        assertEquals(5.0, circular.centerY, 0.0);
        assertEquals(2, circular.renderCount);
        assertEquals(0, elliptical.renderCount);
    }

    @Test
    public void rendersOnlyOnParticlesWhileKeepingTheBackground() {
        RecordingRenderer circular = new RecordingRenderer(
                PsfShapeType.CIRCULAR_GAUSSIAN
        );
        RecordingRenderer elliptical = new RecordingRenderer(
                PsfShapeType.ELLIPTICAL_GAUSSIAN
        );
        CompositeOpticalRenderer renderer = new CompositeOpticalRenderer(
                new PsfKernelRenderer[] {circular, elliptical}
        );
        Scene scene = scene(0.1);
        MicroscopeConfig microscope = microscopeConfig(0.1);

        ExpectedPhotonFrame on = renderer.renderFrame(
                scene,
                plan(FluorescenceState.ON),
                0,
                microscope
        );
        assertEquals(1, circular.renderCount);
        assertEquals(microscope.getBackgroundPhotons(),
                on.getExpectedPhotons(0), 0.0);

        ExpectedPhotonFrame off = renderer.renderFrame(
                scene,
                plan(FluorescenceState.OFF),
                0,
                microscope
        );
        assertEquals(1, circular.renderCount);
        assertEquals(microscope.getBackgroundPhotons(),
                off.getExpectedPhotons(0), 0.0);

        ExpectedPhotonFrame bleached = renderer.renderFrame(
                scene,
                plan(FluorescenceState.BLEACHED),
                0,
                microscope
        );
        assertEquals(1, circular.renderCount);
        assertEquals(microscope.getBackgroundPhotons(),
                bleached.getExpectedPhotons(0), 0.0);
    }

    @Test
    public void oneDarkParticleDoesNotSuppressAnotherOnParticle() {
        RecordingRenderer circular = new RecordingRenderer(
                PsfShapeType.CIRCULAR_GAUSSIAN
        );
        CompositeOpticalRenderer renderer = new CompositeOpticalRenderer(
                new PsfKernelRenderer[] {
                        circular,
                        new RecordingRenderer(PsfShapeType.ELLIPTICAL_GAUSSIAN)
                }
        );
        Scene scene = sceneWithTwoParticles(0.1);

        renderer.renderFrame(
                scene,
                plan(FluorescenceState.OFF, FluorescenceState.ON),
                0,
                microscopeConfig(0.1)
        );
        assertEquals(1, circular.renderCount);

        renderer.renderFrame(
                scene,
                plan(FluorescenceState.BLEACHED, FluorescenceState.ON),
                0,
                microscopeConfig(0.1)
        );
        assertEquals(2, circular.renderCount);
    }

    private Scene scene(double pixelSizeUm) {
        Particle particle = TestFixtures.particle(1, 1, 0.1);
        ParticleTrack track = new ParticleTrack(
                particle,
                new Trajectory(
                        new double[] {1.0},
                        new double[] {1.0}
                )
        );
        return new Scene(
                20,
                20,
                pixelSizeUm,
                Collections.singletonList(track)
        );
    }

    private Scene sceneWithTwoParticles(double pixelSizeUm) {
        List<ParticleTrack> tracks = new ArrayList<ParticleTrack>();
        tracks.add(new ParticleTrack(
                TestFixtures.particle(1, 1, 0.1),
                new Trajectory(new double[] {1.0}, new double[] {1.0})
        ));
        tracks.add(new ParticleTrack(
                TestFixtures.particle(2, 1, 0.1),
                new Trajectory(new double[] {1.5}, new double[] {1.5})
        ));
        return new Scene(20, 20, pixelSizeUm, tracks);
    }

    private MicroscopeConfig microscopeConfig(double pixelSizeUm) {
        return new MicroscopeConfig(
                pixelSizeUm,
                MicroscopeConfig.DEFAULT_FRAME_INTERVAL_SECONDS,
                MicroscopeConfig.DEFAULT_BACKGROUND_PHOTONS,
                MicroscopeConfig.DEFAULT_READ_NOISE_SIGMA_ADU,
                MicroscopeConfig.DEFAULT_GAIN_ADU_PER_PHOTON,
                MicroscopeConfig.DEFAULT_OFFSET_ADU,
                MicroscopeConfig.DEFAULT_BIT_DEPTH
        );
    }

    private PhotophysicsPlan plan(FluorescenceState... states) {
        List<FluorescenceTrace> traces =
                new ArrayList<FluorescenceTrace>(states.length);
        for (int index = 0; index < states.length; index++) {
            traces.add(new FluorescenceTrace(
                    index + 1,
                    new FluorescenceState[] {states[index]}
            ));
        }
        return new PhotophysicsPlan(
                1,
                traces
        );
    }

    private static final class RecordingRenderer implements PsfKernelRenderer {

        private final PsfShapeType shapeType;
        private double centerX;
        private double centerY;
        private int renderCount;

        private RecordingRenderer(PsfShapeType shapeType) {
            this.shapeType = shapeType;
        }

        @Override
        public PsfShapeType getShapeType() {
            return shapeType;
        }

        @Override
        public void render(
                double[] expectedPhotons,
                int width,
                int height,
                double centerX,
                double centerY,
                ParticleImagingParameters imagingParameters
        ) {
            this.centerX = centerX;
            this.centerY = centerY;
            renderCount++;
        }
    }
}
