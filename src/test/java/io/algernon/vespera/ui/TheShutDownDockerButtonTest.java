package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.stage.WindowEvent;
import org.assertj.core.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Docker engine from the control panel's window (ADR-390 §5): it is started by <i>Start Docker</i>, since ADR-430
 * §1 not as the window opens, a start's line shown where the window says what happened; <i>Shut down Docker</i>, after
 * Stop and <i>Start Docker</i>, warns first, stops the window's
 * running child before anything else, and then stops the containers and the engine, showing the line it said; and closing
 * the window stops the containers and not the engine.
 *
 * <p>The window is given a {@link RecordingDockerControl}, so no Docker command is run: what the engine's code runs is
 * {@code DockerShutDownTest}'s and {@code ContainerStartTest}'s. The running child is {@link SleepingJar}'s. The words of
 * the warning and of its two answers are the record's, and are read whole.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("816")
@Link(name = "ADR-390", url = Adr.VESPERA_USES_DOCKER_ENGINE_ALONE_AND_A_BUTTON_SHUTS_IT_DOWN, type = "adr")
class TheShutDownDockerButtonTest {

    private static final String USER = System.getProperty("user.name");

    private static final String WARNING = "Shutting down Docker stops Vespera's containers and then the Docker engine,"
            + " even if Vespera did not start it, and with the engine every other container running on it.";

    private static final String THE_CHILD_FIRST = "The invocation running now is stopped first. Stopping loses the work"
            + " done since the running step's last commit, and the next vespera run continues from there.";

    private static final String GO_ON = "Shut down Docker";

    private static final String KEEP = "Keep Docker running";

    /** The titles the warning and the question of closing the window are asked under (ADR-423 §1). */
    private static final String WARNINGS_TITLE = "Shut down Docker";

    private static final String CLOSINGS_TITLE = "Close the control panel";

    /** A start the jar refused, in the words of its line for an engine that would not start (ADR-323 §8). */
    private static final String START_REFUSED = "the Docker engine is not running and Vespera could not start it:"
            + " systemctl --no-ask-password start docker exited 1: Failed to start docker.service: Access denied."
            + " Start Docker yourself and run the same command again.";

    /** A shut-down whose engine stop was refused, in the words of its line (ADR-390 §6). */
    private static final String ENGINE_NOT_STOPPED = "the containers are stopped, but the Docker engine is not:"
            + " systemctl --no-ask-password stop docker.socket docker.service exited 1: Failed to stop docker.socket:"
            + " Access denied. Stop Docker yourself, or leave it running.";

    private static final DockerControl.Said STARTED = new DockerControl.Said(true, "");

    /** A start that went through having written {@code .wslconfig}, in the words of its line (ADR-421 §5). */
    private static final String WSLCONFIG_WRITTEN = "Vespera wrote C:\\Users\\operator\\.wslconfig, setting"
            + " instanceIdleTimeout=-1 under [general], so that WSL does not shut its distribution down while idle, and"
            + " Docker and the containers with it. It applies from WSL's next start; if WSL is running now, wsl --shutdown"
            + " starts it afresh, and stops every WSL distribution and the containers in them.";

    @TempDir
    Path folder;

    /**
     * Since ADR-430 §1 nothing is started as the window opens: the start is <i>Start Docker</i>'s (§5), and a refused
     * one's line is shown where the window says what happened, as ADR-390 §5 had it for the start as the window opened.
     * The check answers the daemon KO, so that the button is enabled.
     */
    @Test
    @Link(name = "ADR-430", url = Adr.THE_CONTROL_PANEL_CHECKS_DOCKER_AND_STARTS_NOTHING_UNTIL_START_DOCKER, type = "adr")
    @Issue("889")
    @Story("Start Docker starts Docker and the containers")
    @DisplayName("Start Docker, pressed, starts once for what the Services fields hold and shows the line of a start that was refused")
    void startDockerShowsTheLineOfAStartThatWasRefused() throws Exception {
        RecordingDockerControl docker = new RecordingDockerControl(
                new DockerControl.Said(false, START_REFUSED), STARTED).checkAnswering(THE_DAEMON_DOWN);
        ControlPanelState state = aState(SleepingJar.runtime(), docker);
        state.hold(new LaunchValues("", "", "", "", "http://localhost:5001", "http://localhost:11434", "", ""));

        try (WindowForTests window = WindowForTests.shown(state)) {
            List<String> fields = window.read(TheWindowAsksWhatItsServicesFieldsHoldTest::servicesFields);
            pressStartDocker(window);
            String said = window.awaiting(TheShutDownDockerButtonTest::outcome, START_REFUSED::equals);

            claim("the window shows the refused start's line where it says what happened",
                    () -> assertThat(said).isEqualTo(START_REFUSED));
            claim("and Docker was asked one thing, once: to start, with no invocation running",
                    () -> assertThat(docker.calls).singleElement()
                            .extracting(RecordingDockerControl.Call::kind, RecordingDockerControl.Call::childRan)
                            .containsExactly("start", false));
            claim("for the addresses and the image the Services fields hold, which start from the launch values held",
                    () -> assertThat(TheWindowAsksWhatItsServicesFieldsHoldTest.services(
                            docker.calls.getFirst().values().orElseThrow())).isEqualTo(fields)
                            .startsWith("http://localhost:5001", "http://localhost:11434"));
        }
    }

    /**
     * A start that went through and said something, as the start does on Windows where it wrote {@code .wslconfig}
     * (ADR-421 §6), shows its line where the window says what happened, as a refused start's is shown; since ADR-430 §5
     * the start is <i>Start Docker</i>'s.
     */
    @Test
    @Link(name = "ADR-421", url = Adr.ON_WINDOWS_VESPERA_WRITES_WSLCONFIG_WHERE_THERE_IS_NONE, type = "adr")
    @Issue("881")
    @Story("Start Docker starts Docker and the containers")
    @DisplayName("A start of Docker that went through with a line to say shows that line where the window says what happened")
    void aStartThatWentThroughShowsTheLineItSaid() throws Exception {
        RecordingDockerControl docker = new RecordingDockerControl(
                new DockerControl.Said(true, WSLCONFIG_WRITTEN), STARTED).checkAnswering(THE_DAEMON_DOWN);
        ControlPanelState state = aState(SleepingJar.runtime(), docker);

        try (WindowForTests window = WindowForTests.shown(state)) {
            pressStartDocker(window);
            String said = window.awaiting(TheShutDownDockerButtonTest::outcome, WSLCONFIG_WRITTEN::equals);

            claim("the window shows the line of the start that went through where it says what happened",
                    () -> assertThat(said).isEqualTo(WSLCONFIG_WRITTEN));
        }
    }

    @Test
    @Link(name = "ADR-423", url = Adr.A_QUESTIONS_ANSWERS_ARE_COLOURED_AND_A_BUTTON_GROWS_UNDER_THE_POINTER,
            type = "adr")
    @Story("A button stops the containers and then the Docker engine")
    @DisplayName("Shut down Docker stands after Stop, warns first in the record's words, and runs nothing when the operator keeps Docker running")
    void theButtonWarnsFirstAndRunsNothingWhenKept() throws Exception {
        RecordingDockerControl docker = new RecordingDockerControl(STARTED, STARTED);
        ControlPanelState state = aState(SleepingJar.runtime(), docker);

        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.answer = false;
            List<String> row = window.read(root -> WindowForTests.node(root, "actions", Parent.class)
                    .getChildrenUnmodifiable().stream().map(Node::getId).toList());
            String text = window.read(root -> WindowForTests.node(root, "shut-down-docker", Button.class).getText());
            window.act(root -> WindowForTests.node(root, "shut-down-docker", Button.class).fire());

            claim("the button reads Shut down Docker and stands in Stop's row after it, Start Docker alone between them"
                            + " (each on the wrapper that carries its caption)",
                    () -> assertThat(List.of(text, row.indexOf("start-docker-captioned") - row.indexOf("stop-captioned"),
                            row.indexOf("shut-down-docker-captioned") - row.indexOf("stop-captioned")))
                            .containsExactly(GO_ON, 1, 2));
            claim("pressed, it asked one question, titled Shut down Docker: the warning, with Shut down Docker to go on"
                            + " and Keep Docker running not to",
                    () -> assertThat(window.dialogs.asked)
                            .containsExactly(new AnsweringDialogs.Asked(WARNINGS_TITLE, WARNING, GO_ON, KEEP)));
            claim("and, kept running, Docker was asked to shut nothing down",
                    () -> assertThat(docker.of("shut-down")).isEmpty());
        }
    }

    @Test
    @Link(name = "ADR-423", url = Adr.A_QUESTIONS_ANSWERS_ARE_COLOURED_AND_A_BUTTON_GROWS_UNDER_THE_POINTER,
            type = "adr")
    @Story("A button stops the containers and then the Docker engine")
    @DisplayName("With an invocation running, Shut down Docker says it is stopped first, stops it, then shuts Docker down and shows the line it said")
    void withAChildRunningItIsStoppedFirstThenTheShutDownsLineIsShown() throws Exception {
        RecordingDockerControl docker = new RecordingDockerControl(
                STARTED, new DockerControl.Said(false, ENGINE_NOT_STOPPED));
        ControlPanelState state = aState(SleepingJar.runtime(), docker);
        docker.watching(state);
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(),
                Files.createDirectories(folder.resolve("working")).toString(), "", "", "", "", "", ""));

        try (WindowForTests window = WindowForTests.shown(state)) {
            Optional<String> refusal = state.start(ControlPanelState.Start.RUN, new ArrayList<>());
            Assumptions.assumeThat(refusal).as("the sleeping child is started").isEmpty();
            window.dialogs.answer = true;
            window.act(root -> WindowForTests.node(root, "shut-down-docker", Button.class).fire());

            String said = window.awaiting(TheShutDownDockerButtonTest::outcome, ENGINE_NOT_STOPPED::equals);
            List<Boolean> enabled = window.awaiting(root -> List.of(
                            !WindowForTests.node(root, "shut-down-docker", Button.class).isDisabled(),
                            !WindowForTests.node(root, "run", Button.class).isDisabled()),
                    both -> !both.contains(false));

            claim("it asked one question, titled Shut down Docker: the warning, then that the running invocation is"
                            + " stopped first, in Stop's words",
                    () -> assertThat(window.dialogs.asked).containsExactly(
                            new AnsweringDialogs.Asked(WARNINGS_TITLE, WARNING + " " + THE_CHILD_FIRST, GO_ON, KEEP)));
            claim("Docker was asked to shut down once, after the invocation had been stopped",
                    () -> assertThat(docker.of("shut-down")).containsExactly(
                            new RecordingDockerControl.Call("shut-down", Optional.empty(), false)));
            claim("and the invocation it stopped no longer runs", () -> assertThat(state.childRuns()).isFalse());
            claim("the refused engine stop's line is shown where the window says what happened",
                    () -> assertThat(said).isEqualTo(ENGINE_NOT_STOPPED));
            claim("and nothing else failed: Shut down Docker and Run are both enabled again",
                    () -> assertThat(enabled).containsExactly(true, true));
        }
    }

    @Test
    @Link(name = "ADR-452", url = Adr.SHUT_DOWN_DOCKER_IS_OFF_WHILE_THE_CHECK_FINDS_THE_DOCKER_DAEMON_DOWN, type = "adr")
    @Story("A button stops the containers and then the Docker engine")
    @DisplayName("Shut down Docker is on before the first check, off while the check finds the daemon KO, on where the daemon is OK or not asked, and off while its shut-down runs")
    void itIsOffWhileTheCheckFindsTheDaemonDownAndWhileItsShutDownRuns() throws Exception {
        CountDownLatch firstCheck = new CountDownLatch(1);
        CountDownLatch shutDownReleased = new CountDownLatch(1);
        RecordingDockerControl docker = new RecordingDockerControl(STARTED, STARTED).checkAnswering(THE_DAEMON_DOWN)
                .holdingChecksUntil(firstCheck).holdingShutDownsUntil(shutDownReleased);
        ControlPanelState state = aState(SleepingJar.runtime(), docker);
        Map<String, Boolean> enabled = new LinkedHashMap<>();
        try (WindowForTests window = WindowForTests.shown(state)) {
            try {
                WindowForTests.within(() -> !docker.checks.isEmpty());
                enabled.put("before the first check has come back", window.read(TheShutDownDockerButtonTest::shutDownEnabled));
            } finally {
                firstCheck.countDown();
            }
            enabled.put("the daemon KO", onceTheDaemonReads(window, "KO"));
            docker.checkAnswering(RecordingDockerControl.everyRow(DockerCheck.Mark.OK, DockerCheck.Mark.KO,
                    DockerCheck.Mark.KO, DockerCheck.Mark.NOT_ASKED, DockerCheck.Mark.NOT_ASKED));
            enabled.put("the daemon OK, Docling and Ollama KO", onceTheDaemonReads(window, "OK"));
            docker.checkAnswering(RecordingDockerControl.bothElsewhere("http://gpu-box.lan:5001", DockerCheck.Mark.KO,
                    "http://gpu-box.lan:11434", DockerCheck.Mark.KO, DockerCheck.Mark.NOT_ASKED,
                    DockerCheck.Mark.NOT_ASKED));
            enabled.put("the daemon not asked, both containers on another machine",
                    onceTheDaemonReads(window, TheWindowChecksAndStartsNothingAsItOpensTest.DASH));
            docker.checkAnswering(DOCKER_UP);
            onceTheDaemonReads(window, "OK");
            window.dialogs.answer = true;
            try {
                window.act(root -> WindowForTests.node(root, "shut-down-docker", Button.class).fire());
                WindowForTests.within(() -> !docker.of("shut-down").isEmpty());
                enabled.put("while its shut-down runs",
                        window.awaiting(TheShutDownDockerButtonTest::shutDownEnabled, on -> !on));
            } finally {
                shutDownReleased.countDown();
            }
            enabled.put("once it has returned, the daemon OK",
                    window.awaiting(TheShutDownDockerButtonTest::shutDownEnabled, on -> on));
        }

        claim("Shut down Docker is on before the first check has come back, off with the daemon KO, on with the daemon"
                        + " OK though Docling and Ollama are KO, on with the daemon not asked, off while its shut-down"
                        + " runs, and on again once it has returned with the daemon OK",
                () -> assertThat(enabled).containsExactly(
                        Map.entry("before the first check has come back", true),
                        Map.entry("the daemon KO", false),
                        Map.entry("the daemon OK, Docling and Ollama KO", true),
                        Map.entry("the daemon not asked, both containers on another machine", true),
                        Map.entry("while its shut-down runs", false),
                        Map.entry("once it has returned, the daemon OK", true)));
    }

    /** Whether Shut down Docker is enabled, read once the daemon's row reads {@code mark}, so the check it follows is drawn. */
    private static boolean onceTheDaemonReads(WindowForTests window, String mark) throws Exception {
        Boolean read = window.awaiting(root -> mark.equals(WindowForTests.node(root, "check-docker-daemon-mark",
                javafx.scene.control.Labeled.class).getText()) ? shutDownEnabled(root) : null, each -> each != null);
        if (read == null) {
            throw new AssertionError("the daemon's row never read " + mark);
        }
        return read;
    }

    private static boolean shutDownEnabled(Parent root) {
        return !WindowForTests.node(root, "shut-down-docker", Button.class).isDisabled();
    }

    @Test
    @Link(name = "ADR-423", url = Adr.A_QUESTIONS_ANSWERS_ARE_COLOURED_AND_A_BUTTON_GROWS_UNDER_THE_POINTER,
            type = "adr")
    @Story("Closing the control panel stops the containers")
    @DisplayName("Closing the window, its running invocation stopped as the operator confirms, stops the containers and not the Docker engine")
    void closingTheWindowStopsTheContainersAndNotTheEngine() throws Exception {
        RecordingDockerControl docker = new RecordingDockerControl(STARTED, STARTED);
        ControlPanelState state = aState(SleepingJar.runtime(), docker);
        docker.watching(state);
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(),
                Files.createDirectories(folder.resolve("working")).toString(), "", "", "", "", "", ""));

        try (WindowForTests window = WindowForTests.shown(state)) {
            docker.askingWhetherShown(() -> shownAsAsked(window));
            Optional<String> refusal = state.start(ControlPanelState.Start.RUN, new ArrayList<>());
            Assumptions.assumeThat(refusal).as("the sleeping child is started").isEmpty();
            window.dialogs.answer = true;
            HeadlessToolkit.onTheToolkit(() -> {
                window.stage.fireEvent(new WindowEvent(window.stage, WindowEvent.WINDOW_CLOSE_REQUEST));
                return null;
            });
            boolean closed = WindowForTests.within(() -> !docker.of("stop-containers").isEmpty() && !showing(window));

            claim("closing asked one question, Stop's own sentence titled Close the control panel, with Stop and close"
                            + " to go on and Keep the window not to",
                    () -> assertThat(window.dialogs.asked).containsExactly(new AnsweringDialogs.Asked(
                            CLOSINGS_TITLE, Child.STOP_CONFIRMATION, "Stop and close", "Keep the window")));
            claim("the window was still shown at the moment the containers' stop was called",
                    () -> assertThat(docker.shownAtEachStop).containsExactly(Optional.of(true)));
            claim("and it closed once the containers were stopped", () -> assertThat(closed).isTrue());
            claim("the containers were stopped once, for the launch values the window holds, after the invocation had"
                            + " been stopped",
                    () -> assertThat(docker.of("stop-containers")).containsExactly(new RecordingDockerControl.Call(
                            "stop-containers", Optional.of(state.values()), false)));
            claim("and the engine was not shut down", () -> assertThat(docker.of("shut-down")).isEmpty());
        }
    }

    private static boolean showing(WindowForTests window) {
        try {
            return HeadlessToolkit.onTheToolkit(window.stage::isShowing);
        } catch (Exception unanswered) {
            throw new IllegalStateException(unanswered);
        }
    }

    /**
     * Whether the window is shown, asked on the toolkit's thread from the thread the stop of the containers is called on;
     * empty where it cannot be asked from there, as from the toolkit's own thread, which a stop that blocked the window
     * would be called on.
     */
    private static Optional<Boolean> shownAsAsked(WindowForTests window) {
        try {
            return Optional.of(HeadlessToolkit.onTheToolkit(window.stage::isShowing));
        } catch (Exception unanswered) {
            return Optional.empty();
        }
    }

    /** A control panel's state whose files lie under the test's folder, starting {@code runtime}, Docker {@code docker}. */
    private ControlPanelState aState(ChildRuntime runtime, DockerControl docker) throws IOException {
        return new ControlPanelState(runtime,
                LaunchValues.fileIn(Files.createDirectories(folder.resolve("tmp")), USER),
                Files.createDirectories(folder.resolve("root-locks")), USER, docker);
    }

    /** A check whose daemon is KO, the rest OK, so that Start Docker is enabled (ADR-430 §5). */
    private static final DockerCheck THE_DAEMON_DOWN = RecordingDockerControl.everyRow(DockerCheck.Mark.KO,
            DockerCheck.Mark.OK, DockerCheck.Mark.OK, DockerCheck.Mark.OK, DockerCheck.Mark.OK);

    /** A check whose every row is OK, so that Shut down Docker is enabled (ADR-452 §1). */
    private static final DockerCheck DOCKER_UP = RecordingDockerControl.everyRow(DockerCheck.Mark.OK,
            DockerCheck.Mark.OK, DockerCheck.Mark.OK, DockerCheck.Mark.OK, DockerCheck.Mark.OK);

    /** Presses Start Docker once the first check has enabled it. */
    private static void pressStartDocker(WindowForTests window) throws Exception {
        window.awaiting(root -> !WindowForTests.node(root, "start-docker", Button.class).isDisabled(),
                Boolean::booleanValue);
        window.act(root -> WindowForTests.node(root, "start-docker", Button.class).fire());
    }

    /** What the window says happened, the text of its {@code outcome}. */
    private static String outcome(Parent root) {
        return WindowForTests.node(root, "outcome", TextInputControl.class).getText();
    }
}
