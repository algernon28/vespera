package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The window reads on a thread of its own and its toolkit's thread only draws (ADR-469): while a look of the reader's
 * is held, the toolkit's thread answers and the window shows the last snapshot drawn; once the look goes on, the window
 * draws what it read (§1, §9). As another working directory is chosen, the panes bound to it are cleared and disabled
 * until the look that reads it is drawn (§8, §10).
 *
 * <p>Each test shows the window as the control panel shows it, on the Headless platform (ADR-342 §6), reading through
 * {@link ReaderForTests}, which reads as the window's own reader does and holds the look the test arms; the machine's
 * folder lies under the test's folder, so that no test reads the folder the tests are started in.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("958")
@Link(name = "ADR-469", url = Adr.THE_WINDOW_READS_ON_A_THREAD_OF_ITS_OWN_AND_ITS_TOOLKITS_THREAD_ONLY_DRAWS, type = "adr")
class TheWindowReadsOffTheToolkitsThreadTest {

    private static final String USER = System.getProperty("user.name");

    /** The size of the database as the window first draws it, and as it is grown while a look is held, in bytes. */
    private static final int BEFORE = 1_000;
    private static final int AFTER = 2_000;

    /** How long the test holds the look: four of the reader's one-second looks. */
    private static final Duration HELD_FOR = Duration.ofSeconds(4);

    /** The longest one answer of the toolkit's may take while the look is held: half the time it is held. */
    private static final Duration ANSWERED_WITHIN = Duration.ofSeconds(2);

    /** How long the test waits for the look it armed to begin: the reader looks once a second. */
    private static final Duration A_LOOK_BEGINS_WITHIN = Duration.ofSeconds(10);

    /** How long the test waits for the window to draw what a look read. */
    private static final Duration DRAWN_WITHIN = Duration.ofSeconds(10);

    /** How often the toolkit is asked while the look is held. */
    private static final Duration ASKED_EVERY = Duration.ofMillis(100);

    /** The prefix of the id of each row the window draws for a value wanted, followed by its key. */
    private static final String ROW = "wanted-row-";

    /** The value the first working directory's file wants, and the value the second's wants. */
    private static final ProfileKey THE_FIRSTS = ProfileKey.RELEVANCE_SCORE_FLOOR;
    private static final ProfileKey THE_SECONDS = ProfileKey.BOILERPLATE_DOCUMENT_FREQUENCY_FLOOR;

    /** Whether every answer of the toolkit's came within the bound while the look was held, and what it showed last. */
    private record WhileHeld(boolean answeredInTime, String shown) {
    }

    /** What the rows of the values wanted show, and whether they can be changed, read at one instant. */
    private record Wanted(List<String> keys, boolean disabled) {
    }

    /**
     * What the main window and the Profile window show of the working directory chosen, read at one instant: the
     * values wanted, whether the ending's tab is there, whether the profile's form holds rows and is disabled, and
     * whether its Save and its Reset are each disabled (ADR-473 §4).
     */
    private record Drawn(Wanted wanted, boolean endingTab, boolean formHoldsRows, boolean formDisabled,
            boolean saveDisabled, boolean resetDisabled) {
    }

    /** A {@code vespera run} that ended, as its report says: completed, exit code 0, no step run. */
    private static final String AN_ENDED_RUN = "{\"ended\":true,\"exitCode\":0,\"outcome\":\"completed\","
            + "\"endedAt\":\"2026-12-07T10:00:00Z\",\"steps\":[]}";

    /** The pids of the invocations whose reports the first and the second working directory hold. */
    private static final long THE_FIRSTS_PID = 7_171;
    private static final long THE_SECONDS_PID = 7_272;

    /** What the list of folders not relevant draws, and whether it is disabled, read at one instant. */
    private record NotRelevantList(List<String> folders, boolean disabled) {
    }

    /**
     * What the Folders section draws of the working directory chosen, read at one instant: the folders the tree draws
     * under the corpus root and the folders not relevant listed, and whether the tree, its Save, the list of folders not
     * relevant and its Remove are disabled.
     */
    private record FoldersDrawn(List<String> tree, List<String> notRelevant, boolean treeDisabled,
            boolean saveDisabled, boolean notRelevantDisabled, boolean removeDisabled) {
    }

    /** What the working directory's files a Save or a Remove of the Folders section writes hold, as text. */
    private record Saved(String profile, String notRelevant) {
    }

    /** The two folders of the corpus root; the second working directory's profile does not walk the second. */
    private static final String KEPT = "kept";
    private static final String NOT_WALKED = "unticked";

    /** A folder both working directories list not relevant, and one the second alone lists. */
    private static final String LISTED_BY_BOTH = "a";
    private static final String LISTED_BY_THE_SECOND = "b";

    /** The folder the operator adds as not relevant. */
    private static final String NOT_RELEVANT = "a";

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("While a reading of the working directory waits, the window answers and shows what it drew last, and draws what was read once the reading goes on")
    void whileALookWaitsTheWindowAnswersAndDrawsTheNextSnapshotOnceItComes(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Files.write(working.resolve("vespera.db"), new byte[BEFORE]);
        ControlPanelState state = aStateOver(folder);
        state.hold(launchValues(folder, working));
        ReaderForTests reader = new ReaderForTests(state);
        Thread toolkit = HeadlessToolkit.onTheToolkit(Thread::currentThread);

        String before;
        boolean begun;
        String shownLast;
        long slowestNanos = 0;
        String after;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            before = window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::databaseSize, sized(BEFORE)::equals);
            reader.holdTheNextLook();
            try {
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                Files.write(working.resolve("vespera.db"), new byte[AFTER]);
                shownLast = before;
                long end = System.nanoTime() + HELD_FOR.toNanos();
                while (System.nanoTime() < end) {
                    long asked = System.nanoTime();
                    shownLast = window.read(TheWindowReadsOffTheToolkitsThreadTest::databaseSize);
                    slowestNanos = Math.max(slowestNanos, System.nanoTime() - asked);
                    Thread.sleep(ASKED_EVERY.toMillis());
                }
            } finally {
                reader.letGo();
            }
            after = window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::databaseSize, sized(AFTER)::equals);
        }
        WhileHeld whileHeld = new WhileHeld(Duration.ofNanos(slowestNanos).compareTo(ANSWERED_WITHIN) < 0, shownLast);
        Thread tookIt = reader.tookIt();

        claim("before the reading is held the window shows the database's first size, " + sized(BEFORE),
                () -> assertThat(before).isEqualTo(sized(BEFORE)));
        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds and is held, on a thread that is not the window's drawing thread",
                () -> assertThat(begun && tookIt != null && tookIt != toolkit).isTrue());
        claim("while the reading is held for " + HELD_FOR.toSeconds() + " seconds, the database grown meanwhile, the"
                        + " window answers every time within " + ANSWERED_WITHIN.toSeconds() + " seconds and still shows "
                        + sized(BEFORE),
                () -> assertThat(whileHeld).isEqualTo(new WhileHeld(true, sized(BEFORE))));
        claim("once the reading goes on, the window shows the size it read, " + sized(AFTER),
                () -> assertThat(after).isEqualTo(sized(AFTER)));
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("Choosing another working directory empties and disables what the window shows of it until that directory has been read, then shows its own")
    void aChoiceClearsAndDisablesTheWorkingDirectorysPanesUntilItsSnapshotIsDrawn(@TempDir Path folder) throws Exception {
        Path first = Files.createDirectories(folder.resolve("first"));
        Path second = Files.createDirectories(folder.resolve("second"));
        wants(first, THE_FIRSTS);
        wants(second, THE_SECONDS);
        ReportFixtures.write(first, THE_FIRSTS_PID, AN_ENDED_RUN);
        ReportFixtures.write(second, THE_SECONDS_PID, AN_ENDED_RUN);
        ControlPanelState state = aStateOver(folder);
        WorkingDirectoryList.store(WorkingDirectoryList.besides(LaunchValues.fileIn(folder.resolve("tmp"), USER)),
                USER, List.of(second), line -> { });
        state.hold(launchValues(folder, first));
        ReaderForTests reader = new ReaderForTests(state);

        Drawn asItOpened;
        Drawn whileHeld;
        Drawn read;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::wanted,
                    each -> each.keys().equals(List.of(THE_FIRSTS.key())));
            window.openProfile();
            asItOpened = awaitingDrawn(window, TheWindowReadsOffTheToolkitsThreadTest::allDrawn);
            reader.holdTheNextLook();
            try {
                choose(window, second);
                whileHeld = drawn(window);
            } finally {
                reader.letGo();
            }
            read = awaitingDrawn(window, each -> allDrawn(each) && each.wanted().keys().equals(List.of(THE_SECONDS.key())));
        }

        claim("as the window opens on the first working directory it draws the one value its file wants, enabled; the"
                        + " tab of how its last command ended; and the profile's rows, its Save and its Reset, enabled",
                () -> assertThat(asItOpened).isEqualTo(
                        new Drawn(new Wanted(List.of(THE_FIRSTS.key()), false), true, true, false, false, false)));
        claim("the second working directory chosen while the reading is held: no value wanted is drawn, neither the"
                        + " first's nor the second's, and the values wanted are disabled; no tab of how a command ended is"
                        + " there; and the profile's form holds no row and is disabled, its Save and its Reset with it"
                        + " (ADR-473 §4)",
                () -> assertThat(whileHeld).isEqualTo(
                        new Drawn(new Wanted(List.of(), true), false, false, true, true, true)));
        claim("once the reading goes on, the one value the second working directory's file wants is drawn, enabled; the"
                        + " tab of how its last command ended is there again; and the profile's rows are drawn,"
                        + " enabled, its Save and its Reset with them",
                () -> assertThat(read).isEqualTo(
                        new Drawn(new Wanted(List.of(THE_SECONDS.key()), false), true, true, false, false, false)));
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("Choosing another working directory and then the first again while a reading waits draws the first again once the reading goes on")
    void aChoiceBackToTheFolderLastReadIsDrawnAgainOnceItsSnapshotComes(@TempDir Path folder) throws Exception {
        Path first = Files.createDirectories(folder.resolve("first"));
        Path second = Files.createDirectories(folder.resolve("second"));
        wants(first, THE_FIRSTS);
        wants(second, THE_SECONDS);
        ReportFixtures.write(first, THE_FIRSTS_PID, AN_ENDED_RUN);
        ReportFixtures.write(second, THE_SECONDS_PID, AN_ENDED_RUN);
        ControlPanelState state = aStateOver(folder);
        WorkingDirectoryList.store(WorkingDirectoryList.besides(LaunchValues.fileIn(folder.resolve("tmp"), USER)),
                USER, List.of(second), line -> { });
        state.hold(launchValues(folder, first));
        ReaderForTests reader = new ReaderForTests(state);

        Drawn asItOpened;
        Drawn whileHeld;
        Drawn read;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::wanted,
                    each -> each.keys().equals(List.of(THE_FIRSTS.key())));
            window.openProfile();
            asItOpened = awaitingDrawn(window, TheWindowReadsOffTheToolkitsThreadTest::allDrawn);
            reader.holdTheNextLook();
            try {
                reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                choose(window, second);
                choose(window, first);
                whileHeld = drawn(window);
            } finally {
                reader.letGo();
            }
            read = awaitingDrawn(window, TheWindowReadsOffTheToolkitsThreadTest::allDrawn);
        }
        Drawn drawnOfTheFirst = new Drawn(new Wanted(List.of(THE_FIRSTS.key()), false), true, true, false, false,
                false);

        claim("as the window opens on the first working directory it draws the one value its file wants, the tab of how"
                        + " its last command ended and the profile's rows, all enabled, the profile's Save and Reset"
                        + " too",
                () -> assertThat(asItOpened).isEqualTo(drawnOfTheFirst));
        claim("the second working directory chosen and then the first again while the reading is held: nothing of"
                        + " either is drawn, and what is left is disabled, the profile's Save and Reset among it"
                        + " (ADR-473 §4)",
                () -> assertThat(whileHeld).isEqualTo(
                        new Drawn(new Wanted(List.of(), true), false, false, true, true, true)));
        claim("once the readings go on, the first working directory's value wanted, the tab of how its last command"
                        + " ended and the profile's rows are drawn again, enabled, the profile's Save and Reset with"
                        + " them",
                () -> assertThat(read).isEqualTo(drawnOfTheFirst));
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("Choosing another working directory empties and disables the tree of folders to read and the folders not relevant until that directory has been read, so that Save and Remove write nothing into it from the directory before")
    void aChoiceClearsAndDisablesTheFoldersSectionsFormUntilItsSnapshotIsDrawn(@TempDir Path folder) throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Files.createDirectories(corpus.resolve(KEPT));
        Files.createDirectories(corpus.resolve(NOT_WALKED));
        Path first = Files.createDirectories(folder.resolve("first"));
        Path second = Files.createDirectories(folder.resolve("second"));
        Files.writeString(first.resolve(NotRelevantFolders.FILE_NAME),
                NotRelevantFolders.render(List.of(LISTED_BY_BOTH)), StandardCharsets.UTF_8);
        Files.writeString(second.resolve(NotRelevantFolders.FILE_NAME),
                NotRelevantFolders.render(List.of(LISTED_BY_BOTH, LISTED_BY_THE_SECOND)), StandardCharsets.UTF_8);
        Files.writeString(second.resolve(ProfileEdit.FILE_NAME), ProfileEdit.rewrite(Optional.empty(),
                ProfileKey.FOLDERS_NOT_WALKED, NOT_WALKED, "set by the test"), StandardCharsets.UTF_8);
        Saved theSecondsBefore = saved(second);
        ControlPanelState state = aStateOver(folder);
        WorkingDirectoryList.store(WorkingDirectoryList.besides(LaunchValues.fileIn(folder.resolve("tmp"), USER)),
                USER, List.of(second), line -> { });
        state.hold(launchValues(folder, first));
        ReaderForTests reader = new ReaderForTests(state);

        FoldersDrawn asItOpened;
        FoldersDrawn whileHeld;
        Saved theSecondsWhileHeld;
        FoldersDrawn read;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            asItOpened = window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::foldersDrawn,
                    each -> each.tree().equals(List.of(KEPT, NOT_WALKED))
                            && each.notRelevant().equals(List.of(LISTED_BY_BOTH)) && !each.treeDisabled());
            reader.holdTheNextLook();
            try {
                reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                choose(window, second);
                whileHeld = window.read(TheWindowReadsOffTheToolkitsThreadTest::foldersDrawn);
                // Save and Remove pressed as the operator presses them; a disabled button's press does nothing
                window.act(root -> WindowForTests.node(root, "inclusions-save", Button.class).fire());
                window.act(root -> {
                    @SuppressWarnings("unchecked")
                    ListView<String> list = WindowForTests.node(root, "not-relevant-list", ListView.class);
                    if (list.getItems().contains(LISTED_BY_BOTH)) {
                        list.getSelectionModel().select(LISTED_BY_BOTH);
                    }
                    WindowForTests.node(root, "not-relevant-remove", Button.class).fire();
                });
                theSecondsWhileHeld = saved(second);
            } finally {
                reader.letGo();
            }
            read = window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::foldersDrawn,
                    each -> each.notRelevant().equals(List.of(LISTED_BY_BOTH, LISTED_BY_THE_SECOND))
                            && !each.treeDisabled() && !each.notRelevantDisabled());
        }

        claim("as the window opens on the first working directory, which lists no folder not walked, the tree draws the"
                        + " corpus root's two folders and the list the one folder not relevant the first lists, all enabled",
                () -> assertThat(asItOpened).isEqualTo(new FoldersDrawn(List.of(KEPT, NOT_WALKED),
                        List.of(LISTED_BY_BOTH), false, false, false, false)));
        claim("the second working directory chosen while the reading is held: the tree draws no folder, the list no"
                        + " folder not relevant, and the tree, its Save, the list and its Remove are disabled",
                () -> assertThat(whileHeld).isEqualTo(new FoldersDrawn(List.of(), List.of(), true, true, true, true)));
        claim("Save of the tree and Remove of " + LISTED_BY_BOTH + " pressed then write nothing into the second working"
                        + " directory: its profile still lists " + NOT_WALKED + " not walked, and its file of folders"
                        + " not relevant still lists both its folders",
                () -> assertThat(theSecondsWhileHeld).isEqualTo(theSecondsBefore));
        claim("once the reading goes on, the tree draws the corpus root's two folders and the list the second's two"
                        + " folders not relevant, all enabled",
                () -> assertThat(read).isEqualTo(new FoldersDrawn(List.of(KEPT, NOT_WALKED),
                        List.of(LISTED_BY_BOTH, LISTED_BY_THE_SECOND), false, false, false, false)));
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("A folder added as not relevant is drawn in the list once it is saved")
    void aFolderAddedAsNotRelevantIsDrawnInTheList(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        ControlPanelState state = aStateOver(folder);
        state.hold(launchValues(folder, working));
        ReaderForTests reader = new ReaderForTests(state);

        NotRelevantList before;
        NotRelevantList after;
        String saved;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            before = window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::notRelevant, each -> !each.disabled());
            window.act(root -> {
                WindowForTests.node(root, "not-relevant-folder", TextInputControl.class).setText(NOT_RELEVANT);
                WindowForTests.node(root, "not-relevant-add", Button.class).fire();
            });
            saved = Files.readString(working.resolve(NotRelevantFolders.FILE_NAME), StandardCharsets.UTF_8);
            after = window.awaiting(TheWindowReadsOffTheToolkitsThreadTest::notRelevant,
                    each -> each.folders().equals(List.of(NOT_RELEVANT)));
        }

        claim("as the window opens the working directory lists no folder not relevant, and the list is enabled",
                () -> assertThat(before).isEqualTo(new NotRelevantList(List.of(), false)));
        claim("Add pressed with " + NOT_RELEVANT + " typed: the working directory's file lists it",
                () -> assertThat(NotRelevantFolders.read(Optional.of(saved))).containsExactly(NOT_RELEVANT));
        claim("and the window's list of folders not relevant draws it",
                () -> assertThat(after).isEqualTo(new NotRelevantList(List.of(NOT_RELEVANT), false)));
    }

    // ---- the window

    /** What the header's database size line says. */
    private static String databaseSize(Parent root) {
        return WindowForTests.node(root, "database-size", TextInputControl.class).getText();
    }

    /** What the line says of a database of {@code bytes}, written as the window writes a size. */
    private static String sized(int bytes) {
        return "Database size: " + AnalysisReportView.bytes(BigDecimal.valueOf(bytes));
    }

    /** The keys of the rows of the values wanted, in order, and whether those rows are disabled. */
    private static Wanted wanted(Parent root) {
        Node rows = WindowForTests.node(root, "wanted", Node.class);
        List<String> keys = WindowForTests.every(root, "wanted", Node.class).stream().map(Node::getId)
                .filter(id -> id != null && id.startsWith(ROW)).map(id -> id.substring(ROW.length())).toList();
        return new Wanted(keys, rows.isDisabled());
    }

    /**
     * What the main window and the open Profile window show of the working directory chosen, the one read just after the
     * other; while a look is held nothing is drawn between the two.
     */
    private static Drawn drawn(WindowForTests window) throws Exception {
        Wanted wanted = window.read(TheWindowReadsOffTheToolkitsThreadTest::wanted);
        boolean endingTab = window.read(root -> HeadlessToolkit.tabWithId(root, "ending-tab").isPresent());
        boolean[] form = window.readProfile(root -> {
            Node body = WindowForTests.node(root, "profile-form", Node.class);
            boolean rows = HeadlessToolkit.everyNodeUnder(body).stream()
                    .anyMatch(each -> each.getStyleClass().contains("profile-row"));
            return new boolean[] {rows, body.isDisabled(),
                    WindowForTests.node(root, "profile-save", Button.class).isDisabled(),
                    WindowForTests.node(root, "profile-reset", Button.class).isDisabled()};
        });
        return new Drawn(wanted, endingTab, form[0], form[1], form[2], form[3]);
    }

    /** What {@link #drawn} reads once {@code until} holds of it, read again every tenth of a second; what it read last where {@link #DRAWN_WITHIN} passes first. */
    private static Drawn awaitingDrawn(WindowForTests window, Predicate<Drawn> until) throws Exception {
        long end = System.nanoTime() + DRAWN_WITHIN.toNanos();
        Drawn seen = drawn(window);
        while (!until.test(seen) && System.nanoTime() < end) {
            Thread.sleep(ASKED_EVERY.toMillis());
            seen = drawn(window);
        }
        return seen;
    }

    /** Whether everything {@link Drawn} reads is drawn and enabled. */
    private static boolean allDrawn(Drawn drawn) {
        return !drawn.wanted().keys().isEmpty() && !drawn.wanted().disabled() && drawn.endingTab()
                && drawn.formHoldsRows() && !drawn.formDisabled() && !drawn.saveDisabled() && !drawn.resetDisabled();
    }

    /** What the Folders section draws of the working directory chosen. */
    @SuppressWarnings("unchecked")
    private static FoldersDrawn foldersDrawn(Parent root) {
        TreeView<String> tree = WindowForTests.node(root, "inclusions-tree", TreeView.class);
        List<String> drawn = tree.getRoot() == null ? List.of()
                : tree.getRoot().getChildren().stream().map(TreeItem::getValue).toList();
        NotRelevantList listed = notRelevant(root);
        return new FoldersDrawn(drawn, listed.folders(), tree.isDisabled(),
                WindowForTests.node(root, "inclusions-save", Button.class).isDisabled(), listed.disabled(),
                WindowForTests.node(root, "not-relevant-remove", Button.class).isDisabled());
    }

    /** What {@code working}'s profile and file of folders not relevant hold, as text; empty where a file is not there. */
    private static Saved saved(Path working) throws Exception {
        return new Saved(textOf(working.resolve(ProfileEdit.FILE_NAME)),
                textOf(working.resolve(NotRelevantFolders.FILE_NAME)));
    }

    private static String textOf(Path file) throws Exception {
        return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
    }

    /** The folders the list of folders not relevant draws, in order, and whether the list is disabled. */
    @SuppressWarnings("unchecked")
    private static NotRelevantList notRelevant(Parent root) {
        ListView<String> list = WindowForTests.node(root, "not-relevant-list", ListView.class);
        return new NotRelevantList(List.copyOf(list.getItems()), list.isDisabled());
    }

    /** Chooses {@code folder}'s row in the list of working directories, as the operator does. */
    @SuppressWarnings("unchecked")
    private static void choose(WindowForTests window, Path folder) throws Exception {
        window.act(root -> {
            ListView<Path> list = WindowForTests.node(root, "working-directories", ListView.class);
            Path row = list.getItems().stream()
                    .filter(each -> ControlPanelState.namesTheSameFolder(each.toString(), folder.toString()))
                    .findFirst().orElseThrow(() -> new AssertionError("the list holds no row for " + folder));
            list.getSelectionModel().select(row);
        });
    }

    // ---- the state

    /** Writes {@code folder}'s {@code next-invocation.properties} as a {@code vespera run} wanting {@code key} writes it. */
    private static void wants(Path folder, ProfileKey key) throws Exception {
        Files.writeString(folder.resolve(NextInvocation.FILE_NAME),
                "invocation=run\nwants=" + key.key() + "\nanswer=false\n", StandardCharsets.UTF_8);
    }

    /** The launch values of a corpus root under {@code folder} and the working directory {@code working}. */
    private static LaunchValues launchValues(Path folder, Path working) throws Exception {
        return new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(), working.toString(), "",
                "", "", "", "", "");
    }

    /**
     * A state as {@link WindowForTests#aState} makes it, starting no child, its machine's folder
     * {@code <folder>/machine/.vespera} as {@code vespera.working-dir} set on the JVM names it.
     */
    private static ControlPanelState aStateOver(Path folder) throws Exception {
        ControlPanelState state = WindowForTests.aState(folder,
                new ChildRuntime(folder.resolve("java"), folder.resolve("vespera.jar")));
        state.useWorkingDirectoryDefault(WorkingDirectoryDefault.of(folder,
                Map.of("vespera.working-dir", folder.resolve("machine").resolve(".vespera").toString()), Map.of()));
        return state;
    }
}
