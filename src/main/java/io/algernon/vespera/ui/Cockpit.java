package io.algernon.vespera.ui;

import static io.algernon.vespera.ui.Layout.row;
import static io.algernon.vespera.ui.Layout.tight;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Accordion;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.collections.FXCollections;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * The control panel's window as one cockpit (ADR-344 §1, as ADR-432 amends it): Run and Stop, the child's output across
 * the column above the job's steps as a bar each, each leg holding a chart for each of its steps but the seed-corpus
 * comparison (ADR-432 §1, §2, ADR-477), behind
 * a divider the operator drags, and a sidebar of eleven sections in their order, Profile first, below a header that spans the window (ADR-483), which opens the Profile
 * window (ADR-389). The window holds no tabs (ADR-432 §8): an analysis report opens, by its name, in a tab of the Reports
 * window, {@link AnalysisReportsWindow}, which a change of the working directory and the cockpit's closing close
 * (ADR-414). Every part is found by its id. The cockpit reads and writes only through the {@link ControlPanelState}
 * it is given, and reads the sources its fields start from from that state (ADR-344 §3), so a cockpit a test draws
 * starts from what the test gives it. Every colour, size and space is the stylesheet's; no node here sets a style.
 * It composes the parts, each its own class, and keeps what they share: the launch fields, the plan a start is given,
 * the snapshots it draws and the asking of the working directory's files. It reads no file as it draws (ADR-469 §9): one
 * thread of the window's own, {@link ReadingClock}, takes a look a second through the {@link Reader} and builds a
 * {@link Snapshot}, which {@link Handover} gives to the toolkit's thread, and each snapshot drawn is the window's tick.
 */
final class Cockpit implements AutoCloseable {

    private static final System.Logger log = System.getLogger(Cockpit.class.getName());

    private static final String NEEDS_A_VALUE = "needs a value";

    private final ControlPanelState state;
    private final Dialogs dialogs;
    private final BorderPane root = new BorderPane();

    /** The corpus root's line and the working directory's, the first of the header's columns (ADR-483 §2); each carries its line whole as its caption. */
    private final SelectableText.Line whereCorpusRoot = SelectableText.line("");
    private final SelectableText.Line whereWorkingDirectory = SelectableText.line("");
    private final Tooltip whereCorpusRootCaption = Captions.on(whereCorpusRoot, "");
    private final Tooltip whereWorkingDirectoryCaption = Captions.on(whereWorkingDirectory, "");
    private final SelectableText.Line child = SelectableText.line("");
    private final SelectableText.Line databaseSize = SelectableText.line("");
    /** The model that names the topics, as the jar said it would use it: shown, never set (ADR-407 section 10). */
    private final SelectableText.Line namingModel = SelectableText.line("");
    /** The model the jar would use while the label model field stands blank (ADR-334 section 2). */
    private final SelectableText.Line labelModel = SelectableText.line("");
    private final SelectableText.Wrapping outcome = SelectableText.wrapping("");
    private final Button run = new Button("Run");
    private final Button stop = new Button("Stop");
    private final Button startDocker = new Button("Start Docker");
    private final Button shutDownDocker = new Button("Shut down Docker");
    /** Whether Start Docker's start or Shut down Docker's shut-down runs: the regular check is skipped meanwhile (ADR-430 §4). */
    private volatile boolean starting;
    private volatile boolean shuttingDown;
    /** What the last check found, null until the first has come back, and the models it was asked about (ADR-430 §2). */
    private DockerCheck lastCheck;
    private DockerControl.Models checkedModels = new DockerControl.Models("", "");
    /** The models in force now, read on the toolkit's thread for the clock's thread to ask about (ADR-430 §3). */
    private volatile DockerControl.Models modelsInForce = new DockerControl.Models("", "");
    /** What the Services fields hold now, read on the toolkit's thread for the check, Start Docker and the download to ask with (ADR-430 §3, §5, §7). */
    private volatile LaunchValues fieldValues;
    /**
     * What Docker said of its nvidia runtime and the cards, kept once the daemon answers for the GPU image and dropped where
     * a check finds the daemon not answering and where a press of Start Docker returns (ADR-445 §5); null where none is kept.
     */
    private volatile DockerControl.CardCheck cardKept;
    /** Whether the card is being asked, and how many times the kept answer has been dropped: an answer asked before a drop is not kept. */
    private boolean cardAsking;
    private long cardDrops;
    /** Set where Start Docker's start has returned: the first check begun after it may open the download panel (ADR-430 §5). */
    private boolean downloadAfterTheStart;
    private long startReturned;
    private ControlPanelState.Holders holdersNow = new ControlPanelState.Holders(Optional.empty(), Optional.empty());
    private boolean runsNow;
    /** The command the last look at the child found, which the child's line says (ADR-469 §4). */
    private String commandNow = "";
    /** The destinations whose rendering the last snapshot found drawn (ADR-469 §2). */
    private List<String> renderingsNow = List.of();
    private final CheckList checkList;
    private final DownloadPanel downloads;
    private final CheckClock clock;
    /** The reader's clock and the hand-over of what it reads (ADR-469 §1, §6). */
    private final ReadingClock reading;
    private final Handover handover;
    private final Reader reader;
    /** The number of the operator's latest act, and how many times the working directory's files were asked again (ADR-469 §3, §7). */
    private volatile long act = 1;
    private long filesAsked;
    private long choices;
    /** What the next look is asked: written on the toolkit's thread alone, read by the reader's (ADR-469 §3). */
    private volatile Snapshot.Asked askedNow;
    /** Set once the first snapshot is drawn: no act asks for a look before. */
    private boolean opened;
    /** The numbers of the looks that read each part of the snapshot last drawn (ADR-469 §2). */
    private long drawnFiles;
    private long drawnWritten;
    private long drawnNext;
    private long drawnCorpus;
    private long drawnOpened;
    /** The folders opened in the Folders section's tree that the reader has not listed yet, in the order opened (ADR-471 §2). */
    private final java.util.Set<String> waiting = new java.util.LinkedHashSet<>();
    private long drawnInclusionsFiles;
    private long drawnEffective;
    private long drawnRows;
    private long drawnCharts;
    private long drawnReport;
    private long drawnEnding;
    /** Whether the Profile window's form was kept, with an edit not saved, where another working directory was chosen (ADR-389 §4). */
    private boolean profileKept;
    /** The captions of Run and of Auto Label, whose words follow what holds each. */
    private Tooltip runCaption;
    private Tooltip labelAutoCaption;
    private final Button publish = new Button("Publish");
    /** What this window's own child was last started as, and the ending the parent's title warning was last opened for. */
    private ControlPanelState.Start startedKind;
    /** The destinations the last publish started was given, as ticked when it started; empty before any (ADR-442 §3). */
    private List<String> startedDestinations = List.of();
    private Ending warnedFor;
    private final Button label = new Button("Save my labels");
    private final Button labelAuto = new Button("Auto Label");
    private final HBox actions = new HBox();
    private final TextArea output = new TextArea();
    private final Button openOutputFile = new Button("Open the output file");
    private final OutputPanel outputPanel;
    /**
     * The output's side of the column: a pane of two tabs, the output's and, where the ending panel shows, the ending's
     * (ADR-432 §1, ADR-454 §1).
     */
    private final TabPane outputAndEnding = new TabPane();
    private final VBox outputPane = new VBox();
    private final Tab outputTab = new Tab("Output", outputPane);
    private final EndingPanel endingPanel;
    private final Tab endingTab;
    /** The working directory whose ending the panel shows, and so keeps while an invocation runs; null where none (ADR-460). */
    private String keptEndingFor;
    private final Accordion sidebar = new Accordion();
    private final Map<String, TitledPane> sections = new LinkedHashMap<>();
    private final Map<String, LaunchField> fields = new LinkedHashMap<>();
    private final HBox publishTo = new HBox();
    /** Why the box of Confluence cannot be ticked, shown only while it cannot (ADR-487 §2). */
    private final SelectableText.Line confluenceMissing = SelectableText.line("");
    /** The values profile.yaml states as the window last drew them (ADR-487 §1), and whether the box was last left disabled. */
    private Map<ProfileKey, ProfileEdit.Stated> statedNow = Map.of();
    private boolean confluenceBlocked;
    /** Whether {@link #statedNow} is the working directory's own: false from its choice to its first snapshot (ADR-487 §2). */
    private boolean statedDrawn;
    private final SelectableText.Wrapping seedOutcome = SelectableText.wrapping("");
    private final WorkingFolders folders = new WorkingFolders(this::workingDirectory, this::corpusRoot);
    private final ProgressCharts charts = new ProgressCharts();
    private final StepsChart steps = new StepsChart(this::stopAfterConfirming, charts);
    private final OptionsPane options;
    private final ReportsPane reports;
    private final AnalysisReportsWindow analysisReportsWindow;
    private final PreflightPane preflight;
    private final CodeSetsPane codeSets;
    private final TopicsPane topics;
    private final OutputsPane outputs;
    private final InclusionsPane inclusions;
    private final ProfileForm profile;
    private final ProfileWindow profileWindow;
    private final ArchitectureWindow architectureWindow;
    private final Button openProfile = new Button("Open profile");
    private final Button outcomeOpenProfile = new Button("Open profile");
    private final WantedValues wanted;
    /** The keys whose rows are open in the Profile window, in Seed folder and in what the next invocation wants (ADR-377 §3). */
    private final ProfileRow.OpenKeys profileOpen = new ProfileRow.OpenKeys(false);
    private final ProfileRow.OpenKeys seedOpen = new ProfileRow.OpenKeys(false);
    private final ProfileRow.OpenKeys wantedOpen = new ProfileRow.OpenKeys(true);
    private ProfileRow seedRow;
    private boolean seedStated;

    /** The list of working directories that takes the place of the working directory's field (ADR-393 §4). */
    private final ListView<Path> workingDirectoryList = new ListView<>();
    private final Button workingDirectoryNew = new Button("New\u2026");
    private final Button workingDirectoryBrowse = new Button("Browse");
    private final Button workingDirectoryRemove = new Button("Remove from list");
    /** What each listed folder's row said when it was last read: as the window opens, as it is added, as the child ends. */
    private final Map<Path, WorkingDirectoryRow> rowsRead = new HashMap<>();
    /** Set while the list moves the launch value, so that the value's change does not move the list in turn. */
    private boolean choosing;

    /**
     * The earlier deliverables of the working directory chosen, beneath the list of working directories (ADR-439 §6):
     * read as the window opens, as another working directory is chosen and as the child ends, and nothing chosen as it is read.
     */
    private final ListView<EarlierDeliverable> earlierDeliverables = new ListView<>();
    private final Button earlierDeliverablesClear = new Button("Clear the choice");
    /** The working directory the list was last read for; null before the first reading (ADR-439 §6). */
    private Optional<Path> earlierRead;
    /** The root text of the working directory the list was last read for, as typed; empty before the first reading (ADR-439 §6). */
    private String earlierReadRoot = "";
    /** Whether the working directory read keeps a copy of a {@code vespera run}'s report, as Publish's boxes then follow the rows (ADR-439 §7). */
    private boolean keepsARun;
    /** Set while the list is read again, so that clearing its selection is not a choice. */
    private boolean readingEarlier;
    /** The number of the list's last reading begun; a reading that comes back after a later one began is dropped. */
    private long earlierReading;

    /** The status line and the stale mark of the invocation watched, which stand in the header (ADR-432 §8). */
    private final InvocationsStatusLine live = new InvocationsStatusLine();

    /** The ending the closing line below was read for, and the {@code closing} of the report its child wrote (ADR-362 section 8). */
    private Ending closedAs;
    private String closingOfItsReport;
    /** Who the report is read for: the child's pid and start, or a foreign holder's; null before any is watched. */
    private ControlPanelState.Watched watching;
    /** Whether a report of the watched invocation's own has been drawn since it was first watched. */
    private boolean watchedReportDrawn;
    private boolean sawChild;
    private boolean wasShown;
    private Ending wantedFor;

    Cockpit(ControlPanelState state, Dialogs dialogs) {
        this(state, dialogs, new Looking(state), Platform::runLater);
    }

    /**
     * A cockpit whose first snapshot {@code reader} reads here, on the toolkit's thread, before the window is shown
     * (ADR-469 §1), and whose later ones its thread reads, {@code toolkit} drawing each.
     */
    Cockpit(ControlPanelState state, Dialogs dialogs, Reader reader, Executor toolkit) {
        this.state = state;
        this.dialogs = dialogs;
        this.reader = reader;
        this.handover = new Handover(toolkit, () -> act, this::refresh);
        this.reading = new ReadingClock(() -> askedNow, reader, handover);
        this.outputPanel = new OutputPanel(output, openOutputFile, dialogs::handToTheSystem, this::say);
        this.checkList = new CheckList(this::markClicked, this::progressClicked);
        this.downloads = new DownloadPanel(this::downloadModel, this::checkAtOnce,
                this::showEnablement, checkList::progress);
        this.clock = new CheckClock(this::checkTheServices, () -> starting || shuttingDown);
        this.options = new OptionsPane(state, () -> {
            showCommandLines();
            showEnablement();
        });
        this.reports = new ReportsPane(folders, this::openReport);
        this.analysisReportsWindow = new AnalysisReportsWindow(root, dialogs, folders, this::say);
        this.endingPanel = new EndingPanel(this::openTheProfileWindow, dialogs::handToTheSystem,
                this::browseForTheWorkingDirectory, this::say);
        this.endingTab = new Tab("Last invocation", endingPanel.node());
        this.preflight = new PreflightPane(state, folders, property -> fields.get(property).text(), () -> cardKept);
        this.codeSets = new CodeSetsPane(state, dialogs, folders, this::foldersToKeepApart, this::loadFiles);
        this.topics = new TopicsPane(state, folders, this::loadFiles);
        this.outputs = new OutputsPane(state, folders, this::loadFiles);
        this.inclusions = new InclusionsPane(state, dialogs, folders, this::loadFiles, this::waitingFolder);
        this.profile = new ProfileForm(state, dialogs, folders, this::pointTo, this::openReport, this::loadFiles,
                profileOpen);
        this.wanted = new WantedValues(state, dialogs, folders, this::say, this::openReport, this::loadFiles,
                this::showBadges, wantedOpen);
        root.getStyleClass().add("cockpit");
        if (state.darkChosen()) {
            root.getStyleClass().add("dark");
        }
        this.profileWindow = new ProfileWindow(profile, root, dialogs);
        // the Architecture window lights from what the cockpit reads, and from nothing of its own (ADR-442 §3)
        this.architectureWindow = new ArchitectureWindow(root,
                () -> ArchitectureWindow.childOf(startedKind, state, () -> startedDestinations), () -> lastCheck,
                () -> ArchitectureWindow.gpuInUse(lastCheck, fieldValues().doclingImage(), state.sources()));
        root.setTop(headerPane());
        root.setLeft(sidebarPane());
        // the download panel floats over the content at its top right and moves nothing beneath it (ADR-430 §7)
        StackPane over = new StackPane(mainPane(), downloads.node());
        over.setPickOnBounds(false);
        root.setCenter(over);
        showCommandLines();
        showBadges();
        readFieldValues();
        // the window opens drawn: its first snapshot is read here, before it is shown, through the same reader, and is no tick (ADR-469 §1)
        askedNow = asked();
        opened = true;
        Snapshot first;
        try {
            first = reader.read(askedNow);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            first = Snapshot.empty(act, 0);
        }
        refresh(first);
        // a .vespera folder of the current directory added to the list as the window opens says so (ADR-436 §7)
        state.dotVesperaLine().ifPresent(this::say);
        reading.start();
    }

    Parent root() {
        return root;
    }

    // ---- the header

    /**
     * The header, above the sidebar and the main column both (ADR-483 §1): one row of five columns, none wrapping, as
     * high as the tallest (§2, §4). The first takes the width the others leave.
     */
    private Node headerPane() {
        whereCorpusRoot.setId("where-corpus-root");
        whereWorkingDirectory.setId("where-working-directory");
        child.setId("child");
        databaseSize.setId("database-size");
        // the status line and the stale mark stand under the database's size while an invocation is watched (ADR-432 §8)
        VBox where = new VBox(whereCorpusRoot, whereWorkingDirectory, child, databaseSize, live.statusLine(),
                live.staleMark());
        where.setId("header-where");
        HBox.setHgrow(where, Priority.ALWAYS);
        VBox folders = new VBox(preflight.list());
        folders.setId("header-preflight");
        VBox services = new VBox(checkList.services(), preflight.services());
        services.setId("header-services");
        VBox models = new VBox(checkList.models());
        models.setId("header-models");
        HBox header = new HBox(where, folders, services, models, ThemeSwitch.of(root, state));
        header.setId("header");
        header.getStyleClass().add("header");
        return header;
    }

    // ---- the main pane

    private Node mainPane() {
        outcome.setId("outcome");
        outcome.getStyleClass().add("outcome");

        run.setId("run");
        stop.setId("stop");
        startDocker.setId("start-docker");
        shutDownDocker.setId("shut-down-docker");
        publish.setId("publish");
        label.setId("label");
        labelAuto.setId("label-auto");
        run.setOnAction(event -> begin(ControlPanelState.Start.RUN, "Run"));
        publish.setOnAction(event -> begin(ControlPanelState.Start.PUBLISH, "Publish"));
        label.setOnAction(event -> begin(ControlPanelState.Start.LABEL, "Save my labels"));
        labelAuto.setOnAction(event -> begin(ControlPanelState.Start.LABEL_AUTO, "Auto Label"));
        stop.setOnAction(event -> stopAfterConfirming());
        startDocker.setOnAction(event -> startDockerAfterPressing());
        shutDownDocker.setOnAction(event -> shutDownDockerAfterConfirming());
        publishTo.setId("publish-to");
        publishTo.getStyleClass().add("spaced-row");
        // each button that can be disabled stands on a wrapper that is not, which carries its caption (ADR-430 §8)
        StackPane runWrapper = captioned(run, "Starts vespera run.");
        runCaption = (Tooltip) runWrapper.getProperties().get(CAPTION_KEY);
        actions.getChildren().addAll(runWrapper, captioned(stop, "Stops the running invocation. Asks first."),
                captioned(startDocker, START_DOCKERS_CAPTION),
                captioned(shutDownDocker, "Stops the containers, then Docker and every other container it runs. Asks first."),
                publishTo, confluenceMissing);
        confluenceMissing.setId("confluence-missing");
        confluenceMissing.setVisible(false);
        confluenceMissing.setManaged(false);
        actions.setId("actions");
        actions.getStyleClass().add("actions");
        VBox actionCard = new VBox(actions, wanted.node());
        actionCard.getStyleClass().add("card");

        output.setId("output");
        output.getStyleClass().add("output");
        // the output's tab: the row of Open the output file above the output, which takes the height left (ADR-456 §5)
        openOutputFile.setId("open-output-file");
        StackPane openOutputFileWrapper = captioned(openOutputFile,
                "Opens the whole output file of this invocation in the application your system opens it with.");
        HBox outputActions = new HBox(openOutputFileWrapper);
        outputActions.setAlignment(Pos.CENTER_RIGHT);
        outputActions.setId("output-actions");
        outputActions.getStyleClass().add("output-actions");
        VBox.setVgrow(output, Priority.ALWAYS);
        outputPane.getChildren().addAll(outputActions, output);
        outputPane.setId("output-pane");
        outputPane.getStyleClass().add("output-pane");
        // the output and the ending panel, two tabs of one pane, neither closable (ADR-454 §1)
        outputAndEnding.setId("output-and-ending");
        outputAndEnding.getStyleClass().add("output-and-ending");
        outputAndEnding.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        outputTab.setId("output-tab");
        endingTab.setId("ending-tab");
        outputAndEnding.getTabs().add(outputTab);
        // the output and its ending panel above, the legs below, behind one divider the operator drags (ADR-432 §1)
        ScrollPane legsArea = new ScrollPane(steps);
        legsArea.setId("legs-area");
        legsArea.setFitToWidth(true);
        legsArea.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        legsArea.getStyleClass().add("legs-area");
        SplitPane split = new SplitPane(outputAndEnding, legsArea);
        split.setId("output-and-legs");
        split.setOrientation(Orientation.VERTICAL);
        split.getStyleClass().add("output-and-legs");
        // the split takes what the column leaves, whatever its items would ask for
        split.setMinHeight(0);
        split.setPrefHeight(0);
        openTheOutputAt(split, OUTPUT_HEIGHT);

        outcomeOpenProfile.setId("outcome-open-profile");
        outcomeOpenProfile.setOnAction(event -> profileWindow.open());
        HBox.setHgrow(outcome, Priority.ALWAYS);
        HBox outcomeLine = new HBox(outcome, outcomeOpenProfile);
        outcomeLine.setAlignment(Pos.CENTER_LEFT);
        showTheButtonBesideTheOutcome();
        child.textProperty().addListener((observed, was, now) -> showTheButtonBesideTheOutcome());
        outcome.textProperty().addListener((observed, was, now) -> showTheButtonBesideTheOutcome());
        VBox main = new VBox(outcomeLine, actionCard, split);
        main.getStyleClass().add("main");
        // the column does not scroll as a whole: the legs area, not the window, scrolls (ADR-432 §1)
        VBox.setVgrow(split, Priority.ALWAYS);
        return main;
    }

    /**
     * Stands the divider of {@code split} where its first item is {@code height} high, as the window opens: the split's
     * own height is known only once it is laid out, so the first height it is given sets it, and the operator's drags
     * after that are the split's own.
     */
    private static void openTheOutputAt(SplitPane split, double height) {
        Region first = (Region) split.getItems().getFirst();
        int[] corrections = {0};
        javafx.beans.value.ChangeListener<Number> opening = new javafx.beans.value.ChangeListener<>() {
            @Override
            public void changed(javafx.beans.value.ObservableValue<? extends Number> observed, Number was, Number now) {
                double splitHeight = split.getHeight();
                if (splitHeight <= height) {
                    return;
                }
                if (corrections[0] == 0) {
                    corrections[0] = 1;
                    split.setDividerPositions(height / splitHeight);
                    return;
                }
                double asItIs = first.getHeight();
                if (Math.abs(asItIs - height) <= 0.5 || corrections[0] >= MOST_CORRECTIONS || asItIs <= 0) {
                    // it stands where it opens: what the operator drags after this is the split's own
                    split.heightProperty().removeListener(this);
                    first.heightProperty().removeListener(this);
                    return;
                }
                // the divider's position is a fraction of what the split holds but for its dividers, so the position is
                // corrected by what the item is found to be, until it stands where it opens
                corrections[0]++;
                split.setDividerPositions(split.getDividerPositions()[0] * height / asItIs);
            }
        };
        split.heightProperty().addListener(opening);
        first.heightProperty().addListener(opening);
    }

    /** How many times the opening height of the output is corrected, which it does by a hundredth of a pixel or so each. */
    private static final int MOST_CORRECTIONS = 6;

    /** The least width of the sidebar, as the operator drags its grip (ADR-417 §1). */
    private static final double LEAST_SIDEBAR_WIDTH = 220;
    /**
     * The sizes each opens at. They are set here and not by the stylesheet, whose rules a size the operator drags to would
     * not outrank.
     */
    private static final double SIDEBAR_WIDTH = 420;
    private static final double OUTPUT_HEIGHT = 300;

    /**
     * A bar the operator drags to size {@code target}: its width where {@code wide}, else its height, by as much as the
     * pointer moves, and no less than {@code least} (ADR-417 §1). The size stays as it is left while the window is open.
     */
    private Region grip(String id, Region target, boolean wide, double least) {
        Region bar = new Region();
        bar.setId(id);
        bar.getStyleClass().addAll("grip", wide ? "grip-wide" : "grip-high");
        double[] from = new double[2];
        bar.setOnMousePressed(event -> {
            from[0] = wide ? event.getScreenX() : event.getScreenY();
            from[1] = wide ? target.getWidth() : target.getHeight();
        });
        bar.setOnMouseDragged(event -> {
            double moved = (wide ? event.getScreenX() : event.getScreenY()) - from[0];
            double size = Math.max(least, from[1] + moved);
            if (wide) {
                target.setPrefWidth(size);
            } else {
                target.setPrefHeight(size);
            }
            root.requestLayout();
            root.layout();
        });
        return bar;
    }

    /** The words by which a line says to set a value in the Profile window; the jar's refusals reach the window as text (ADR-389 §6). */
    private static final String THE_PROFILE_WINDOW = "Profile window";

    /** Shows Open profile beside the outcome while the child's line or the outcome holds the words, and lays it out only then. */
    private void showTheButtonBesideTheOutcome() {
        boolean names = child.getText().contains(THE_PROFILE_WINDOW) || outcome.getText().contains(THE_PROFILE_WINDOW);
        outcomeOpenProfile.setVisible(names);
        outcomeOpenProfile.setManaged(names);
    }

    /** The Labels section: Save my labels and Auto Label, each with its caption (ADR-413 section 1). */
    private Node labelsPane() {
        // ADR-413 §3's words, each now the caption of the button it explained (ADR-430 §8)
        label.setId("label");
        labelAuto.setId("label-auto");
        StackPane saveLabels = captioned(label, "Reads relevance-labels.yaml in the working directory,"
                + " where each document's relevant is set to true or false, and saves those labels for the next Run."
                + " It reads no document and sets no label itself.");
        StackPane autoLabel = captioned(labelAuto, autoSentence(fields.get("vespera.label.model").text()));
        labelAutoCaption = (Tooltip) autoLabel.getProperties().get(CAPTION_KEY);
        fields.get("vespera.label.model").input.textProperty().addListener(
                (observed, was, now) -> labelAutoCaption.setText(autoSentence(now)));
        VBox pane = new VBox(saveLabels, tight(autoLabel));
        pane.getStyleClass().add("section");
        return pane;
    }

    private String autoSentence(String model) {
        return "The local model" + (model.isBlank() ? "" : ", " + model + ",")
                + " reads the documents, sets their labels and the cut-off, and never replaces a label you set.";
    }

    // ---- the plan and the command lines

    private ControlPanelState.Plan plan() {
        StartingValues.Sources sources = state.sources();
        Map<String, String> passed = new HashMap<>();
        Map<String, String> kept = new HashMap<>();
        for (LaunchField field : fields.values()) {
            String text = field.text();
            if (StartingValues.remembered(text, field.starting)) {
                kept.put(field.property, text);
            }
            boolean always = field.property.equals("vespera.corpus-root") || field.property.equals("vespera.working-dir");
            if (!text.isBlank() && (always || StartingValues.passed(field.property, text, field.starting, sources))) {
                passed.put(field.property, text);
            }
        }
        String seed = seedRow == null || seedRow.value().isBlank() ? state.values().lastSeedFolder()
                : seedRow.value().stripTrailing();
        Map<String, String> passedOptions = options.passed(sources);
        if (!passed.containsKey("vespera.working-dir")) {
            // the field left empty stands for the folder a source names, and for none where none does (ADR-436 §2, §6)
            state.workingDirectoryDefault().ifPresent(named -> passed.put("vespera.working-dir", named.folder()));
        }
        List<String> ticked = publishTo.getChildren().stream().filter(CheckBox.class::isInstance)
                .map(CheckBox.class::cast).filter(CheckBox::isSelected)
                .map(box -> box.getId().substring("publish-to-".length())).toList();
        EarlierDeliverable chosen = earlierDeliverables.getSelectionModel().getSelectedItem();
        boolean byFolder = chosen != null && chosen.invocation().isEmpty();
        return new ControlPanelState.Plan(valuesOf(passed, seed), valuesOf(kept, seed), passedOptions, ticked,
                chosen == null ? "" : chosen.invocation(), byFolder ? chosen.tree() : null);
    }

    /** Draws a box for each destination whose rendering is drawn, Confluence's ticked and the others not, as each is added (ADR-345 §4). */
    private void drawDestinations(List<String> drawn) {
        List<String> shown = publishTo.getChildren().stream().map(Node::getId)
                .map(id -> id.substring("publish-to-".length())).toList();
        if (shown.equals(drawn)) {
            return;
        }
        List<Node> boxes = new ArrayList<>();
        for (String destination : drawn) {
            Node existing = publishTo.getChildren().stream()
                    .filter(each -> ("publish-to-" + destination).equals(each.getId())).findFirst().orElse(null);
            if (existing != null) {
                boxes.add(existing);
                continue;
            }
            CheckBox box = new CheckBox(destination);
            box.setId("publish-to-" + destination);
            box.setSelected(destination.equals("confluence"));
            box.selectedProperty().addListener((observed, was, now) -> showCommandLines());
            boxes.add(box);
        }
        publishTo.getChildren().setAll(boxes);
        checkTheConfluenceBox();
        showCommandLines();
    }

    private Map<ProfileKey, ProfileEdit.Stated> snapshotStated() {
        return statedNow;
    }

    /**
     * Disables and unticks the box of Confluence while the site, the space or the parent is missing or the parent is
     * named twice, with the line saying why beside it; ticks it as it becomes enabled again (ADR-487 §2). Until the
     * first snapshot of the working directory chosen is drawn the box is disabled and not ticked and the line hidden,
     * the values held being the directory's before (ADR-469 §8, ADR-487 §2).
     */
    private void checkTheConfluenceBox() {
        ConfluenceValuesCheck check = ConfluenceValuesCheck.of(statedNow);
        boolean blocked = !statedDrawn || check.boxCannotBeTicked();
        Node box = publishTo.getChildren().stream().filter(each -> "publish-to-confluence".equals(each.getId()))
                .findFirst().orElse(null);
        if (box instanceof CheckBox confluence) {
            confluence.setDisable(blocked);
            if (blocked) {
                confluence.setSelected(false);
            } else if (confluenceBlocked) {
                confluence.setSelected(true);
            }
            confluenceBlocked = blocked;
        } else {
            blocked = false;
            confluenceBlocked = false;
        }
        boolean saysWhy = blocked && statedDrawn;
        confluenceMissing.setText(saysWhy ? check.line() : "");
        confluenceMissing.setVisible(saysWhy);
        confluenceMissing.setManaged(saysWhy);
    }

    private static LaunchValues valuesOf(Map<String, String> by, String lastSeedFolder) {
        return new LaunchValues(by.get("vespera.corpus-root"), by.get("vespera.working-dir"),
                by.get("vespera.deliverable-root"), by.get("vespera.docling.image"), by.get("vespera.docling.base-url"),
                by.get("spring.ai.ollama.base-url"), by.get("vespera.label.model"), lastSeedFolder);
    }

    private void showCommandLines() {
        if (!options.showsCommandLines()) {
            return;
        }
        options.showCommandLines(plan());
    }

    private void begin(ControlPanelState.Start kind, String words) {
        List<String> stored = new ArrayList<>();
        ControlPanelState.Plan plan = plan();
        Optional<String> token = Optional.empty();
        EarlierDeliverable chosen = earlierDeliverables.getSelectionModel().getSelectedItem();
        // never before the first snapshot of the working directory chosen is drawn (ADR-469 §8, ADR-487 §2)
        boolean toConfluence = statedDrawn && plan.destinations().contains("confluence");
        boolean toTheWebsite = plan.destinations().contains("website");
        boolean byFolder = chosen != null && chosen.invocation().isEmpty();
        if (kind == ControlPanelState.Start.PUBLISH && chosen != null && (byFolder || !chosen.latest())
                && (toConfluence || toTheWebsite)) {
            // an earlier deliverable replaces what is published, and is asked once, before the token (ADR-439 §7)
            String where = toConfluence && toTheWebsite ? "Confluence and the website"
                    : toConfluence ? "Confluence" : "the website";
            String sentence = byFolder
                    ? "The deliverable in " + chosen.tree() + ", which no kept report names, is sent as it was drawn,"
                            + " its writing finished or not, and replaces what is published to " + where
                            + "; what it does not hold is taken off there."
                    : "The deliverable of " + chosen.started() + " replaces what is published to " + where
                            + ", and what it does not hold is taken off there.";
            if (!dialogs.confirm("Publish an earlier deliverable", sentence, "Publish", "Cancel")) {
                say(words + " is not started: it was cancelled");
                return;
            }
        }
        if (kind == ControlPanelState.Start.PUBLISH && toConfluence) {
            ConfluenceValuesCheck check = ConfluenceValuesCheck.of(snapshotStated());
            if (check.onlyTheEmailIsMissing()) {
                // the email is asked beside the token and saved as confluenceEmail (ADR-487 §3)
                Optional<Dialogs.EmailAndToken> typed = dialogs.emailAndToken("Publish to Confluence",
                        "profile.yaml names no email for the Confluence account. Type the account's email, which is"
                                + " saved as confluenceEmail in the Profile window, and its API token, which is passed to"
                                + " this publish alone and kept nowhere:")
                        .filter(both -> both.email() != null && !both.email().isBlank() && both.token() != null
                                && !both.token().isBlank());
                if (typed.isEmpty()) {
                    say(words + " is not started: the email and the API token were not both typed");
                    return;
                }
                Optional<Path> folder = workingDirectory();
                Optional<String> refusal = folder.isEmpty() ? Optional.of(words + " is not started: no working directory")
                        : saveTheEmail(folder.get(), typed.get().email().strip());
                loadFiles();
                if (refusal.isPresent()) {
                    say(refusal.get());
                    return;
                }
                token = Optional.of(typed.get().token());
            } else {
                token = dialogs.masked("Publish to Confluence", "The API token of the Confluence account, which is passed"
                        + " to this publish alone and kept nowhere:").filter(typed -> !typed.isBlank());
                if (token.isEmpty()) {
                    say(words + " is not started: no API token was typed");
                    return;
                }
            }
        }
        Optional<String> refusal = state.start(kind, plan, token, stored);
        String started = words + " started" + (stored.isEmpty() ? "" : "; " + String.join("; ", stored));
        if (refusal.isEmpty() && kind == ControlPanelState.Start.RUN) {
            // Run warns, and starts, where its working directory is named for another corpus root (ADR-393 section 3)
            Optional<Path> folder = workingDirectory();
            Optional<Path> root = corpusRoot();
            if (folder.isPresent() && root.isPresent()) {
                started += WorkingDirectoryName.warningToRun(folder.get(), root.get()).map(line -> "\n" + line).orElse("");
            }
        }
        say(refusal.orElse(started));
        sawChild = refusal.isEmpty() || sawChild;
        if (refusal.isEmpty()) {
            startedKind = kind;
            // the boxes may be ticked again while it runs: the destinations it names are those it was started with
            startedDestinations = kind == ControlPanelState.Start.PUBLISH ? List.copyOf(plan.destinations()) : List.of();
        }
        // a start is an act: what the reader read before it is drawn no more (ADR-469 §7)
        acted();
    }

    // ---- the warning of a parent's title naming no page or several (ADR-383)

    /** The exit codes of a publish the control panel started whose parent's title names no page or folder, and several. */
    private static final int NO_PAGE_SO_TITLED = 3;
    private static final int SEVERAL_SO_TITLED = 4;

    private static final String TITLE_LEFT_AS_IT_WAS = "the publish to Confluence sent nothing: confluenceFolderTitle is"
            + " left as profile.yaml states it; name the parent by confluenceFolderTitle or confluenceFolderId in the"
            + " Profile window, and publish again";

    /** Opens the warning for an ending of this window's own Publish child with 3 or 4, once for that ending. */
    private void warnOfTheParentsTitle(Ending ending) {
        if (ending == warnedFor || startedKind != ControlPanelState.Start.PUBLISH
                || ending.howItEnded() != HowItEnded.FAILED_OR_REFUSED
                || (ending.exitCode() != NO_PAGE_SO_TITLED && ending.exitCode() != SEVERAL_SO_TITLED)) {
            return;
        }
        warnedFor = ending;
        Platform.runLater(() -> askForAnotherTitle(ending.exitCode()));
    }

    private void askForAnotherTitle(int exitCode) {
        Optional<Path> folder = workingDirectory();
        if (folder.isEmpty()) {
            return;
        }
        Map<ProfileKey, ProfileEdit.Stated> stated;
        try {
            stated = ProfileRow.statedIn(folder.get());
        } catch (IOException | RuntimeException unreadable) {
            return;
        }
        String title = Optional.ofNullable(stated.get(ProfileKey.CONFLUENCE_FOLDER_TITLE))
                .map(ProfileEdit.Stated::value).orElse("");
        if (title.isBlank()) {
            return;
        }
        String space = Optional.ofNullable(stated.get(ProfileKey.CONFLUENCE_SPACE_KEY))
                .map(ProfileEdit.Stated::value).orElse("");
        String sentence = (exitCode == NO_PAGE_SO_TITLED ? "No page or folder" : "Several pages or folders")
                + " of the space " + space + (exitCode == NO_PAGE_SO_TITLED ? " is" : " are") + " titled " + title
                + ", so the publish to Confluence sent nothing. Enter a different title for the parent the pages are"
                + " published under: it is saved as confluenceFolderTitle in the Profile window, and the publish starts"
                + " again.";
        Optional<String> entered = dialogs.warnAndAsk("The parent's title", sentence, title)
                .map(String::strip).filter(typed -> !typed.isEmpty());
        if (entered.isEmpty()) {
            say(TITLE_LEFT_AS_IT_WAS);
            return;
        }
        Optional<String> refusal = saveTheTitle(folder.get(), entered.get());
        loadFiles();
        if (refusal.isPresent()) {
            say(refusal.get());
            return;
        }
        begin(ControlPanelState.Start.PUBLISH, "Publish");
    }

    /** Saves {@code title} as confluenceFolderTitle as the Profile window saves a key; a title as the file states it is not written. */
    private Optional<String> saveTheTitle(Path folder, String title) {
        return saveTheValue(folder, ProfileKey.CONFLUENCE_FOLDER_TITLE, title);
    }

    /** Saves {@code email} as confluenceEmail the same way (ADR-487 §3). */
    private Optional<String> saveTheEmail(Path folder, String email) {
        return saveTheValue(folder, ProfileKey.CONFLUENCE_EMAIL, email);
    }

    private Optional<String> saveTheValue(Path folder, ProfileKey key, String title) {
        Optional<ProfileEdit.Stated> inFile;
        try {
            inFile = Optional.ofNullable(ProfileRow.statedIn(folder).get(key));
        } catch (IOException | RuntimeException unreadable) {
            return Optional.of(unreadable.getMessage() == null ? ProfileEdit.FILE_NAME + " cannot be read"
                    : unreadable.getMessage());
        }
        Optional<String> provenance = ProfileEdit.provenanceToSave(key, title, inFile);
        if (provenance.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> refused = ProfileEdit.refusalOfSave(key, title,
                provenance.get(), inFile, Optional.empty());
        if (refused.isPresent()) {
            return refused;
        }
        return state.write(folder, ProfileEdit.FILE_NAME, current -> ProfileEdit.rewrite(current,
                key, title, provenance.get()));
    }

    /** Stop is confirmed with the one sentence a stop is confirmed by (ADR-278 §6); the child is stopped only on the answer that goes on. */
    private void stopAfterConfirming() {
        if (dialogs.confirm("Stop the invocation", Child.STOP_CONFIRMATION, "Stop", "Keep it running")) {
            stopTheChild();
        }
    }

    private void stopTheChild() {
        Thread.ofPlatform().daemon().name("the control panel stops its child").start(() -> {
            try {
                state.stop();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            Platform.runLater(() -> {
                say("the invocation was stopped");
                acted();
            });
        });
    }

    /** The warning of the button, and with a child running the sentence that says it is stopped first (ADR-390 §5). */
    private static final String SHUT_DOWN_WARNING = "Shutting down Docker stops Vespera's containers and then the Docker"
            + " engine, even if Vespera did not start it, and with the engine every other container running on it.";

    private void shutDownDockerAfterConfirming() {
        String sentence = SHUT_DOWN_WARNING + (state.childRuns()
                ? " The invocation running now is stopped first. " + Child.STOP_CONFIRMATION : "");
        if (!dialogs.confirm("Shut down Docker", sentence, "Shut down Docker", "Keep Docker running")) {
            return;
        }
        shuttingDown = true;
        showEnablement();
        // ADR-437 §5: emptied once the question is answered to go on, before the thread stops the child
        OutputPanel.Press told = outputPanel.showsAPress();
        Thread.ofPlatform().daemon().name("the control panel shuts Docker down").start(() -> {
            String line;
            try {
                state.stop();
                line = state.shutDownDocker(told).line();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                line = "Docker was not shut down: interrupted.";
            } catch (RuntimeException failed) {
                line = "Docker was not shut down: " + failed;
            }
            String said = line;
            Platform.runLater(() -> {
                say(said);
                outputPanel.endsOnTheLineOfThePress(told, said);
                shuttingDown = false;
                acted();
                clock.now();
            });
        });
    }

    /**
     * Start Docker: on a thread of its own, sees to {@code .wslconfig}, starts the engine and brings the containers on
     * this machine up and waits for them (ADR-430 §5). A line it gives, a refusal's or {@code .wslconfig}'s, is shown;
     * the window checks at once after, and where that check finds Ollama OK and a model KO with
     * {@code vespera.models.pull} ticked, the download panel opens and downloads it.
     */
    private void startDockerAfterPressing() {
        if (starting) {
            return;
        }
        starting = true;
        showEnablement();
        readFieldValues();
        LaunchValues startValues = fieldValues();
        // ADR-437 §4: the output panel is emptied at the press and shows the start's lines
        OutputPanel.Press told = outputPanel.showsAPress();
        Thread.ofPlatform().daemon().name("the control panel starts Docker").start(() -> {
            String line;
            try {
                line = theStartAndWhatItIsAskedAbout(startValues, told);
            } catch (RuntimeException failed) {
                line = "Docker was not started: " + failed;
            }
            String said = line;
            Platform.runLater(() -> {
                if (!said.isEmpty()) {
                    say(said);
                    outputPanel.endsOnTheLineOfThePress(told, said);
                }
                dropTheCardKept();
                starting = false;
                downloadAfterTheStart = true;
                startReturned = System.nanoTime();
                showEnablement();
                clock.now();
            });
        });
    }

    private static final String USE_THE_CPU_IMAGE = "Use the CPU image";
    private static final String INSTALL_THE_TOOLKIT = "Install the toolkit";
    private static final String CANCEL = "Cancel";

    private static final String WHAT_THE_COMMANDS_DO = "They add NVIDIA's package source and its signing key, install the"
            + " NVIDIA Container Toolkit, write its nvidia runtime into /etc/docker/daemon.json and restart Docker."
            + " Restarting Docker stops every container running on it, Vespera's and any other, and only those set to"
            + " restart come back.";

    private static final String WHAT_THE_CPU_IMAGE_COSTS = "Use the CPU image runs the converter on the processor"
            + " instead, and remembers that choice. The CPU image converts documents differently, so it is another"
            + " converter: every stage from extraction on starts new runs, and a document it has not converted before is"
            + " converted again.";

    /**
     * Start Docker's start and, where it is refused because the graphics card cannot be used, the question and what its
     * answer does (ADR-445 §5), on the press's thread. Everything is told through {@code told}, in order.
     *
     * @return the press's line
     */
    private String theStartAndWhatItIsAskedAbout(LaunchValues startValues, java.util.function.Consumer<String> told) {
        DockerControl.Said first = state.startDocker(startValues, told);
        if (first.done()) {
            return first.line();
        }
        Optional<DockerControl.CardRefused> card = state.cardRefused(first.line());
        if (card.isEmpty()) {
            return first.line();
        }
        DockerControl.CardRefused refused = card.get();
        List<String> answers = refused.offersTheToolkit()
                ? List.of(USE_THE_CPU_IMAGE, INSTALL_THE_TOOLKIT, CANCEL)
                : List.of(USE_THE_CPU_IMAGE, CANCEL);
        String sentence = refused.why() + "\n\n"
                + (refused.offersTheToolkit()
                        ? "Install the toolkit runs these commands as root " + refused.where()
                                + (refused.asksForAPassword() ? ", asking for your password for sudo first" : "")
                                + ":\n\n" + String.join("\n", refused.commands()) + "\n\n" + WHAT_THE_COMMANDS_DO + "\n\n"
                        : "")
                + WHAT_THE_CPU_IMAGE_COSTS;
        Optional<String> answer = onTheToolkitThread(() -> dialogs.choose("The graphics card", sentence, answers));
        if (answer.isEmpty()) {
            return first.line();
        }
        if (answer.get().equals(USE_THE_CPU_IMAGE)) {
            onTheToolkitThread(() -> {
                fields.get("vespera.docling.image").input.setText(StartingValues.DOCLING_IMAGE_CPU);
                readFieldValues();
                return null;
            });
            return state.startDocker(fieldValues(), told).line();
        }
        if (!answer.get().equals(INSTALL_THE_TOOLKIT) || !refused.offersTheToolkit()) {
            return first.line();
        }
        char[] password = null;
        if (refused.asksForAPassword()) {
            Optional<char[]> typed = onTheToolkitThread(() -> dialogs.secret("Install the NVIDIA Container Toolkit",
                    "Your password, for sudo. Vespera hands it to sudo for this install alone and keeps it nowhere.",
                    "Install", CANCEL));
            if (typed.isEmpty()) {
                return first.line();
            }
            password = typed.get();
        }
        DockerControl.Said installed;
        try {
            installed = state.installTheNvidiaToolkit(password, told);
        } finally {
            if (password != null) {
                java.util.Arrays.fill(password, '\0');
            }
        }
        if (!installed.done()) {
            return installed.line();
        }
        String again = state.startDocker(startValues, told).line();
        return again.isEmpty() ? installed.line() : again;
    }

    /** Runs {@code asking} on the toolkit's thread and waits for what it gives, as a dialog is opened there (ADR-445 §5). */
    private static <T> T onTheToolkitThread(java.util.function.Supplier<T> asking) {
        if (Platform.isFxApplicationThread()) {
            return asking.get();
        }
        java.util.concurrent.CompletableFuture<T> answered = new java.util.concurrent.CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                answered.complete(asking.get());
            } catch (RuntimeException failed) {
                answered.completeExceptionally(failed);
            }
        });
        return answered.join();
    }

    /** Opens the window's checking: the first check as it opens, nothing started (ADR-430 §1, §4). */
    void checkAsItOpens() {
        clock.start();
    }

    /**
     * Where the operator closes the window and it goes on: on a thread of its own the child, where one runs, is stopped
     * and waited for, then the containers are stopped, and then {@code close} runs on the toolkit's thread. The engine is
     * not stopped; a line the stop gives is logged, the window being gone through the JDK's own logger, which writes to this process's console, as ADR-364 lets no class but the entry point name a stream (ADR-390 §5).
     */
    void stopTheChildAndTheContainersThen(Runnable close) {
        // a download running is cancelled first (ADR-430 §1)
        downloads.cancelWhatRuns();
        Thread.ofPlatform().daemon().name("the control panel closes").start(() -> {
            try {
                state.stop();
                DockerControl.Said stopped = state.stopTheContainers();
                if (!stopped.done() && !stopped.line().isEmpty()) {
                    log.log(System.Logger.Level.WARNING, stopped.line());
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException failed) {
                log.log(System.Logger.Level.WARNING, "the containers were not stopped: " + failed);
            } finally {
                Platform.runLater(close);
            }
        });
    }

    private void say(String line) {
        outcome.setText(line);
    }

    // ---- the check, the buttons it enables and the download panel (ADR-430)

    private static final String CAPTION_KEY = "javafx.scene.control.Tooltip";

    /** Start Docker's caption: what it starts, and when it is off (ADR-430 §8). */
    private static final String START_DOCKERS_CAPTION = "Starts Docker and the containers on this machine and waits for"
            + " them, then downloads a model Ollama lacks where vespera.models.pull is on. Off while they all show OK,"
            + " while Docker starts or shuts down or a model downloads, while an invocation runs, and where Docling"
            + " and Ollama are both on another machine.";

    /**
     * {@code control} standing alone on a wrapper, {@code <id>-captioned}, which carries {@code words} as its caption: a
     * disabled control shows no caption, and the wrapper is never disabled (ADR-430 §8).
     */
    private StackPane captioned(Button control, String words) {
        StackPane wrapper = new StackPane(control);
        // hugs its control, at its top left corner, so the control stands where it did before it had a wrapper (§12)
        wrapper.setAlignment(Pos.TOP_LEFT);
        wrapper.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        wrapper.setId(control.getId() + "-captioned");
        // ADR-462 §1: the button carries the wrapper's tooltip itself, as it opens over an enabled control only there
        Captions.onEveryControlUnder(wrapper, Captions.on(wrapper, words));
        return wrapper;
    }

    /** One download, bounded by {@code vespera.models.pull-stalled-at-most} as Command options holds it as the download begins (ADR-430 §7). */
    private DockerControl.Download downloadModel(String model, java.util.function.Consumer<DockerControl.Downloaded> told) {
        return state.downloadModel(fieldValues(), model, options.stalledAtMost(), told);
    }

    /** Takes the models in force the reader read: the working directory's {@code profile.yaml}'s, else the sources' (ADR-430 §3). */
    private void showModelsInForce(DockerControl.Models read) {
        if (!read.equals(modelsInForce)) {
            modelsInForce = read;
            if (checkList != null) {
                checkList.show(lastCheck, lastCheck == null ? read : checkedModels);
            }
        }
    }

    /** One check, on the clock's thread; its answer is drawn on the toolkit's (ADR-430 §4). */
    private void checkTheServices() {
        long began = System.nanoTime();
        DockerControl.Models asked = modelsInForce;
        LaunchValues askedValues = fieldValues();
        DockerCheck found;
        try {
            found = state.checkDocker(askedValues, asked);
        } catch (RuntimeException failed) {
            log.log(System.Logger.Level.WARNING, "the check of Docker failed: " + failed);
            return;
        }
        Platform.runLater(() -> showTheCheck(found, asked, began, askedValues));
    }

    /** Drops the answer kept of the card, so that the next check that finds the daemon answering asks again (ADR-445 §5). */
    private void dropTheCardKept() {
        cardKept = null;
        cardDrops++;
    }

    /**
     * Asks the card once, off the toolkit's thread, where this check found the daemon answering, {@code askedValues} name
     * the GPU image and no answer is kept or being asked; drops the answer where the daemon does not answer (ADR-445 §5).
     */
    private void askTheCardOnce(DockerCheck found, LaunchValues askedValues) {
        if (found.daemon() != DockerCheck.Mark.OK) {
            // also an answer still being asked, which the drop counter keeps from being kept when it returns
            dropTheCardKept();
            return;
        }
        if (cardKept != null || cardAsking
                || !askedValues.doclingImage().strip().equals(StartingValues.DOCLING_IMAGE_GPU)) {
            return;
        }
        cardAsking = true;
        long dropsThen = cardDrops;
        Thread.ofPlatform().daemon().name("the control panel asks for the graphics card").start(() -> {
            DockerControl.CardCheck answer;
            try {
                answer = state.graphicsCard(askedValues);
            } catch (RuntimeException failed) {
                answer = new DockerControl.CardCheck(Optional.empty(), List.of());
            }
            DockerControl.CardCheck asked = answer;
            Platform.runLater(() -> {
                cardAsking = false;
                if (cardDrops == dropsThen) {
                    cardKept = asked;
                }
            });
        });
    }

    private void showTheCheck(DockerCheck found, DockerControl.Models asked, long began, LaunchValues askedValues) {
        askTheCardOnce(found, askedValues);
        lastCheck = found;
        state.keepCheck(found);
        profile.offerModels(found.ollamaModels());
        wanted.offerModels(found.ollamaModels());
        checkedModels = asked;
        checkList.show(found, asked);
        showEnablement();
        if (downloadAfterTheStart && began - startReturned > 0) {
            downloadAfterTheStart = false;
            if (options.modelsPull() && found.ollama().mark() == DockerCheck.Mark.OK) {
                downloadTheMissingModels();
            }
        }
    }

    /** The check at once, as a download stops (ADR-430 §4). */
    private void checkAtOnce() {
        clock.now();
    }

    private DockerCheck.Mark markOfRow(String row) {
        return switch (row) {
            case "embedding-model" -> lastCheck.embeddingModel();
            case "generative-model" -> lastCheck.generativeModel();
            default -> DockerCheck.Mark.NOT_ASKED;
        };
    }

    /** A click on a model's KO downloads each model the check found missing, one at a time; on a download shown again, brings its panel back. */
    private void markClicked(String row) {
        if (!row.endsWith("-model") || lastCheck == null) {
            return;
        }
        if (downloads.hasWork()) {
            downloads.reopen();
            return;
        }
        if (lastCheck.ollama().mark() == DockerCheck.Mark.OK && markOfRow(row) == DockerCheck.Mark.KO) {
            downloadTheMissingModels();
        }
    }

    private void progressClicked(String row) {
        downloads.reopen();
    }

    private void downloadTheMissingModels() {
        if (lastCheck == null || downloads.running()) {
            return;
        }
        List<DownloadPanel.Wanted> wanted = new ArrayList<>();
        if (lastCheck.embeddingModel() == DockerCheck.Mark.KO) {
            wanted.add(new DownloadPanel.Wanted("embedding-model", "Embedding model", checkedModels.embedding()));
        }
        if (lastCheck.generativeModel() == DockerCheck.Mark.KO) {
            wanted.add(new DownloadPanel.Wanted("generative-model", "Generative model", checkedModels.generative()));
        }
        if (!wanted.isEmpty()) {
            downloads.begin(wanted);
        }
    }

    /**
     * Enables Run, Auto Label and Start Docker from what the last check found and what runs (ADR-430 §5, §6), and words
     * Run's caption with what holds it: the first in the order of ADR-430 §8's table. Shut down Docker is off while its
     * shut-down runs and while the last check found the daemon KO (ADR-452 §1).
     */
    private void showEnablement() {
        boolean runs = runsNow;
        boolean busy = runs || holdersNow.any();
        boolean downloading = downloads.running();
        boolean dockerBusy = starting || shuttingDown || downloading;
        DockerCheck check = lastCheck;
        boolean pull = options.modelsPull();
        String held = whatHoldsRun(runs, check, pull, downloading);
        run.setDisable(!held.isEmpty());
        runCaption.setText(held.isEmpty() ? "Starts vespera run." : held);
        boolean generativeMissing = check != null && check.generativeModel() == DockerCheck.Mark.KO && !pull;
        labelAuto.setDisable(busy || dockerBusy || check == null || check.ollama().mark() != DockerCheck.Mark.OK
                || generativeMissing);
        label.setDisable(busy);
        publish.setDisable(busy);
        stop.setDisable(!runs);
        shutDownDocker.setDisable(shuttingDown || check != null && check.daemon() == DockerCheck.Mark.KO);
        startDocker.setDisable(dockerBusy || runs || startIsOff(check));
    }

    /** Whether the check leaves Start Docker nothing to do: nothing checked yet, no container on this machine, or all of it answering. */
    private static boolean startIsOff(DockerCheck check) {
        if (check == null) {
            return true;
        }
        boolean doclingHere = check.docling().where() == DockerCheck.Where.THIS_MACHINE;
        boolean ollamaHere = check.ollama().where() == DockerCheck.Where.THIS_MACHINE;
        if (!doclingHere && !ollamaHere) {
            return true;
        }
        return check.daemon() != DockerCheck.Mark.KO
                && (!doclingHere || check.docling().mark() == DockerCheck.Mark.OK)
                && (!ollamaHere || check.ollama().mark() == DockerCheck.Mark.OK);
    }

    /** The caption of a Run that is off, or empty where it is on: the first of what holds it, in the order of ADR-430 §8. */
    private String whatHoldsRun(boolean runs, DockerCheck check, boolean pull, boolean downloading) {
        if (runs) {
            return "Off while an invocation runs.";
        }
        if (holdersNow.any()) {
            return "Off while another invocation holds the working directory or the corpus root.";
        }
        if (downloading) {
            return "Off until the model downloads finish.";
        }
        if (starting) {
            return "Off while Docker and the containers start.";
        }
        if (shuttingDown) {
            return "Off while Docker shuts down.";
        }
        if (check == null) {
            return "Off until Docling and Ollama have been checked.";
        }
        List<String> notOk = new ArrayList<>();
        if (check.daemon() == DockerCheck.Mark.KO) {
            notOk.add("Docker daemon");
        }
        if (check.docling().mark() != DockerCheck.Mark.OK) {
            notOk.add("Docling");
        }
        if (check.ollama().mark() != DockerCheck.Mark.OK) {
            notOk.add("Ollama");
        }
        if (!notOk.isEmpty()) {
            String names = notOk.size() == 1 ? notOk.getFirst()
                    : String.join(", ", notOk.subList(0, notOk.size() - 1)) + " and " + notOk.getLast();
            return "Off until " + names + (notOk.size() == 1 ? " shows" : " show") + " OK.";
        }
        if (!pull && (check.embeddingModel() == DockerCheck.Mark.KO || check.generativeModel() == DockerCheck.Mark.KO)) {
            return "Off until the models are downloaded: vespera.models.pull is off, so a run would not download them.";
        }
        return "";
    }

    // ---- the sidebar

    private Node sidebarPane() {
        sidebar.setId("sidebar");
        openProfile.setId("open-profile");
        openProfile.setOnAction(event -> profileWindow.open());
        VBox profilePane = new VBox(openProfile);
        profilePane.getStyleClass().add("section");
        section("profile", "Profile", profilePane);
        section("folders", "Folders", foldersPane());
        section("services", "Services", servicesPane());
        section("seed-folder", "Seed folder", seedPane());
        section("topics", "Topics", topics.pane());
        section("labels", "Labels", labelsPane());
        section("code-sets", "Code sets", codeSets.pane());
        section("outputs", "Outputs", outputs.pane());
        section("command-options", "Command options", options.pane());
        section("reports", "Reports", reports.pane());
        Button openArchitecture = new Button("Open the architecture");
        openArchitecture.setId("open-architecture");
        openArchitecture.setOnAction(event -> architectureWindow.open());
        VBox architecturePane = new VBox(openArchitecture);
        architecturePane.getStyleClass().add("section");
        section("architecture", "Architecture", architecturePane);
        sidebar.setExpandedPane(sections.get("folders"));
        ScrollPane scroll = new ScrollPane(sidebar);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("sidebar");
        scroll.setPrefWidth(SIDEBAR_WIDTH);
        HBox sidebarAndGrip = new HBox(scroll, grip("sidebar-grip", scroll, true, LEAST_SIDEBAR_WIDTH));
        return sidebarAndGrip;
    }

    private void section(String id, String title, Node content) {
        TitledPane pane = new TitledPane(title, content);
        pane.setId(id);
        pane.setUserData(title);
        sections.put(id, pane);
        sidebar.getPanes().add(pane);
    }

    /** The fields whose text is what the reader reads the folders by (ADR-469 §3). */
    private static final List<String> FOLDER_PROPERTIES = List.of("vespera.corpus-root", "vespera.working-dir",
            "vespera.deliverable-root");

    private static final List<String> SERVICES_PROPERTIES = List.of("vespera.docling.base-url",
            "spring.ai.ollama.base-url", "vespera.docling.image");

    /**
     * Reads the Services fields, on the toolkit's thread: Docling's and Ollama's addresses and the converter's image as
     * the fields hold them, blank staying blank for the control to read from the sources; the other values are those held.
     */
    private void readFieldValues() {
        LaunchValues held = state.values();
        LaunchField docling = fields.get("vespera.docling.base-url");
        LaunchField ollama = fields.get("spring.ai.ollama.base-url");
        LaunchField image = fields.get("vespera.docling.image");
        fieldValues = new LaunchValues(held.corpusRoot(), held.workingDirectory(), held.deliverableRoot(),
                image == null ? held.doclingImage() : image.text(),
                docling == null ? held.doclingBaseUrl() : docling.text(),
                ollama == null ? held.ollamaBaseUrl() : ollama.text(), held.labelModel(), held.lastSeedFolder());
    }

    private LaunchValues fieldValues() {
        LaunchValues read = fieldValues;
        return read == null ? state.values() : read;
    }

    private LaunchField launchField(String property, boolean folder, boolean createdByTheJar) {
        LaunchField field = new LaunchField(state, property, folder, createdByTheJar, () -> {
            showCommandLines();
            showBadges();
            if (SERVICES_PROPERTIES.contains(property)) {
                readFieldValues();
                clock.now();
            }
            if (FOLDER_PROPERTIES.contains(property)) {
                // the corpus root's, the working directory's and the deliverable root's fields are what a look is asked (ADR-469 §3, §7)
                acted();
            }
        });
        fields.put(property, field);
        return field;
    }

    private Node fieldBox(LaunchField field, String name, boolean browse) {
        return fieldBox(field, name, browse, new Node[0]);
    }

    private VBox fieldBox(LaunchField field, String name, boolean browse, Node... beneath) {
        SelectableText.Line heading = SelectableText.line(name);
        heading.getStyleClass().add("field-name");
        HBox line = row(field.input);
        HBox.setHgrow(field.input, Priority.ALWAYS);
        if (browse) {
            Button button = new Button("Browse");
            button.setId(field.property + ".browse");
            button.setOnAction(event -> dialogs.folder("Choose " + name.toLowerCase(java.util.Locale.ROOT),
                    field.input.getText()).ifPresent(chosen -> field.input.setText(chosen.toString())));
            line.getChildren().add(button);
        }
        VBox box = tight(heading, line, field.status, field.startingLine);
        box.getChildren().addAll(beneath);
        box.setId("field-" + field.property);
        // the field's one-line hint is its box's caption, no line beneath it (ADR-430 §8)
        Captions.onEveryControlUnder(box, Captions.on(box, LaunchValues.hintOf(field.property)));
        box.getStyleClass().add("field");
        return box;
    }

    private Node foldersPane() {
        LaunchField corpus = launchField("vespera.corpus-root", true, false);
        LaunchField working = launchField("vespera.working-dir", true, true);
        LaunchField deliverable = launchField("vespera.deliverable-root", true, true);
        deliverable.input.textProperty().addListener((observed, was, now) -> {
            if (earlierRead != null) {
                readEarlierDeliverables();
            }
        });
        corpus.input.textProperty().addListener((observed, was, now) -> {
            where();
        });
        working.input.textProperty().addListener((observed, was, now) -> {
            where();
            analysisReportsWindow.close();
            // the rows drawn for another working directory start as they first do (ADR-377 section 3)
            List.of(profileOpen, seedOpen, wantedOpen).forEach(ProfileRow.OpenKeys::forget);
            // a field that names the folder the form was loaded from another way is no choice of another one (ADR-469 §8)
            boolean namesTheFormsFolder = sameFolder(profile.loadedFrom(), workingDirectory());
            settleTheEditBeforeLoading();
            if (!namesTheFormsFolder) {
                // counted however the choice ends, so that one returning to the folder last read is still a choice (ADR-469 §3)
                choices++;
            }
            // the reader reads the new directory's files, its next invocation, effective values, charts and ending (ADR-469 §10)
            loadFiles();
            if (!namesTheFormsFolder) {
                clearTheWorkingDirectorysPanes();
            }
        });
        VBox pane = new VBox(fieldBox(corpus, "Corpus root", true), workingDirectoryBox(working),
                fieldBox(deliverable, "Output folder", true), inclusions.content());
        pane.getStyleClass().add("section");
        return pane;
    }

    // ---- the list of working directories (ADR-393 §4 to §6)

    /**
     * The list in the place of the working directory's field: the field stays, hidden, as the launch value
     * {@code vespera.working-dir} the row chosen is; the sources' folder, the first row where a source names one, chosen is the value left empty.
     */
    private Node workingDirectoryBox(LaunchField working) {
        SelectableText.Line heading = SelectableText.line("Working directory");
        heading.getStyleClass().add("field-name");
        working.input.setVisible(false);
        working.input.setManaged(false);
        workingDirectoryList.setId("working-directories");
        workingDirectoryList.setPrefHeight(160);
        Label none = new Label("No working directory yet. Choose a folder with Browse, or name a new one with New\u2026.");
        none.setId("working-directories-empty");
        none.setWrapText(true);
        workingDirectoryList.setPlaceholder(none);
        workingDirectoryList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Path folder, boolean empty) {
                super.updateItem(folder, empty);
                setText(empty || folder == null ? null : wordsOfRow(folder));
            }
        });
        workingDirectoryNew.setId("working-directory-new");
        workingDirectoryBrowse.setId("working-directory-browse");
        workingDirectoryRemove.setId("working-directory-remove");
        List<Path> rows = state.workingDirectories().rows();
        state.besideTheJarLines().forEach(line -> log.log(System.Logger.Level.WARNING, line));
        state.workingDirectoryLines().forEach(line -> log.log(System.Logger.Level.WARNING, line));
        state.sendWorkingDirectoryLinesTo(line -> log.log(System.Logger.Level.WARNING, line));
        workingDirectoryList.setItems(FXCollections.observableArrayList(rows));
        selectTheRowOf(working.text());
        workingDirectoryList.getSelectionModel().selectedItemProperty().addListener((observed, was, now) -> {
            if (now != null && !choosing) {
                choosing = true;
                try {
                    working.input.setText(state.workingDirectories().isTheDefault(now) ? "" : now.toString());
                } finally {
                    choosing = false;
                }
                showTheListsButtons();
            }
        });
        working.input.textProperty().addListener((observed, was, now) -> {
            if (!choosing) {
                selectTheRowOf(now.strip());
            }
        });
        workingDirectoryNew.setOnAction(event -> addANewWorkingDirectory());
        workingDirectoryBrowse.setOnAction(event -> browseForTheWorkingDirectory());
        workingDirectoryRemove.setOnAction(event -> {
            Path chosen = workingDirectoryList.getSelectionModel().getSelectedItem();
            if (chosen != null && !state.childRuns()) {
                state.workingDirectories().remove(chosen);
                rowsRead.remove(chosen);
                // the sources' row is chosen where there is one, and none otherwise (ADR-436 §3)
                drawTheRows(state.workingDirectories().theDefault());
            }
        });
        showTheListsButtons();
        HBox buttons = row(workingDirectoryNew, workingDirectoryBrowse, workingDirectoryRemove);
        VBox box = tight(heading, working.input, workingDirectoryList, buttons, earlierDeliverablesBox(),
                working.status, working.startingLine);
        box.setId("field-" + working.property);
        Captions.onEveryControlUnder(box, Captions.on(box, LaunchValues.hintOf(working.property)));
        box.getStyleClass().add("field");
        return box;
    }

    // ---- the earlier deliverables of the working directory chosen (ADR-439 §6, §7)

    /** The list, headed {@code earlier-deliverables-heading}, its placeholder and the button that clears the choice. */
    private Node earlierDeliverablesBox() {
        SelectableText.Line heading = SelectableText.line("Earlier deliverables");
        heading.setId("earlier-deliverables-heading");
        heading.getStyleClass().add("field-name");
        earlierDeliverables.setId("earlier-deliverables");
        earlierDeliverables.setPrefHeight(100);
        Label none = new Label("No earlier deliverable of this working directory still stands.");
        none.setId("earlier-deliverables-empty");
        none.setWrapText(true);
        earlierDeliverables.setPlaceholder(none);
        earlierDeliverables.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(EarlierDeliverable row, boolean empty) {
                super.updateItem(row, empty);
                setText(empty || row == null ? null : row.words());
            }
        });
        earlierDeliverables.getSelectionModel().selectedItemProperty().addListener((observed, was, now) -> {
            if (!readingEarlier) {
                drawDestinations(offeredDestinations());
                showCommandLines();
            }
        });
        earlierDeliverablesClear.setId("earlier-deliverables-clear");
        earlierDeliverablesClear.setOnAction(event -> earlierDeliverables.getSelectionModel().clearSelection());
        VBox box = tight(heading, earlierDeliverables, row(earlierDeliverablesClear));
        box.setId("earlier-deliverables-box");
        return box;
    }

    /**
     * Reads the list again for the working directory chosen, nothing chosen as it is read (ADR-439 §6, §7). The copies
     * in {@code logs}, which nothing removes, are read on a thread of their own, each once, and the rows put in place on
     * the toolkit's thread; a reading begun before a later one is dropped.
     */
    private void readEarlierDeliverables() {
        Optional<Path> folder = workingDirectory();
        String root = fields.get("vespera.deliverable-root").text();
        earlierRead = folder;
        earlierReadRoot = root;
        long reading = ++earlierReading;
        // emptied at once, so that no row of the folder read before stays chosen while this reading is out
        readingEarlier = true;
        try {
            earlierDeliverables.getSelectionModel().clearSelection();
            earlierDeliverables.getItems().clear();
            keepsARun = false;
        } finally {
            readingEarlier = false;
        }
        Thread.ofPlatform().daemon().name("the control panel reads the earlier deliverables").start(() -> {
            EarlierDeliverable.Listing listing = folder
                    .map(each -> EarlierDeliverable.read(each, root, ZoneId.systemDefault()))
                    .orElse(EarlierDeliverable.Listing.NONE);
            Platform.runLater(() -> showEarlierDeliverables(reading, listing));
        });
    }

    /** Puts a reading's rows in place, nothing chosen, where no later reading has begun since. */
    private void showEarlierDeliverables(long reading, EarlierDeliverable.Listing listing) {
        if (reading != earlierReading) {
            return;
        }
        readingEarlier = true;
        try {
            earlierDeliverables.getSelectionModel().clearSelection();
            earlierDeliverables.getItems().setAll(listing.rows());
            keepsARun = listing.keepsARun();
        } finally {
            readingEarlier = false;
        }
        drawDestinations(offeredDestinations());
        showCommandLines();
    }

    /**
     * What Publish's boxes offer (ADR-439 §7): the chosen row's destinations, or the latest row's, none where no row is
     * latest; as ADR-345 §4 has it only where no copy of a {@code vespera run}'s report is kept.
     */
    private List<String> offeredDestinations() {
        EarlierDeliverable chosen = earlierDeliverables.getSelectionModel().getSelectedItem();
        if (chosen != null) {
            return chosen.destinations();
        }
        if (!keepsARun) {
            return renderingsNow;
        }
        return earlierDeliverables.getItems().stream().filter(EarlierDeliverable::latest).findFirst()
                .map(EarlierDeliverable::destinations).orElse(List.of());
    }

    /** What a row says, on one line: its name and the parts of ADR-393 §5. */
    private String wordsOfRow(Path folder) {
        WorkingDirectoryRow row = rowsRead.get(folder);
        if (row == null) {
            // not read yet: the folder's name alone, until the reader reads its row (ADR-471 §1)
            String name = folder.getFileName() == null ? folder.toString() : folder.getFileName().toString();
            return state.workingDirectories().isTheDefault(folder) ? name + " (from " + sourceWords() + ")" : name;
        }
        return (state.workingDirectories().isTheDefault(folder) ? row.name() + " (from " + sourceWords() + ")" : row.name())
                + " \u2014 corpus root: " + row.corpusRoot() + "; last invocation: " + row.lastInvocation()
                + "; reached: " + row.legReached() + "; next: " + row.next();
    }

    /** Which source named the sources' folder, in the words of ADR-436 §3's table. */
    private String sourceWords() {
        return state.workingDirectoryDefault().map(named -> switch (named.source()) {
            case WorkingDirectoryDefault.SYSTEM_PROPERTY -> "the system property " + named.name();
            case WorkingDirectoryDefault.ENVIRONMENT -> "the environment variable " + named.name();
            default -> named.name() + " beside the jar";
        }).orElse("");
    }

    /**
     * Browse, and Choose a folder\u2026 of the ending panel, open the system's folder dialog; the folder chosen is added as
     * the first row after the sources', chosen, and the list's file is written at once (ADR-436 §5). Vespera makes no
     * folder for it.
     */
    private void browseForTheWorkingDirectory() {
        if (state.childRuns()) {
            return;
        }
        dialogs.folder("Choose the working directory", workingDirectory().map(Path::toString).orElse(""))
                .ifPresent(chosen -> {
                    Path folder = chosen.toAbsolutePath().normalize();
                    state.workingDirectories().add(folder, false);
                    state.workingDirectories().keep();
                    drawTheRows(Optional.of(folder));
                });
    }

    /** Puts in place every row the reader read again, as the window's child ends (ADR-393 §5). */
    private void showTheRowsRead(Map<Path, WorkingDirectoryRow> read) {
        rowsRead.clear();
        rowsRead.putAll(read);
        workingDirectoryList.refresh();
    }

    /** Draws the rows as the state lists them, and chooses {@code chosen} where given, else the row chosen already. */
    private void drawTheRows(Optional<Path> chosen) {
        Path was = workingDirectoryList.getSelectionModel().getSelectedItem();
        List<Path> rows = state.workingDirectories().rows();
        choosing = true;
        try {
            workingDirectoryList.getItems().setAll(rows);
        } finally {
            choosing = false;
        }
        Path toChoose = chosen.orElse(was);
        Path target = rows.stream()
                .filter(each -> toChoose != null && ControlPanelState.namesTheSameFolder(each.toString(), toChoose.toString()))
                .findFirst().orElse(null);
        choosing = true;
        try {
            workingDirectoryList.getSelectionModel().clearSelection();
        } finally {
            choosing = false;
        }
        if (target != null) {
            workingDirectoryList.getSelectionModel().select(target);
        } else {
            // no row is chosen: the launch value is empty and the working directory none (ADR-436 §3)
            choosing = true;
            try {
                fields.get("vespera.working-dir").input.setText("");
            } finally {
                choosing = false;
            }
            showTheListsButtons();
        }
    }

    /** Chooses the row {@code text}, the launch value, names, adding one (not written) where it names a folder not listed. */
    private void selectTheRowOf(String text) {
        Optional<Path> named = text.isBlank() ? Optional.empty() : ControlPanelState.pathOf(text);
        List<Path> rows = state.workingDirectories().rows();
        Path row = named.flatMap(folder -> rows.stream()
                .filter(each -> ControlPanelState.namesTheSameFolder(each.toString(), folder.toString())).findFirst())
                .orElse(named.isEmpty() ? state.workingDirectories().theDefault().orElse(null) : null);
        boolean was = choosing;
        choosing = true;
        try {
            if (row == null && named.isPresent()) {
                Path folder = named.get().toAbsolutePath().normalize();
                state.workingDirectories().add(folder, false);
                workingDirectoryList.getItems().setAll(state.workingDirectories().rows());
                row = folder;
            }
            Path toSelect = row;
            if (toSelect == null) {
                workingDirectoryList.getSelectionModel().clearSelection();
            } else {
                workingDirectoryList.getSelectionModel().select(workingDirectoryList.getItems().stream()
                        .filter(each -> ControlPanelState.namesTheSameFolder(each.toString(), toSelect.toString()))
                        .findFirst().orElse(null));
            }
        } finally {
            choosing = was;
        }
        showTheListsButtons();
    }

    /** New\u2026 proposes ADR-393 \u00a72's name and adds the folder as a row, chosen; nothing makes the folder but a Save of the profile. */
    private void addANewWorkingDirectory() {
        if (state.childRuns()) {
            return;
        }
        // with no row chosen the folder is proposed under the user's home folder (ADR-436 §5)
        Path parent = workingDirectory().map(chosen -> chosen.toAbsolutePath().getParent() == null
                ? chosen.toAbsolutePath() : chosen.toAbsolutePath().getParent())
                .orElseGet(() -> Path.of(System.getProperty("user.home")).toAbsolutePath());
        Path proposed = WorkingDirectoryName.proposed(parent, corpusRoot(), Instant.now(), ZoneId.systemDefault());
        dialogs.newWorkingDirectory(proposed).ifPresent(folder -> {
            state.workingDirectories().add(folder, true);
            drawTheRows(Optional.of(folder));
            say("The working directory " + folder + " is to be created by the first Save of the profile");
        });
    }

    /** The list cannot be changed while the window's own child runs, as Run cannot be pressed (ADR-393 \u00a74). */
    private void showTheListsButtons() {
        showTheListsButtons(state.childRuns());
    }

    /**
     * The tick's own answer is passed in, so the list and Run never disagree on whether the window's child runs
     * (ADR-393 §4).
     */
    private void showTheListsButtons(boolean runs) {
        Path chosen = workingDirectoryList.getSelectionModel().getSelectedItem();
        workingDirectoryList.setDisable(runs);
        workingDirectoryNew.setDisable(runs);
        workingDirectoryBrowse.setDisable(runs);
        workingDirectoryRemove.setDisable(runs || chosen == null || isTheDefault(chosen));
    }

    /** Whether {@code folder} is the sources' folder, compared as text, as {@link #sameFolder} compares (ADR-469 §9). */
    private boolean isTheDefault(Path folder) {
        return sameFolder(state.workingDirectories().theDefault(), Optional.of(folder));
    }

    private void where() {
        String corpusLine = "Corpus root: " + shown(fields.get("vespera.corpus-root"));
        String workingLine = "Working directory: " + shown(fields.get("vespera.working-dir"));
        whereCorpusRoot.setText(corpusLine);
        whereWorkingDirectory.setText(workingLine);
        // the caption is the line whole, set whether or not the line is cut (ADR-483 §5)
        whereCorpusRootCaption.setText(corpusLine);
        whereWorkingDirectoryCaption.setText(workingLine);
    }

    private static String shown(LaunchField field) {
        return field.text().isEmpty() ? "not chosen" : field.text();
    }

    private Node servicesPane() {
        LaunchField image = launchField("vespera.docling.image", false, false);
        LaunchField converter = launchField("vespera.docling.base-url", false, false);
        LaunchField ollama = launchField("spring.ai.ollama.base-url", false, false);
        LaunchField model = launchField("vespera.label.model", false, false);
        ToggleGroup group = new ToggleGroup();
        RadioButton gpu = new RadioButton("GPU: an NVIDIA graphics card, with NVIDIA's toolkit in Docker. Much faster.");
        RadioButton cpu = new RadioButton("CPU: any machine, AMD and Intel cards included. Slower.");
        RadioButton other = new RadioButton("Another image");
        gpu.setId("image-gpu");
        cpu.setId("image-cpu");
        other.setId("image-other");
        for (RadioButton radio : List.of(gpu, cpu, other)) {
            radio.setToggleGroup(group);
        }
        SelectableText.Line gpuName = SelectableText.line(StartingValues.DOCLING_IMAGE_GPU);
        SelectableText.Line cpuName = SelectableText.line(StartingValues.DOCLING_IMAGE_CPU);
        gpuName.getStyleClass().add("small");
        cpuName.getStyleClass().add("small");
        other.setVisible(false);
        other.setManaged(false);
        Runnable follow = () -> {
            String text = image.text();
            boolean isGpu = text.equals(StartingValues.DOCLING_IMAGE_GPU);
            boolean isCpu = text.equals(StartingValues.DOCLING_IMAGE_CPU);
            other.setVisible(!isGpu && !isCpu && !text.isEmpty());
            other.setManaged(other.isVisible());
            group.selectToggle(isGpu ? gpu : isCpu ? cpu : other.isVisible() ? other : null);
        };
        image.input.textProperty().addListener((observed, was, now) -> follow.run());
        gpu.setOnAction(event -> image.input.setText(StartingValues.DOCLING_IMAGE_GPU));
        cpu.setOnAction(event -> image.input.setText(StartingValues.DOCLING_IMAGE_CPU));
        follow.run();
        VBox images = tight(gpu, gpuName, cpu, cpuName, other);
        images.setId("docling-images");
        Captions.onEveryControlUnder(images, Captions.on(images, LaunchValues.hintOf(image.property)));
        VBox pane = new VBox(SelectableText.line("Converter's image"), images, image.input, image.startingLine,
                fieldBox(converter, "Converter's address", false), fieldBox(ollama, "Ollama's address", false),
                labelModelBox(model), namingModelPart());
        pane.getStyleClass().add("section");
        return pane;
    }

    /** The label model's field box, with the line saying the model in use beneath it while the field stands blank. */
    private Node labelModelBox(LaunchField model) {
        labelModel.setId("in-use-vespera.label.model");
        showLabelModelLine(model.text());
        model.input.textProperty().addListener((observed, was, now) -> showLabelModelLine(now));
        // the line in use is added before the box's caption is set on the controls under it (ADR-462 §2, §4)
        return fieldBox(model, "Label model", false, labelModel);
    }

    /**
     * The heading <i>Naming model</i> and one line saying the model the working directory's file names and where it
     * came from. It is no field: the naming model enters the arrangement run's identity, so it is no launch value
     * (ADR-407 section 10).
     */
    private Node namingModelPart() {
        namingModel.setId("in-use-vespera.naming.model");
        SelectableText.Line heading = SelectableText.line("Naming model");
        heading.getStyleClass().add("field-name");
        VBox part = tight(heading, namingModel);
        part.getStyleClass().add("field");
        return part;
    }

    /** Says the naming model and the label model the working directory's file {@code effective} names, and the presets in use. */
    private void showModelsInUse(Optional<EffectiveValues> effective) {
        namingModel.setText(modelInUse(effective, "vespera.naming.model"));
        labelModel.setText(modelInUse(effective, "vespera.label.model"));
        options.showPresets(effective);
    }

    /** What the working directory's file says of the model {@code key} names, or that the jar has not said yet. */
    private static String modelInUse(Optional<EffectiveValues> effective, String key) {
        return effective.flatMap(values -> values.named(key))
                .map(ProfileRow::modelInUseOf)
                .orElse(ProfileRow.NOT_SAID_YET);
    }

    /** The label model's line is shown only while its field stands blank (ADR-334 section 2). */
    private void showLabelModelLine(String typed) {
        labelModel.setVisible(typed.isBlank());
        labelModel.setManaged(typed.isBlank());
    }

    private Node seedPane() {
        seedRow = new ProfileRow(ProfileKey.SEED_FOLDER, "seed-", List.of(), Optional.empty(), dialogs, null,
                this::openReport, folders.writtenReports(), seedOpen, new ProfileRow.TitleColumn());
        Button save = new Button("Save");
        save.setId("seed-folder-save");
        seedOutcome.setId("seed-folder-outcome");
        save.setOnAction(event -> {
            ProfileRow.Saved saved = ProfileRow.save(state, workingDirectory(), List.of(seedRow));
            seedOutcome.setText(saved.line());
            loadFiles();
            showBadges();
        });
        VBox pane = new VBox(seedRow.node(), save, seedOutcome);
        pane.getStyleClass().add("section");
        return pane;
    }

    /** The folders a code set outside the corpus root must stay apart from, as the window names them now. */
    private List<CodeSetFolderChecks.Apart> foldersToKeepApart() {
        return List.of(
                new CodeSetFolderChecks.Apart("corpus root", fields.get("vespera.corpus-root").text()),
                new CodeSetFolderChecks.Apart("working directory", fields.get("vespera.working-dir").text()),
                new CodeSetFolderChecks.Apart("seed folder", seedRow == null ? "" : seedRow.value()),
                new CodeSetFolderChecks.Apart("output folder", fields.get("vespera.deliverable-root").text()));
    }

    /** Takes the operator to where {@code chosen}, a key the Profile window does not edit, is edited. */
    private void pointTo(ProfileKey chosen) {
        sidebar.setExpandedPane(sections.get(switch (chosen) {
            case FOLDERS_NOT_WALKED -> "folders";
            case SEED_FOLDER -> "seed-folder";
            case TOPICS -> "topics";
            case OUTPUTS -> "outputs";
            default -> "code-sets";
        }));
    }

    private void openReport(String report) {
        analysisReportsWindow.open(report);
    }

    /** The corpus root as the field names it now, which the window uses wherever it reads or holds one (ADR-344 §3). */
    private Optional<Path> corpusRoot() {
        return folderOf(fields.get("vespera.corpus-root"));
    }

    /**
     * The working directory as the field names it now: it is what a Run is passed, whether or not it is ever remembered.
     * Where the field is empty it stands for the folder a source names (ADR-345 §1, ADR-436 §2), and for none where none
     * does.
     */
    private Optional<Path> workingDirectory() {
        LaunchField field = fields.get("vespera.working-dir");
        if (field == null || !field.text().isEmpty()) {
            return folderOf(field);
        }
        return state.workingDirectoryDefault().flatMap(named -> ControlPanelState.pathOf(named.folder()));
    }

    private static Optional<Path> folderOf(LaunchField field) {
        String named = field == null ? "" : field.text();
        return named.isEmpty() ? Optional.empty() : ControlPanelState.pathOf(named);
    }

    /** Whether both name a folder and it is the same one, compared absolute and normalized, ignoring case on Windows. */
    private static boolean sameFolder(Optional<Path> loaded, Optional<Path> named) {
        if (loaded.isEmpty() || named.isEmpty()) {
            return false;
        }
        try {
            String was = loaded.get().toAbsolutePath().normalize().toString();
            String now = named.get().toAbsolutePath().normalize().toString();
            boolean windows = System.getProperty("os.name", "").startsWith("Windows");
            return windows ? was.equalsIgnoreCase(now) : was.equals(now);
        } catch (java.io.IOError | RuntimeException cannotBeHeld) {
            return false;
        }
    }

    /** Set while an answer of ADR-389 section 4 is being carried out, so that the loading it ends in asks nothing more. */
    private boolean asked;

    /**
     * The working directory changed under an edit unsaved (ADR-389 section 4): asks Save or Discard alone, no answer
     * counting as Save. Save writes into the working directory the form was loaded from; one refused drops the edit and
     * says the refusal, whole, in the outcome. The new working directory's files are loaded after, whatever happened.
     */
    private void settleTheEditBeforeLoading() {
        if (profileWindow == null || asked || !profile.unsaved()) {
            return;
        }
        if (sameFolder(profile.loadedFrom(), workingDirectory())) {
            // the same folder named another way is no change of folder: the loading asks its own three answers
            return;
        }
        String answer = dialogs.choose("The profile", "The profile has changes not saved in profile.yaml.",
                List.of("Save", "Discard")).orElse("Save");
        if (answer.equals("Discard")) {
            profile.discardNow();
        } else {
            ProfileRow.Saved saved = profile.saveWhereLoaded();
            if (!saved.written()) {
                outcome.setText(saved.line());
            }
        }
        asked = true;
    }

    /**
     * Asks for the working directory's files again, as ADR-469 §10 has it: the reader reads them at its next look, and
     * the files drawn are the snapshot's. Where the Profile window holds an edit not saved, it is asked about first, on
     * the toolkit's thread, before the look is asked for (ADR-389 §4).
     * Where the form is to be drawn again, it is disabled from this act until that snapshot is drawn; a form kept by
     * Cancel or by a refused Save is neither disabled nor redrawn (ADR-473 §1, §2).
     */
    private void loadFiles() {
        if (seedRow == null) {
            return;
        }
        boolean settled = asked;
        asked = false;
        profileKept = false;
        if (!settled && profileWindow != null && profileWindow.isOpen() && profile.unsaved()) {
            String answer = dialogs.choose("The profile", "The profile has changes not saved in profile.yaml.",
                    List.of("Save", "Discard", "Cancel")).orElse("Cancel");
            if (answer.equals("Save")) {
                asked = true;
                ProfileRow.Saved saved;
                try {
                    saved = profile.saveNow();
                } finally {
                    asked = false;
                }
                if (saved.written()) {
                    return;
                }
                profileKept = true;
            } else if (answer.equals("Discard")) {
                profile.discardNow();
            } else {
                profileKept = true;
            }
        }
        if (!profileKept) {
            // the form is to be drawn again: nothing is typed into it that the snapshot would wipe out (ADR-473 §1)
            profile.disable(true);
        }
        filesAsked++;
        acted();
    }

    /**
     * As another working directory is chosen, the panes bound to it are cleared and disabled until a snapshot of that
     * act is drawn (ADR-469 §8): the Profile section's content, the rows of what the next invocation wants, the Seed
     * folder's, Topics', Labels', Code sets', Outputs' and Reports' sections' content and the Profile window's form. So no
     * save is made into the working directory chosen from the form of the one before it. The Folders section's tree
     * and folders not relevant are cleared and disabled too; the list, its buttons and the three fields stay as they are.
     */
    private void clearTheWorkingDirectorysPanes() {
        wanted.draw(Optional.empty(), Map.of());
        profile.clear();
        seedRow.load(Optional.empty());
        seedStated = false;
        codeSets.load(Map.of());
        topics.load(Map.of());
        outputs.load(Map.of());
        reports.draw(Map.of());
        charts.show(Map.of());
        inclusions.clear();
        waiting.clear();
        // the ending panel's tab is not there; the snapshot of this act draws each part again (ADR-469 §8)
        takeTheEndingPanelAway();
        drawnNext = -1;
        drawnFiles = -1;
        drawnCorpus = -1;
        drawnInclusionsFiles = -1;
        drawnWritten = -1;
        drawnCharts = -1;
        drawnEffective = -1;
        drawnEnding = -1;
        // the values held are the directory's before: nothing is asked or saved from them (ADR-469 §8, ADR-487 §2)
        statedNow = Map.of();
        statedDrawn = false;
        checkTheConfluenceBox();
        disableTheWorkingDirectorysPanes(true);
    }

    /** Disables the panes {@link #clearTheWorkingDirectorysPanes} clears, or enables them as a snapshot of the act is drawn. */
    private void disableTheWorkingDirectorysPanes(boolean disabled) {
        for (String id : List.of("profile", "seed-folder", "topics", "labels", "code-sets", "outputs", "reports")) {
            sections.get(id).getContent().setDisable(disabled);
        }
        wanted.node().setDisable(disabled);
        profile.disable(disabled);
        inclusions.disable(disabled);
    }

    /**
     * Draws the working directory's files the snapshot read into the profile form, the seed folder, the code sets and
     * the tree (ADR-469 §9); the profile form is left as it is where an edit not saved was kept (ADR-389 §4).
     */
    private void drawTheFiles(Snapshot snapshot) {
        boolean drawTheProfile = !profileKept;
        profileKept = false;
        Snapshot.WorkingFiles files = snapshot.files();
        Map<ProfileKey, ProfileEdit.Stated> stated = files.stated();
        String problem = files.profileProblem();
        Optional<ProfileRepair.Analysis> notInForm = files.notInForm();
        String text = files.profile().orElse(null);
        Map<String, Boolean> written = snapshot.written().reports();
        if (drawTheProfile) {
            profile.draw(stated, problem, notInForm, text, written);
        }
        seedRow.load(Optional.ofNullable(stated.get(ProfileKey.SEED_FOLDER)));
        seedRow.showReports(written);
        wanted.load(stated);
        wanted.showReports(written);
        if (drawTheProfile) {
            profile.showReports(written);
        }
        seedStated = !seedRow.value().isBlank();
        if (seedRow.value().isBlank() && !state.values().lastSeedFolder().isEmpty()) {
            // offered for the operator to confirm, not stated by the file: a save writes it (ADR-292 §6)
            seedRow.offer(state.values().lastSeedFolder());
        }
        codeSets.load(stated);
        topics.load(stated);
        outputs.load(stated);
        reports.draw(written);
        where();
        showBadges();
    }

    // ---- the snapshots drawn

    /**
     * What the window asks the reader to read now, from the fields as they stand (ADR-469 §3): the act's number, the
     * working directory and the corpus root as paths and as the fields hold them, the deliverable root, the progress
     * interval and how many times the files have been asked again.
     */
    private Snapshot.Asked asked() {
        return new Snapshot.Asked(act, workingDirectory(), corpusRoot(), fields.get("vespera.corpus-root").text(),
                fields.get("vespera.working-dir").text(), fields.get("vespera.deliverable-root").text(),
                options.intervalSeconds(), filesAsked, choices,
                new Snapshot.Opened(drawnCorpus, List.copyOf(waiting)));
    }

    /**
     * A folder opened in the Folders section's tree that its listing does not hold (ADR-471 §2): it is put among those
     * waiting and a look is asked at once; opening a folder is no act, so the act is not numbered anew.
     */
    private void waitingFolder(String folder) {
        waiting.add(folder);
        if (!opened) {
            return;
        }
        askedNow = asked();
        reading.now();
    }

    /**
     * An act of the operator's that changes what is watched or read (ADR-469 §7): it is numbered anew, so that a snapshot
     * read before it is not drawn, and a look is asked for at once.
     */
    private void acted() {
        act++;
        if (!opened) {
            return;
        }
        askedNow = asked();
        reading.now();
    }

    private void showBadges() {
        badge("folders", fields.get("vespera.corpus-root").text().isEmpty()
                || fields.get("vespera.working-dir").text().isEmpty());
        badge("services", fields.get("vespera.docling.base-url").text().isEmpty()
                || fields.get("spring.ai.ollama.base-url").text().isEmpty()
                || fields.get("vespera.label.model").text().isEmpty());
        badge("seed-folder", seedRow != null && !seedStated);
        badge("profile", !wanted.isEmpty());
        profileWindow.titled(sections.get("profile").getText());
    }

    private void badge(String id, boolean needs) {
        TitledPane pane = sections.get(id);
        if (pane != null) {
            pane.setText(pane.getUserData() + (needs ? " (" + NEEDS_A_VALUE + ")" : ""));
        }
    }

    /**
     * Draws {@code snapshot} and nothing else: it compares the snapshot with what it drew and changes nodes alone, and
     * reads no file nor calls anything that reads one (ADR-469 §9). Each snapshot drawn is the window's tick.
     */
    private void refresh(Snapshot snapshot) {
        boolean showing = root.getScene() != null && root.getScene().getWindow() != null
                && root.getScene().getWindow().isShowing();
        if (showing) {
            wasShown = true;
        } else if (wasShown) {
            reading.stop();
            return;
        }
        folders.drawing(snapshot);
        ControlPanelState.Look look = snapshot.child();
        Optional<Ending> ending = look.ending();
        boolean runs = runs(look);
        ControlPanelState.Holders holders = snapshot.holders().holders();
        commandNow = look.command();
        renderingsNow = snapshot.renderings();
        databaseSize.setText("Database size: " + snapshot.databaseBytes()
                .map(bytes -> AnalysisReportView.bytes(java.math.BigDecimal.valueOf(bytes))).orElse("none yet"));
        showTheFoldersStatuses(snapshot);
        showTheListsButtons(runs);
        ending.ifPresent(this::warnOfTheParentsTitle);
        runsNow = runs;
        holdersNow = holders;
        showModelsInForce(snapshot.models());
        readFieldValues();
        showEnablement();
        if (earlierRead == null || !earlierRead.equals(workingDirectory())
                || !earlierReadRoot.equals(fields.get("vespera.deliverable-root").text())) {
            readEarlierDeliverables();
        }
        List<String> drawnDestinations = offeredDestinations();
        boolean drawn = !drawnDestinations.isEmpty();
        if (drawn && !actions.getChildren().contains(publish)) {
            actions.getChildren().add(actions.getChildren().indexOf(publishTo), publish);
        } else if (!drawn) {
            actions.getChildren().remove(publish);
        }
        drawDestinations(drawnDestinations);
        statedNow = snapshot.files().stated();
        statedDrawn = true;
        checkTheConfluenceBox();
        // the parts the reader read again, in the order a choice of another working directory has them drawn (ADR-404 §2)
        if (snapshot.effective().read() != drawnEffective) {
            drawnEffective = snapshot.effective().read();
            showModelsInUse(snapshot.effective().values());
        }
        if (snapshot.next().read() != drawnNext) {
            drawnNext = snapshot.next().read();
            drawTheNextInvocation(snapshot.next().next(), snapshot);
        }
        if (snapshot.files().read() != drawnFiles) {
            drawnFiles = snapshot.files().read();
            drawnWritten = snapshot.written().read();
            drawTheFiles(snapshot);
        } else if (snapshot.written().read() != drawnWritten) {
            drawnWritten = snapshot.written().read();
            Map<String, Boolean> written = snapshot.written().reports();
            profile.showReports(written);
            wanted.showReports(written);
            seedRow.showReports(written);
            reports.draw(written);
        }
        if (snapshot.corpusFolders().read() != drawnCorpus || snapshot.files().read() != drawnInclusionsFiles) {
            drawnCorpus = snapshot.corpusFolders().read();
            drawnInclusionsFiles = snapshot.files().read();
            drawnOpened = snapshot.corpusFolders().opened();
            waiting.clear();
            inclusions.draw(snapshot.files(), snapshot.corpusFolders());
        } else if (snapshot.corpusFolders().opened() != drawnOpened) {
            drawnOpened = snapshot.corpusFolders().opened();
            inclusions.listed(snapshot.corpusFolders());
            waiting.removeIf(each -> snapshot.corpusFolders().subfolders().containsKey(each));
        }
        if (snapshot.rows().read() != drawnRows) {
            drawnRows = snapshot.rows().read();
            showTheRowsRead(snapshot.rows().rows());
        }
        if (snapshot.charts().read() != drawnCharts) {
            drawnCharts = snapshot.charts().read();
            charts.show(snapshot.charts().kept());
        }
        // the snapshot is of the act the window is at: the panes bound to the working directory are drawn from it (ADR-469 §8)
        disableTheWorkingDirectorysPanes(false);
        child.setText(childWords(runs, ending));
        drawTheReport(snapshot, ending, holders);
        outputPanel.draw(snapshot.output());
        if (snapshot.output().firstLoad() && outputPanel.showsAFile()) {
            // the output file is shown: the child's held lines are let go (ADR-456 §2)
            state.letGo();
        }
        outputPanel.tick(look::held);
        child.setText(childWords(runs, ending));
        if (ending.isPresent() && ending.get() != wantedFor) {
            wantedFor = ending.get();
            // the child ended: the check is done at once (ADR-430 §4)
            clock.now();
            readEarlierDeliverables();
        }
        showTheEnding(snapshot);
        preflight.draw(snapshot);
        // the next look is asked what the fields hold now, the interval among it
        if (opened && options.intervalSeconds() != askedNow.intervalSeconds()) {
            askedNow = asked();
        }
        wasShown = wasShown || showing;
    }

    /**
     * Whether the child runs, by {@code look}, the one look at it the window draws from: a look of its own asking
     * whether it runs, taken a moment before, could find running a child the look at its ending then finds ended, and
     * the drawing show it running beside its own ending (ADR-469 §4, ADR-278 section 5).
     */
    private boolean runs(ControlPanelState.Look look) {
        return look.runs();
    }

    /** What the folder fields say of their folders, as the reader read them for the text the fields held then (ADR-469 §2). */
    private void showTheFoldersStatuses(Snapshot snapshot) {
        Snapshot.Statuses statuses = snapshot.statuses();
        showStatus("vespera.corpus-root", snapshot.asked().corpusRootText(), statuses.corpusRootField());
        showStatus("vespera.working-dir", snapshot.asked().workingDirectoryText(), statuses.workingDirectoryField());
        showStatus("vespera.deliverable-root", snapshot.asked().deliverableRoot(), statuses.deliverableRootField());
    }

    private void showStatus(String property, String readFor, String words) {
        LaunchField field = fields.get(property);
        if (field != null && field.text().equals(readFor)) {
            field.status.setText(words);
        }
    }

    /** Draws a row for each value the next invocation wants, and outlines them in the Profile window's form (ADR-404 §2). */
    private void drawTheNextInvocation(Optional<NextInvocation> next, Snapshot snapshot) {
        wanted.draw(next, snapshot.files().stated());
        profile.ask(next.map(NextInvocation::wants).orElse(List.of()));
    }

    private String childWords(boolean runs, Optional<Ending> ending) {
        if (runs) {
            return "Running: " + commandNow;
        }
        if (ending.isEmpty()) {
            return "No invocation started";
        }
        Ending ended = ending.get();
        String how = switch (ended.howItEnded()) {
            case ENDED -> "Ended";
            case FAILED_OR_REFUSED -> "Failed or refused, exit " + ended.exitCode();
            case DEFECT_OF_THE_CONTROL_PANEL -> "Defect of the control panel, exit " + ended.exitCode();
            case STOPPED -> "Stopped";
        };
        Optional<String> line = ended == closedAs && closingOfItsReport != null
                ? Optional.of(closingOfItsReport) : ended.lastLine();
        return commandNow + ": " + how + line.map(each -> " (" + each + ")").orElse("");
    }

    // ---- the ending panel (ADR-417)

    /**
     * Draws the ending panel as the snapshot's reading says (ADR-469 §2, ADR-417 §2, ADR-454, ADR-460): that no working
     * directory is chosen; that the panel is cleared, which keeps it, under its heading, where the folder is the one whose
     * ending it showed and takes it away otherwise; or the ending read for the folder. It draws where the reading's
     * number is not the one it drew, and decides nothing of its own.
     */
    private void showTheEnding(Snapshot snapshot) {
        Snapshot.EndingReading reading = snapshot.ending();
        if (reading.read() == drawnEnding) {
            return;
        }
        drawnEnding = reading.read();
        switch (reading.kind()) {
            case NONE_IS_CHOSEN -> {
                // no working directory is chosen, and nothing runs: the panel says so, and what to press (ADR-436 §4)
                keptEndingFor = null;
                endingPanel.showsThatNoneIsChosen();
                showTheEndingsTab();
            }
            case CLEARED -> {
                if (keptEndingFor != null && reading.folder().isPresent() && keptEndingFor.equals(reading.folder().get())) {
                    keepTheEndingPanel();
                } else {
                    // nothing shown for this working directory before it was held, or another was chosen (ADR-460 §3, §7)
                    keptEndingFor = null;
                    takeTheEndingPanelAway();
                }
            }
            case READ -> {
                if (reading.said().isEmpty() || reading.folder().isEmpty()) {
                    takeTheEndingPanelAway();
                    return;
                }
                endingPanel.shows(reading.said().get(), Path.of(reading.folder().get()), reading.logsThere());
                keptEndingFor = reading.folder().get();
                showTheEndingsTab();
            }
        }
    }

    /**
     * The panel keeps the ending it showed under its heading while an invocation runs or another process holds the
     * working directory: the tab stays, titled "Previous invocation", and the output's is selected (ADR-460 §1, §2, §5).
     */
    private void keepTheEndingPanel() {
        endingPanel.keepsThePrevious();
        endingTab.setText("Previous invocation");
        if (!outputAndEnding.getTabs().contains(endingTab)) {
            outputAndEnding.getTabs().add(endingTab);
        }
        outputAndEnding.getSelectionModel().select(outputTab);
    }

    /** The ending's tab, added after the output's where it is not there, and selected: the panel shows an ending anew (ADR-454 §2). */
    private void showTheEndingsTab() {
        endingTab.setText("Last invocation");
        if (!outputAndEnding.getTabs().contains(endingTab)) {
            outputAndEnding.getTabs().add(endingTab);
        }
        outputAndEnding.getSelectionModel().select(endingTab);
    }

    private void openTheProfileWindow() {
        profileWindow.open();
    }

    private void takeTheEndingPanelAway() {
        keptEndingFor = null;
        endingTab.setText("Last invocation");
        // the panel goes: its tab with it, and the output's selected (ADR-454 §2)
        if (outputAndEnding.getTabs().remove(endingTab)) {
            outputAndEnding.getSelectionModel().select(outputTab);
        }
    }

    /**
     * Draws the report of the invocation the window watches (ADR-362 §8) as the snapshot read it: its own child's while
     * that runs, once as it ends, and a foreign holder's while its holder line is held. A report is drawn only where it is
     * that invocation's; until then the rows, the legs and the charts stand as before any report. The stale mark is
     * drawn from the toolkit's own clock at each snapshot drawn.
     */
    private void drawTheReport(Snapshot snapshot, Optional<Ending> ending, ControlPanelState.Holders holders) {
        Optional<Path> folder = snapshot.asked().workingDirectory();
        if (folder.isEmpty()) {
            return;
        }
        if (snapshot.watched().isEmpty()) {
            // no invocation is watched: its holder let go, or it ended; nothing of it stands in the header (ADR-432 §8)
            live.hide();
            watching = null;
            return;
        }
        ControlPanelState.Watched who = snapshot.watched().get();
        boolean ownChild = snapshot.ownChild();
        boolean fresh = !who.equals(watching);
        if (fresh) {
            if (ownChild) {
                outputPanel.showsTheChild();
            } else {
                outputPanel.showsNoChild();
            }
            watching = who;
            watchedReportDrawn = false;
            closedAs = null;
            closingOfItsReport = null;
            steps.show(InvocationReportFile.Report.none());
            // the Architecture window is cleared with the steps chart, until the new invocation's report is read
            architectureWindow.show(InvocationReportFile.Report.none(), null);
            live.says(InvocationsStatusLine.WAITING);
        }
        Snapshot.ReportReading reading = snapshot.report();
        if (reading.read() == drawnReport) {
            live.refreshStale(Instant.now());
            return;
        }
        drawnReport = reading.read();
        boolean drawn = drawTheReportRead(reading);
        watchedReportDrawn = watchedReportDrawn || drawn;
        if (reading.childEnded()) {
            // the ending panel says how it ended, whether or not a report of its own was drawn (ADR-432 §8)
            live.hide();
        }
    }

    /** Draws the report read; whether a report that is the watched invocation's was drawn. */
    private boolean drawTheReportRead(Snapshot.ReportReading reading) {
        if (reading.notKnown().isPresent()) {
            say(reading.notKnown().get());
            return false;
        }
        if (reading.accepted().isEmpty()) {
            return false;
        }
        InvocationReportFile.Report report = reading.accepted().get();
        Optional<Ending> endingOfItsChild = reading.endingOfItsChild();
        if (endingOfItsChild.isPresent() && report.closing() != null) {
            // how its child ended is the closing line of the report it wrote, not the last line of its output (ADR-362 section 8)
            closedAs = endingOfItsChild.get();
            closingOfItsReport = report.closing();
        }
        // a child that ended before its last write leaves no step of its report running (ADR-387 section 1)
        String endedAs = reading.childEnded() && endingOfItsChild.isPresent() && !report.ended()
                ? endingOfItsChild.get().howItEnded() == HowItEnded.STOPPED ? StepsChart.STOPPED : StepsChart.FAILED
                : null;
        steps.show(report, endedAs);
        architectureWindow.show(report, endedAs);
        live.shows(report, Instant.now(), reading.childEnded());
        return true;
    }

    /** Whether the child runs now, which closing the window asks about once (ADR-344 §7). */
    boolean childRuns() {
        return state.childRuns();
    }

    /** Whether the window may close, as far as an unsaved edit of the profile is concerned: asked over the window (ADR-389 §4). */
    boolean profileAllowsClosing() {
        return profileWindow.mayClose(dialogs);
    }

    /**
     * Shuts down what the cockpit holds: the reader thread, the check clock and the three secondary windows. Runs on the
     * toolkit's thread alone, as it hides three stages ({@code Stage.hide()} is the toolkit's thread only), though
     * {@link AutoCloseable} would let any thread call it; the window's {@code setOnHidden} hook is its caller.
     */
    @Override
    public void close() {
        reading.stop();
        clock.stop();
        profileWindow.close();
        analysisReportsWindow.close();
        architectureWindow.close();
    }
}
