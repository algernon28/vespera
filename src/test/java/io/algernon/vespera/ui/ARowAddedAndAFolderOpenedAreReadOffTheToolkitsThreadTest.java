package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBoxTreeItem;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The two reads an act of the operator's once made on the toolkit's thread that the window's reader now makes (ADR-471):
 * the row of a working directory added to the list (§1), and the folders under a folder opened in the Folders section's
 * tree below what the reader listed (§2). While a look of the reader's is held, the toolkit's thread answers and draws
 * neither, which it could draw only by reading it itself; once the look goes on, the window draws what it read.
 *
 * <p>Each test shows the window as the control panel shows it, on the Headless platform (ADR-342 §6), reading through
 * {@link ReaderForTests}; the machine's folder lies under the test's folder, so that no test reads the folder the tests
 * are started in.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("982")
@Link(name = "ADR-471", url = Adr.A_ROW_ADDED_AND_A_FOLDER_OPENED_ARE_READ_BY_THE_READER, type = "adr")
class ARowAddedAndAFolderOpenedAreReadOffTheToolkitsThreadTest {

    /** How long the test waits for the look it armed to begin: the reader looks once a second. */
    private static final Duration A_LOOK_BEGINS_WITHIN = Duration.ofSeconds(10);

    /** The folder Browse chooses, by its name; it holds nothing, so its row says no invocation was made in it. */
    private static final String BROWSED = "Letters_20261120";

    /**
     * What the row of {@link #BROWSED} says once read, whole: its name, then no corpus root, no last invocation, no leg
     * reached and nothing next, as the row of a folder holding no report says them.
     */
    private static final String BROWSED_ROW_READ = BROWSED
            + " — corpus root: no run yet; last invocation: nothing yet; reached: none; next: nothing";

    /** The corpus root's two folders; the first holds {@link #UNDER_THE_FIRST}, below what the window lists at first. */
    private static final String THE_FIRST = "a";
    private static final String THE_SECOND = "z";
    private static final String UNDER_THE_FIRST = "b";

    /** The list's row of a folder: whether it is chosen, and what its cell says; null where no cell draws it. */
    private record Row(boolean chosen, String words) {
    }

    /** A folder of the tree: its name, and whether its box is ticked and not half-ticked. */
    private record Ticked(String name, boolean ticked) {
    }

    /** What the tree draws: the folders under {@link #THE_FIRST}, and {@link #THE_SECOND} with its box. */
    private record Tree(List<Ticked> underTheFirst, Ticked theSecond) {
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("A working directory chosen with Browse is listed, chosen, by its name alone until the window's reading has read it, and then with all its row says")
    void aWorkingDirectoryBrowsedForIsDrawnByItsNameUntilTheReaderReadsItsRow(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path browsed = Files.createDirectories(folder.resolve("work").resolve(BROWSED)).toAbsolutePath().normalize();
        ControlPanelState state = aStateOver(folder);
        state.hold(launchValues(folder, working));
        ReaderForTests reader = new ReaderForTests(state);

        boolean begun;
        Row whileHeld;
        Row read;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            // the Folders section opened, so that the list lays its cells out
            window.act(root -> WindowForTests.section(root, "folders").setExpanded(true));
            window.awaiting(root -> rowOf(root, working.toAbsolutePath().normalize()), each -> each.words() != null);
            window.dialogs.folderChosen = Optional.of(browsed);
            reader.holdTheNextLook();
            try {
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                window.act(root -> WindowForTests.node(root, "working-directory-browse", Button.class).fire());
                whileHeld = window.awaiting(root -> rowOf(root, browsed), each -> each.words() != null);
            } finally {
                reader.letGo();
            }
            read = window.awaiting(root -> rowOf(root, browsed), each -> BROWSED_ROW_READ.equals(each.words()));
        }

        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds and is held",
                () -> assertThat(begun).isTrue());
        claim("Browse pressed while the reading is held: the folder chosen is listed and chosen, and its row says its"
                        + " name, " + BROWSED + ", and nothing after it",
                () -> assertThat(whileHeld).isEqualTo(new Row(true, BROWSED)));
        claim("once the reading goes on, the row says all it says of a folder holding no report: " + BROWSED_ROW_READ,
                () -> assertThat(read).isEqualTo(new Row(true, BROWSED_ROW_READ)));
    }

    @Test
    @Story("The window stays responsive while it reads the working directory")
    @DisplayName("A folder opened in the tree of folders to read, below what the window listed, shows its folders once the window's reading has listed them, and no box the operator moved goes back")
    void aFolderOpenedBelowTheListingIsListedByTheReaderAndFilledInPlace(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Files.createDirectories(corpus.resolve(THE_FIRST).resolve(UNDER_THE_FIRST));
        Files.createDirectories(corpus.resolve(THE_SECOND));
        ControlPanelState state = aStateOver(folder);
        state.hold(launchValues(folder, working));
        ReaderForTests reader = new ReaderForTests(state);

        List<String> asItOpened;
        boolean begun;
        Tree whileHeld;
        Tree read;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            asItOpened = window.awaiting(ARowAddedAndAFolderOpenedAreReadOffTheToolkitsThreadTest::firstLevel,
                    each -> each.equals(List.of(THE_FIRST, THE_SECOND)));
            // unticked as the operator unticks it, and not saved
            window.act(root -> WindowForTests.folder(root, THE_SECOND).setSelected(false));
            reader.holdTheNextLook();
            try {
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                window.act(root -> WindowForTests.folder(root, THE_FIRST).setExpanded(true));
                whileHeld = window.read(ARowAddedAndAFolderOpenedAreReadOffTheToolkitsThreadTest::tree);
            } finally {
                reader.letGo();
            }
            read = window.awaiting(ARowAddedAndAFolderOpenedAreReadOffTheToolkitsThreadTest::tree,
                    each -> !each.underTheFirst().isEmpty());
        }

        claim("as the window opens the tree draws the corpus root's two folders, " + THE_FIRST + " and " + THE_SECOND,
                () -> assertThat(asItOpened).containsExactly(THE_FIRST, THE_SECOND));
        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds and is held",
                () -> assertThat(begun).isTrue());
        claim(THE_FIRST + " opened while the reading is held draws no folder under it, and " + THE_SECOND
                        + " stays unticked",
                () -> assertThat(whileHeld).isEqualTo(new Tree(List.of(), new Ticked(THE_SECOND, false))));
        claim("once the reading goes on, " + THE_FIRST + " draws its one folder, " + UNDER_THE_FIRST + ", ticked as "
                        + THE_FIRST + " is, and " + THE_SECOND + " is still unticked",
                () -> assertThat(read).isEqualTo(new Tree(List.of(new Ticked(UNDER_THE_FIRST, true)),
                        new Ticked(THE_SECOND, false))));
    }

    // ---- the window

    /** The list's row of {@code folder}: whether it is the row chosen, and what the cell that draws it says. */
    @SuppressWarnings("unchecked")
    private static Row rowOf(Parent root, Path folder) {
        ListView<Path> list = WindowForTests.node(root, "working-directories", ListView.class);
        String words = WindowForTests.every(root, "working-directories", ListCell.class).stream()
                .map(cell -> (ListCell<Path>) cell)
                .filter(cell -> !cell.isEmpty() && folder.equals(cell.getItem()))
                .map(ListCell::getText).filter(text -> text != null).findFirst().orElse(null);
        return new Row(folder.equals(list.getSelectionModel().getSelectedItem()), words);
    }

    /** The names of the folders the tree draws under the corpus root, in order. */
    @SuppressWarnings("unchecked")
    private static List<String> firstLevel(Parent root) {
        TreeView<String> tree = WindowForTests.node(root, "inclusions-tree", TreeView.class);
        return tree.getRoot() == null ? List.of() : tree.getRoot().getChildren().stream().map(TreeItem::getValue).toList();
    }

    /** What the tree draws under {@link #THE_FIRST}, opened or not, and of {@link #THE_SECOND}; nothing is opened here. */
    @SuppressWarnings("unchecked")
    private static Tree tree(Parent root) {
        TreeView<String> view = WindowForTests.node(root, "inclusions-tree", TreeView.class);
        List<TreeItem<String>> top = view.getRoot() == null ? List.of() : List.copyOf(view.getRoot().getChildren());
        List<Ticked> under = top.stream().filter(each -> THE_FIRST.equals(each.getValue())).findFirst()
                .map(first -> first.getChildren().stream().map(each -> ticked((CheckBoxTreeItem<String>) each)).toList())
                .orElse(List.of());
        Ticked second = top.stream().filter(each -> THE_SECOND.equals(each.getValue())).findFirst()
                .map(each -> ticked((CheckBoxTreeItem<String>) each)).orElse(null);
        return new Tree(under, second);
    }

    private static Ticked ticked(CheckBoxTreeItem<String> folder) {
        return new Ticked(folder.getValue(), folder.isSelected() && !folder.isIndeterminate());
    }

    // ---- the state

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
