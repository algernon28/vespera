package io.algernon.vespera.ui;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Accordion;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.robot.Robot;
import javafx.stage.Window;

/**
 * The platform's own pointer, resting on a node of a window shown on the Headless platform, and the caption that opens
 * there: what the tests of the captions on mouse over share (ADR-458 §2, ADR-462). The pointer is moved through
 * {@link Robot}, so that the window picks the node under it as it does for the operator's mouse, a disabled control
 * included, and the caption read is the one that opens, not only the one installed.
 */
final class RestingPointer {

    /** What a hover says where no caption opened, so that a claim on it fails saying so. */
    static final String NOTHING_OPENED = "<no caption opened>";

    /** What joins the texts of two tooltips open at once. */
    private static final String AND_ALSO = " | and also | ";

    private RestingPointer() {
    }

    /** What acts on the root of one window of the test's, on the toolkit's thread: the cockpit's or the Profile window's. */
    @FunctionalInterface
    interface Acting {
        void act(Consumer<Parent> acting) throws Exception;
    }

    /** The caption that opens with the pointer resting on the middle of the node whose id is {@code id}, of the window {@code on} acts on. */
    static String captionOpenedOver(WindowForTests window, Acting on, String id) throws Exception {
        return captionOpenedOver(window, on, root -> WindowForTests.node(root, id, Node.class));
    }

    /**
     * The caption that opens with the pointer resting on the middle of the node {@code finding} finds, of the window
     * {@code on} acts on: the pointer first taken off every window until no caption is open, the node then scrolled into
     * the view of every scroll pane above it.
     */
    static String captionOpenedOver(WindowForTests window, Acting on, Function<Parent, Node> finding) throws Exception {
        rested(window, on, finding);
        return window.awaiting(root -> captionOpen(), Optional::isPresent).orElse(NOTHING_OPENED);
    }

    /**
     * The tooltip that opens with the pointer resting on the middle of the node whose id is {@code id}, of the window
     * {@code on} acts on, itself and not its text, so that a claim on how it is drawn, its width, is made of the popup
     * the operator sees; empty where none opened. Where more than one is open, the first.
     */
    static Optional<Tooltip> tooltipOpenedOver(WindowForTests window, Acting on, String id) throws Exception {
        rested(window, on, root -> WindowForTests.node(root, id, Node.class));
        return window.awaiting(root -> tooltipOpen(), Optional::isPresent);
    }

    /** The first tooltip open now, if one is. */
    static Optional<Tooltip> tooltipOpen() {
        return Window.getWindows().stream().filter(Tooltip.class::isInstance).map(Tooltip.class::cast)
                .filter(Tooltip::isShowing).findFirst();
    }

    /** Takes the pointer off every window until no caption is open, then rests it on the middle of the node {@code finding} finds. */
    private static void rested(WindowForTests window, Acting on, Function<Parent, Node> finding) throws Exception {
        on.act(root -> offEveryWindow());
        window.awaiting(root -> captionOpen(), Optional::isEmpty);
        on.act(root -> intoView(finding.apply(root)));
        on.act(root -> {
            Node node = finding.apply(root);
            Bounds at = node.localToScreen(node.getBoundsInLocal());
            new Robot().mouseMove(at.getCenterX(), at.getCenterY());
        });
    }

    /**
     * The text of the tooltip open now, if one is; where more than one is open, their texts joined by
     * {@value #AND_ALSO}, so that a claim on one caption fails where another opened beside it.
     */
    static Optional<String> captionOpen() {
        List<String> open = Window.getWindows().stream().filter(Tooltip.class::isInstance).map(Tooltip.class::cast)
                .filter(Tooltip::isShowing).map(Tooltip::getText).toList();
        return open.isEmpty() ? Optional.empty() : Optional.of(String.join(AND_ALSO, open));
    }

    /**
     * Opens the cockpit's sidebar section {@code id} at once, every section's animation turned off first: the section
     * opened and the one it closes otherwise move their content for a while after the press, so a node the pointer is
     * moved onto at once could slide away beneath a pointer resting still, which sends no move to open a caption.
     */
    static void openedAtOnce(Parent root, String id) {
        WindowForTests.node(root, "sidebar", Accordion.class).getPanes().forEach(pane -> pane.setAnimated(false));
        WindowForTests.section(root, id).setExpanded(true);
    }

    /** Moves the platform's pointer past the right and bottom edges of every window, where it rests on nothing. */
    static void offEveryWindow() {
        double right = 0;
        double bottom = 0;
        for (Window each : Window.getWindows()) {
            right = Math.max(right, each.getX() + each.getWidth());
            bottom = Math.max(bottom, each.getY() + each.getHeight());
        }
        new Robot().mouseMove(right + 50, bottom + 50);
    }

    /** Scrolls every scroll pane above {@code node}, the nearest first, so that the node's top lies within its view. */
    static void intoView(Node node) {
        for (Node at = node.getParent(); at != null; at = at.getParent()) {
            if (at instanceof ScrollPane form && form.getContent() != null) {
                Node content = form.getContent();
                Bounds in = content.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
                double past = content.getLayoutBounds().getHeight() - form.getViewportBounds().getHeight();
                if (past > 0) {
                    form.setVvalue(Math.clamp(in.getMinY() / past, 0.0, 1.0));
                }
            }
        }
    }
}
