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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.robot.Robot;
import javafx.stage.Window;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A profile row's caption is its short description and where its value came from (ADR-458 §1): the title, the key in
 * brackets and the control each carry it, the control on a wrapper that is never disabled, so that a pointer resting on a
 * disabled control still shows it (§2); the full explanation lies behind the row's toggle (§3); and the titles of the
 * sidebar's Outputs and Topics sections, and the Seed folder's row, carry the same caption (§4), the Code sets section's
 * title being held where the rest of that section is.
 *
 * <p>Each window is shown on the Headless platform, the Profile window opened. Where a test rests the pointer on a node it
 * moves the platform's own pointer through {@link Robot}, so that the window picks the node under it as it does for the
 * operator's mouse, a disabled control included, and reads the caption that opens, not only the one installed.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("953")
@Link(name = "ADR-458", url = Adr.A_PROFILE_ROWS_CAPTION_IS_ITS_SHORT_DESCRIPTION, type = "adr")
class AProfileRowsCaptionIsItsShortDescriptionTest {

    /** The words that open the provenance's part of a caption. */
    private static final String CAME_FROM = "Where this value came from: ";

    /** A key whose control is a number with its "set" box, disabled while the box is unticked. */
    private static final ProfileKey A_FLOOR = ProfileKey.BOILERPLATE_DOCUMENT_FREQUENCY_FLOOR;

    /** The key whose control is always disabled: where the models run is shown and never edited. */
    private static final ProfileKey SHOWN_AND_NOT_EDITED = ProfileKey.MODELS_RUN_ON;

    /** A key whose control is a text field, enabled. */
    private static final ProfileKey A_TEXT = ProfileKey.CONFLUENCE_BASE_URL;

    /** A key whose control is an editable choice, enabled. */
    private static final ProfileKey A_CHOICE = ProfileKey.GENERATION_MODEL;

    /** A key whose control is tags, each with a remove button carrying a caption of its own. */
    private static final ProfileKey A_LIST = ProfileKey.CODE_NAME_ENDINGS;

    /** The one item the profile states for {@link #A_LIST}. */
    private static final String AN_ITEM = ".java";

    /** A provenance the operator wrote by hand. */
    private static final String HAND_WRITTEN = "picked off the frequency table";

    /**
     * The keys the sidebar edits in sections of their own, each by its section title's id; the Code sets section's
     * title is held by {@code TheCodeSetsSectionTest}, beside the rest of that section.
     */
    private static final Map<ProfileKey, String> SECTION_TITLES = Map.of(
            ProfileKey.OUTPUTS, "outputs-title",
            ProfileKey.TOPICS, "topic-title");

    /** What a read says of a node the window does not hold, so that a claim on it fails saying so. */
    private static final String NO_SUCH_NODE = "<no node>";

    /** What a hover says where no caption opened, so that a claim on it fails saying so. */
    private static final String NOTHING_OPENED = "<no caption opened>";

    /** The three captions of one row: its title's, its key's and its control's wrapper's. */
    private record Captioned(String title, String key, String control) {
    }

    /** What a row's control wrapper is: how many nodes it holds, whether the control lies under it, and whether it is disabled. */
    private record Wrapper(int holds, boolean holdsTheControl, boolean disabled) {
    }

    @Test
    @Story("A profile row's caption is its short description")
    @DisplayName("Every row's title, key and control carry one caption: the short description, then where the value came from")
    void theTitleTheKeyAndTheControlCarryOneCaption(@TempDir Path folder) throws Exception {
        String profile = ProfileEdit.rewrite(Optional.empty(), A_FLOOR, "0.4", HAND_WRITTEN);
        Map<ProfileKey, Captioned> captions = new LinkedHashMap<>();
        Map<ProfileKey, Optional<Wrapper>> wrappers = new LinkedHashMap<>();
        try (WindowForTests window = windowOver(folder, profile)) {
            window.actOnProfile(root -> {
                for (ProfileKey key : ProfileKey.values()) {
                    captions.put(key, captionsOf(root, "profile-", key));
                    wrappers.put(key, wrapperOf(root, "profile-", key));
                }
            });
        }

        claim("the floor's title, key and control each carry its short description, an empty line, then where its"
                        + " value came from, as the file states it",
                () -> assertThat(captions.get(A_FLOOR)).as("the floor's three captions")
                        .isEqualTo(allThree(A_FLOOR.shortDescription() + "\n\n" + CAME_FROM + HAND_WRITTEN)));
        claim("every other key, the file stating nothing for it, carries its short description alone on its title,"
                        + " its key and its control, all " + ProfileKey.values().length + " keys of the profile drawn",
                () -> assertThat(captions).hasSize(ProfileKey.values().length).allSatisfy((key, three) -> {
                    if (key != A_FLOOR) {
                        assertThat(three).as("%s's three captions", key.key())
                                .isEqualTo(allThree(key.shortDescription()));
                    }
                }));
        claim("each row's control stands on a wrapper named <prefix><key>-captioned, which holds one node, under which"
                        + " the control lies, and which is never disabled",
                () -> assertThat(wrappers).allSatisfy((key, wrapper) -> assertThat(wrapper)
                        .as("%s's wrapper", key.key()).contains(new Wrapper(1, true, false))));
    }

    @Test
    @Story("A profile row's caption is its short description")
    @DisplayName("The pointer resting on a row's title, its key, its disabled number or the disabled choice of where the models run opens the row's caption")
    void restingThePointerOnTheTitleTheKeyOrADisabledControlOpensTheCaption(@TempDir Path folder) throws Exception {
        String floor = "profile-" + A_FLOOR.key();
        String models = "profile-" + SHOWN_AND_NOT_EDITED.key();
        Map<String, String> opened = new LinkedHashMap<>();
        boolean[] disabled = new boolean[2];
        try (WindowForTests window = windowOver(folder, "")) {
            window.actOnProfile(root -> {
                disabled[0] = WindowForTests.node(root, floor, Node.class).isDisabled();
                disabled[1] = WindowForTests.node(root, models, Node.class).isDisabled();
            });
            try {
                for (String id : List.of(floor + ".title", floor + ".key", floor, models)) {
                    opened.put(id, captionOpenedOver(window, id));
                }
            } finally {
                window.actOnProfile(root -> pointerOffEveryWindow());
            }
        }
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(floor + ".title", A_FLOOR.shortDescription());
        expected.put(floor + ".key", A_FLOOR.shortDescription());
        expected.put(floor, A_FLOOR.shortDescription());
        expected.put(models, SHOWN_AND_NOT_EDITED.shortDescription());

        claim("the floor's number, its \"set\" box unticked, and the choice of where the models run are both disabled,"
                        + " so that what follows is a pointer on a disabled control",
                () -> assertThat(disabled).as("the floor's number, then the models' choice, disabled")
                        .containsExactly(true, true));
        claim("resting on the floor's title, on its key and on its disabled number each opens the floor's short"
                        + " description, and resting on the disabled choice opens where-the-models-run's",
                () -> assertThat(opened).as("the caption opened over each node, by its id")
                        .containsExactlyEntriesOf(expected));
    }

    @Test
    @Story("A profile row's caption is its short description")
    @DisplayName("The pointer resting on an enabled control, a text field, the field of a choice, a tag's text and the box that adds a tag, opens the row's caption")
    void restingThePointerOnAnEnabledControlOpensTheCaption(@TempDir Path folder) throws Exception {
        String list = "profile-" + A_LIST.key();
        Map<String, ProfileKey> rowOf = new LinkedHashMap<>();
        rowOf.put("profile-" + A_TEXT.key(), A_TEXT);
        rowOf.put("profile-" + A_CHOICE.key(), A_CHOICE);
        rowOf.put(list + ".tag-1", A_LIST);
        rowOf.put(list + ".add", A_LIST);
        String profile = ProfileEdit.rewrite(Optional.empty(), A_LIST, AN_ITEM, HAND_WRITTEN);
        Map<String, String> opened = new LinkedHashMap<>();
        Map<String, Boolean> enabled = new LinkedHashMap<>();
        try (WindowForTests window = windowOver(folder, profile)) {
            window.actOnProfile(root -> rowOf.keySet().forEach(id ->
                    enabled.put(id, !WindowForTests.node(root, id, Node.class).isDisabled())));
            try {
                for (String id : rowOf.keySet()) {
                    opened.put(id, captionOpenedOver(window, id));
                }
            } finally {
                window.actOnProfile(root -> pointerOffEveryWindow());
            }
        }
        Map<String, String> expected = new LinkedHashMap<>();
        rowOf.forEach((id, key) -> expected.put(id, key == A_LIST
                ? key.shortDescription() + "\n\n" + CAME_FROM + HAND_WRITTEN : key.shortDescription()));

        claim("the text field, the choice, the tag and the box are each enabled, so that what follows is a pointer on"
                        + " an enabled control",
                () -> assertThat(enabled).as("each control enabled, by its id").containsOnlyKeys(rowOf.keySet())
                        .doesNotContainValue(false));
        claim("resting on each opens its row's caption, the provenance after the list's short description",
                () -> assertThat(opened).as("the caption opened over each node, by its id")
                        .containsExactlyEntriesOf(expected));
    }

    @Test
    @Story("A profile row's caption is its short description")
    @DisplayName("The pointer resting on a tag's remove button, inside the control's wrapper, opens the button's own caption and not the row's")
    void restingThePointerOnATagsRemoveButtonOpensItsOwnCaption(@TempDir Path folder) throws Exception {
        String remove = "profile-" + A_LIST.key() + ".remove-1";
        String profile = ProfileEdit.rewrite(Optional.empty(), A_LIST, AN_ITEM, HAND_WRITTEN);
        String opened;
        try (WindowForTests window = windowOver(folder, profile)) {
            try {
                opened = captionOpenedOver(window, remove);
            } finally {
                window.actOnProfile(root -> pointerOffEveryWindow());
            }
        }

        claim("resting on the first tag's remove button opens \"Remove " + AN_ITEM + "\", the button's own caption,"
                        + " and not the row's short description, though the button lies inside the row's wrapper",
                () -> assertThat(opened).as("the caption opened over %s", remove).isEqualTo("Remove " + AN_ITEM));
    }

    @Test
    @Story("The full explanation lies behind the row's toggle")
    @DisplayName("Behind each row's toggle the first line is the key's full explanation, and no line repeats the short description")
    void behindEachRowsToggleIsTheFullExplanation(@TempDir Path folder) throws Exception {
        Map<ProfileKey, String> explanations = new LinkedHashMap<>();
        Map<ProfileKey, String> firstLines = new LinkedHashMap<>();
        List<String> shortLines = new ArrayList<>();
        try (WindowForTests window = windowOver(folder, "")) {
            window.actOnProfile(root -> HeadlessToolkit.everyNodeUnder(root).stream()
                    .filter(ToggleButton.class::isInstance).map(ToggleButton.class::cast)
                    .filter(toggle -> toggle.getStyleClass().contains("more")).forEach(ToggleButton::fire));
            window.actOnProfile(root -> {
                for (ProfileKey key : ProfileKey.values()) {
                    String id = "profile-" + key.key();
                    explanations.put(key, HeadlessToolkit.nodeWithId(root, id + ".explanation")
                            .filter(SelectableText.Wrapping.class::isInstance)
                            .map(node -> ((TextInputControl) node).getText()).orElse(NO_SUCH_NODE));
                    Parent details = WindowForTests.node(root, id + ".details", Parent.class);
                    firstLines.put(key, String.valueOf(details.getChildrenUnmodifiable().getFirst().getId()));
                    HeadlessToolkit.nodeWithId(root, id + ".short").ifPresent(node -> shortLines.add(id + ".short"));
                }
            });
        }

        claim("every key's row, opened, shows its full explanation as a wrapping selectable text,"
                        + " <prefix><key>.explanation, reading the key's explanation whole",
                () -> assertThat(explanations).hasSize(ProfileKey.values().length).allSatisfy((key, text) ->
                        assertThat(text).as("%s's explanation", key.key()).isEqualTo(key.tooltip())));
        claim("and it is the first line behind the toggle",
                () -> assertThat(firstLines).allSatisfy((key, first) -> assertThat(first)
                        .as("%s's first line behind the toggle", key.key())
                        .isEqualTo("profile-" + key.key() + ".explanation")));
        claim("no row keeps a line of its short description behind the toggle, its words being the caption",
                () -> assertThat(shortLines).as("rows holding a short description's line").isEmpty());
    }

    @Test
    @Story("A profile row's caption is its short description")
    @DisplayName("The Outputs and Topics sections' titles, and the Seed folder's row, carry the short description, then where the value came from")
    void theSectionsTitlesAndTheSeedFoldersRowCarryTheShortDescription(@TempDir Path folder) throws Exception {
        Path seeds = Files.createDirectories(folder.resolve("seeds"));
        Map<ProfileKey, String> values = new LinkedHashMap<>();
        values.put(ProfileKey.SEED_FOLDER, seeds.toString());
        values.put(ProfileKey.OUTPUTS, "tree");
        values.put(ProfileKey.TOPICS, "Billing");
        String profile = null;
        for (Map.Entry<ProfileKey, String> each : values.entrySet()) {
            profile = ProfileEdit.rewrite(Optional.ofNullable(profile), each.getKey(), each.getValue(),
                    provenanceOf(each.getKey()));
        }
        Map<ProfileKey, String> titles = new LinkedHashMap<>();
        Captioned[] seedRow = new Captioned[1];
        try (WindowForTests window = windowOver(folder, profile)) {
            window.act(root -> {
                SECTION_TITLES.forEach((key, id) -> titles.put(key, captionOrNone(root, id)));
                seedRow[0] = captionsOf(root, "seed-", ProfileKey.SEED_FOLDER);
            });
        }

        claim("each section's title carries its key's short description, an empty line, then where the value came from",
                () -> assertThat(titles).hasSize(SECTION_TITLES.size()).allSatisfy((key, caption) ->
                        assertThat(caption).as("%s's section title's caption", key.key()).isEqualTo(
                                key.shortDescription() + "\n\n" + CAME_FROM + provenanceOf(key))));
        claim("the Seed folder's row carries the same caption on its title, its key and its control",
                () -> assertThat(seedRow[0]).as("the Seed folder's three captions").isEqualTo(allThree(
                        ProfileKey.SEED_FOLDER.shortDescription() + "\n\n" + CAME_FROM
                                + provenanceOf(ProfileKey.SEED_FOLDER))));
    }

    // ---- the window and its rows

    /** The window over a working directory holding {@code profile} as its profile.yaml, the Profile window opened. */
    private static WindowForTests windowOver(Path folder, String profile) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        if (!profile.isEmpty()) {
            Files.writeString(working.resolve(ProfileEdit.FILE_NAME), profile, StandardCharsets.UTF_8);
        }
        ControlPanelState state = WindowForTests.aState(folder, SleepingJar.runtime());
        state.hold(new LaunchValues(corpus.toString(), working.toString(), "", "", "", "", "", ""));
        WindowForTests window = WindowForTests.shown(state);
        try {
            window.openProfile();
            return window;
        } catch (Exception | Error failed) {
            window.close();
            throw failed;
        }
    }

    /** A provenance of the operator's for {@code key}, its own so that a caption cannot show another key's. */
    private static String provenanceOf(ProfileKey key) {
        return "chosen for " + key.title();
    }

    private static Captioned allThree(String caption) {
        return new Captioned(caption, caption, caption);
    }

    private static Captioned captionsOf(Parent root, String prefix, ProfileKey key) {
        String id = prefix + key.key();
        return new Captioned(captionOrNone(root, id + ".title"), captionOrNone(root, id + ".key"),
                captionOrNone(root, id + "-captioned"));
    }

    private static Optional<Wrapper> wrapperOf(Parent root, String prefix, ProfileKey key) {
        String id = prefix + key.key();
        return HeadlessToolkit.nodeWithId(root, id + "-captioned").filter(Parent.class::isInstance)
                .map(Parent.class::cast).map(wrapper -> new Wrapper(wrapper.getChildrenUnmodifiable().size(),
                        HeadlessToolkit.nodeWithId(wrapper, id).isPresent(), wrapper.isDisabled()));
    }

    /** The caption installed on the node whose id is {@code id}, or what says it has none or is not there. */
    private static String captionOrNone(Parent root, String id) {
        return HeadlessToolkit.nodeWithId(root, id).map(node -> {
            String caption = WindowForTests.caption(node);
            return caption == null ? "<no caption on " + id + ">" : caption;
        }).orElse(NO_SUCH_NODE + " " + id);
    }

    // ---- the pointer

    /**
     * The caption that opens with the platform's pointer resting on the middle of the Profile window's node {@code id}:
     * the pointer first taken off every window until no caption is open, the node then scrolled into the form's view.
     */
    private static String captionOpenedOver(WindowForTests window, String id) throws Exception {
        window.actOnProfile(root -> pointerOffEveryWindow());
        window.awaiting(root -> captionOpen(), Optional::isEmpty);
        window.actOnProfile(root -> intoView(root, WindowForTests.node(root, id, Node.class)));
        window.actOnProfile(root -> {
            Node node = WindowForTests.node(root, id, Node.class);
            Bounds on = node.localToScreen(node.getBoundsInLocal());
            new Robot().mouseMove(on.getCenterX(), on.getCenterY());
        });
        return window.awaiting(root -> captionOpen(), Optional::isPresent).orElse(NOTHING_OPENED);
    }

    /**
     * The text of the tooltip open now, if one is; where more than one is open, their texts joined by
     * {@value #AND_ALSO}, so that a claim on one caption fails where another opened beside it.
     */
    private static Optional<String> captionOpen() {
        List<String> open = Window.getWindows().stream().filter(Tooltip.class::isInstance).map(Tooltip.class::cast)
                .filter(Tooltip::isShowing).map(Tooltip::getText).toList();
        return open.isEmpty() ? Optional.empty() : Optional.of(String.join(AND_ALSO, open));
    }

    /** What joins the texts of two tooltips open at once. */
    private static final String AND_ALSO = " | and also | ";

    /** Moves the platform's pointer past the right and bottom edges of every window, where it rests on nothing. */
    private static void pointerOffEveryWindow() {
        double right = 0;
        double bottom = 0;
        for (Window each : Window.getWindows()) {
            right = Math.max(right, each.getX() + each.getWidth());
            bottom = Math.max(bottom, each.getY() + each.getHeight());
        }
        new Robot().mouseMove(right + 50, bottom + 50);
    }

    /** Scrolls the Profile window's form so that {@code node} lies within its view. */
    private static void intoView(Parent root, Node node) {
        ScrollPane form = (ScrollPane) HeadlessToolkit.everyNodeUnder(root).stream().filter(ScrollPane.class::isInstance)
                .findFirst().orElseThrow(() -> new AssertionError("the Profile window holds no scroll pane"));
        Node content = form.getContent();
        Bounds in = content.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
        double past = content.getLayoutBounds().getHeight() - form.getViewportBounds().getHeight();
        if (past > 0) {
            form.setVvalue(Math.clamp(in.getMinY() / past, 0.0, 1.0));
        }
    }
}
