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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javafx.geometry.Bounds;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Profile window's first size holds its widest title whole whatever font draws it (ADR-389 §3, #998): the titles'
 * column is at most 45 % of a row (ADR-377 §3), so a fixed first width holds the widest title only in the fonts it was
 * measured in. Measured on Linux at 980 pixels: the widest title, {@code confluenceFolderId}'s, is 366.5 pixels in the
 * system's bold 13 px and 45 % of a row is 433.8; in DejaVu Serif Bold at 13.33 px it is 436.1, and the line, 434 pixels
 * wide, is cut 1.06 pixels past the one allowed. The test draws the titles in a font larger than any platform's
 * 13 px, so that the widest title is wider than 45 % of a row of a 980-pixel window on every platform, and reads the
 * window at its first size. A second method opens the window in the gap between the choice of another working
 * directory, which empties the form (ADR-469 §8), and the snapshot that draws its rows again, and reads the window once
 * they are drawn: the first size is the one the rows are first drawn at, whenever that is.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("998")
@Link(name = "ADR-389", url = Adr.THE_PROFILE_IS_EDITED_IN_A_WINDOW_OF_ITS_OWN, type = "adr")
class TheProfileWindowsFirstSizeHoldsTheWidestTitleInAnyFontTest {

    /** The width the window opened at before #998, whatever its titles' font. */
    private static final double THE_FIXED_FIRST_WIDTH = 980;

    /** ADR-377 §3's share of a row the titles' column takes at most. */
    private static final double MOST_OF_A_ROW = 0.45;

    /** A titles' font larger than any platform's 13 px draws them: 20 px makes the widest wider than 45 % of 980 px. */
    private static final String WIDER_TITLES = ".key-name { -fx-font-size: 20px; }";

    /** A line naming the Profile window, which shows Open profile beside the outcome (ADR-389 §6). */
    private static final String A_LINE_NAMING_THE_PROFILE_WINDOW = "the publish to Confluence sent nothing:"
            + " confluenceFolderTitle is left as profile.yaml states it; name the parent by confluenceFolderTitle or"
            + " confluenceFolderId in the Profile window, and publish again";

    /** What one row's title measures at the window's first size. */
    private record Measured(String key, double text, double line, double row, boolean cut) {
    }

    /** What the act opening the window saw: Open profile beside the outcome, and the rows titled in the form. */
    private record Opened(boolean buttonShown, int rowsTitled) {
    }

    @Test
    @Story("The profile is edited in a window of its own")
    @DisplayName("Its titles drawn wider than a 980-pixel window's column holds, the Profile window first opens wide enough to show every title whole")
    void itsTitlesDrawnWiderTheWindowFirstOpensWideEnoughToShowEachWhole(@TempDir Path folder) throws Exception {
        Path sheet = Files.writeString(folder.resolve("wider-titles.css"), WIDER_TITLES);
        ControlPanelState state = WindowForTests.aState(folder, SleepingJar.runtime());
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(),
                Files.createDirectories(folder.resolve("working")).toString(), "", "", "", "", "", ""));
        double sceneWidth;
        List<Measured> titles;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.act(root -> root.getStylesheets().add(sheet.toUri().toString()));
            window.openProfile();
            Stage profile = window.profileWindow();
            titles = window.readProfile(TheProfileWindowsFirstSizeHoldsTheWidestTitleInAnyFontTest::measured);
            sceneWidth = HeadlessToolkit.onTheToolkit(() -> profile.getScene().getWidth());
        }
        double widest = titles.stream().mapToDouble(Measured::text).max().orElse(0);
        double row = titles.stream().mapToDouble(Measured::row).max().orElse(0);
        // what a row is at 980 pixels: the window's width but what stands beside the rows
        double rowAtTheFixedWidth = row - (sceneWidth - THE_FIXED_FIRST_WIDTH);

        claim("every key of the profile has a row titled in the window",
                () -> assertThat(titles).extracting(Measured::key).containsExactlyElementsOf(everyKey()));
        claim("in that font the widest title is wider than 45 % of a row of a window 980 pixels wide, so that a window"
                        + " opened at that fixed width would cut it",
                () -> assertThat(widest).isGreaterThan(MOST_OF_A_ROW * rowAtTheFixedWidth));
        claim("at the size the window first opens at, every title's line is as wide as its text, and none shows the"
                        + " ellipsis: each is shown whole",
                () -> {
                    assertThat(titles).allSatisfy(each -> assertThat(each.line()).as(each.key())
                            .isGreaterThanOrEqualTo(each.text()));
                    assertThat(titles).filteredOn(Measured::cut).extracting(Measured::key).isEmpty();
                });
    }

    @Test
    @Story("The profile is edited in a window of its own")
    @DisplayName("Opened from Open profile beside the outcome after another working directory is chosen and before its rows are drawn, the Profile window, its titles drawn wider than a 980-pixel window's column holds, shows every title whole once they are")
    void openedBeforeItsRowsAreDrawnTheWindowShowsEachTitleWholeOnceTheyAre(@TempDir Path folder) throws Exception {
        Path sheet = Files.writeString(folder.resolve("wider-titles.css"), WIDER_TITLES);
        Path other = Files.createDirectories(folder.resolve("other"));
        ControlPanelState state = WindowForTests.aState(folder, SleepingJar.runtime());
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(),
                Files.createDirectories(folder.resolve("working")).toString(), "", "", "", "", "", ""));
        Opened opened;
        double sceneWidth;
        List<Measured> titles;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.act(root -> root.getStylesheets().add(sheet.toUri().toString()));
            window.act(root -> WindowForTests.node(root, "outcome", TextInputControl.class)
                    .setText(A_LINE_NAMING_THE_PROFILE_WINDOW));
            window.awaiting(TheProfileWindowsFirstSizeHoldsTheWidestTitleInAnyFontTest::buttonShown,
                    Boolean::booleanValue);
            // one turn of the toolkit: the choice empties the form, and the snapshot that draws its rows again, drawn on
            // this thread too (ADR-469 §10), cannot be drawn before the window is opened
            opened = window.read(root -> {
                WindowForTests.node(root, "vespera.working-dir", TextInputControl.class).setText(other.toString());
                boolean shown = buttonShown(root);
                WindowForTests.node(root, "outcome-open-profile", Button.class).fire();
                Parent form = theProfileWindowsRoot();
                form.applyCss();
                form.layout();
                return new Opened(shown, measured(form).size());
            });
            Stage profile = window.profileWindow();
            window.awaitingProfile(TheProfileWindowsFirstSizeHoldsTheWidestTitleInAnyFontTest::measured,
                    drawn -> drawn.size() == everyKey().size());
            // read once more, a turn of the toolkit after the rows are drawn
            titles = window.readProfile(TheProfileWindowsFirstSizeHoldsTheWidestTitleInAnyFontTest::measured);
            sceneWidth = HeadlessToolkit.onTheToolkit(() -> profile.getScene().getWidth());
        }
        double widest = titles.stream().mapToDouble(Measured::text).max().orElse(0);
        double row = titles.stream().mapToDouble(Measured::row).max().orElse(0);
        // what a row is at 980 pixels: the window's width but what stands beside the rows
        double rowAtTheFixedWidth = row - (sceneWidth - THE_FIXED_FIRST_WIDTH);

        claim("Open profile stands beside the outcome as another working directory is chosen, and the window it opens"
                        + " holds no row titled yet: it opens before the snapshot of that choice draws them",
                () -> assertThat(opened).isEqualTo(new Opened(true, 0)));
        claim("once the snapshot is drawn, every key of the profile has a row titled in the window",
                () -> assertThat(titles).extracting(Measured::key).containsExactlyElementsOf(everyKey()));
        claim("in that font the widest title is wider than 45 % of a row of a window 980 pixels wide, so that a window"
                        + " left at that fixed width would cut it",
                () -> assertThat(widest).isGreaterThan(MOST_OF_A_ROW * rowAtTheFixedWidth));
        claim("and with the window not resized by the operator, every title's line is as wide as its text, and none"
                        + " shows the ellipsis: each is shown whole",
                () -> {
                    assertThat(titles).allSatisfy(each -> assertThat(each.line()).as(each.key())
                            .isGreaterThanOrEqualTo(each.text()));
                    assertThat(titles).filteredOn(Measured::cut).extracting(Measured::key).isEmpty();
                });
    }

    /** Whether Open profile stands beside the outcome: there, shown and laid out. */
    private static boolean buttonShown(Parent root) {
        return HeadlessToolkit.nodeWithId(root, "outcome-open-profile")
                .map(button -> button.isVisible() && button.isManaged() && !button.isDisabled())
                .orElse(false);
    }

    /** The root of the one window showing that holds the profile's form; read on the toolkit's thread. */
    private static Parent theProfileWindowsRoot() {
        List<Parent> roots = Window.getWindows().stream().filter(Window::isShowing)
                .filter(each -> each.getScene() != null && each.getScene().getRoot() != null)
                .map(each -> each.getScene().getRoot())
                .filter(root -> HeadlessToolkit.nodeWithId(root, "profile-form").isPresent()).toList();
        if (roots.size() != 1) {
            throw new AssertionError("the control panel shows " + roots.size() + " Profile windows, not one");
        }
        return roots.getFirst();
    }

    private static List<Measured> measured(Parent root) {
        List<Measured> found = new ArrayList<>();
        for (String key : everyKey()) {
            HeadlessToolkit.nodeWithId(root, "profile-" + key + ".title")
                    .filter(SelectableText.Line.class::isInstance).map(SelectableText.Line.class::cast)
                    .ifPresent(title -> {
                        Text drawn = (Text) title.lookup(".text");
                        Bounds text = drawn.getLayoutBounds();
                        double inner = title.getWidth() - title.getInsets().getLeft() - title.getInsets().getRight();
                        // the title stands in its row's titles, beside its toggle, in the row itself
                        Region row = (Region) title.getParent().getParent().getParent();
                        found.add(new Measured(key, text.getWidth(), inner, row.getWidth(),
                                title.ellipsis().isVisible()));
                    });
        }
        return found;
    }

    private static List<String> everyKey() {
        return Arrays.stream(ProfileKey.values()).map(ProfileKey::key).toList();
    }
}
