package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Optional;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Where an invocation stops for a value it could not compute, the row of that value is outlined, in the cockpit and in
 * the Profile window, and the Profile window's form is scrolled so that it stands in view (ADR-455 section 7).
 *
 * <p>The value wanted is the relevance cut-off, the one a stop for Ollama not answering wants. An ordinary row is
 * drawn with a rule beneath it and nothing on its other sides, so an outline is told by its top side being drawn.
 */
@Epic("Operation")
@Feature("The control panel")
@Link(name = "ADR-455", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
@Link(name = "ADR-294", url = Adr.THE_CONTROL_PANEL_LEARNS_WHAT_THE_NEXT_INVOCATION_WANTS_FROM_A_FILE, type = "adr")
class TheValueAStopWantsIsOutlinedTest {

    /** The value the stop wants. */
    private static final ProfileKey WANTED = ProfileKey.RELEVANCE_SCORE_FLOOR;

    /** A value the stop does not want, whose row the Profile window draws too. */
    private static final ProfileKey NOT_WANTED = ProfileKey.SEED_FOLDER;

    /** The style class a row of a value wanted carries. */
    private static final String ASKED = "asked";

    /** What a row of the cockpit, and one of the Profile window, are read as. */
    private record Row(boolean asked, boolean outlined, boolean inView) {}

    @Test
    @Story("The value a stop wants is outlined where it is set")
    @DisplayName("The row of the value a stopped run wants is outlined in the main window, and outlined and in view in the Profile window")
    void theRowWantedIsOutlinedInTheCockpitAndInTheProfileWindowScrolledIntoView(@TempDir Path folder)
            throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Files.writeString(working.resolve(NextInvocation.FILE_NAME),
                "invocation=run\nwants=" + WANTED.key() + "\nanswer=false\n", StandardCharsets.UTF_8);
        ControlPanelState state = WindowForTests.aState(folder, EndingJar.runtime());
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(), working.toString(),
                "", "", "", "", "", ""));

        Row inTheCockpit;
        Row inTheProfileWindow;
        Row notWanted;
        try (WindowForTests window = WindowForTests.shown(state)) {
            assumeThat(state.start(ControlPanelState.Start.RUN, new ArrayList<>()))
                    .as("the child that ends at once is started").isEmpty();
            boolean drawn = window.awaiting(
                    root -> HeadlessToolkit.nodeWithId(root, "wanted-row-" + WANTED.key()).isPresent(),
                    Boolean::booleanValue);
            assumeThat(drawn).as("the value wanted is read once the child has ended").isTrue();
            inTheCockpit = window.read(root -> rowOf(root, "wanted-row-" + WANTED.key()));
            window.openProfile();
            inTheProfileWindow = window.readProfile(root -> rowOf(root, "profile-row-" + WANTED.key()));
            notWanted = window.readProfile(root -> rowOf(root, "profile-row-" + NOT_WANTED.key()));
        }

        claim("the cockpit's row of the value wanted carries the outline's style and is drawn outlined on its top side"
                        + " as well as beneath",
                () -> assertThat(inTheCockpit).extracting(Row::asked, Row::outlined).containsExactly(true, true));
        claim("in the Profile window the row of the value wanted is outlined too, and stands inside the form's view",
                () -> assertThat(inTheProfileWindow).isEqualTo(new Row(true, true, true)));
        claim("and a row of a value not wanted carries no outline",
                () -> assertThat(notWanted).extracting(Row::asked, Row::outlined).containsExactly(false, false));
    }

    /** The row whose id is {@code id}, read as laid out: its style, its drawn outline, and whether it stands in view. */
    private static Row rowOf(Parent root, String id) {
        Region row = WindowForTests.node(root, id, Region.class);
        return new Row(row.getStyleClass().contains(ASKED), drawnOnItsTop(row.getBorder()), inView(row));
    }

    /** Whether {@code border} draws a top side that can be seen: a paint with some opacity and a width. */
    private static boolean drawnOnItsTop(Border border) {
        if (border == null) {
            return false;
        }
        for (BorderStroke stroke : border.getStrokes()) {
            Paint top = stroke.getTopStroke();
            boolean seen = !(top instanceof Color colour) || colour.getOpacity() > 0;
            if (top != null && seen && stroke.getWidths().getTop() > 0) {
                return true;
            }
        }
        return false;
    }

    /** Whether {@code row} lies wholly inside the nearest scroll pane above it, or has none to scroll out of. */
    private static boolean inView(Node row) {
        Optional<ScrollPane> scroll = Optional.empty();
        for (Parent above = row.getParent(); above != null && scroll.isEmpty(); above = above.getParent()) {
            if (above instanceof ScrollPane pane) {
                scroll = Optional.of(pane);
            }
        }
        if (scroll.isEmpty()) {
            return true;
        }
        Bounds rowBounds = row.localToScene(row.getBoundsInLocal());
        Bounds view = scroll.get().localToScene(scroll.get().getBoundsInLocal());
        return rowBounds.getMinY() >= view.getMinY() && rowBounds.getMaxY() <= view.getMaxY();
    }
}
