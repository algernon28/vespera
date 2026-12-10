package io.algernon.vespera.ui;

import java.util.List;
import java.util.OptionalDouble;
import javafx.collections.ListChangeListener;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/**
 * The one Profile window of a cockpit (ADR-389 §2): a stage of its own, with no owner and no modality, whose scene's root
 * holds the cockpit's profile form. It opens or brings to the front the one stage, keeps its size and place for the
 * cockpit's next opening of it and nowhere else (§3), asks Save, Discard or Cancel when it is closed with an edit unsaved
 * (§4), carries the badge as its title (§5) and follows the cockpit's stylesheet and {@code dark} style class (§7).
 */
final class ProfileWindow {

    private static final String TITLE = "Profile";
    private static final String QUESTION_TITLE = "The profile";
    private static final String QUESTION = "The profile has changes not saved in profile.yaml.";
    private static final String SAVE = "Save";
    private static final String DISCARD = "Discard";
    private static final String CANCEL = "Cancel";

    /**
     * Its first size, at which the whole form is readable: at least this wide, and wider where the titles' column, at
     * most 45% of a row (ADR-377 section 3), would not show every row's title whole in the font drawing them (#998).
     */
    private static final double FIRST_WIDTH = 980;
    private static final double FIRST_HEIGHT = 760;

    /** What the titles' column holds beyond the widest title's measured width at the first size, in pixels. */
    private static final double SPARE = 4;

    private record Placed(double x, double y, double width, double height) {
    }

    private final ProfileForm form;
    private final BorderPane cockpitRoot;
    private final Dialogs dialogs;
    private final BorderPane root = new BorderPane();
    private Stage stage;
    private Dialogs overIt;
    private Placed kept;
    private String title = TITLE;
    private boolean measured;
    private Placed firstOpened;

    ProfileWindow(ProfileForm form, BorderPane cockpitRoot, Dialogs dialogs) {
        this.form = form;
        this.cockpitRoot = cockpitRoot;
        this.dialogs = dialogs;
        form.afterDraw(this::measureOnceDrawn);
        root.getStyleClass().add("cockpit");
        follow();
        cockpitRoot.getStyleClass().addListener((ListChangeListener<String>) change -> follow());
    }

    /** Takes the cockpit's stylesheet and, as it has it or not, the {@code dark} style class. */
    private void follow() {
        root.getStylesheets().setAll(cockpitRoot.getStylesheets());
        boolean dark = cockpitRoot.getStyleClass().contains("dark");
        root.getStyleClass().remove("dark");
        if (dark) {
            root.getStyleClass().add("dark");
        }
    }

    /** Opens the window, or shows the one open again where it is minimized, brings it to the front and gives it the focus. */
    void open() {
        if (stage == null) {
            stage = new Stage();
            root.setCenter(form.content());
            stage.setScene(new Scene(root, FIRST_WIDTH, FIRST_HEIGHT));
            stage.setResizable(true);
            overIt = dialogs.over(() -> stage);
            stage.setOnCloseRequest(event -> {
                if (!mayClose(overIt)) {
                    event.consume();
                }
            });
            stage.setOnHiding(event -> kept = new Placed(stage.getX(), stage.getY(), stage.getWidth(),
                    stage.getHeight()));
        }
        follow();
        stage.setTitle(title);
        boolean first = kept == null;
        if (!stage.isShowing() && kept != null) {
            stage.setX(kept.x());
            stage.setY(kept.y());
            stage.setWidth(kept.width());
            stage.setHeight(kept.height());
        }
        stage.setIconified(false);
        stage.show();
        // the titles are measured in the font drawing them, laid out at the first size, and each row grows with it
        widenToShowEveryTitle(first);
        if (first && firstOpened == null) {
            firstOpened = placedNow();
        }
        stage.toFront();
        stage.requestFocus();
        // the first row of a value the next invocation wants stands in view as the window opens (ADR-461 section 7)
        form.showTheAsked();
    }

    /** Measures the window once rows are drawn in it, where it was opened before they were (ADR-469 section 8). */
    private void measureOnceDrawn() {
        if (isOpen()) {
            widenToShowEveryTitle(false);
        }
    }

    private Placed placedNow() {
        return new Placed(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
    }

    /**
     * Widens the window, laid out at its first size, by what its rows lack for the titles' column to hold every title
     * whole: the width is measured from the titles' text, not fixed, so it holds in any font (ADR-389 section 3, #998).
     * It measures once, at the first time any row is laid out: the form is empty between the choice of another working
     * directory and its snapshot, and then there is nothing to measure yet. A size or place the operator set is never
     * changed: only a window still as large as it first opened is widened, and only the first opening centers it.
     */
    private void widenToShowEveryTitle(boolean center) {
        if (measured) {
            return;
        }
        if (firstOpened != null && (stage.getWidth() != firstOpened.width()
                || stage.getHeight() != firstOpened.height())) {
            measured = true;
            return;
        }
        root.applyCss();
        root.layout();
        OptionalDouble lacking = form.rowWidthLacking(SPARE);
        if (lacking.isEmpty()) {
            return;
        }
        measured = true;
        if (lacking.getAsDouble() > 0) {
            stage.setWidth(stage.getWidth() + Math.ceil(lacking.getAsDouble()));
            if (center) {
                stage.centerOnScreen();
            }
            firstOpened = placedNow();
        }
    }

    /** The window's title, which follows the section's badge while it is open. */
    void titled(String words) {
        title = words;
        if (stage != null) {
            stage.setTitle(words);
        }
    }

    boolean isOpen() {
        return stage != null && stage.isShowing();
    }

    /**
     * Whether the window may close now, asked through {@code asking} (ADR-389 §4): at once with no edit unsaved; with
     * one, after Save that writes or Discard, and not after Cancel, no answer, or a Save refused.
     */
    boolean mayClose(Dialogs asking) {
        if (!isOpen() || !form.unsaved()) {
            return true;
        }
        String answer = asking.choose(QUESTION_TITLE, QUESTION, List.of(SAVE, DISCARD, CANCEL)).orElse(CANCEL);
        if (answer.equals(SAVE)) {
            return form.saveNow().written();
        }
        if (answer.equals(DISCARD)) {
            form.discardNow();
            return true;
        }
        return false;
    }

    /** Closes the window asking nothing, as the cockpit's closing does. */
    void close() {
        if (stage != null) {
            stage.hide();
        }
    }
}
