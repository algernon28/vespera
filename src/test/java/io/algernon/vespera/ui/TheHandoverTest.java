package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * How a snapshot reaches the window's drawing (ADR-468 §6, §7): {@link Handover} posts through the executor it is given,
 * never more than one post pending, and the post draws the latest snapshot offered; a snapshot passed over gives its
 * output's lines to the next, held to the last {@link Child#HELD_LINES}; a snapshot read before the window's latest act
 * draws nothing, and its lines go to the next. The executor keeps what is posted and the test runs it, so no toolkit is
 * started.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("958")
@Link(name = "ADR-468", url = Adr.THE_WINDOW_READS_ON_A_THREAD_OF_ITS_OWN_AND_ITS_TOOLKITS_THREAD_ONLY_DRAWS, type = "adr")
class TheHandoverTest {

    /** The output file the snapshots read, and another one. */
    private static final Optional<Path> THE_FILE = Optional.of(Path.of("working", "logs", "output-20261207T100000Z.log"));
    private static final Optional<Path> ANOTHER_FILE = Optional.of(Path.of("working", "logs", "output-20261207T110000Z.log"));

    /** How many snapshots are offered before any is drawn. */
    private static final int OFFERED = 5;

    /** The window's act as the snapshots are read, and the act the operator makes before one is drawn. */
    private static final long AN_ACT = 1;
    private static final long THE_NEXT_ACT = 2;

    /** The lines a growth past the bound brings, beyond the ten thousand the panel holds. */
    private static final int BEYOND = 5;

    /** How many lines lay before a first load's, as the load counts them, and how many lines it and a growth after it hold. */
    private static final long BEFORE_THE_LOAD = 7;
    private static final int LOADED = 3;
    private static final int GROWN = 2;

    /** The looks the post drew, in order, and the output lines of the last it drew. */
    private record Drawn(List<Long> looks, String lines) {
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("Readings that come faster than the window draws are posted to it once, and the one post draws the latest with every reading's output lines")
    void snapshotsOfferedFasterThanTheyAreDrawnPostOnceAndDrawTheLatest() {
        List<Runnable> posted = new ArrayList<>();
        List<Snapshot> drawn = new ArrayList<>();
        Handover handover = new Handover(posted::add, () -> AN_ACT, drawn::add);

        for (int look = 1; look <= OFFERED; look++) {
            handover.offer(Snapshot.empty(AN_ACT, look).withOutput(growth(look, look)));
        }
        int postedBeforeAnyDrawing = posted.size();
        runEvery(posted);
        Drawn byThePost = new Drawn(drawn.stream().map(Snapshot::look).toList(),
                drawn.isEmpty() ? "" : drawn.getLast().output().text());
        handover.offer(Snapshot.empty(AN_ACT, OFFERED + 1).withOutput(growth(OFFERED + 1, OFFERED + 1)));
        int postedOnceMoreOffered = posted.size();

        claim(OFFERED + " readings offered before the window draws any are posted to it once",
                () -> assertThat(postedBeforeAnyDrawing).isEqualTo(1));
        claim("that one post draws once, the " + OFFERED + "th reading, the latest offered, with the output lines of all "
                        + OFFERED + " readings in the order read",
                () -> assertThat(byThePost).isEqualTo(new Drawn(List.of((long) OFFERED), lines(1, OFFERED))));
        claim("a reading offered once the post has drawn is posted again, a second post in all",
                () -> assertThat(postedOnceMoreOffered).isEqualTo(2));
    }

    @Test
    @Story("The window never draws a reading older than what the operator just did")
    @DisplayName("A reading made before the operator's latest act is not drawn, and its output lines are drawn before the next reading's")
    void aSnapshotReadBeforeTheLatestActIsNotDrawnAndItsLinesGoToTheNext() {
        List<Runnable> posted = new ArrayList<>();
        List<Snapshot> drawn = new ArrayList<>();
        AtomicLong act = new AtomicLong(AN_ACT);
        Handover handover = new Handover(posted::add, act::get, drawn::add);

        handover.offer(Snapshot.empty(AN_ACT, 1).withOutput(growth(1, 1)));
        act.set(THE_NEXT_ACT);
        runEvery(posted);
        List<Snapshot> drawnAfterTheAct = List.copyOf(drawn);
        handover.offer(Snapshot.empty(THE_NEXT_ACT, 2).withOutput(growth(2, 2)));
        runEvery(posted);

        claim("a reading made before the operator acts, coming to be drawn after the act, draws nothing",
                () -> assertThat(drawnAfterTheAct).isEmpty());
        claim("the next reading, made after the act, is drawn, with the dropped reading's output line before its own",
                () -> assertThat(drawn.stream().map(each -> each.look() + ": " + each.output().text()).toList())
                        .containsExactly("2: " + lines(1, 2)));
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("The output lines of readings passed over are joined in order, the window holding the last ten thousand and counting the rest")
    void theLinesOfSnapshotsPassedOverAreJoinedInOrderToTheLastTenThousand() {
        Snapshot.Output pastTheBound = growth(1, Child.HELD_LINES).then(growth(Child.HELD_LINES + 1, Child.HELD_LINES + BEYOND));
        Snapshot.Output loadThenGrowth = new Snapshot.Output(THE_FILE, true, lines(1, LOADED), BEFORE_THE_LOAD)
                .then(growth(LOADED + 1, LOADED + GROWN));
        Snapshot.Output another = new Snapshot.Output(ANOTHER_FILE, true, lines(1, LOADED), BEFORE_THE_LOAD);
        Snapshot.Output growthThenAnother = growth(1, GROWN).then(another);

        claim("ten thousand lines of the output file, then " + BEYOND + " more of it, joined: the last ten thousand,"
                        + " lines " + (BEYOND + 1) + " to " + (Child.HELD_LINES + BEYOND) + ", and " + BEYOND
                        + " counted as not shown",
                () -> assertThat(pastTheBound).isEqualTo(new Snapshot.Output(THE_FILE, false,
                        lines(BEYOND + 1, Child.HELD_LINES + BEYOND), BEYOND)));
        claim("the file's first load of " + LOADED + " lines, " + BEFORE_THE_LOAD + " before them not shown, then "
                        + GROWN + " lines it grew by: still a first load, its " + (LOADED + GROWN) + " lines in order and "
                        + BEFORE_THE_LOAD + " not shown",
                () -> assertThat(loadThenGrowth).isEqualTo(new Snapshot.Output(THE_FILE, true,
                        lines(1, LOADED + GROWN), BEFORE_THE_LOAD)));
        claim("lines the file grew by, then the first load of another output file: the other file's load alone",
                () -> assertThat(growthThenAnother).isEqualTo(another));
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("A reading that finds the output file unchanged keeps the lines of the readings passed over before it")
    void aLookThatFindsTheFileUnchangedKeepsTheLinesOfTheLooksPassedOver(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("output-20261207T100000Z.log");
        Files.writeString(file, lines(1, LOADED), StandardCharsets.UTF_8);
        OutputFile reading = new OutputFile(named -> FileChannel.open(named, StandardOpenOption.READ));
        List<Runnable> posted = new ArrayList<>();
        List<Snapshot> drawn = new ArrayList<>();
        Handover handover = new Handover(posted::add, () -> AN_ACT, drawn::add);

        handover.offer(Snapshot.empty(AN_ACT, 1).withOutput(reading.load(file)));
        Files.writeString(file, lines(LOADED + 1, LOADED + GROWN), StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        handover.offer(Snapshot.empty(AN_ACT, 2).withOutput(reading.grown()));
        Snapshot.Output unchanged = reading.grown();
        handover.offer(Snapshot.empty(AN_ACT, 3).withOutput(unchanged));
        runEvery(posted);

        claim("a reading of the output file that finds nothing new gives that file's output with no text, not no file",
                () -> assertThat(unchanged).isEqualTo(new Snapshot.Output(Optional.of(file), false, "", 0)));
        claim("three readings drawn as one, the file's first load of " + LOADED + " lines, " + GROWN + " lines it grew by,"
                        + " then nothing new: the one drawing holds all " + (LOADED + GROWN) + " lines, in order",
                () -> assertThat(drawn.stream().map(each -> each.output()).toList())
                        .containsExactly(new Snapshot.Output(Optional.of(file), true, lines(1, LOADED + GROWN), 0)));
    }

    /** Lines {@code from} to {@code to} the output file grew by, none before them left out. */
    private static Snapshot.Output growth(int from, int to) {
        return new Snapshot.Output(THE_FILE, false, lines(from, to), 0);
    }

    /** {@code line <n>} for each n from {@code from} to {@code to}, each ended. */
    private static String lines(int from, int to) {
        return IntStream.rangeClosed(from, to).mapToObj(n -> "line " + n + "\n").collect(Collectors.joining());
    }

    /** Runs what was posted and has not run, in the order posted, as the toolkit's thread would. */
    private static void runEvery(List<Runnable> posted) {
        posted.stream().filter(each -> !(each instanceof Ran)).toList().forEach(each -> {
            each.run();
            posted.set(posted.indexOf(each), new Ran());
        });
    }

    /** A post that has run, kept in its place so that the count of posts stands. */
    private static final class Ran implements Runnable {
        @Override
        public void run() {
        }
    }
}
