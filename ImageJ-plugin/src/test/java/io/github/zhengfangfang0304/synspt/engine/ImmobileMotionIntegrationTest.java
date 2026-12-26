package io.github.zhengfangfang0304.synspt.engine;

import io.github.zhengfangfang0304.synspt.config.SimulationConfig;
import io.github.zhengfangfang0304.synspt.export.DatasetExporter;
import io.github.zhengfangfang0304.synspt.export.ExportConfig;
import io.github.zhengfangfang0304.synspt.export.ExportManifest;
import io.github.zhengfangfang0304.synspt.motion.MotionType;
import io.github.zhengfangfang0304.synspt.motion.StateSegment;
import io.github.zhengfangfang0304.synspt.motion.parameters.ImmobileParameters;
import io.github.zhengfangfang0304.synspt.particle.ParticleTrack;
import io.github.zhengfangfang0304.synspt.particle.Trajectory;
import io.github.zhengfangfang0304.synspt.run.SimulationRunContext;
import io.github.zhengfangfang0304.synspt.run.SimulationRunDirectoryFactory;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumSet;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** End-to-end ground-truth and image-stack coverage for independent Immobile Motion. */
public class ImmobileMotionIntegrationTest {

    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void generatesStationaryReproducibleTracksAndExportsTheirIdentity()
            throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .imageWidth(24)
                .imageHeight(20)
                .frames(12)
                .particleNumber(2)
                .selectedMotionTypes(EnumSet.of(MotionType.IMMOBILE))
                .randomSeed(818181L)
                .build();
        SyntheticDatasetGenerator generator = new SyntheticDatasetGenerator();
        RenderedSimulationResult first = generator.generate(
                config,
                SimulationProgressListener.NONE
        );
        RenderedSimulationResult second = generator.generate(
                config,
                SimulationProgressListener.NONE
        );

        assertEquals(16, first.getImagePlus().getBitDepth());
        assertEquals(config.getFrames(), first.getImagePlus().getStackSize());
        assertEquals(config.getParticleNumber(),
                first.getScene().getParticleTracks().size());
        for (int index = 0; index < config.getParticleNumber(); index++) {
            ParticleTrack left = first.getScene().getParticleTracks().get(index);
            ParticleTrack right = second.getScene().getParticleTracks().get(index);
            assertStationaryInsideFieldOfView(left, first);
            assertArrayEquals(left.getTrajectory().copyXUm(),
                    right.getTrajectory().copyXUm(), 0.0);
            assertArrayEquals(left.getTrajectory().copyYUm(),
                    right.getTrajectory().copyYUm(), 0.0);
        }

        SimulationRunContext run = new SimulationRunDirectoryFactory().create(
                temporaryFolder.newFolder("immobile-export").toPath(),
                config
        );
        ExportManifest manifest = new DatasetExporter(
                ExportConfig.advancedExport()
        ).export(
                first,
                run,
                SimulationProgressListener.NONE,
                SimulationCancellationToken.NONE
        );

        assertTrue(Files.isRegularFile(manifest.getTiffPath()));
        assertImmobileTrajectoryCsv(manifest);
        assertImmobileAdvancedGroundTruth(manifest);
        String metadata = new String(
                Files.readAllBytes(manifest.getMetadataJsonPath()),
                StandardCharsets.UTF_8
        );
        assertTrue(metadata.contains(
                "\"selected_motion_models\": [\"IMMOBILE\"]"
        ));
        assertTrue(metadata.contains("\"track_motion_type\": \"IMMOBILE\""));
        assertTrue(metadata.contains(
                "\"motion_parameters\": \"D=0.0 um^2/s\""
        ));
    }

    private void assertStationaryInsideFieldOfView(
            ParticleTrack track,
            RenderedSimulationResult result
    ) {
        assertEquals(MotionType.IMMOBILE, track.getParticle().getMotionType());
        assertEquals(1, track.getParticle().getStateSegments().size());
        StateSegment segment = track.getParticle().getStateSegments().get(0);
        assertEquals(MotionType.IMMOBILE, segment.getMotionType());
        ImmobileParameters parameters = (ImmobileParameters)
                segment.getMotionParameters();
        assertEquals(0.0, parameters.getDiffusionUm2PerSecond(), 0.0);

        Trajectory trajectory = track.getTrajectory();
        assertEquals(12, trajectory.length());
        double x0 = trajectory.getXUm(0);
        double y0 = trajectory.getYUm(0);
        assertTrue(x0 >= 0.0 && x0 < result.getScene().getWidthUm());
        assertTrue(y0 >= 0.0 && y0 < result.getScene().getHeightUm());
        for (int frame = 0; frame < trajectory.length(); frame++) {
            assertEquals(x0, trajectory.getXUm(frame), 0.0);
            assertEquals(y0, trajectory.getYUm(frame), 0.0);
        }
        for (int lag = 1; lag < trajectory.length(); lag++) {
            double dx = trajectory.getXUm(lag) - trajectory.getXUm(0);
            double dy = trajectory.getYUm(lag) - trajectory.getYUm(0);
            assertEquals(0.0, dx * dx + dy * dy, 0.0);
        }
    }

    private void assertImmobileTrajectoryCsv(ExportManifest manifest)
            throws Exception {
        List<String> lines = Files.readAllLines(
                manifest.getTrajectoryCsvPath(),
                StandardCharsets.UTF_8
        );
        assertEquals(1 + 2 * 12, lines.size());
        for (int index = 1; index < lines.size(); index++) {
            String[] values = lines.get(index).split(",", 12);
            assertEquals("IMMOBILE", values[6]);
            assertEquals("D=0.0 um^2/s", values[8]);
            assertTrue(values[9].equals("ON")
                    || values[9].equals("OFF")
                    || values[9].equals("BLEACHED"));
        }
    }

    private void assertImmobileAdvancedGroundTruth(ExportManifest manifest)
            throws Exception {
        assertEquals(3, manifest.getAdvancedPaths().size());
        List<String> stateLines = Files.readAllLines(
                manifest.getAdvancedPaths().get(0),
                StandardCharsets.UTF_8
        );
        assertEquals(3, stateLines.size());
        for (int index = 1; index < stateLines.size(); index++) {
            String[] values = stateLines.get(index).split(",", 6);
            assertEquals("IMMOBILE", values[2]);
            assertEquals("D_um2_per_s=0.0", values[5]);
        }
        List<String> segmentLines = Files.readAllLines(
                manifest.getAdvancedPaths().get(2),
                StandardCharsets.UTF_8
        );
        assertEquals(3, segmentLines.size());
        for (int index = 1; index < segmentLines.size(); index++) {
            assertTrue(segmentLines.get(index).endsWith(",IMMOBILE"));
        }
    }
}
