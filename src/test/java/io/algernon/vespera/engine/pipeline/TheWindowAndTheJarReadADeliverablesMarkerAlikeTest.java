package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.deliverable.DeliverableRoot;
import io.algernon.vespera.ui.EarlierDeliverable;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The marker's rule is written twice, since the window links no class of the jar (ADR-285 §3): {@code DeliverableRoot},
 * whose reading {@code vespera publish --deliverable} refuses a folder by where it reads no generation run (ADR-484 §3),
 * and the window's {@code EarlierDeliverable}, which lists a folder no kept report names only where it reads one
 * (ADR-486 §1). This holds the two alike over seven markers, so that the window lists no folder the jar would refuse
 * for its marker, and passes over none the jar would take.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1024")
@Issue("1028")
@Link(name = "ADR-486", url = Adr.EARLIER_DELIVERABLES_LISTS_A_DELIVERABLE_FOLDER_NO_KEPT_REPORT_NAMES, type = "adr")
class TheWindowAndTheJarReadADeliverablesMarkerAlikeTest {

    /** The marker at the top of a tree (ADR-276 §3). */
    private static final String MARKER = DeliverableRoot.MARKER_FILE_NAME;

    /** A generation run's id, as a marker names it. */
    private static final String RUN = "cccc000000000000000000000000000000000000000000000000000000000003";

    /** Bytes that are no UTF-8: a lone continuation byte. */
    private static final byte[] NOT_UTF_8 = {(byte) 0x80, '\n'};

    @TempDir
    Path workingDirectory;

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("The window lists a marked folder exactly where the publish command reads the run that drew it from its marker")
    void aFolderIsListedExactlyWhereTheJarReadsItsMarker() throws IOException {
        Map<String, Object> markers = new LinkedHashMap<>();
        markers.put("both lines", "working-directory=" + workingDirectory + "\ngeneration-run=" + RUN + "\n");
        markers.put("both lines and the version", "working-directory=" + workingDirectory + "\ngeneration-run=" + RUN
                + "\nvespera=0-SNAPSHOT\n");
        markers.put("the run's line alone", "generation-run=" + RUN + "\n");
        markers.put("the working directory's line alone", "working-directory=" + workingDirectory + "\n");
        markers.put("an empty file", "");
        markers.put("bytes that are no UTF-8", NOT_UTF_8);
        markers.put("a folder in its place", null);

        Map<String, Boolean> theJarReadsARun = new LinkedHashMap<>();
        Map<String, Boolean> theWindowLists = new LinkedHashMap<>();
        int each = 0;
        for (Map.Entry<String, Object> marker : markers.entrySet()) {
            Path working = Files.createDirectories(workingDirectory.resolve("working-" + each++));
            Path tree = Files.createDirectories(working.resolve("deliverable").resolve(RUN));
            Files.createDirectories(tree.resolve("website"));
            Files.writeString(tree.resolve("website").resolve("files.json"), "{}", StandardCharsets.UTF_8);
            switch (marker.getValue()) {
                case String text -> Files.writeString(tree.resolve(MARKER), text, StandardCharsets.UTF_8);
                case byte[] bytes -> Files.write(tree.resolve(MARKER), bytes);
                case null -> Files.createDirectories(tree.resolve(MARKER));
                default -> throw new IllegalStateException(marker.getKey());
            }
            theJarReadsARun.put(marker.getKey(), DeliverableRoot.UNNAMED.generationRunOf(tree).isPresent());
            theWindowLists.put(marker.getKey(), !EarlierDeliverable.of(working, ZoneId.of("UTC")).isEmpty());
        }

        claim("the publish command reads a run from both well-formed markers and from none of the other five, so the"
                        + " comparison below covers both answers",
                () -> assertThat(theJarReadsARun).isEqualTo(Map.of(
                        "both lines", true, "both lines and the version", true, "the run's line alone", false,
                        "the working directory's line alone", false, "an empty file", false,
                        "bytes that are no UTF-8", false, "a folder in its place", false)));
        claim("and for each of the seven markers the window lists the folder exactly where the publish command reads"
                        + " a run from it",
                () -> assertThat(theWindowLists).isEqualTo(theJarReadsARun));
    }
}
