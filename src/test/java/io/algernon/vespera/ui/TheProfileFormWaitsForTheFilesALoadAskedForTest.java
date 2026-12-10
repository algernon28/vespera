package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A load disables the Profile window's form until its snapshot is drawn, a form kept staying enabled (ADR-473): an
 * asking of the working directory's files again that draws the form anew disables its rows, Save and Reset from the act
 * until a snapshot of that act is drawn, and the form waiting holds no edit unsaved (§1, §3); a form Cancel keeps stays
 * enabled, and an edit typed in it while the load waits is kept (§2), read once Seed folder's row shows what the same
 * snapshot drew (§5); the control panel's window closed while a Save's load waits asks nothing (§3); and the Profile
 * window opened while a load waits shows the form disabled, opened for the first time or again (§1).
 *
 * <p>Each test shows the window as the control panel shows it, on the Headless platform (ADR-342 §6), with dialogs the
 * test answers, reading through {@link ReaderForTests}, which reads as the window's own reader does and holds the look
 * the test arms (ADR-469 §11): the reader slowed for as long as the test holds it. The machine's folder lies under the
 * test's folder, so that no test reads the folder the tests are started in.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("997")
@Link(name = "ADR-473", url = Adr.A_LOAD_DISABLES_THE_PROFILE_FORM_UNTIL_ITS_SNAPSHOT_IS_DRAWN, type = "adr")
class TheProfileFormWaitsForTheFilesALoadAskedForTest {

    /** How long the test waits for the look it armed to begin: the reader looks once a second. */
    private static final Duration A_LOOK_BEGINS_WITHIN = Duration.ofSeconds(10);

    /** The row the tests edit, by the id the form gives its control, and the space's key the file states at first. */
    private static final String THE_FIELD = "profile-" + ProfileKey.CONFLUENCE_SPACE_KEY.key();

    private static final String SPACE = "KT";

    /** The folder's title's row, by its control's id. */
    private static final String THE_TITLE_FIELD = "profile-" + ProfileKey.CONFLUENCE_FOLDER_TITLE.key();

    /** The folder's title another program writes into the file while a load waits. */
    private static final String TITLE_WRITTEN = "Written as the load waits";

    /** Seed folder's row in the control panel's window, by its control's id. */
    private static final String THE_SEED_ROWS_FIELD = "seed-" + ProfileKey.SEED_FOLDER.key();

    private static final String THE_TESTS_PROVENANCE = "set by the test";

    /** The space's keys the tests type, one for each edit. */
    private static final String FIRST_EDIT = "KT2";

    private static final String SECOND_EDIT = "KT3";

    private static final String CANCEL = "Cancel";

    /** The question ADR-389 §4 asks where a load finds an edit unsaved: its title, its sentence and its three answers. */
    private static final AnsweringDialogs.Chose THE_CHOICE = new AnsweringDialogs.Chose("The profile",
            "The profile has changes not saved in profile.yaml.", List.of("Save", "Discard", CANCEL));

    /**
     * What the Profile window's form shows of the space's key and the folder's title, and whether its rows, its Save and
     * its Reset are each disabled, read at one instant.
     */
    private record Form(String space, String title, boolean rowsDisabled, boolean saveDisabled,
            boolean resetDisabled) {

        /** The form showing {@code space} and {@code title}, its rows, Save and Reset each disabled where {@code disabled}. */
        static Form of(String space, String title, boolean disabled) {
            return new Form(space, title, disabled, disabled, disabled);
        }
    }

    @Test
    @Story("An edit of the profile is not lost by loading the files again")
    @DisplayName("A Save of the profile form disables the form, holding the value saved, until the files it asked for are drawn, and the profile window closed meanwhile closes asking nothing")
    void aSaveOfTheFormDisablesItUntilItsSnapshotIsDrawnAndClosingItMeanwhileAsksNothing(@TempDir Path folder)
            throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        aProfileNamingTheSpace(working);
        ControlPanelState state = aStateOver(folder, working);
        ReaderForTests reader = new ReaderForTests(state);

        boolean begun;
        Form whileHeld;
        boolean showingAfterClosed;
        int askedWhileHeld;
        Node drawnBefore;
        Form drawn;
        boolean drawnAnew;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.openProfile();
            window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, "", false)::equals);
            typed(window, FIRST_EDIT);
            drawnBefore = window.readProfile(root -> WindowForTests.node(root, THE_FIELD, Node.class));
            reader.holdTheNextLook();
            try {
                window.actOnProfile(root -> WindowForTests.node(root, "profile-save", Button.class).fire());
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                whileHeld = window.readProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form);
                showingAfterClosed = WindowForTests.closeAsTheOperatorDoes(window.profileWindow());
                askedWhileHeld = window.dialogs.choices.size();
            } finally {
                reader.letGo();
            }
            window.openProfile();
            drawn = window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(FIRST_EDIT, "", false)::equals);
            drawnAnew = window.readProfile(root -> WindowForTests.node(root, THE_FIELD, Node.class)) != drawnBefore;
        }

        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds of the Save and is held",
                () -> assertThat(begun).isTrue());
        claim("while it is held, the form holds the value saved, " + FIRST_EDIT + ", and its rows, its Save and its Reset"
                        + " are disabled",
                () -> assertThat(whileHeld).isEqualTo(Form.of(FIRST_EDIT, "", true)));
        claim("and the profile window, closed meanwhile as the operator closes it, closes asking nothing: the form waiting"
                        + " holds no edit unsaved",
                () -> {
                    assertThat(askedWhileHeld).isZero();
                    assertThat(showingAfterClosed).isFalse();
                });
        claim("once the reading goes on, the form opened again is drawn anew from it, its space's row another node,"
                        + " showing the value saved, its rows, Save and Reset enabled",
                () -> {
                    assertThat(drawn).isEqualTo(Form.of(FIRST_EDIT, "", false));
                    assertThat(drawnAnew).isTrue();
                });
    }

    @Test
    @Story("An edit of the profile is not lost by closing a window")
    @DisplayName("Closing the control panel's window while the files a Save of the profile form asked for wait asks nothing, the form waiting holding no edit unsaved")
    void closingTheCockpitWhileTheFilesASaveAskedForWaitAsksNothing(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        aProfileNamingTheSpace(working);
        ControlPanelState state = aStateOver(folder, working);
        ReaderForTests reader = new ReaderForTests(state);

        boolean begun;
        Form whileHeld;
        int askedWhileHeld;
        boolean cockpitShowing;
        boolean profileShowing;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.openProfile();
            window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, "", false)::equals);
            Stage profile = window.profileWindow();
            typed(window, FIRST_EDIT);
            reader.holdTheNextLook();
            try {
                window.actOnProfile(root -> WindowForTests.node(root, "profile-save", Button.class).fire());
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                whileHeld = window.readProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form);
                // the close request is answered on the toolkit's thread before this returns: a question would be
                // asked by now
                WindowForTests.closeAsTheOperatorDoes(window.stage);
                askedWhileHeld = window.dialogs.choices.size();
            } finally {
                reader.letGo();
            }
            cockpitShowing = window.closedAsTheOperatorDoesAndAwaited();
            profileShowing = HeadlessToolkit.onTheToolkit(profile::isShowing);
        }

        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds of the Save and is held, the form holding the value saved, disabled",
                () -> {
                    assertThat(begun).isTrue();
                    assertThat(whileHeld).isEqualTo(Form.of(FIRST_EDIT, "", true));
                });
        claim("the control panel's window, closed meanwhile as the operator closes it, asks nothing: the form waiting"
                        + " holds no edit unsaved, the value just saved not asked about again",
                () -> assertThat(askedWhileHeld).isZero());
        claim("and the control panel's window and the profile window close",
                () -> {
                    assertThat(cockpitShowing).isFalse();
                    assertThat(profileShowing).isFalse();
                });
    }

    @Test
    @Story("An edit of the profile is not lost by loading the files again")
    @DisplayName("A load of the working directory's files asked with no edit in the profile form disables the form until its snapshot is drawn, which shows what the file now states")
    void aLoadAskedWithNoEditDisablesTheFormUntilItsSnapshotDrawsWhatTheFileNowStates(@TempDir Path folder)
            throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path profileFile = aProfileNamingTheSpace(working);
        ControlPanelState state = aStateOver(folder, working);
        ReaderForTests reader = new ReaderForTests(state);

        boolean begun;
        Form whileHeld;
        int asked;
        Form drawn;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.openProfile();
            window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, "", false)::equals);
            writtenMeanwhile(profileFile, ProfileKey.CONFLUENCE_FOLDER_TITLE, TITLE_WRITTEN);
            reader.holdTheNextLook();
            try {
                loadTheFilesAgain(window);
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                whileHeld = window.readProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form);
            } finally {
                reader.letGo();
            }
            asked = window.dialogs.choices.size();
            drawn = window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, TITLE_WRITTEN, false)::equals);
        }

        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds of Seed folder's Save and is held",
                () -> assertThat(begun).isTrue());
        claim("while it is held, the form shows the folder's title as it was loaded, none, the title the other program"
                        + " wrote not yet read, and its rows, its Save and its Reset are disabled",
                () -> assertThat(whileHeld).isEqualTo(Form.of(SPACE, "", true)));
        claim("once the reading goes on, the form shows the title written, \"" + TITLE_WRITTEN + "\", its rows, Save and"
                        + " Reset enabled, nothing having been asked",
                () -> {
                    assertThat(drawn).isEqualTo(Form.of(SPACE, TITLE_WRITTEN, false));
                    assertThat(asked).isZero();
                });
    }

    @Test
    @Story("An edit of the profile is not lost by loading the files again")
    @DisplayName("The profile window opened for the first time while a load asked with no edit waits shows the form disabled until the load's snapshot is drawn")
    void theProfileWindowOpenedForTheFirstTimeWhileALoadWaitsShowsTheFormDisabled(@TempDir Path folder)
            throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path profileFile = aProfileNamingTheSpace(working);
        String seedFolder = Files.createDirectories(folder.resolve("seed")).toString();
        writtenMeanwhile(profileFile, ProfileKey.SEED_FOLDER, seedFolder);
        ControlPanelState state = aStateOver(folder, working);
        ReaderForTests reader = new ReaderForTests(state);

        String seedRow;
        boolean begun;
        Form opened;
        Form drawn;
        int asked;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            // the files drawn a first time, Seed folder's row showing them, the Profile window never opened
            seedRow = window.awaiting(root -> WindowForTests.node(root, THE_SEED_ROWS_FIELD, TextInputControl.class)
                    .getText(), seedFolder::equals);
            writtenMeanwhile(profileFile, ProfileKey.CONFLUENCE_FOLDER_TITLE, TITLE_WRITTEN);
            reader.holdTheNextLook();
            try {
                loadTheFilesAgain(window);
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                window.openProfile();
                opened = window.readProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form);
            } finally {
                reader.letGo();
            }
            drawn = window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, TITLE_WRITTEN, false)::equals);
            asked = window.dialogs.choices.size();
        }

        claim("the files are drawn a first time, Seed folder's row showing the folder the file states, the profile window"
                        + " never opened",
                () -> assertThat(seedRow).isEqualTo(seedFolder));
        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds of Seed folder's Save and is held; the profile window, opened for the first time"
                        + " meanwhile, shows the form as last drawn, the folder's title none, its rows, its Save and its"
                        + " Reset disabled",
                () -> {
                    assertThat(begun).isTrue();
                    assertThat(opened).isEqualTo(Form.of(SPACE, "", true));
                });
        claim("once the reading goes on, the form shows the title written, \"" + TITLE_WRITTEN + "\", its rows, Save and"
                        + " Reset enabled, nothing having been asked",
                () -> {
                    assertThat(drawn).isEqualTo(Form.of(SPACE, TITLE_WRITTEN, false));
                    assertThat(asked).isZero();
                });
    }

    @Test
    @Story("An edit of the profile is not lost by loading the files again")
    @DisplayName("The profile window closed, then opened again while a load asked with no edit waits, shows the form disabled until the load's snapshot is drawn")
    void theProfileWindowOpenedAgainWhileALoadWaitsShowsTheFormDisabled(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path profileFile = aProfileNamingTheSpace(working);
        ControlPanelState state = aStateOver(folder, working);
        ReaderForTests reader = new ReaderForTests(state);

        boolean showingAfterClosed;
        boolean begun;
        Form openedAgain;
        Form drawn;
        int asked;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.openProfile();
            window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, "", false)::equals);
            showingAfterClosed = WindowForTests.closeAsTheOperatorDoes(window.profileWindow());
            writtenMeanwhile(profileFile, ProfileKey.CONFLUENCE_FOLDER_TITLE, TITLE_WRITTEN);
            reader.holdTheNextLook();
            try {
                loadTheFilesAgain(window);
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                window.openProfile();
                openedAgain = window.readProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form);
            } finally {
                reader.letGo();
            }
            drawn = window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, TITLE_WRITTEN, false)::equals);
            asked = window.dialogs.choices.size();
        }

        claim("the profile window, opened on the form drawn and closed as the operator closes it, closes",
                () -> assertThat(showingAfterClosed).isFalse());
        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds of Seed folder's Save, asked with the window closed, and is held; the window opened"
                        + " again meanwhile shows the form as last drawn, the folder's title none, its rows, its Save"
                        + " and its Reset disabled",
                () -> {
                    assertThat(begun).isTrue();
                    assertThat(openedAgain).isEqualTo(Form.of(SPACE, "", true));
                });
        claim("once the reading goes on, the form shows the title written, \"" + TITLE_WRITTEN + "\", its rows, Save and"
                        + " Reset enabled, nothing having been asked",
                () -> {
                    assertThat(drawn).isEqualTo(Form.of(SPACE, TITLE_WRITTEN, false));
                    assertThat(asked).isZero();
                });
    }

    @Test
    @Story("An edit of the profile is not lost by loading the files again")
    @DisplayName("A profile form kept by Cancel as the files are loaded again stays enabled while the load waits, and an edit typed in it meanwhile is kept once the load's snapshot is drawn")
    void aFormKeptByCancelStaysEnabledAndAnEditTypedWhileTheLoadWaitsIsKept(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path profileFile = aProfileNamingTheSpace(working);
        String seedFolder = Files.createDirectories(folder.resolve("seed")).toString();
        ControlPanelState state = aStateOver(folder, working);
        ReaderForTests reader = new ReaderForTests(state);

        boolean begun;
        Form whileHeld;
        String seedRow;
        Form kept;
        List<AnsweringDialogs.Chose> asked;
        try (WindowForTests window = WindowForTests.shown(state, reader)) {
            window.openProfile();
            window.awaitingProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form,
                    Form.of(SPACE, "", false)::equals);
            typed(window, FIRST_EDIT);
            writtenMeanwhile(profileFile, ProfileKey.SEED_FOLDER, seedFolder);
            window.dialogs.chosen = Optional.of(CANCEL);
            reader.holdTheNextLook();
            try {
                loadTheFilesAgain(window);
                begun = reader.begunWithin(A_LOOK_BEGINS_WITHIN);
                whileHeld = window.readProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form);
                typed(window, SECOND_EDIT);
            } finally {
                reader.letGo();
            }
            // Seed folder's row showing the folder the file now states is the load's snapshot drawn (ADR-473 §5)
            seedRow = window.awaiting(root -> WindowForTests.node(root, THE_SEED_ROWS_FIELD, TextInputControl.class)
                    .getText(), seedFolder::equals);
            kept = window.readProfile(TheProfileFormWaitsForTheFilesALoadAskedForTest::form);
            asked = List.copyOf(window.dialogs.choices);
        }

        claim("a reading of the working directory begins within " + A_LOOK_BEGINS_WITHIN.toSeconds()
                        + " seconds of Seed folder's Save and is held, the question asked once and answered Cancel",
                () -> {
                    assertThat(begun).isTrue();
                    assertThat(asked).containsExactly(THE_CHOICE);
                });
        claim("while it is held, the form kept holds the edit, " + FIRST_EDIT + ", its rows, Save and Reset enabled",
                () -> assertThat(whileHeld).isEqualTo(Form.of(FIRST_EDIT, "", false)));
        claim("once the reading goes on and its snapshot is drawn, Seed folder's row showing the folder the file now"
                        + " states, the form holds the edit typed while it was held, " + SECOND_EDIT + ", enabled, and not"
                        + " the file's " + SPACE,
                () -> {
                    assertThat(seedRow).isEqualTo(seedFolder);
                    assertThat(kept).isEqualTo(Form.of(SECOND_EDIT, "", false));
                });
    }

    // ---- reading and acting

    /** What the Profile window's form shows and whether its parts are disabled. */
    private static Form form(Parent root) {
        return new Form(WindowForTests.node(root, THE_FIELD, TextInputControl.class).getText(),
                WindowForTests.node(root, THE_TITLE_FIELD, TextInputControl.class).getText(),
                WindowForTests.node(root, "profile-form", Node.class).isDisabled(),
                WindowForTests.node(root, "profile-save", Button.class).isDisabled(),
                WindowForTests.node(root, "profile-reset", Button.class).isDisabled());
    }

    /** Types {@code value} in the space's field of the Profile window, leaving it unsaved. */
    private static void typed(WindowForTests window, String value) throws Exception {
        window.actOnProfile(root -> WindowForTests.node(root, THE_FIELD, TextInputControl.class).setText(value));
    }

    /**
     * Has the control panel load the working directory's files again, as Seed folder's Save does after it saves, which
     * here writes nothing, the row being as the file stated it when it was loaded.
     */
    private static void loadTheFilesAgain(WindowForTests window) throws Exception {
        window.act(root -> {
            WindowForTests.section(root, "seed-folder").setExpanded(true);
            WindowForTests.node(root, "seed-folder-save", Button.class).fire();
        });
    }

    // ---- the state

    /** {@code working}'s {@code profile.yaml}, naming the space {@link #SPACE} with the test's provenance. */
    private static Path aProfileNamingTheSpace(Path working) throws Exception {
        return Files.writeString(working.resolve(ProfileEdit.FILE_NAME), ProfileEdit.rewrite(Optional.empty(),
                ProfileKey.CONFLUENCE_SPACE_KEY, SPACE, THE_TESTS_PROVENANCE), StandardCharsets.UTF_8);
    }

    /** Writes {@code value} for {@code key} into {@code profileFile}, as another program does, with the test's provenance. */
    private static void writtenMeanwhile(Path profileFile, ProfileKey key, String value) throws Exception {
        Files.writeString(profileFile, ProfileEdit.rewrite(Optional.of(Files.readString(profileFile,
                StandardCharsets.UTF_8)), key, value, THE_TESTS_PROVENANCE), StandardCharsets.UTF_8);
    }

    /**
     * A state as {@link WindowForTests#aState} makes it, starting no child, over a corpus root under {@code folder} and
     * the working directory {@code working}, its machine's folder {@code <folder>/machine/.vespera}.
     */
    private static ControlPanelState aStateOver(Path folder, Path working) throws Exception {
        ControlPanelState state = WindowForTests.aState(folder,
                new ChildRuntime(folder.resolve("java"), folder.resolve("vespera.jar")));
        state.useWorkingDirectoryDefault(WorkingDirectoryDefault.of(folder,
                Map.of("vespera.working-dir", folder.resolve("machine").resolve(".vespera").toString()), Map.of()));
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(), working.toString(),
                "", "", "", "", "", ""));
        return state;
    }
}
