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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The control panel's writes and its starts one at a time (ADR-295 §1, ADR-306 §1): the server answers each request on
 * a thread of its own, and since a holder line of the control panel's own process reads as held by nobody, only the
 * {@link ControlPanelState}'s monitor keeps a start from passing its checks while a write holds the working-directory
 * lock. The state also tells whether a Confluence rendering is drawn under the working directory and the output folder
 * it is given, as the window's fields name them and not as the launch values hold them (ADR-344 §1, §3), and reads the
 * working directory's {@code deliverable} folder, named as the output folder, as no folder named (ADR-334 §1).
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("629")
@Link(name = "ADR-295", url = Adr.THE_CONTROL_PANEL_WRITES_HOLDING_THE_WORKING_DIRECTORY_LOCK, type = "adr")
@Link(name = "ADR-306", url = Adr.THE_CONTROL_PANELS_OWN_HOLDER_LINE_IS_HELD_BY_NOBODY, type = "adr")
class ControlPanelStateTest {

    private static final String USER = System.getProperty("user.name");

    /** How long the test waits for either thread before it fails. */
    private static final Duration BOUND = Duration.ofSeconds(10);

    /** How many looks at a running child are timed: a look that waited 50 ms for it would take 5 s for them all. */
    private static final int LOOKS = 100;

    /** What all the looks together take at most where none of them waits. */
    private static final Duration ALL_THE_LOOKS_WITHIN = Duration.ofSeconds(1);

    /** How long one look, or a Run asked, may take while a Stop waits: far less than the Stop's own wait of 10 s. */
    private static final Duration LOOK_WITHIN = Duration.ofSeconds(1);

    /** Long enough for a child JVM, and the processes it starts, to start, print and end on a loaded CI runner. */
    private static final Duration WITHIN = Duration.ofSeconds(60);

    @Test
    @Story("The control panel writes into a working directory")
    @DisplayName("No invocation is started while a save of the control panel's holds the working directory's lock")
    void noChildIsStartedWhileAWriteHoldsTheWorkingDirectoryLock(@TempDir Path folder) throws Exception {
        Path workingDirectory = Files.createDirectory(folder.resolve("working"));
        Path corpusRoot = Files.createDirectory(folder.resolve("corpus"));
        ControlPanelState state = aState(folder);
        state.hold(new LaunchValues(corpusRoot.toString(), workingDirectory.toString(), "", "", "", "", "", ""));

        CountDownLatch writing = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicReference<Optional<String>> written = new AtomicReference<>();
        Thread write = Thread.ofPlatform().start(() -> written.set(state.write(workingDirectory, "profile.yaml",
                current -> {
                    writing.countDown();
                    try {
                        release.await();
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                    return "---\n";
                })));
        assertThat(writing.await(BOUND.toSeconds(), TimeUnit.SECONDS)).isTrue();

        AtomicReference<Optional<String>> started = new AtomicReference<>();
        List<String> stored = new ArrayList<>();
        Thread start = Thread.ofPlatform().start(() -> started.set(state.start(ControlPanelState.Start.RUN, stored)));
        Thread.State whileWriting = settled(start);

        claim("while the save's change waits inside the working directory's lock, Run waits for the save to end"
                        + " and has neither started an invocation nor been refused",
                () -> {
                    assertThat(whileWriting).isEqualTo(Thread.State.BLOCKED);
                    assertThat(started.get()).isNull();
                });

        release.countDown();
        write.join(BOUND);
        start.join(BOUND);
        try {
            claim("once the save has ended, it has written the file, and Run then starts the invocation",
                    () -> {
                        assertThat(written.get()).isEmpty();
                        assertThat(started.get()).isEmpty();
                        assertThat(state.childWasStarted()).isTrue();
                    });
        } finally {
            state.stop();
        }
    }

    /**
     * A start is refused where the working directory it passes is held by another invocation (ADR-278 §4, ADR-344 §3):
     * the one the window passes, which may have come from the environment and be kept nowhere, and not the one the state
     * held before. The holder is a live process of the test's own, named by a holder line as the jar writes one.
     */
    @Test
    @Issue("700")
    @Link(name = "ADR-344", url = Adr.THE_CONTROL_PANELS_WINDOW_IS_ONE_COCKPIT, type = "adr")
    @Link(name = "ADR-278", url = Adr.THE_CONTROL_PANEL_STARTS_THE_JAR_AS_ITS_CHILD_AND_STOPS_ONLY_ITS_OWN, type = "adr")
    @Story("The control panel starts no invocation where another holds the working directory")
    @DisplayName("A start is refused where the working directory it passes is held by another invocation, whatever the one held before")
    void aStartIsRefusedWhereTheWorkingDirectoryItPassesIsHeld(@TempDir Path folder) throws Exception {
        Path corpusRoot = Files.createDirectory(folder.resolve("corpus"));
        Path free = Files.createDirectory(folder.resolve("free"));
        Path held = Files.createDirectory(folder.resolve("held"));
        Process holder = ChildForTests.builder("sleep").start();
        try {
            Files.writeString(held.resolve(WorkingDirectoryWrite.LOCK_FILE_NAME), "pid=" + holder.pid() + " started="
                    + DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS))
                    + " command=run\n", StandardCharsets.UTF_8);
            ControlPanelState passingTheHeldOne = new ControlPanelState(SleepingJar.runtime(),
                    LaunchValues.fileIn(Files.createDirectories(folder.resolve("tmp-one")), USER),
                    Files.createDirectories(folder.resolve("root-locks-one")), USER);
            passingTheHeldOne.hold(new LaunchValues(corpusRoot.toString(), free.toString(), "", "", "", "", "", ""));
            ControlPanelState passingTheFreeOne = new ControlPanelState(SleepingJar.runtime(),
                    LaunchValues.fileIn(Files.createDirectories(folder.resolve("tmp-two")), USER),
                    Files.createDirectories(folder.resolve("root-locks-two")), USER);
            passingTheFreeOne.hold(new LaunchValues(corpusRoot.toString(), held.toString(), "", "", "", "", "", ""));
            Optional<String> refusedForTheHeldOne;
            boolean startedForTheHeldOne;
            Optional<String> refusedForTheFreeOne;
            boolean startedForTheFreeOne;
            try {
                refusedForTheHeldOne = passingTheHeldOne.start(ControlPanelState.Start.RUN, passing(corpusRoot, held),
                        new ArrayList<>());
                startedForTheHeldOne = passingTheHeldOne.childWasStarted();
                refusedForTheFreeOne = passingTheFreeOne.start(ControlPanelState.Start.RUN, passing(corpusRoot, free),
                        new ArrayList<>());
                startedForTheFreeOne = passingTheFreeOne.childWasStarted();
            } finally {
                passingTheHeldOne.stop();
                passingTheFreeOne.stop();
            }

            claim("passing a working directory another invocation holds, while the one held before is free, is refused,"
                            + " naming the one passed, and starts nothing",
                    () -> {
                        assertThat(refusedForTheHeldOne).hasValueSatisfying(line -> assertThat(line).startsWith(
                                "Run is not started: the working directory " + held
                                        + " is held by another Vespera invocation ("));
                        assertThat(startedForTheHeldOne).isFalse();
                    });
            claim("and passing a free one, while the one held before is held, starts the invocation",
                    () -> {
                        assertThat(refusedForTheFreeOne).isEmpty();
                        assertThat(startedForTheFreeOne).isTrue();
                    });
        } finally {
            holder.destroyForcibly().waitFor(BOUND.toSeconds(), TimeUnit.SECONDS);
        }
    }

    /**
     * The window's look at its child waits for nothing (ADR-456 section 6): a look that waited for the process to end,
     * however briefly, would cost the window's thread that wait at every look while the child runs.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The control panel's window stays responsive while its invocation runs")
    @DisplayName("While the invocation runs, a hundred looks at whether it has ended each find it running and together take less than a second")
    void aLookAtTheChildWaitsForNothingWhileItRuns(@TempDir Path folder) throws Exception {
        ControlPanelState state = aStateStarting(folder, SleepingJar.runtime());
        List<Optional<Ending>> looks = new ArrayList<>();
        Duration took;
        boolean runs;
        try {
            assertThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>())).as("the child is started").isEmpty();
            long began = System.nanoTime();
            for (int look = 0; look < LOOKS; look++) {
                looks.add(state.ending());
            }
            took = Duration.ofNanos(System.nanoTime() - began);
            runs = state.childRuns();
        } finally {
            state.stop();
        }

        claim("each of the " + LOOKS + " looks finds the child running, with no ending, and so does the look asking"
                        + " whether it runs",
                () -> {
                    assertThat(looks).hasSize(LOOKS).allSatisfy(look -> assertThat(look).isEmpty());
                    assertThat(runs).isTrue();
                });
        claim("the " + LOOKS + " looks together take less than " + ALL_THE_LOOKS_WITHIN.toMillis() + " ms, so none"
                        + " waits for the child to end",
                () -> assertThat(took).isLessThan(ALL_THE_LOOKS_WITHIN));
    }

    /**
     * A Stop waits outside the state's monitor (ADR-456 section 7). The child's output is held open by a process that
     * is no descendant of it, so the Stop, having killed the child, waits for the output's end until that process is
     * killed too: while it waits, a look at the child from another thread, as the window's tick takes one, returns at
     * once and finds the child running, and a Run is refused at once. The working directory carries a holder line of
     * that process, so that a Run asked once the Stop has ended is refused as well and starts nothing.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The control panel's window stays responsive while its invocation runs")
    @DisplayName("While a Stop waits for the invocation's output to end, a look at the invocation returns at once and finds it running, and the invocation ends as stopped")
    void aLookAtTheChildWhileAStopRunsReturnsAtOnceAndFindsItRunning(@TempDir Path folder) throws Exception {
        ControlPanelState state = aStateStarting(folder, PrintingJars.detaching());
        Path workingDirectory = folder.resolve("working");
        assertThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>())).as("the child is started").isEmpty();
        long childPid = state.watchedChild().orElseThrow().pid();
        OptionalLong holder = OptionalLong.empty();
        ExecutorService looking = Executors.newSingleThreadExecutor();
        Thread stopping = null;
        boolean stopWaits;
        Look seen;
        Optional<String> runAsked;
        Optional<Ending> ending;
        try {
            assertThat(within(() -> state.tail().contains(ADetachingChildForTests.ITS_LAST_LINE)))
                    .as("the child says \"%s\" within %s s, its output then held by a process no descendant of it",
                            ADetachingChildForTests.ITS_LAST_LINE, WITHIN.toSeconds())
                    .isTrue();
            holder = holderOf(state.tail());
            long holderPid = holder.orElseThrow(() -> new AssertionError("the child named no holder"));
            Files.writeString(workingDirectory.resolve(WorkingDirectoryWrite.LOCK_FILE_NAME), "pid=" + holderPid
                    + " started=" + DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
                            OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS)) + " command=run\n",
                    StandardCharsets.UTF_8);
            Thread stop = Thread.ofPlatform().start(() -> {
                try {
                    state.stop();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            });
            stopping = stop;
            stopWaits = within(() -> ProcessHandle.of(childPid).map(ProcessHandle::isAlive).orElse(false) == false
                    && stop.isAlive());
            seen = timed(looking.submit(() -> new Look(state.ending().isPresent(), state.childRuns())));
            runAsked = seen == null ? Optional.empty()
                    : timedRun(looking.submit(() -> state.start(ControlPanelState.Start.RUN, new ArrayList<>())));
            ProcessHandle.of(holderPid).ifPresent(ProcessHandle::destroyForcibly);
            stop.join(WITHIN);
            ending = state.ending();
        } finally {
            holder.ifPresent(pid -> ProcessHandle.of(pid).ifPresent(ProcessHandle::destroyForcibly));
            looking.shutdownNow();
            if (stopping != null) {
                stopping.join(WITHIN);
            }
            state.stop();
        }
        boolean stopReturned = !stopping.isAlive();

        claim("the Stop has killed the child and still waits for its output to end, held open by the process it no"
                        + " longer has", () -> assertThat(stopWaits).isTrue());
        claim("meanwhile a look at the child from another thread returns within " + LOOK_WITHIN.toMillis() + " ms,"
                        + " finding no ending yet and the child running",
                () -> assertThat(seen).isEqualTo(new Look(false, true)));
        claim("and a Run asked meanwhile is refused at once, the child the control panel started still running",
                () -> assertThat(runAsked).hasValue(
                        "Run is not started while the invocation the control panel started runs"));
        claim("once the process holding its output has ended, the Stop returns, and the child's ending says it was"
                        + " stopped, with its last line",
                () -> {
                    assertThat(stopReturned).isTrue();
                    assertThat(ending.map(Ending::howItEnded)).hasValue(HowItEnded.STOPPED);
                    assertThat(ending.flatMap(Ending::lastLine)).hasValue(ADetachingChildForTests.ITS_LAST_LINE);
                });
    }

    /**
     * The look at the child reports an ending only once its output has been read to the end (ADR-456 section 6,
     * ADR-278 section 5): a child printing far more than a pipe holds ends while lines are still unread, and an ending
     * reported then would carry a last line that is not its last.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The control panel's window stays responsive while its invocation runs")
    @DisplayName("The first look that finds the invocation ended finds every line it printed read, its last line the last printed")
    void theEndingIsFoundOnlyOnceTheOutputIsReadToTheEnd(@TempDir Path folder) throws Exception {
        ControlPanelState state = aStateStarting(folder, PrintingJars.printingAHundredThousandLines());
        Optional<Ending> ending = Optional.empty();
        long countThen = -1;
        try {
            assertThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>())).as("the child is started").isEmpty();
            long until = System.nanoTime() + WITHIN.toNanos();
            while (System.nanoTime() < until) {
                ending = state.ending();
                if (ending.isPresent()) {
                    countThen = state.held().count();
                    break;
                }
                Thread.onSpinWait();
            }
        } finally {
            state.stop();
        }
        long count = countThen;
        Optional<Ending> found = ending;

        claim("the child is found ended within " + WITHIN.toSeconds() + " s, with exit code 0",
                () -> assertThat(found.map(Ending::exitCode)).hasValue(0));
        claim("as it is first found ended, all " + ALongOutputChildForTests.LINES + " lines it printed have been read,"
                        + " and its ending's last line is the last it printed",
                () -> {
                    assertThat(count).isEqualTo(ALongOutputChildForTests.LINES);
                    assertThat(found.flatMap(Ending::lastLine)).hasValue("line " + ALongOutputChildForTests.LINES);
                });
    }

    /** What a look at the child found: whether it has an ending, and whether it runs. */
    record Look(boolean ended, boolean runs) {
    }

    /** The look's answer where it came within {@link #LOOK_WITHIN}; null where it did not. */
    private static Look timed(Future<Look> look) throws Exception {
        try {
            return look.get(LOOK_WITHIN.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException notInTime) {
            return null;
        }
    }

    /** The Run's refusal where it came within {@link #LOOK_WITHIN}; empty where it was not refused in time. */
    private static Optional<String> timedRun(Future<Optional<String>> run) throws Exception {
        try {
            return run.get(LOOK_WITHIN.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException notInTime) {
            return Optional.empty();
        }
    }

    /** The pid the detaching child's parent printed, where it has. */
    private static OptionalLong holderOf(List<String> tail) {
        return tail.stream().filter(line -> line.startsWith(ADetachingChildForTests.HOLDER))
                .mapToLong(line -> Long.parseLong(line.substring(ADetachingChildForTests.HOLDER.length()).strip()))
                .findFirst();
    }

    /** Whether {@code holds} comes to hold within {@link #WITHIN}, looked at every 10 ms. */
    private static boolean within(java.util.function.BooleanSupplier holds) throws InterruptedException {
        Instant until = Instant.now().plus(WITHIN);
        while (Instant.now().isBefore(until)) {
            if (holds.getAsBoolean()) {
                return true;
            }
            Thread.sleep(10);
        }
        return holds.getAsBoolean();
    }

    /** A state that starts {@code runtime}'s jar, holding a corpus root and a working directory under {@code folder}. */
    private static ControlPanelState aStateStarting(Path folder, ChildRuntime runtime) throws IOException {
        ControlPanelState state = new ControlPanelState(runtime,
                LaunchValues.fileIn(Files.createDirectory(folder.resolve("tmp")), USER),
                Files.createDirectory(folder.resolve("root-locks")), USER);
        state.hold(new LaunchValues(Files.createDirectory(folder.resolve("corpus")).toString(),
                Files.createDirectory(folder.resolve("working")).toString(), "", "", "", "", "", ""));
        return state;
    }

    /**
     * What the window passes for a Run whose corpus root and working directory came from the environment: both passed,
     * as the command's own arguments, and neither kept (ADR-344 §3).
     */
    private static ControlPanelState.Plan passing(Path corpusRoot, Path workingDirectory) {
        return new ControlPanelState.Plan(
                new LaunchValues(corpusRoot.toString(), workingDirectory.toString(), "", "", "", "", "", ""),
                new LaunchValues("", "", "", "", "", "", "", ""), Map.of());
    }

    /** A control panel's state with no invocation started, its launch values file and lock folder under {@code folder}. */
    private static ControlPanelState aState(Path folder) throws IOException {
        return new ControlPanelState(
                new ChildRuntime(Path.of(System.getProperty("java.home"), "bin",
                        System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java"),
                        folder.resolve("no-such.jar")),
                LaunchValues.fileIn(Files.createDirectory(folder.resolve("tmp")), USER),
                Files.createDirectory(folder.resolve("root-locks")), USER);
    }

    /** The state {@code thread} comes to rest in: waiting on a monitor, or ended; the test fails where it does neither. */
    private static Thread.State settled(Thread thread) throws InterruptedException {
        Instant until = Instant.now().plus(BOUND);
        while (Instant.now().isBefore(until)) {
            Thread.State now = thread.getState();
            if (now == Thread.State.BLOCKED || now == Thread.State.TERMINATED) {
                return now;
            }
            Thread.sleep(10);
        }
        throw new AssertionError("the thread asking for Run neither waited on the control panel nor ended within "
                + BOUND.toSeconds() + " seconds");
    }
}
