package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The window draws its child, at each snapshot it draws, from one look at it: the child's line says how the child
 * ended on the snapshot the ending panel first says so (ADR-278 section 5, ADR-362 section 8, ADR-417 and ADR-432 section 8,
 * the Report tab that said so before being gone, and ADR-467 section 4, one look per snapshot). A child that ended between
 * the window asking whether it runs and asking how it ended was drawn running beside its own ending for a whole tick.
 *
 * <p>The test makes that ending land inside one of the window's readings: its child, {@link PrintingJars#printing()},
 * runs until it is killed, and is killed as one of the reader's looks begins, by {@link ReaderForTests} on the thread
 * that takes the look, before the look reads anything (ADR-467 section 11). The look at the child waits for nothing
 * (ADR-456 section 6), so the look finds the child running or ended, as its process and its output's reading stand; a
 * look that looked at its child twice could find it running at the first and ended at the second.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("896")
@Link(name = "ADR-278", url = Adr.THE_CONTROL_PANEL_STARTS_THE_JAR_AS_ITS_CHILD_AND_STOPS_ONLY_ITS_OWN, type = "adr")
@Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
@Link(name = "ADR-467", url = Adr.THE_WINDOW_READS_ON_A_THREAD_OF_ITS_OWN_AND_ITS_TOOLKITS_THREAD_ONLY_DRAWS, type = "adr")
class AChildEndingAsTheWindowLooksIsDrawnEndedTest {

    /** How long the test waits for the reader's look it armed to begin: the reader looks once a second. */
    private static final Duration A_LOOK_BEGINS_WITHIN = Duration.ofSeconds(20);

    /** The word the window says a child ended with when it was killed by no Stop of the window's. */
    private static final String FAILED_OR_REFUSED = "Failed or refused";

    /**
     * The kind of ending the ending panel says, what the child's line says, and whether the working-directory list can
     * be changed, read at one instant.
     */
    private record Said(String status, String child, boolean listChangeable) {
    }

    @Test
    @Story("The window says how its child ended")
    @DisplayName("A child that ends while the window looks at it is said to have ended on the tick the ending panel says so, never to be running")
    void aChildEndingAsTheWindowLooksIsDrawnEndedOnTheTickItsReportIs(@TempDir Path folder) throws Exception {
        ControlPanelState state = WindowForTests.aState(folder, PrintingJars.printing());
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(),
                Files.createDirectories(folder.resolve("working")).toString(), "", "", "", "", "", ""));
        ReaderForTests reader = new ReaderForTests(state);

        boolean killedInsideALook;
        Said said;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.readEverySecond();
            assumeThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>())).as("the child is started").isEmpty();
            ProcessHandle child = ProcessHandle.of(state.watchedChild().orElseThrow().pid()).orElseThrow();
            Thread toolkit = HeadlessToolkit.onTheToolkit(Thread::currentThread);
            // killed before it prints, the child would have no last line to be said with, whatever the window does
            assertThat(WindowForTests.within(() -> state.tail().contains(APrintingChildForTests.ITS_LAST_LINE)))
                    .as("the child prints \"%s\" within the tests' bound, before it is killed",
                            APrintingChildForTests.ITS_LAST_LINE)
                    .isTrue();
            reader.atTheNextLook(child::destroyForcibly);
            killedInsideALook = reader.begunWithin(A_LOOK_BEGINS_WITHIN) && reader.tookIt() != toolkit;
            said = window.awaiting(root -> new Said(endingKindOf(root), textOf(root, "child"), listChangeable(root)),
                    each -> FAILED_OR_REFUSED.equals(each.status()));
        }
        Ending ending = state.ending().orElseThrow();
        String endedAs = state.childCommand() + ": " + FAILED_OR_REFUSED + ", exit " + ending.exitCode() + " ("
                + APrintingChildForTests.ITS_LAST_LINE + ")";

        claim("the child is killed as one of the window's readings begins, within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds, on a thread that is not the window's drawing thread",
                () -> assertThat(killedInsideALook).isTrue());
        claim("on the tick the ending panel first says the child failed or was refused, the child's line says the child"
                        + " failed, with its exit code and its last line of output, and not that it is running; and the"
                        + " working-directory list, with its New and Browse buttons, can be changed again, as Run can be"
                        + " pressed again",
                () -> assertThat(said).isEqualTo(new Said(FAILED_OR_REFUSED, endedAs, true)));
    }

    /** The kind of ending the ending panel says, where it shows; empty where it does not. */
    private static String endingKindOf(Parent root) {
        return HeadlessToolkit.nodeWithId(root, "ending-kind").filter(javafx.scene.Node::isVisible)
                .map(node -> ((TextInputControl) node).getText()).orElse("");
    }

    /** Whether the working-directory list and its New and Browse buttons are all enabled. */
    private static boolean listChangeable(Parent root) {
        return !WindowForTests.node(root, "working-directories", ListView.class).isDisable()
                && !WindowForTests.node(root, "working-directory-new", Button.class).isDisable()
                && !WindowForTests.node(root, "working-directory-browse", Button.class).isDisable();
    }

    private static String textOf(Parent root, String id) {
        return WindowForTests.node(root, id, TextInputControl.class).getText();
    }
}
