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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Publish checks the Confluence values a publish reads before it asks for the API token (ADR-487): by the rule the jar
 * refuses with, read from {@code profile.yaml} as the window last drew it. A missing email is asked for beside the token,
 * in one dialog, and saved as {@code confluenceEmail} before the publish starts; Cancel, or either field left blank,
 * saves nothing and starts nothing. A missing site, space or parent, or a parent named twice, disables Confluence's box,
 * unticked, and a line beside it names what to set in the Profile window; Publish then asks for nothing, and the website
 * alone is published as before.
 *
 * <p>The child that reads the email is a jar of the tests' own, {@link AnEmailCheckingChildForTests}, which reads
 * {@code profile.yaml} as it starts and says by its exit code what it found; where no email is asked, the child is
 * {@link ATokenCheckingChildForTests}.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1012")
@Link(name = "ADR-487", url = Adr.PUBLISH_CHECKS_THE_CONFLUENCE_VALUES_BEFORE_THE_TOKEN, type = "adr")
@Link(name = "ADR-359", url = Adr.THE_PUBLISH_READS_ITS_CONFLUENCE_VALUES_FROM_THE_PROFILE_AND_THE_CONTROL_PANEL_PASSES_THE_TOKEN, type = "adr")
class PublishChecksTheConfluenceValuesBeforeTheTokenTest {

    /** A generation run's folder, as the trees under the working directory's {@code deliverable} folder are named. */
    private static final String A_RUN = "abcdef0123456789";

    /** The latest run and an earlier one, and the generation runs each reached, as their trees' folders are named. */
    private static final String LATEST = "20261112T080000Z";

    private static final String EARLIER = "20261111T080000Z";

    private static final String LATEST_RUN = "aaaa000000000001";

    private static final String EARLIER_RUN = "bbbb000000000002";

    private static final String USER = System.getProperty("user.name");

    private static final String TOKEN = ATokenCheckingChildForTests.TOKEN;

    private static final String EMAIL_TYPED = AnEmailCheckingChildForTests.EMAIL_TYPED;

    /** The four plain values a profile of these tests may state, synthetic. */
    private static final String SITE = "https://example.atlassian.net";

    private static final String SPACE = "KT";

    private static final String PARENT_TITLE = "Release notes";

    private static final String PARENT_ID = "123456789";

    private static final String EMAIL_STATED = "someone@example.com";

    /** The root page's title typed in the Profile window and left unsaved. */
    private static final String ROOT_TITLE_EDITED = "Hand-overs {language}";

    /** The email typed in the Profile window and left unsaved, other than the one typed in Publish's dialog. */
    private static final String EMAIL_EDITED = "edited@example.com";

    /** The Profile window's refusal of a Save of the email, the file having changed it since the form was drawn (ADR-330 §5). */
    private static final String THE_EMAIL_CHANGED_SINCE_DRAWN = ProfileKey.CONFLUENCE_EMAIL.key() + " is not saved:"
            + " profile.yaml has changed this value since the page was drawn; look at it and save again";

    /** The provenance the test states its values with, and the one the window saves a value it changed with (ADR-343 §2). */
    private static final String THE_TESTS_PROVENANCE = "set by the test";

    private static final String SET_IN_THE_CONTROL_PANEL = "set in the control panel";

    /** The dialog asking for the email beside the token: its title and its sentence. */
    private static final AnsweringDialogs.EmailAndTokenAsked THE_EMAIL_AND_TOKEN_DIALOG =
            new AnsweringDialogs.EmailAndTokenAsked("Publish to Confluence", "profile.yaml names no email for the"
                    + " Confluence account. Type the account's email, which is saved as confluenceEmail in the Profile"
                    + " window, and its API token, which is passed to this publish alone and kept nowhere:");

    /** The window's outcome where the dialog is cancelled, or a field of it left blank. */
    private static final String NOT_BOTH_TYPED = "Publish is not started: the email and the API token were not both typed";

    /** The window's outcome where Publish is pressed with no box ticked (ADR-345 §4). */
    private static final String NO_DESTINATION_TICKED = "Publish is not started: no destination is ticked";

    /** The line beside Confluence's box disabled, for the site missing, for the three keys missing, and for the parent named twice. */
    private static final String THE_SITE_MISSING = "Confluence cannot be ticked: confluenceBaseUrl is not set. Set it in"
            + " the Profile window.";

    private static final String THREE_KEYS_MISSING = "Confluence cannot be ticked: confluenceBaseUrl, confluenceSpaceKey,"
            + " confluenceFolderId or confluenceFolderTitle are not set. Set each key in the Profile window.";

    private static final String THE_PARENT_NAMED_TWICE = "Confluence cannot be ticked: the parent is named both by"
            + " confluenceFolderId and by confluenceFolderTitle. Clear one in the Profile window.";

    /** ADR-389 §4's question, asked where the Profile window holds an edit unsaved as the files are loaded again. */
    private static final AnsweringDialogs.Chose THE_QUESTION = new AnsweringDialogs.Chose("The profile",
            "The profile has changes not saved in profile.yaml.", List.of("Save", "Discard", "Cancel"));

    /** The jars of {@link ATokenCheckingChildForTests} and {@link AnEmailCheckingChildForTests}, written once for the test JVM. */
    private static Path tokenCheckingJar;

    private static Path emailCheckingJar;

    /** Confluence's box as drawn: whether it is disabled, and whether it is ticked. */
    private record Box(boolean disabled, boolean ticked) {
    }

    private static final Box DISABLED_AND_UNTICKED = new Box(true, false);

    private static final Box ENABLED_AND_TICKED = new Box(false, true);

    @Test
    @Story("Publish asks for a missing email with the token, and saves it")
    @DisplayName("With no email in the profile, Publish to Confluence asks once for the email and the token in one dialog, saves the email in profile.yaml as set in the control panel before the publish starts, and writes the token nowhere")
    void aMissingEmailIsAskedWithTheTokenAndSavedBeforeTheChildStarts(@TempDir Path folder) throws Exception {
        Path working = aWorkingDirectoryDrawing(folder, "confluence");
        Path profile = aProfile(working, Map.of(ProfileKey.CONFLUENCE_BASE_URL, SITE,
                ProfileKey.CONFLUENCE_SPACE_KEY, SPACE, ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE));
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), emailCheckingJar()));

        Box box;
        boolean ended;
        Optional<Ending> ending;
        List<AnsweringDialogs.EmailAndTokenAsked> asked;
        List<String> tokenAloneAsked;
        List<String> shown;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.emailAndTokenTyped = Optional.of(new Dialogs.EmailAndToken("  " + EMAIL_TYPED + " ", TOKEN));
            window.dialogs.typed = Optional.of(TOKEN);
            box = window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    ENABLED_AND_TICKED::equals);
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            ended = WindowForTests.within(() -> state.ending().isPresent());
            ending = state.ending();
            asked = List.copyOf(window.dialogs.emailAndTokenAsked);
            tokenAloneAsked = List.copyOf(window.dialogs.maskedAsked);
            shown = window.read(PublishChecksTheConfluenceValuesBeforeTheTokenTest::everyText);
        }

        claim("the site, the space and the parent being set, Confluence's box is enabled and ticked",
                () -> assertThat(box).isEqualTo(ENABLED_AND_TICKED));
        claim("Publish asked once, in one dialog, for the email and the token, in that dialog's title and sentence",
                () -> assertThat(asked).containsExactly(THE_EMAIL_AND_TOKEN_DIALOG));
        claim("and did not ask for the token alone",
                () -> assertThat(tokenAloneAsked).isEmpty());
        claim("profile.yaml states the email typed, its blanks removed, saved as set in the control panel, and the site,"
                        + " the space and the parent as the test wrote them",
                () -> assertThat(ProfileEdit.read(Files.readString(profile, StandardCharsets.UTF_8))).isEqualTo(Map.of(
                        ProfileKey.CONFLUENCE_BASE_URL, new ProfileEdit.Stated(SITE, THE_TESTS_PROVENANCE),
                        ProfileKey.CONFLUENCE_SPACE_KEY, new ProfileEdit.Stated(SPACE, THE_TESTS_PROVENANCE),
                        ProfileKey.CONFLUENCE_FOLDER_TITLE, new ProfileEdit.Stated(PARENT_TITLE, THE_TESTS_PROVENANCE),
                        ProfileKey.CONFLUENCE_EMAIL, new ProfileEdit.Stated(EMAIL_TYPED, SET_IN_THE_CONTROL_PANEL))));
        claim("the child, reading profile.yaml as it started, found the email typed there and the token in its"
                        + " environment: it exits " + AnEmailCheckingChildForTests.AS_EXPECTED + " where it found both, "
                        + AnEmailCheckingChildForTests.NO_EMAIL + " where profile.yaml stated no email and "
                        + AnEmailCheckingChildForTests.NOT_AS_EXPECTED + " otherwise",
                () -> assertThat(List.of(ended, ending.map(Ending::exitCode)))
                        .containsExactly(true, Optional.of(AnEmailCheckingChildForTests.AS_EXPECTED)));
        claim("no file under the test's folder holds the token, profile.yaml among them",
                () -> assertThat(everyFileUnder(folder)).isNotEmpty().allSatisfy(file -> assertThat(
                                new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1))
                        .as(file.toString()).doesNotContain(TOKEN)));
        claim("and no text of the window holds it",
                () -> assertThat(shown).isNotEmpty().noneMatch(text -> text.contains(TOKEN)));
    }

    @Test
    @Story("Publish asks for a missing email with the token, and saves it")
    @DisplayName("The dialog asking for the email and the token, cancelled, then answered with a blank email, then with a blank token, each time saves nothing, starts nothing and says the two were not both typed")
    void cancelledOrAnsweredWithBlanksTheDialogSavesAndStartsNothing(@TempDir Path folder) throws Exception {
        Path working = aWorkingDirectoryDrawing(folder, "confluence");
        Path profile = aProfile(working, Map.of(ProfileKey.CONFLUENCE_BASE_URL, SITE,
                ProfileKey.CONFLUENCE_SPACE_KEY, SPACE, ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE));
        byte[] asWritten = Files.readAllBytes(profile);
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), emailCheckingJar()));

        List<String> outcomes = new ArrayList<>();
        List<Boolean> started = new ArrayList<>();
        List<AnsweringDialogs.EmailAndTokenAsked> asked;
        List<String> tokenAloneAsked;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.typed = Optional.of(TOKEN);
            window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    ENABLED_AND_TICKED::equals);
            for (Optional<Dialogs.EmailAndToken> answer : List.of(Optional.<Dialogs.EmailAndToken>empty(),
                    Optional.of(new Dialogs.EmailAndToken("   ", TOKEN)),
                    Optional.of(new Dialogs.EmailAndToken(EMAIL_TYPED, "  ")))) {
                window.dialogs.emailAndTokenTyped = answer;
                window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
                outcomes.add(window.read(root -> WindowForTests.node(root, "outcome", TextInputControl.class).getText()));
                started.add(state.childRuns() || state.ending().isPresent());
            }
            asked = List.copyOf(window.dialogs.emailAndTokenAsked);
            tokenAloneAsked = List.copyOf(window.dialogs.maskedAsked);
        }

        claim("each of the three Publishes asked once for the email and the token, and never for the token alone",
                () -> {
                    assertThat(asked).containsExactly(THE_EMAIL_AND_TOKEN_DIALOG, THE_EMAIL_AND_TOKEN_DIALOG,
                            THE_EMAIL_AND_TOKEN_DIALOG);
                    assertThat(tokenAloneAsked).isEmpty();
                });
        claim("each said that the email and the token were not both typed",
                () -> assertThat(outcomes).containsExactly(NOT_BOTH_TYPED, NOT_BOTH_TYPED, NOT_BOTH_TYPED));
        claim("none started a child",
                () -> assertThat(started).containsExactly(false, false, false));
        claim("and profile.yaml is byte for byte as the test wrote it",
                () -> assertThat(Files.readAllBytes(profile)).isEqualTo(asWritten));
    }

    @Test
    @Story("A Confluence value the profile lacks disables Confluence's box")
    @DisplayName("With no site in the profile, Confluence's box is disabled and unticked, a line beside it names confluenceBaseUrl and the Profile window, and Publish asks for nothing and starts nothing")
    void aMissingBaseUrlDisablesTheBoxSayingWhyAndPublishAsksNothing(@TempDir Path folder) throws Exception {
        Path working = aWorkingDirectoryDrawing(folder, "confluence");
        aProfile(working, Map.of(ProfileKey.CONFLUENCE_SPACE_KEY, SPACE,
                ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE, ProfileKey.CONFLUENCE_EMAIL, EMAIL_STATED));
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), tokenCheckingJar()));

        Box box;
        String line;
        String outcome;
        boolean started;
        List<String> tokenAloneAsked;
        List<AnsweringDialogs.EmailAndTokenAsked> emailAsked;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.typed = Optional.of(TOKEN);
            window.dialogs.emailAndTokenTyped = Optional.of(new Dialogs.EmailAndToken(EMAIL_TYPED, TOKEN));
            box = window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    DISABLED_AND_UNTICKED::equals);
            line = window.read(PublishChecksTheConfluenceValuesBeforeTheTokenTest::lineShown);
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            outcome = window.read(root -> WindowForTests.node(root, "outcome", TextInputControl.class).getText());
            started = state.childRuns() || state.ending().isPresent();
            tokenAloneAsked = List.copyOf(window.dialogs.maskedAsked);
            emailAsked = List.copyOf(window.dialogs.emailAndTokenAsked);
        }

        claim("Confluence's box is disabled and not ticked",
                () -> assertThat(box).isEqualTo(DISABLED_AND_UNTICKED));
        claim("the line beside it shows, naming confluenceBaseUrl and the Profile window",
                () -> assertThat(line).isEqualTo(THE_SITE_MISSING));
        claim("Publish pressed asked for no token and no email",
                () -> assertThat(List.of(tokenAloneAsked, emailAsked)).containsExactly(List.of(), List.of()));
        claim("started nothing",
                () -> assertThat(started).isFalse());
        claim("and said no destination is ticked",
                () -> assertThat(outcome).isEqualTo(NO_DESTINATION_TICKED));
    }

    @Test
    @Story("A Confluence value the profile lacks disables Confluence's box")
    @DisplayName("With no profile.yaml, the line beside Confluence's disabled box names the site, the space and the parent, not the email; with the parent named both by number and by title, it says so")
    void noProfileNamesTheThreeKeysAndAParentNamedTwiceIsSaidSo(@TempDir Path folder) throws Exception {
        Path withNoProfile = Files.createDirectories(folder.resolve("first"));
        aWorkingDirectoryDrawing(withNoProfile, "confluence");
        Path namingTwice = Files.createDirectories(folder.resolve("second"));
        Path working = aWorkingDirectoryDrawing(namingTwice, "confluence");
        aProfile(working, Map.of(ProfileKey.CONFLUENCE_BASE_URL, SITE, ProfileKey.CONFLUENCE_SPACE_KEY, SPACE,
                ProfileKey.CONFLUENCE_FOLDER_ID, PARENT_ID, ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE,
                ProfileKey.CONFLUENCE_EMAIL, EMAIL_STATED));

        List<Box> boxes = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        for (Path each : List.of(withNoProfile, namingTwice)) {
            ControlPanelState state = aStateOver(each, each.resolve("working"),
                    new ChildRuntime(java(), tokenCheckingJar()));
            try (WindowForTests window = WindowForTests.shown(state)) {
                boxes.add(window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                        DISABLED_AND_UNTICKED::equals));
                lines.add(window.read(PublishChecksTheConfluenceValuesBeforeTheTokenTest::lineShown));
            }
        }

        claim("in both working directories Confluence's box is disabled and not ticked",
                () -> assertThat(boxes).containsExactly(DISABLED_AND_UNTICKED, DISABLED_AND_UNTICKED));
        claim("with no profile.yaml the line names the site, the space and the parent, in the jar's order, and not the"
                        + " email; with the parent named twice it says so",
                () -> assertThat(lines).containsExactly(THREE_KEYS_MISSING, THE_PARENT_NAMED_TWICE));
    }

    @Test
    @Story("A Confluence value the profile lacks disables Confluence's box")
    @Link(name = "ADR-389", url = Adr.THE_PROFILE_IS_EDITED_IN_A_WINDOW_OF_ITS_OWN, type = "adr")
    @DisplayName("Once the Profile window saves the site the profile lacked, Confluence's box is enabled and ticked, and the line beside it is hidden")
    void theBoxIsEnabledAndTickedOnceTheProfileWindowSavesTheSite(@TempDir Path folder) throws Exception {
        Path working = aWorkingDirectoryDrawing(folder, "confluence");
        aProfile(working, Map.of(ProfileKey.CONFLUENCE_SPACE_KEY, SPACE,
                ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE, ProfileKey.CONFLUENCE_EMAIL, EMAIL_STATED));
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), tokenCheckingJar()));

        Box before;
        Box after;
        String lineAfter;
        try (WindowForTests window = WindowForTests.shown(state)) {
            before = window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    DISABLED_AND_UNTICKED::equals);
            window.openProfile();
            window.actOnProfile(root -> WindowForTests.node(root, "profile-" + ProfileKey.CONFLUENCE_BASE_URL.key(),
                    TextInputControl.class).setText(SITE));
            window.actOnProfile(root -> WindowForTests.node(root, "profile-save", Button.class).fire());
            after = window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    ENABLED_AND_TICKED::equals);
            lineAfter = window.read(PublishChecksTheConfluenceValuesBeforeTheTokenTest::lineShown);
        }

        claim("with no site in the profile, the box is disabled and not ticked",
                () -> assertThat(before).isEqualTo(DISABLED_AND_UNTICKED));
        claim("once the Profile window saved the site, it is enabled and ticked",
                () -> assertThat(after).isEqualTo(ENABLED_AND_TICKED));
        claim("and no line beside it shows",
                () -> assertThat(lineAfter).isEmpty());
    }

    @Test
    @Story("A Confluence value the profile lacks disables Confluence's box")
    @Link(name = "ADR-469", url = Adr.THE_WINDOW_READS_ON_A_THREAD_OF_ITS_OWN_AND_ITS_TOOLKITS_THREAD_ONLY_DRAWS, type = "adr")
    @DisplayName("Between a choice of another working directory and its first snapshot, Confluence's box is disabled and unticked with no line beside it, and Publish pressed at once asks for no email and saves nothing into the working directory chosen")
    void aChoiceOfAnotherWorkingDirectoryAsksNothingAndSavesNothingBeforeItsFirstSnapshot(@TempDir Path folder)
            throws Exception {
        Path lackingTheEmail = aWorkingDirectoryDrawing(Files.createDirectories(folder.resolve("a")), "confluence");
        aProfile(lackingTheEmail, Map.of(ProfileKey.CONFLUENCE_BASE_URL, SITE, ProfileKey.CONFLUENCE_SPACE_KEY, SPACE,
                ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE));
        Path statingAll = aWorkingDirectoryDrawing(Files.createDirectories(folder.resolve("b")), "confluence");
        Path chosenProfile = aProfile(statingAll, Map.of(ProfileKey.CONFLUENCE_BASE_URL, SITE,
                ProfileKey.CONFLUENCE_SPACE_KEY, SPACE, ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE,
                ProfileKey.CONFLUENCE_EMAIL, EMAIL_STATED));
        byte[] asWritten = Files.readAllBytes(chosenProfile);
        Path corpusRoot = Files.createDirectories(folder.resolve("corpus"));
        ControlPanelState state = WindowForTests.aState(folder, new ChildRuntime(java(), tokenCheckingJar()));
        WorkingDirectoryList.store(WorkingDirectoryList.besides(LaunchValues.fileIn(folder.resolve("tmp"), USER)),
                USER, List.of(statingAll), line -> { });
        state.hold(new LaunchValues(corpusRoot.toString(), lackingTheEmail.toString(), "", "", "", "", "", ""));

        record Read(Box box, String line) {}
        Box drawnInA;
        AtomicReference<Read> chosen = new AtomicReference<>();
        List<AnsweringDialogs.EmailAndTokenAsked> emailAsked;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.typed = Optional.of(TOKEN);
            window.dialogs.emailAndTokenTyped = Optional.of(new Dialogs.EmailAndToken(EMAIL_TYPED, TOKEN));
            drawnInA = window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    ENABLED_AND_TICKED::equals);
            // chosen, read and pressed in one go on the toolkit's thread: no snapshot of the choice is drawn between
            // the working directory chosen and Publish pressed (ADR-469 §8)
            window.act(root -> {
                @SuppressWarnings("unchecked")
                ListView<Path> list = WindowForTests.node(root, "working-directories", ListView.class);
                Path row = list.getItems().stream()
                        .filter(each -> ControlPanelState.namesTheSameFolder(each.toString(), statingAll.toString()))
                        .findFirst().orElseThrow(() -> new AssertionError("the list holds no row for " + statingAll));
                list.getSelectionModel().select(row);
                chosen.set(new Read(confluenceBox(root), lineShown(root)));
                WindowForTests.node(root, "publish", Button.class).fire();
            });
            emailAsked = List.copyOf(window.dialogs.emailAndTokenAsked);
        }

        claim("with the working directory lacking the email drawn, Confluence's box is enabled and ticked",
                () -> assertThat(drawnInA).isEqualTo(ENABLED_AND_TICKED));
        claim("the other working directory chosen, before its first snapshot, the box is disabled and not ticked and no"
                        + " line beside it shows",
                () -> assertThat(chosen.get()).isEqualTo(new Read(DISABLED_AND_UNTICKED, "")));
        claim("Publish pressed at once asked for no email and token, the values of the working directory before not"
                        + " being drawn from",
                () -> assertThat(emailAsked).isEmpty());
        claim("and the chosen working directory's profile.yaml is byte for byte as the test wrote it",
                () -> assertThat(Files.readAllBytes(chosenProfile)).isEqualTo(asWritten));
    }

    @Test
    @Story("A Confluence value the profile lacks disables Confluence's box")
    @DisplayName("With Confluence's box disabled and the website ticked, Publish asks for nothing and starts the publish to the website, its child given no token")
    void theWebsiteAloneIsPublishedAskingNothingWhileConfluencesBoxIsDisabled(@TempDir Path folder) throws Exception {
        Path working = aWorkingDirectoryDrawing(folder, "confluence", "website");
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), tokenCheckingJar()));

        Box box;
        boolean ended;
        Optional<Ending> ending;
        List<String> tokenAloneAsked;
        List<AnsweringDialogs.EmailAndTokenAsked> emailAsked;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.typed = Optional.of(TOKEN);
            window.dialogs.emailAndTokenTyped = Optional.of(new Dialogs.EmailAndToken(EMAIL_TYPED, TOKEN));
            box = window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    DISABLED_AND_UNTICKED::equals);
            window.act(root -> WindowForTests.node(root, "publish-to-website", CheckBox.class).setSelected(true));
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            ended = WindowForTests.within(() -> state.ending().isPresent());
            ending = state.ending();
            tokenAloneAsked = List.copyOf(window.dialogs.maskedAsked);
            emailAsked = List.copyOf(window.dialogs.emailAndTokenAsked);
        }

        claim("with no profile.yaml, Confluence's box is disabled and not ticked",
                () -> assertThat(box).isEqualTo(DISABLED_AND_UNTICKED));
        claim("Publish with the website ticked asked for no token and no email",
                () -> assertThat(List.of(tokenAloneAsked, emailAsked)).containsExactly(List.of(), List.of()));
        claim("and started a child, which ended " + ATokenCheckingChildForTests.NOT_THE_TOKEN_TYPED + ": it was given"
                        + " no token",
                () -> assertThat(List.of(ended, ending.map(Ending::exitCode)))
                        .containsExactly(true, Optional.of(ATokenCheckingChildForTests.NOT_THE_TOKEN_TYPED)));
    }

    @Test
    @Story("Publish asks for a missing email with the token, and saves it")
    @Link(name = "ADR-389", url = Adr.THE_PROFILE_IS_EDITED_IN_A_WINDOW_OF_ITS_OWN, type = "adr")
    @Link(name = "ADR-473", url = Adr.A_LOAD_DISABLES_THE_PROFILE_FORM_UNTIL_ITS_SNAPSHOT_IS_DRAWN, type = "adr")
    @DisplayName("With an edit unsaved in the Profile window, the email typed with the token is saved, the question about the edit is asked once and answered Cancel, the edit stays in the form unsaved, and the publish starts with the email")
    void anEditUnsavedInTheProfileWindowIsAskedAboutAndThePublishStartsWhateverTheAnswer(@TempDir Path folder)
            throws Exception {
        Path working = aWorkingDirectoryDrawing(folder, "confluence");
        Path profile = aProfile(working, Map.of(ProfileKey.CONFLUENCE_BASE_URL, SITE,
                ProfileKey.CONFLUENCE_SPACE_KEY, SPACE, ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE));
        String seedFolder = Files.createDirectories(folder.resolve("seed")).toString();
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), emailCheckingJar()));
        String rootTitleField = "profile-" + ProfileKey.CONFLUENCE_ROOT_TITLE.key();

        boolean ended;
        Optional<Ending> ending;
        List<AnsweringDialogs.Chose> choices;
        String formAfter;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.emailAndTokenTyped = Optional.of(new Dialogs.EmailAndToken(EMAIL_TYPED, TOKEN));
            window.dialogs.chosen = Optional.of("Cancel");
            window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    ENABLED_AND_TICKED::equals);
            window.openProfile();
            window.actOnProfile(root -> WindowForTests.node(root, rootTitleField, TextInputControl.class)
                    .setText(ROOT_TITLE_EDITED));
            // another program writes the seed folder: Seed folder's row showing it is the snapshot of the load that
            // follows the email saved, drawn, and the form is read after it (ADR-473 §5)
            written(profile, ProfileKey.SEED_FOLDER, seedFolder);
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            ended = WindowForTests.within(() -> state.ending().isPresent());
            ending = state.ending();
            window.awaiting(root -> WindowForTests.node(root, "seed-" + ProfileKey.SEED_FOLDER.key(),
                    TextInputControl.class).getText(), seedFolder::equals);
            formAfter = window.readProfile(root -> WindowForTests.node(root, rootTitleField, TextInputControl.class)
                    .getText());
            choices = List.copyOf(window.dialogs.choices);
        }
        Map<ProfileKey, ProfileEdit.Stated> stated = ProfileEdit.read(Files.readString(profile, StandardCharsets.UTF_8));
        Map<ProfileKey, Optional<ProfileEdit.Stated>> emailAndRootTitle = new LinkedHashMap<>();
        emailAndRootTitle.put(ProfileKey.CONFLUENCE_EMAIL, Optional.ofNullable(stated.get(ProfileKey.CONFLUENCE_EMAIL)));
        emailAndRootTitle.put(ProfileKey.CONFLUENCE_ROOT_TITLE,
                Optional.ofNullable(stated.get(ProfileKey.CONFLUENCE_ROOT_TITLE)));

        claim("the question about the edit unsaved was asked once, in its title, sentence and three answers",
                () -> assertThat(choices).containsExactly(THE_QUESTION));
        claim("profile.yaml states the email typed, saved as set in the control panel, and no root page's title: Cancel"
                        + " saved nothing of the form",
                () -> assertThat(emailAndRootTitle).containsExactly(
                        Map.entry(ProfileKey.CONFLUENCE_EMAIL,
                                Optional.of(new ProfileEdit.Stated(EMAIL_TYPED, SET_IN_THE_CONTROL_PANEL))),
                        Map.entry(ProfileKey.CONFLUENCE_ROOT_TITLE, Optional.empty())));
        claim("the form still holds the root page's title typed, unsaved",
                () -> assertThat(formAfter).isEqualTo(ROOT_TITLE_EDITED));
        claim("and the publish started whatever the answer, its child finding the email typed in profile.yaml and the"
                        + " token in its environment",
                () -> assertThat(List.of(ended, ending.map(Ending::exitCode)))
                        .containsExactly(true, Optional.of(AnEmailCheckingChildForTests.AS_EXPECTED)));
    }

    /**
     * ADR-487 §4's edit of {@code confluenceEmail} itself: the email typed in Publish's dialog is a value the file changed
     * since the form was drawn, so the question's Save is refused for the edit as ADR-330 §5 refuses one, the form kept;
     * the publish starts with the email typed; and Discard, at the next load, draws the email typed.
     */
    @Test
    @Story("Publish asks for a missing email with the token, and saves it")
    @Link(name = "ADR-389", url = Adr.THE_PROFILE_IS_EDITED_IN_A_WINDOW_OF_ITS_OWN, type = "adr")
    @Link(name = "ADR-473", url = Adr.A_LOAD_DISABLES_THE_PROFILE_FORM_UNTIL_ITS_SNAPSHOT_IS_DRAWN, type = "adr")
    @Link(name = "ADR-330", url = Adr.THE_CONTROL_PANEL_EDITS_THE_WHOLE_PROFILE_AND_TEN_TECHNICAL_CHOICES_SHIP_AS_PRESETS, type = "adr")
    @DisplayName("With an edit of the email unsaved in the Profile window, the email typed with the token is saved, Save is refused for the edit, the form keeping it, and the publish starts with the email typed; Discard at the next load draws the email typed")
    void anEditOfTheEmailUnsavedIsRefusedBySaveAndDiscardDrawsTheEmailTyped(@TempDir Path folder) throws Exception {
        Path working = aWorkingDirectoryDrawing(folder, "confluence");
        Path profile = aProfile(working, Map.of(ProfileKey.CONFLUENCE_BASE_URL, SITE,
                ProfileKey.CONFLUENCE_SPACE_KEY, SPACE, ProfileKey.CONFLUENCE_FOLDER_TITLE, PARENT_TITLE));
        String seedFolder = Files.createDirectories(folder.resolve("seed")).toString();
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), emailCheckingJar()));
        String emailField = "profile-" + ProfileKey.CONFLUENCE_EMAIL.key();

        boolean ended;
        Optional<Ending> ending;
        String formAfterSave;
        String outcomeAfterSave;
        String formAfterDiscard;
        List<AnsweringDialogs.Chose> choices;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.emailAndTokenTyped = Optional.of(new Dialogs.EmailAndToken(EMAIL_TYPED, TOKEN));
            window.dialogs.chosen = Optional.of("Save");
            window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::confluenceBox,
                    ENABLED_AND_TICKED::equals);
            window.openProfile();
            window.actOnProfile(root -> WindowForTests.node(root, emailField, TextInputControl.class)
                    .setText(EMAIL_EDITED));
            // another program writes the seed folder: Seed folder's row showing it is the snapshot of the load that
            // follows the email saved, drawn, and the form kept is read after it (ADR-473 §5)
            written(profile, ProfileKey.SEED_FOLDER, seedFolder);
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            ended = WindowForTests.within(() -> state.ending().isPresent());
            ending = state.ending();
            window.awaiting(root -> WindowForTests.node(root, "seed-" + ProfileKey.SEED_FOLDER.key(),
                    TextInputControl.class).getText(), seedFolder::equals);
            formAfterSave = window.readProfile(root -> WindowForTests.node(root, emailField, TextInputControl.class)
                    .getText());
            outcomeAfterSave = window.readProfile(root -> WindowForTests.node(root, "profile-outcome",
                    TextInputControl.class).getText());

            window.dialogs.chosen = Optional.of("Discard");
            loadTheFilesAgain(window);
            formAfterDiscard = window.awaitingProfile(root -> WindowForTests.node(root, emailField,
                    TextInputControl.class).getText(), EMAIL_TYPED::equals);
            choices = List.copyOf(window.dialogs.choices);
        }
        Optional<ProfileEdit.Stated> emailStated = Optional.ofNullable(
                ProfileEdit.read(Files.readString(profile, StandardCharsets.UTF_8)).get(ProfileKey.CONFLUENCE_EMAIL));

        claim("the question about the edit unsaved was asked at the load that followed the email saved, answered Save,"
                        + " and at the next load, answered Discard, each time in its title, sentence and three answers",
                () -> assertThat(choices).containsExactly(THE_QUESTION, THE_QUESTION));
        claim("Save was refused for the email edited, profile.yaml having changed it since the form was drawn, and the"
                        + " Profile window says so",
                () -> assertThat(outcomeAfterSave).isEqualTo(THE_EMAIL_CHANGED_SINCE_DRAWN));
        claim("the form still holds the email edited, unsaved",
                () -> assertThat(formAfterSave).isEqualTo(EMAIL_EDITED));
        claim("the publish started whatever the answer, its child finding the email typed in the dialog in profile.yaml"
                        + " and the token in its environment: it exits " + AnEmailCheckingChildForTests.AS_EXPECTED
                        + " where it found both, " + AnEmailCheckingChildForTests.NO_EMAIL + " where profile.yaml"
                        + " stated no email and " + AnEmailCheckingChildForTests.NOT_AS_EXPECTED + " otherwise",
                () -> assertThat(List.of(ended, ending.map(Ending::exitCode)))
                        .containsExactly(true, Optional.of(AnEmailCheckingChildForTests.AS_EXPECTED)));
        claim("Discard drew the email typed in the dialog in the form, in place of the edit",
                () -> assertThat(formAfterDiscard).isEqualTo(EMAIL_TYPED));
        claim("and profile.yaml states the email typed, saved as set in the control panel, never the edit",
                () -> assertThat(emailStated).contains(new ProfileEdit.Stated(EMAIL_TYPED, SET_IN_THE_CONTROL_PANEL)));
    }

    @Test
    @Story("A Confluence value the profile lacks disables Confluence's box")
    @Link(name = "ADR-439", url = Adr.A_PUBLISH_MAY_NAME_AN_EARLIER_RUN_BY_ITS_INVOCATION, type = "adr")
    @DisplayName("With no profile.yaml, Confluence's box drawn again as the choice of an earlier deliverable is cleared is disabled and unticked before any snapshot follows, the line beside it shows, and Publish pressed at once asks for nothing and starts nothing")
    void aBoxDrawnAgainBetweenTwoSnapshotsIsDisabledAsItIsDrawn(@TempDir Path folder) throws Exception {
        Path working = aWorkingDirectoryWithAnEarlierDeliverable(folder);
        ControlPanelState state = aStateOver(folder, working, new ChildRuntime(java(), tokenCheckingJar()));

        record Read(Box box, String line) {}
        AtomicReference<Read> cleared = new AtomicReference<>();
        List<String> boxesChosen;
        boolean started;
        List<String> tokenAloneAsked;
        List<AnsweringDialogs.EmailAndTokenAsked> emailAsked;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.dialogs.typed = Optional.of(TOKEN);
            window.dialogs.emailAndTokenTyped = Optional.of(new Dialogs.EmailAndToken(EMAIL_TYPED, TOKEN));
            window.awaiting(root -> HeadlessToolkit.nodeWithId(root, "earlier-deliverables").isEmpty() ? 0
                    : earlierList(root).getItems().size(), rows -> rows == 2);
            window.act(root -> earlierList(root).getSelectionModel().select(1));
            boxesChosen = window.awaiting(PublishChecksTheConfluenceValuesBeforeTheTokenTest::boxes,
                    boxes -> boxes.equals(List.of("website")));
            // cleared, read and pressed in one go on the toolkit's thread: no snapshot is drawn between the box drawn
            // again and Publish pressed, the choice's listener drawing the boxes as the choice is cleared
            window.act(root -> {
                WindowForTests.node(root, "earlier-deliverables-clear", Button.class).fire();
                cleared.set(new Read(confluenceBox(root), lineShown(root)));
                WindowForTests.node(root, "publish", Button.class).fire();
            });
            started = state.childRuns() || state.ending().isPresent();
            tokenAloneAsked = List.copyOf(window.dialogs.maskedAsked);
            emailAsked = List.copyOf(window.dialogs.emailAndTokenAsked);
        }

        claim("the earlier deliverable chosen offered the website alone, Confluence's box not drawn",
                () -> assertThat(boxesChosen).containsExactly("website"));
        claim("the choice cleared, Confluence's box drawn again is disabled and not ticked before any snapshot follows",
                () -> assertThat(cleared.get().box()).isEqualTo(DISABLED_AND_UNTICKED));
        claim("the line beside it shows, naming the site, the space and the parent",
                () -> assertThat(cleared.get().line()).isEqualTo(THREE_KEYS_MISSING));
        claim("Publish pressed at once asked for no token and no email",
                () -> assertThat(List.of(tokenAloneAsked, emailAsked)).containsExactly(List.of(), List.of()));
        claim("and started no child",
                () -> assertThat(started).isFalse());
    }

    /** Confluence's box as drawn; null where none is drawn yet. */
    private static Box confluenceBox(Parent root) {
        return HeadlessToolkit.nodeWithId(root, "publish-to-confluence").filter(CheckBox.class::isInstance)
                .map(CheckBox.class::cast).map(box -> new Box(box.isDisabled(), box.isSelected())).orElse(null);
    }

    /** The text of the line {@code confluence-missing} where it shows; empty where it does not. */
    private static String lineShown(Parent root) {
        if (!WindowForTests.showing(root, "confluence-missing")) {
            return "";
        }
        Node line = WindowForTests.node(root, "confluence-missing", Node.class);
        if (line instanceof TextInputControl field) {
            return field.getText();
        }
        return line instanceof Labeled labeled ? labeled.getText() : "";
    }

    /** Every text the window shows: of each label, button, box and field. */
    private static List<String> everyText(Parent root) {
        List<String> texts = new ArrayList<>();
        for (Node node : HeadlessToolkit.everyNodeUnder(root)) {
            if (node instanceof Labeled labeled && labeled.getText() != null) {
                texts.add(labeled.getText());
            } else if (node instanceof TextInputControl field && field.getText() != null) {
                texts.add(field.getText());
            }
        }
        return texts;
    }

    private static List<Path> everyFileUnder(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile).toList();
        }
    }

    /**
     * {@code folder}'s working directory, {@code working}, whose deliverable drew each of {@code destinations}: each
     * rendering's list in its folder, which says the rendering is drawn (ADR-339 §3).
     */
    private static Path aWorkingDirectoryDrawing(Path folder, String... destinations) throws IOException {
        Path working = Files.createDirectories(folder.resolve("working"));
        for (String destination : destinations) {
            Path rendering = Files.createDirectories(working.resolve("deliverable").resolve(A_RUN).resolve(destination));
            Files.writeString(rendering.resolve(ChildCommand.DESTINATION_LISTS.get(destination)), "{}",
                    StandardCharsets.UTF_8);
        }
        return working;
    }

    @SuppressWarnings("unchecked")
    private static ListView<EarlierDeliverable> earlierList(Parent root) {
        return WindowForTests.node(root, "earlier-deliverables", ListView.class);
    }

    /** The destinations of the boxes {@code publish-to} holds, ticked or not, in order. */
    private static List<String> boxes(Parent root) {
        return HeadlessToolkit.nodeWithId(root, "publish-to")
                .map(HeadlessToolkit::everyNodeUnder)
                .orElse(List.of())
                .stream()
                .filter(CheckBox.class::isInstance)
                .map(CheckBox.class::cast)
                .map(box -> box.getId().substring("publish-to-".length()))
                .toList();
    }

    /**
     * {@code folder}'s working directory, {@code working}, with no {@code profile.yaml}, whose kept runs reached two
     * generations: the latest's tree drew Confluence and the website, the earlier's the website alone (as in
     * {@link PublishDeliversTheEarlierDeliverableChosenTest}).
     */
    private static Path aWorkingDirectoryWithAnEarlierDeliverable(Path folder) throws IOException {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path trees = working.resolve("deliverable");
        listsIn(trees.resolve(LATEST_RUN), "confluence", "website");
        listsIn(trees.resolve(EARLIER_RUN), "website");
        String root = trees.toAbsolutePath().normalize().toString();
        aRunsCopy(working, EARLIER, "2026-11-11T08:00:00.000Z", EARLIER_RUN, root);
        aRunsCopy(working, LATEST, "2026-11-12T08:00:00.000Z", LATEST_RUN, root);
        return working;
    }

    private static void listsIn(Path tree, String... destinations) throws IOException {
        for (String destination : destinations) {
            Files.writeString(Files.createDirectories(tree.resolve(destination))
                    .resolve(ChildCommand.DESTINATION_LISTS.get(destination)), "{}", StandardCharsets.UTF_8);
        }
    }

    /**
     * The copy {@code logs/report-<id>.json} of an ended {@code vespera run} that reached {@code generation} and finished
     * its writing (ADR-479 §6).
     */
    private static void aRunsCopy(Path working, String id, String started, String generation, String root)
            throws IOException {
        String report = "{\"format\":" + InvocationReportFile.FORMAT + ",\"invocation\":{\"id\":\"" + id
                + "\",\"pid\":4242,\"command\":\"run\",\"started\":\"" + started + "\",\"ended\":\"" + started
                + "\",\"state\":\"ended\",\"outcome\":\"completed\",\"exitCode\":0,\"writtenAt\":\"" + started
                + "\",\"interval\":1},\"places\":{\"workingDirectory\":" + json(working.toString())
                + ",\"corpusRoot\":\"/archives/Letters\",\"deliverableRoot\":" + json(root) + "},\"steps\":[],"
                + "\"legs\":[],\"arrivedAt\":[{\"stage\":\"generation\",\"run\":\"" + generation + "\"}],"
                + "\"runs\":{\"read\":\"end\",\"rows\":[{\"walk\":1,\"stage\":\"generation\",\"ordinal\":1,"
                + "\"stepsFinished\":1,\"stepsOf\":1,\"state\":\"finished\",\"thisInvocation\":true,"
                + "\"verdicts\":{}}]},\"next\":null}";
        Path logs = Files.createDirectories(working.resolve("logs"));
        Files.writeString(logs.resolve("report-" + id + ".json"), report, StandardCharsets.UTF_8);
    }

    private static String json(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /** {@code working}'s {@code profile.yaml}, stating each of {@code values} with {@link #THE_TESTS_PROVENANCE}, as the Profile window writes a value. */
    private static Path aProfile(Path working, Map<ProfileKey, String> values) throws IOException {
        Optional<String> text = Optional.empty();
        for (ProfileKey key : ProfileKey.values()) {
            if (values.containsKey(key)) {
                text = Optional.of(ProfileEdit.rewrite(text, key, values.get(key), THE_TESTS_PROVENANCE));
            }
        }
        return Files.writeString(working.resolve(ProfileEdit.FILE_NAME), text.orElseThrow(), StandardCharsets.UTF_8);
    }

    /**
     * Has the control panel load the working directory's files again, as Seed folder's Save does after it saves, which
     * here writes nothing, the row being as the file stated it when it was loaded (as in {@link TheProfileWindowTest}).
     */
    private static void loadTheFilesAgain(WindowForTests window) throws Exception {
        window.act(root -> {
            WindowForTests.section(root, "seed-folder").setExpanded(true);
            WindowForTests.node(root, "seed-folder-save", Button.class).fire();
        });
    }

    /** Writes {@code value} for {@code key} into {@code profile}, as another program does, with the test's provenance. */
    private static void written(Path profile, ProfileKey key, String value) throws IOException {
        Files.writeString(profile, ProfileEdit.rewrite(Optional.of(Files.readString(profile, StandardCharsets.UTF_8)),
                key, value, THE_TESTS_PROVENANCE), StandardCharsets.UTF_8);
    }

    /** A state holding a corpus root under {@code folder} and {@code working} as launch values, starting {@code runtime}. */
    private static ControlPanelState aStateOver(Path folder, Path working, ChildRuntime runtime) throws IOException {
        Path corpusRoot = Files.createDirectories(folder.resolve("corpus"));
        ControlPanelState state = WindowForTests.aState(folder, runtime);
        state.hold(new LaunchValues(corpusRoot.toString(), working.toString(), "", "", "", "", "", ""));
        return state;
    }

    private static Path java() {
        return Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java");
    }

    private static synchronized Path tokenCheckingJar() throws IOException {
        if (tokenCheckingJar == null) {
            tokenCheckingJar = aJarOf(ATokenCheckingChildForTests.class, "token-checking");
        }
        return tokenCheckingJar;
    }

    private static synchronized Path emailCheckingJar() throws IOException {
        if (emailCheckingJar == null) {
            emailCheckingJar = aJarOf(AnEmailCheckingChildForTests.class, "email-checking");
        }
        return emailCheckingJar;
    }

    /** A jar whose main class is {@code main}, written outside every test's folder and removed as the JVM exits. */
    private static Path aJarOf(Class<?> main, String name) throws IOException {
        Path jarFolder = Files.createTempDirectory("vespera-" + name + "-jar");
        jarFolder.toFile().deleteOnExit();
        Path jar = SleepingJar.write(jarFolder.resolve(name + ".jar"), main);
        jar.toFile().deleteOnExit();
        return jar;
    }
}
