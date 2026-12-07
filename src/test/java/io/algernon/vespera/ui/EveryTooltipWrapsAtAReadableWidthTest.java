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
import java.util.List;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Control;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A tooltip wraps at a width a reader can take in (ADR-458 §6): a caption drawn on one line, a long provenance or a long
 * explanation, runs off the screen and reads as no tooltip at all. The stylesheet cannot bound a tooltip's width, its
 * {@code -fx-max-width} never reaching the popup, so the width is set where each tooltip is made, by
 * {@code Captions.of}. Each window is shown on the Headless platform, the Profile window opened.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("953")
@Link(name = "ADR-458", url = Adr.A_PROFILE_ROWS_CAPTION_IS_ITS_SHORT_DESCRIPTION, type = "adr")
class EveryTooltipWrapsAtAReadableWidthTest {

    /** How far a drawn width may pass the bound and still be within it: a pixel. */
    private static final double ONE_PIXEL = 1.0;

    /** A key whose title's caption the test makes far wider than the bound on one line, by its provenance. */
    private static final ProfileKey A_LONG_CAPTION = ProfileKey.RELEVANCE_SCORE_FLOOR;

    /** How many times the provenance repeats its sentence: some hundred words, far past the bound on one line. */
    private static final int REPEATS = 10;

    /** A provenance the operator wrote at length, which the title's caption ends with. */
    private static final String A_LONG_PROVENANCE = "Read off the cut-off report after labelling the sample by hand. "
            .repeat(REPEATS).strip();

    /** The key under which {@code Tooltip.install} keeps a node's tooltip, as JavaFX's own code does. */
    private static final String INSTALLED = "javafx.scene.control.Tooltip";

    @Test
    @Story("A title's tooltip is shown at a readable width")
    @DisplayName("Hovering a profile title whose caption is long shows it wrapped, no wider than the caption width")
    void hoveringATitleShowsItsTooltipWrappedAtTheCaptionWidth(@TempDir Path folder) throws Exception {
        Tooltip[] tooltip = new Tooltip[1];
        double[] drawn = new double[1];
        try (WindowForTests window = windowOver(folder)) {
            window.actOnProfile(root -> {
                Node title = WindowForTests.node(root, "profile-" + A_LONG_CAPTION.key() + ".title", Node.class);
                tooltip[0] = ((Control) title).getTooltip();
                hover(title);
            });
            boolean shown = WindowForTests.within(() -> tooltip[0].isShowing());
            claim("The title's tooltip opens once the pointer rests on the title past its show delay",
                    () -> assertThat(shown).as("the tooltip is showing").isTrue());
            window.actOnProfile(root -> drawn[0] = tooltip[0].getWidth());
        }
        claim("The tooltip is drawn no wider than Captions.WIDTH (" + Captions.WIDTH + " px), its text wrapped,"
                + " not on one line that runs off the screen",
                () -> assertThat(drawn[0]).as("the shown tooltip's width")
                        .isLessThanOrEqualTo(Captions.WIDTH + ONE_PIXEL));
    }

    @Test
    @Story("Every tooltip is bounded")
    @DisplayName("Every tooltip in the control panel and the Profile window wraps at the caption width")
    void everyTooltipInBothWindowsWrapsAtTheCaptionWidth(@TempDir Path folder) throws Exception {
        List<String> unbounded = new ArrayList<>();
        int[] seen = new int[1];
        try (WindowForTests window = windowOver(folder)) {
            window.act(root -> walk(root, unbounded, seen));
            window.actOnProfile(root -> walk(root, unbounded, seen));
        }
        claim("Both windows carry tooltips, the Profile window's titles among them",
                () -> assertThat(seen[0]).as("tooltips found").isGreaterThan(ProfileKey.values().length));
        claim("No tooltip lacks the wrapping and the Captions.WIDTH (" + Captions.WIDTH + " px) bound that keep it"
                + " on the screen", () -> assertThat(unbounded).as("nodes whose tooltip is unbounded").isEmpty());
    }

    private static void walk(Node node, List<String> unbounded, int[] seen) {
        Object installed = node instanceof Control control && control.getTooltip() != null
                ? control.getTooltip() : node.getProperties().get(INSTALLED);
        if (installed instanceof Tooltip tooltip) {
            seen[0]++;
            if (!tooltip.isWrapText() || tooltip.getMaxWidth() != Captions.WIDTH) {
                unbounded.add(node.getClass().getSimpleName() + " " + node.getId() + ": wrap=" + tooltip.isWrapText()
                        + ", max width=" + tooltip.getMaxWidth());
            }
        }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> walk(child, unbounded, seen));
        }
    }

    /** Rests the pointer on the middle of {@code node}, as the operator's mouse does. */
    private static void hover(Node node) {
        Bounds bounds = node.localToScreen(node.getBoundsInLocal());
        Point2D local = node.screenToLocal(bounds.getCenterX(), bounds.getCenterY());
        for (var type : List.of(MouseEvent.MOUSE_ENTERED, MouseEvent.MOUSE_MOVED)) {
            Event.fireEvent(node, new MouseEvent(type, local.getX(), local.getY(), bounds.getCenterX(),
                    bounds.getCenterY(), MouseButton.NONE, 0, false, false, false, false, false, false, false, false,
                    false, false, null));
        }
    }

    private static WindowForTests windowOver(Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Files.writeString(working.resolve(ProfileEdit.FILE_NAME), ProfileEdit.rewrite(java.util.Optional.empty(),
                A_LONG_CAPTION, "0.6", A_LONG_PROVENANCE), java.nio.charset.StandardCharsets.UTF_8);
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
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
}
