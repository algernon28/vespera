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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.GridPane;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Preflight's rows (ADR-440), which stand in the header (ADR-483 §3): a grid {@code preflight-list} of rows, each a name
 * in its first column, a mark in its second and words in its third, for the corpus root and the working directory, each
 * one's holder said in words with its line whole as the caption, one row where one process holds both; and, in the grid
 * {@code preflight-services} beneath the header's services, Docling's image where the header's check found it running
 * another than the Services field's; free space said in each folder's words alone, and nothing of Docling's or Ollama's
 * answers, nor a Check.
 *
 * <p>A holder is a live process of the test's own, named by a holder line as the jar writes one, in the working
 * directory's {@code vespera.lock} and in the corpus root's lock file in the state's folder of corpus-root locks; the
 * window reads both each second. The check is a {@link RecordingDockerControl}'s, whose answer the test sets.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("924")
@Link(name = "ADR-440", url = Adr.THE_PREFLIGHT_IS_THE_FOLDERS_AND_THEIR_HOLDERS_A_HOLDER_SAID_ONCE_IN_WORDS, type = "adr")
class ThePreflightSectionTest {

    private static final long BOUND_SECONDS = 20;

    /** The folder under the test's own that a window's state keeps its files and its folder of corpus-root locks in. */
    private static final String STATE = "state";

    /** How long a holder runs before its lines are written, so that both start after it did, the slack included. */
    private static final long BEFORE_THE_LINES_MILLIS = 1100;

    /** The words of a folder found on a drive whose free space can be read (ADR-331 §6). */
    private static final String FOUND_WITH_FREE_SPACE = "Found, \\d+\\.\\d GiB free";

    /** The image the Services field holds, which Run would use. */
    private static final String NAMED_IMAGE = "registry.example:5000/a-converter:1.2-gpu";

    /** Another image, which the test's Docling says it runs. */
    private static final String ANOTHER_IMAGE = "registry.example:5000/a-converter:1.1-cpu";

    private static final String IMAGE_CAPTION =
            "Extraction refuses a Docling that runs another image than the one Run would use.";

    /** What one row of the grid reads: its three texts, its mark's class and the caption of its words. */
    private record Row(String id, String name, String mark, String markClass, String words, String caption,
            boolean inItsColumns) {
    }

    @TempDir
    Path folder;

    @Test
    @Story("The Preflight section is a row for each folder and holder")
    @DisplayName("Each folder is a row of its name, a mark and its words, free space said in them alone, with no line of Docling's or Ollama's answers and no Check")
    void eachFolderIsARowOfANameAMarkAndWordsAndFreeSpaceIsSaidOnce() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        List<Row> found;
        String everyText;
        boolean holdsACheck;
        try (WindowForTests window = shown(corpus, working, new RecordingDockerControl())) {
            found = window.awaiting(ThePreflightSectionTest::rows, read -> read.size() == 2);
            everyText = window.read(root -> WindowForTests.textUnder(root, "preflight-list"));
            holdsACheck = window.read(root -> HeadlessToolkit.nodeWithId(root, "check").isPresent());
        }
        List<Row> missing;
        try (WindowForTests window = shown(folder.resolve("another-state"), folder.resolve("no-corpus-here"), working,
                new RecordingDockerControl())) {
            missing = window.awaiting(ThePreflightSectionTest::rows,
                    read -> !read.isEmpty() && read.getFirst().mark().equals("KO"));
        }

        claim("both folders found and nothing holding them, the grid holds two rows, the corpus root's then the"
                        + " working directory's, each name, mark and words in its own column of one line",
                () -> assertThat(found).extracting(Row::id, Row::name, Row::mark, Row::markClass, Row::inItsColumns)
                        .containsExactly(
                                org.assertj.core.groups.Tuple.tuple("corpus-root", "Corpus root", "OK", "ok", true),
                                org.assertj.core.groups.Tuple.tuple("working-directory", "Working directory", "OK", "ok",
                                        true)));
        claim("each folder's words say it is found and its drive's free space",
                () -> assertThat(found).extracting(Row::words).allMatch(words -> words.matches(FOUND_WITH_FREE_SPACE)));
        claim("no other text of the section says free space, the converter, Docling or Ollama, or what was not checked",
                () -> assertThat(everyText).doesNotContain("Free space", "Converter", "Docling", "Ollama",
                        "not checked", "held by"));
        claim("and the window holds no Check", () -> assertThat(holdsACheck).isFalse());
        claim("a corpus root that is not there reads KO, in the ending red's class, and says so",
                () -> assertThat(missing.getFirst()).extracting(Row::id, Row::mark, Row::markClass, Row::words)
                        .containsExactly("corpus-root", "KO", "ko", "No such folder"));
    }

    @Test
    @Story("The Preflight section says a holder in words")
    @DisplayName("One process holding both folders is said once, Both held by, in words, its two lines the caption")
    void oneProcessHoldingBothFoldersIsSaidOnceInWordsItsTwoLinesTheCaption() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        Process holder = ChildForTests.builder("sleep").start();
        try {
            Thread.sleep(BEFORE_THE_LINES_MILLIS);
            OffsetDateTime started = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS);
            String command = " command=run " + corpus + " --db-dir=" + working;
            // the corpus root's lock is taken a second before the working directory's: each line has its own start
            String rootLine = "pid=" + holder.pid() + " started=" + iso(started.minusSeconds(1)) + command
                    + " root=" + corpus + " working-directory=" + working;
            String workingLine = "pid=" + holder.pid() + " started=" + iso(started) + command;
            writeLine(rootLockOf(corpus), rootLine);
            writeLine(working.resolve(WorkingDirectoryWrite.LOCK_FILE_NAME), workingLine);
            List<Row> read;
            try (WindowForTests window = shown(corpus, working, new RecordingDockerControl())) {
                read = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 3);
            }

            claim("the grid holds the corpus root's row, the working directory's, then one holder's row, and no holder"
                            + " row of either folder",
                    () -> assertThat(read).extracting(Row::id)
                            .containsExactly("corpus-root", "working-directory", "holder"));
            claim("the holder's row reads Both held by, KO in the ending red's class, the command, the pid and the"
                            + " time it started, in its own columns",
                    () -> assertThat(read.get(2)).extracting(Row::name, Row::mark, Row::markClass, Row::words,
                            Row::inItsColumns).containsExactly("Both held by", "KO", "ko",
                            "vespera run (pid " + holder.pid() + ") since " + hhmm(started), true));
            claim("and its caption is the corpus root's line whole, a line break, then the working directory's",
                    () -> assertThat(read.get(2).caption()).isEqualTo(rootLine + "\n" + workingLine));
        } finally {
            holder.destroyForcibly().waitFor(BOUND_SECONDS, TimeUnit.SECONDS);
        }
    }

    @Test
    @Story("The Preflight section says a holder in words")
    @DisplayName("Two holders are each said beneath their folder, in words, each one's line whole its caption")
    void twoHoldersAreEachSaidBeneathTheirFolderEachLineItsCaption() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        Process running = ChildForTests.builder("sleep").start();
        Process writing = ChildForTests.builder("sleep").start();
        try {
            Thread.sleep(BEFORE_THE_LINES_MILLIS);
            OffsetDateTime started = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS);
            String rootLine = "pid=" + running.pid() + " started=" + iso(started) + " command=run " + corpus
                    + " --db-dir=" + folder.resolve("elsewhere") + " root=" + corpus + " working-directory="
                    + folder.resolve("elsewhere");
            String workingLine = "pid=" + writing.pid() + " started=" + iso(started)
                    + " command=control-panel write profile.yaml";
            writeLine(rootLockOf(corpus), rootLine);
            writeLine(working.resolve(WorkingDirectoryWrite.LOCK_FILE_NAME), workingLine);
            List<Row> read;
            try (WindowForTests window = shown(corpus, working, new RecordingDockerControl())) {
                read = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 4);
            }

            claim("each folder's row is followed by its own holder's, and no row says both",
                    () -> assertThat(read).extracting(Row::id).containsExactly("corpus-root", "corpus-root-holder",
                            "working-directory", "working-directory-holder"));
            claim("the corpus root's holder reads Held by, KO, vespera run with its pid and time, its line whole the"
                            + " caption",
                    () -> assertThat(read.get(1)).extracting(Row::name, Row::mark, Row::markClass, Row::words,
                            Row::caption).containsExactly("Held by", "KO", "ko",
                            "vespera run (pid " + running.pid() + ") since " + hhmm(started), rootLine));
            claim("and the working directory's, another control panel's write, reads another control panel with its pid"
                            + " and time, its line whole the caption",
                    () -> assertThat(read.get(3)).extracting(Row::name, Row::mark, Row::markClass, Row::words,
                            Row::caption).containsExactly("Held by", "KO", "ko",
                            "another control panel (pid " + writing.pid() + ") since " + hhmm(started), workingLine));
        } finally {
            running.destroyForcibly().waitFor(BOUND_SECONDS, TimeUnit.SECONDS);
            writing.destroyForcibly().waitFor(BOUND_SECONDS, TimeUnit.SECONDS);
        }
    }

    @Test
    @Story("The Preflight section says a holder in words")
    @DisplayName("A holder line that cannot be read is said held, by a process whose line cannot be read, the line its caption")
    void aHolderLineThatCannotBeReadIsSaidHeldWithTheLineAsItsCaption() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        String unreadable = "held, by whom it does not say";
        writeLine(working.resolve(WorkingDirectoryWrite.LOCK_FILE_NAME), unreadable);
        List<Row> read;
        try (WindowForTests window = shown(corpus, working, new RecordingDockerControl())) {
            read = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 3);
        }

        claim("the working directory's holder's row follows its folder's, the last",
                () -> assertThat(read).extracting(Row::id)
                        .containsExactly("corpus-root", "working-directory", "working-directory-holder"));
        claim("it reads Held by, KO, a process whose line cannot be read, the line whole its caption",
                () -> assertThat(read.get(2)).extracting(Row::name, Row::mark, Row::words, Row::caption)
                        .containsExactly("Held by", "KO", "a process whose line cannot be read", unreadable));
    }

    @Test
    @Story("The Preflight section says Docling's image where Run would use another")
    @DisplayName("Docling's image is a row only where the last check found Docling running an image other than the Services field's")
    void doclingsImageIsARowOnlyWhereTheCheckFoundItRunningAnotherImage() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        RecordingDockerControl docker = new RecordingDockerControl().checkAnswering(keeping(ANOTHER_IMAGE, List.of()));
        List<Row> another;
        List<Row> none;
        List<Row> anotherAgain;
        List<Row> same;
        try (WindowForTests window = shown(corpus, working, docker)) {
            another = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 3);
            docker.checkAnswering(keeping("", List.of()));
            none = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 2);
            docker.checkAnswering(keeping(ANOTHER_IMAGE, List.of()));
            anotherAgain = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 3);
            docker.checkAnswering(keeping(NAMED_IMAGE, List.of()));
            same = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 2);
        }

        claim("a check keeping another image than the field's draws Docling's image's row last, KO, both images whole,"
                        + " and its caption",
                () -> assertThat(another.get(2)).extracting(Row::id, Row::name, Row::mark, Row::markClass, Row::words,
                        Row::caption, Row::inItsColumns).containsExactly("docling-image", "Docling's image", "KO", "ko",
                        "runs " + ANOTHER_IMAGE + "; Run would use " + NAMED_IMAGE, IMAGE_CAPTION, true));
        claim("a check keeping no image draws no such row",
                () -> assertThat(none).extracting(Row::id).containsExactly("corpus-root", "working-directory"));
        claim("another image kept again draws it again",
                () -> assertThat(anotherAgain).extracting(Row::id).last().isEqualTo("docling-image"));
        claim("and a check keeping the field's own image draws none",
                () -> assertThat(same).extracting(Row::id).containsExactly("corpus-root", "working-directory"));
    }

    @Test
    @Story("The Profile window offers the models the header's check found")
    @DisplayName("The Profile window's model choices offer the names the last check found Ollama listing, in its order")
    void theProfileWindowOffersTheModelsTheLastCheckFoundOllamaListing() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        List<String> listed = List.of("a-writer:7b", "an-embedder:latest");
        RecordingDockerControl docker = new RecordingDockerControl().checkAnswering(keeping("", listed));
        List<List<String>> offered;
        try (WindowForTests window = shown(corpus, working, docker)) {
            window.awaiting(root -> WindowForTests.node(root, "check-ollama-mark", Labeled.class).getText(),
                    "OK"::equals);
            window.openProfile();
            offered = window.readProfile(root -> List.of(
                    List.copyOf(choice(root, ProfileKey.GENERATION_MODEL).getItems()),
                    List.copyOf(choice(root, ProfileKey.EMBEDDING_MODEL).getItems())));
        }

        claim("the generation model's choice and the embedding model's each offer the two names, in Ollama's order",
                () -> assertThat(offered).containsExactly(listed, listed));
    }

    @Test
    @Issue("1003")
    @Link(name = "ADR-476", url = Adr.THE_WINDOWS_OWN_CHILD_DRAWS_NO_HOLDER_ROW_IN_THE_PREFLIGHT_SECTION, type = "adr")
    @Story("The Preflight section says a holder in words")
    @DisplayName("While the window's own child holds both folders no holder row is drawn, and another process holding them is still KO")
    void whileTheWindowsOwnChildHoldsBothFoldersNoHolderRowIsDrawnAndAnotherProcessIsStillKo() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        ControlPanelState state = WindowForTests.aState(folder.resolve(STATE), SleepingJar.runtime(),
                new RecordingDockerControl());
        state.hold(new LaunchValues(corpus.toString(), working.toString(), "", NAMED_IMAGE, "", "", "", ""));
        Process other = ChildForTests.builder("sleep").start();
        try {
            List<Row> byAnother;
            List<Row> byItsOwnChild;
            String everyTextByItsOwnChild;
            boolean ranThen;
            long child;
            OffsetDateTime started;
            try (WindowForTests window = WindowForTests.shown(state)) {
                assumeThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>())).as("the child is started")
                        .isEmpty();
                child = state.watchedChild().orElseThrow().pid();
                Thread.sleep(BEFORE_THE_LINES_MILLIS);
                started = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS);
                // first another live process's two lines, as the jar writes them, then the window's own child's
                writeBothLines(corpus, working, other.pid(), started);
                byAnother = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 3);
                writeBothLines(corpus, working, child, started);
                byItsOwnChild = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 2);
                everyTextByItsOwnChild = window.read(root -> WindowForTests.textUnder(root, "preflight-list"));
                ranThen = state.childRuns();
                state.stop();
            }
            String anotherSaid = "vespera run (pid " + other.pid() + ") since " + hhmm(started);
            String childNamed = "pid " + child;

            claim("another live process holding both folders is said once, Both held by, KO in the ending red's class,"
                            + " in its words",
                    () -> assertThat(byAnother.get(2)).extracting(Row::id, Row::name, Row::mark, Row::markClass,
                            Row::words).containsExactly("holder", "Both held by", "KO", "ko", anotherSaid));
            claim("the window's own child, still running, holding both folders by the same two lines, the grid holds"
                            + " the two folders' rows alone, each OK, and no holder row",
                    () -> {
                        assertThat(ranThen).as("whether the child still ran").isTrue();
                        assertThat(byItsOwnChild).extracting(Row::id, Row::mark)
                                .containsExactly(org.assertj.core.groups.Tuple.tuple("corpus-root", "OK"),
                                        org.assertj.core.groups.Tuple.tuple("working-directory", "OK"));
                    });
            claim("and no text of the section names the child's pid or says KO",
                    () -> assertThat(everyTextByItsOwnChild).doesNotContain(childNamed, "KO"));
        } finally {
            other.destroyForcibly().waitFor(BOUND_SECONDS, TimeUnit.SECONDS);
        }
    }

    @Test
    @Issue("1003")
    @Link(name = "ADR-476", url = Adr.THE_WINDOWS_OWN_CHILD_DRAWS_NO_HOLDER_ROW_IN_THE_PREFLIGHT_SECTION, type = "adr")
    @Story("The Preflight section says a holder in words")
    @DisplayName("A line is the window's own only while the snapshot's look finds its child running under that pid: another control panel's child, a line beside the child's, and the pid once the child is seen ended are each KO")
    void aLineIsTheWindowsOwnOnlyWhileTheLookFindsItsChildRunningUnderThatPid() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Path working = Files.createDirectories(folder.resolve("working"));
        ControlPanelState state = WindowForTests.aState(folder.resolve(STATE), SleepingJar.runtime(),
                new RecordingDockerControl());
        state.hold(new LaunchValues(corpus.toString(), working.toString(), "", NAMED_IMAGE, "", "", "", ""));
        HoldersGiven reader = new HoldersGiven(state);
        OffsetDateTime started = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        List<Row> anotherPanelsChild;
        List<Row> itsOwnChild;
        List<Row> beside;
        List<Row> onceEnded;
        long child;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            assumeThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>())).as("the child is started")
                    .isEmpty();
            child = state.watchedChild().orElseThrow().pid();
            long another = child + 1;
            // a line another control panel's child writes is a vespera run's like any other: its pid is not the child's
            reader.give(rootLine(corpus, working, another, started), workingLine(corpus, working, another, started));
            anotherPanelsChild = window.awaiting(ThePreflightSectionTest::rows,
                    rows -> rows.size() == 3 && rows.get(2).words().contains("pid " + another));
            reader.give(rootLine(corpus, working, child, started), workingLine(corpus, working, child, started));
            itsOwnChild = window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 2);
            reader.give(rootLine(corpus, working, child, started), workingLine(corpus, working, another, started));
            beside = window.awaiting(ThePreflightSectionTest::rows,
                    rows -> rows.size() == 3 && rows.get(2).id().equals("working-directory-holder"));
            reader.give(rootLine(corpus, working, child, started), workingLine(corpus, working, child, started));
            window.awaiting(ThePreflightSectionTest::rows, rows -> rows.size() == 2);
            // the child stopped and seen ended, a held line of its pid is a process the system gave that pid after
            state.stop();
            long ended = child;
            onceEnded = window.awaiting(ThePreflightSectionTest::rows,
                    rows -> rows.size() == 3 && rows.get(2).words().contains("pid " + ended));
        }
        long another = child + 1;
        String anotherSaid = "vespera run (pid " + another + ") since " + hhmm(started);
        String childSaid = "vespera run (pid " + child + ") since " + hhmm(started);
        String childsLines = rootLine(corpus, working, child, started) + "\n"
                + workingLine(corpus, working, child, started);
        String anothersLine = workingLine(corpus, working, another, started);

        claim("the window's child running, both lines naming another pid, as another control panel's child writes them,"
                        + " are Both held by, KO, vespera run with that pid",
                () -> assertThat(anotherPanelsChild.get(2)).extracting(Row::id, Row::name, Row::mark, Row::words)
                        .containsExactly("holder", "Both held by", "KO", anotherSaid));
        claim("both lines naming the pid of the child the look finds running draw no holder row",
                () -> assertThat(itsOwnChild).extracting(Row::id).containsExactly("corpus-root", "working-directory"));
        claim("the corpus root's line the child's and the working directory's another pid's: the child's draws nothing,"
                        + " and the other is said beneath its folder, Held by, KO, its line whole the caption",
                () -> {
                    assertThat(beside).extracting(Row::id)
                            .containsExactly("corpus-root", "working-directory", "working-directory-holder");
                    assertThat(beside.get(2)).extracting(Row::name, Row::mark, Row::markClass, Row::words,
                            Row::caption).containsExactly("Held by", "KO", "ko", anotherSaid, anothersLine);
                });
        claim("once the look finds the child ended, held lines naming its pid are another invocation's: Both held by, KO,"
                        + " the caption the two lines",
                () -> assertThat(onceEnded.get(2)).extracting(Row::id, Row::mark, Row::markClass, Row::words,
                        Row::caption).containsExactly("holder", "KO", "ko", childSaid, childsLines));
    }

    /**
     * The window's own reader, its snapshots' held lines replaced by those the test gives (ADR-469 §11): the look at the
     * child is the reader's own, so the section draws against the child as the window finds it.
     */
    private static final class HoldersGiven implements Reader {

        private final Looking real;
        private final AtomicReference<UnaryOperator<Snapshot>> replacing =
                new AtomicReference<>(UnaryOperator.identity());

        HoldersGiven(ControlPanelState state) {
            this.real = new Looking(state);
        }

        @Override
        public Snapshot read(Snapshot.Asked asked) {
            return replacing.get().apply(real.read(asked));
        }

        /** Every snapshot from the next holds {@code corpusRoot}'s and {@code workingDirectory}'s lines as held. */
        void give(String corpusRoot, String workingDirectory) {
            ControlPanelState.Holders given =
                    new ControlPanelState.Holders(Optional.of(workingDirectory), Optional.of(corpusRoot));
            replacing.set(read -> new Snapshot(read.look(), read.act(), read.asked(), read.child(),
                    new ControlPanelState.HolderLook(given, read.holders().foreign()), read.databaseBytes(),
                    read.models(), read.renderings(), read.statuses(), read.watched(), read.ownChild(), read.report(),
                    read.charts(), read.files(), read.corpusFolders(), read.written(), read.next(), read.effective(),
                    read.rows(), read.ending(), read.output()));
        }
    }

    /** The corpus root's line a {@code vespera run} of {@code pid} writes, its lock taken a second before the other. */
    private static String rootLine(Path corpus, Path working, long pid, OffsetDateTime started) {
        return "pid=" + pid + " started=" + iso(started.minusSeconds(1)) + " command=run " + corpus + " --db-dir="
                + working + " root=" + corpus + " working-directory=" + working;
    }

    /** The working directory's line a {@code vespera run} of {@code pid} writes. */
    private static String workingLine(Path corpus, Path working, long pid, OffsetDateTime started) {
        return "pid=" + pid + " started=" + iso(started) + " command=run " + corpus + " --db-dir=" + working;
    }

    /** Writes {@code pid}'s two lines into the corpus root's lock file and the working directory's {@code vespera.lock}. */
    private void writeBothLines(Path corpus, Path working, long pid, OffsetDateTime started) throws java.io.IOException {
        writeLine(rootLockOf(corpus), rootLine(corpus, working, pid, started));
        writeLine(working.resolve(WorkingDirectoryWrite.LOCK_FILE_NAME), workingLine(corpus, working, pid, started));
    }

    // ---- the window and its rows

    private WindowForTests shown(Path corpus, Path working, RecordingDockerControl docker) throws Exception {
        return shown(folder.resolve(STATE), corpus, working, docker);
    }

    /** The window over {@code corpus} and {@code working}, its state's files and folder of corpus-root locks under {@code under}. */
    private static WindowForTests shown(Path under, Path corpus, Path working, RecordingDockerControl docker)
            throws Exception {
        ControlPanelState state = WindowForTests.aState(under, SleepingJar.runtime(), docker);
        state.hold(new LaunchValues(corpus.toString(), working.toString(), "", NAMED_IMAGE, "", "", "", ""));
        WindowForTests window = WindowForTests.shown(state);
        return window;
    }

    /**
     * The corpus root's lock file, named as the jar names it, in the folder of corpus-root locks the state of
     * {@link #shown(Path, Path, RecordingDockerControl)} is given, {@code root-locks} under its folder.
     */
    private Path rootLockOf(Path corpus) throws java.io.IOException {
        return CorpusRootLockFile.in(Files.createDirectories(folder.resolve(STATE).resolve("root-locks")), corpus);
    }

    /** A check every row of which is OK, keeping {@code image} of Docling and {@code models} of Ollama. */
    private static DockerCheck keeping(String image, List<String> models) {
        return new DockerCheck(DockerCheck.Mark.OK,
                new DockerCheck.Service(DockerCheck.Mark.OK, DockerCheck.Where.THIS_MACHINE,
                        RecordingDockerControl.DOCLING_HERE),
                new DockerCheck.Service(DockerCheck.Mark.OK, DockerCheck.Where.THIS_MACHINE,
                        RecordingDockerControl.OLLAMA_HERE),
                DockerCheck.Mark.OK, DockerCheck.Mark.OK, image, models);
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<String> choice(Parent root, ProfileKey key) {
        return WindowForTests.node(root, "profile-" + key.key(), ComboBox.class);
    }

    /**
     * Preflight's rows, those of {@code preflight-list} then those of {@code preflight-services}, each grid's by their row
     * index: a row is a node {@code preflight-<row>} with its {@code -mark} and {@code -words} (ADR-483 §2).
     */
    private static List<Row> rows(Parent root) {
        List<Node> names = new ArrayList<>();
        for (String id : List.of("preflight-list", "preflight-services")) {
            GridPane grid = WindowForTests.node(root, id, GridPane.class);
            List<Node> ofTheGrid = new ArrayList<>();
            for (Node child : grid.getChildren()) {
                String childId = child.getId();
                if (childId != null && childId.startsWith("preflight-") && !childId.endsWith("-mark")
                        && !childId.endsWith("-words")) {
                    ofTheGrid.add(child);
                }
            }
            ofTheGrid.sort(Comparator.comparingInt(ThePreflightSectionTest::rowOf));
            names.addAll(ofTheGrid);
        }
        List<Row> rows = new ArrayList<>();
        for (Node name : names) {
            Node mark = WindowForTests.node(root, name.getId() + "-mark", Node.class);
            Node words = WindowForTests.node(root, name.getId() + "-words", Node.class);
            boolean inItsColumns = columnOf(name) == 0 && columnOf(mark) == 1 && columnOf(words) == 2
                    && rowOf(mark) == rowOf(name) && rowOf(words) == rowOf(name);
            rows.add(new Row(name.getId().substring("preflight-".length()), text(name), text(mark),
                    TheWindowChecksAndStartsNothingAsItOpensTest.markClass(mark), text(words),
                    WindowForTests.caption(words), inItsColumns));
        }
        return rows;
    }

    private static int rowOf(Node node) {
        return Objects.requireNonNullElse(GridPane.getRowIndex(node), 0);
    }

    private static int columnOf(Node node) {
        return Objects.requireNonNullElse(GridPane.getColumnIndex(node), 0);
    }

    private static String text(Node node) {
        return node instanceof TextInputControl input ? input.getText() : ((Labeled) node).getText();
    }

    private static String iso(OffsetDateTime at) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(at);
    }

    /** {@code at} as the section says a start of today: its hour and minute at the system's zone. */
    private static String hhmm(OffsetDateTime at) {
        return at.atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    private static void writeLine(Path lockFile, String line) throws java.io.IOException {
        Files.writeString(lockFile, line + System.lineSeparator(), StandardCharsets.UTF_8);
    }
}
