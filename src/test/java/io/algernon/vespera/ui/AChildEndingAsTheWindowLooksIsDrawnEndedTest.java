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
 * The window draws its child, on each tick of its clock, from one look at it: the child's line says how the child
 * ended on the tick the ending panel first says so (ADR-278 section 5, ADR-362 section 8, ADR-417 and ADR-432 section 8,
 * the Report tab that said so before being gone). A child that ended between
 * the window asking whether it runs and asking how it ended was drawn running beside its own ending for a whole tick.
 *
 * <p>The test makes that ending land where it did by chance on a slow machine: its child, {@link PrintingJars#printing()},
 * runs until it is killed, and is killed while the toolkit's thread is seen inside the clock's tick,
 * {@code Cockpit.refresh}, which reads files besides looking at the child, so that the kill lands inside a tick. Since
 * the look at how the child ended waits for nothing (ADR-456 section 6), the thread is no longer caught inside the look
 * itself; a tick that looked at its child twice could still find it running at the first look and ended at the second.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("896")
@Link(name = "ADR-278", url = Adr.THE_CONTROL_PANEL_STARTS_THE_JAR_AS_ITS_CHILD_AND_STOPS_ONLY_ITS_OWN, type = "adr")
@Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
class AChildEndingAsTheWindowLooksIsDrawnEndedTest {

    /** How long the test watches the toolkit's thread for the clock's tick: a tick is a second. */
    private static final Duration WATCHING = Duration.ofSeconds(20);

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

        boolean caught;
        Said said;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.readEverySecond();
            assumeThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>())).as("the child is started").isEmpty();
            // taken before the watch: the window's look holds the state's lock, so asking it then would wait the look out
            ProcessHandle child = ProcessHandle.of(state.watchedChild().orElseThrow().pid()).orElseThrow();
            Thread toolkit = HeadlessToolkit.onTheToolkit(Thread::currentThread);
            // killed before it prints, the child would have no last line to be said with, whatever the window does
            assertThat(WindowForTests.within(() -> state.tail().contains(APrintingChildForTests.ITS_LAST_LINE)))
                    .as("the child prints \"%s\" within the tests' bound, before it is killed",
                            APrintingChildForTests.ITS_LAST_LINE)
                    .isTrue();
            caught = caughtInsideTheClocksTick(toolkit);
            child.destroyForcibly();
            said = window.awaiting(root -> new Said(endingKindOf(root), textOf(root, "child"), listChangeable(root)),
                    each -> FAILED_OR_REFUSED.equals(each.status()));
        }
        Ending ending = state.ending().orElseThrow();
        String endedAs = state.childCommand() + ": " + FAILED_OR_REFUSED + ", exit " + ending.exitCode() + " ("
                + APrintingChildForTests.ITS_LAST_LINE + ")";

        claim("the window's clock is seen inside its tick while the child still runs, within "
                        + WATCHING.toSeconds() + " seconds, twenty of its ticks, so that the child is killed inside that tick",
                () -> assertThat(caught).isTrue());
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

    /**
     * Whether the toolkit's thread is seen, within {@link #WATCHING}, inside the clock's tick, {@code Cockpit.refresh}.
     * Looked at without pause, the tick lasting as long as its reads of the working directory's files.
     */
    private static boolean caughtInsideTheClocksTick(Thread toolkit) {
        long end = System.nanoTime() + WATCHING.toNanos();
        while (System.nanoTime() < end) {
            if (insideTheClocksTick(toolkit.getStackTrace())) {
                return true;
            }
            Thread.onSpinWait();
        }
        return false;
    }

    private static boolean insideTheClocksTick(StackTraceElement[] frames) {
        for (StackTraceElement frame : frames) {
            if (frame.getClassName().equals(Cockpit.class.getName()) && frame.getMethodName().equals("refresh")) {
                return true;
            }
        }
        return false;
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
