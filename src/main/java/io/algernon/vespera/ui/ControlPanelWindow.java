package io.algernon.vespera.ui;

import java.net.URL;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * The control panel's window (ADR-342 §2, ADR-344 §1): the one class of the control panel that extends
 * {@link Application}, launched by {@link ControlPanel#open()}, opening at 1500 by 960. Its root is the root of the
 * {@link Cockpit} that {@link #drawn(ControlPanelState)} returns, drawn from the state it is given, which owns every
 * rule; the window reads no environment and no file of configuration of its own. The one stylesheet, a resource of
 * this package, owns every colour, size and space (ADR-342 §3).
 */
public final class ControlPanelWindow extends Application {

    /** The window's size as it opens. */
    static final double WIDTH = 1500;

    static final double HEIGHT = 960;

    private static final String STYLESHEET = "control-panel.css";

    /** The state the window is launched with: {@code Application.launch} makes the instance itself. */
    private static volatile ControlPanelState opening;

    /** Hands the state the next launch draws. */
    static void launchedWith(ControlPanelState state) {
        opening = state;
    }

    /**
     * The window's cockpit drawn from {@code state}, its folder dialogs and its reports opened by nothing, on no stage: for
     * a test that looks at the layout. It holds a reader thread, started as the cockpit is made; the check clock is not
     * started, as that is {@code checkAsItOpens}, which only {@code shownOn} calls. The test closes it, on the toolkit's
     * thread.
     */
    static Cockpit drawn(ControlPanelState state) {
        return drawn(state, Dialogs.NONE, new Looking(state));
    }

    private static Cockpit drawn(ControlPanelState state, Dialogs dialogs, Reader reader) {
        Cockpit cockpit = new Cockpit(state, dialogs, reader, Platform::runLater);
        URL stylesheet = ControlPanelWindow.class.getResource(STYLESHEET);
        if (stylesheet != null) {
            cockpit.root().getStylesheets().add(stylesheet.toExternalForm());
        }
        return cockpit;
    }

    @Override
    public void start(Stage stage) {
        shownOn(stage, opening, Dialogs.of(() -> stage.getScene() == null ? null : stage.getScene().getWindow(),
                uri -> getHostServices().showDocument(uri)));
    }

    /** The version the manifest of the jar this runs from names, or {@code unknown}; read with this package's own code (ADR-431 §4). */
    private static String releaseVersion() {
        String named = ControlPanelWindow.class.getPackage().getImplementationVersion();
        return named == null || named.isBlank() ? "unknown" : named.strip();
    }

    /** Draws {@code state} on {@code stage}, asks through {@code dialogs} and shows it: what {@link #start} does, for a test to do too. */
    static void shownOn(Stage stage, ControlPanelState state, Dialogs dialogs) {
        shownOn(stage, state, dialogs, new Looking(state));
    }

    /**
     * As the three-argument form, the window reading through {@code reader}, which takes each look at the working
     * directory (ADR-469 §11): a test gives one that wraps {@link Looking}, holding a look or acting as one begins.
     */
    static void shownOn(Stage stage, ControlPanelState state, Dialogs dialogs, Reader reader) {
        Cockpit cockpit = drawn(state, dialogs, reader);
        stage.setTitle("Vespera control panel " + releaseVersion());
        stage.setScene(new Scene(cockpit.root(), WIDTH, HEIGHT));
        java.util.concurrent.atomic.AtomicBoolean closing = new java.util.concurrent.atomic.AtomicBoolean();
        stage.setOnCloseRequest(event -> {
            // The window stays shown while the child and then the containers are stopped, and closes after (ADR-390 §5).
            event.consume();
            if (closing.get()) {
                return;
            }
            // an edit unsaved in the Profile window is asked about first (ADR-389 section 4)
            if (!cockpit.profileAllowsClosing()) {
                return;
            }
            if (cockpit.childRuns() && !dialogs.confirm("Close the control panel", Child.STOP_CONFIRMATION, "Stop and close", "Keep the window")
                    || !closing.compareAndSet(false, true)) {
                return;
            }
            cockpit.stopTheChildAndTheContainersThen(stage::close);
        });
        stage.setOnHidden(event -> cockpit.close());
        stage.show();
        // nothing is started as the window opens: it checks Docker, the containers and the models (ADR-430 §1)
        cockpit.checkAsItOpens();
    }
}
