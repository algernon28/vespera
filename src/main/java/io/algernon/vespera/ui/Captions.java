package io.algernon.vespera.ui;

import javafx.scene.Node;
import javafx.scene.control.Tooltip;

/**
 * The window's explanations, each a caption on mouse over and never text in the window (ADR-430 §8). A caption is a
 * {@link Tooltip} installed on a node; a control that can be disabled stands on a wrapper that carries it, as a disabled
 * control shows none. Every tooltip of the window is made by {@link #of}, which wraps it at {@link #WIDTH}.
 */
final class Captions {

    /** The width a tooltip wraps at, in pixels: about twelve words a line, where a key's explanation reads easily. */
    static final double WIDTH = 480;

    private Captions() {
    }

    /** Installs {@code words} as the caption of {@code node} and answers the tooltip, whose text a later reading changes. */
    static Tooltip on(Node node, String words) {
        Tooltip caption = of(words);
        Tooltip.install(node, caption);
        return caption;
    }

    /**
     * A tooltip of {@code words} that wraps at {@link #WIDTH}. The stylesheet's {@code -fx-max-width} never reaches a
     * tooltip, which wrapped with no width of its own draws its text on one line, off the screen (#953).
     */
    static Tooltip of(String words) {
        Tooltip caption = new Tooltip(words);
        caption.setWrapText(true);
        caption.setMaxWidth(WIDTH);
        return caption;
    }
}
