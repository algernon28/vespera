package io.algernon.vespera.ui;

import static io.algernon.vespera.ui.Layout.row;
import static io.algernon.vespera.ui.Layout.tight;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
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
import javafx.util.Duration;

/**
 * The control panel's window as one cockpit (ADR-344 §1, as ADR-432 amends it): Run and Stop, the child's output across
 * the column above the job's steps as a bar each, each leg holding a chart for each of its steps (ADR-432 §1, §2), behind
 * a divider the operator drags, and a sidebar of nine sections in their order, Profile first, which opens the Profile
 * window (ADR-389). The window holds no tabs (ADR-432 §8): an analysis report opens, by its name, in a tab of the Reports
 * window, {@link AnalysisReportsWindow}, which a change of the working directory and the cockpit's closing close
 * (ADR-414). Every part is found by its id. The cockpit reads and writes only through the {@link ControlPanelState}
 * it is given, and reads the sources its fields start from from that state (ADR-344 §3), so a cockpit a test draws
 * starts from what the test gives it. Every colour, size and space is the stylesheet's; no node here sets a style.
 * It composes the parts, each its own class, and keeps what they share: the launch fields, the plan a start is given,
 * the clock's tick and the reading of the working directory's files.
 */
final class Cockpit {

    private static final System.Logger log = System.getLogger(Cockpit.class.getName());

    private static final String NEEDS_A_VALUE = "needs a value";

    private final ControlPanelState state;
    private final Dialogs dialogs;
    private final BorderPane root = new BorderPane();

    private final SelectableText.Line where = SelectableText.line("");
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
    private final CheckList checkList;
    private final DownloadPanel downloads;
    private final CheckClock clock;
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
    /** The working directory this window's own child was last started on, and whether its ending is still the last of it. */
    private Path childFolder;
    private boolean childIsStillTheLast;
    private long childSeenPid = -1;
    /** The ending the window last noticed, and when; the panel's last reading's folder, ending of its own child, and whether it was cleared. */
    private Ending noticedEnding;
    private Instant noticedAt = Instant.now();
    private String endingReadFor;
    private Ending endingReadOf;
    private boolean endingCleared;
    /** The working directory held or run in while the panel is not read again; null otherwise (ADR-460 §7). */
    private String endingClearedFor;
    /** The working directory whose ending the panel shows, and so keeps while an invocation runs; null where none (ADR-460). */
    private String keptEndingFor;
    private final Accordion sidebar = new Accordion();
    private final Map<String, TitledPane> sections = new LinkedHashMap<>();
    private final Map<String, LaunchField> fields = new LinkedHashMap<>();
    private final HBox publishTo = new HBox();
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
    /** Whether the working directory read keeps a copy of a {@code vespera run}'s report, as Publish's boxes then follow the rows (ADR-439 §7). */
    private boolean keepsARun;
    /** Set while the list is read again, so that clearing its selection is not a choice. */
    private boolean readingEarlier;
    /** The number of the list's last reading begun; a reading that comes back after a later one began is dropped. */
    private long earlierReading;

    /** The status line and the stale mark of the invocation watched, which stand in the header (ADR-432 §8). */
    private final InvocationsStatusLine live = new InvocationsStatusLine();
    private Ending reportedEnding;

    /** The ending the closing line below was read for, and the {@code closing} of the report its child wrote (ADR-362 section 8). */
    private Ending closedAs;
    private String closingOfItsReport;
    private int ticksSinceProgress;
    /** Who the report is read for: the child's pid and start, or a foreign holder's; null before any is watched. */
    private ControlPanelState.Watched watching;
    /** Whether a report of the watched invocation's own has been drawn since it was first watched. */
    private boolean watchedReportDrawn;
    private boolean sawChild;
    private boolean wasShown;
    private Timeline timeline;
    private Ending wantedFor;
    private Optional<Path> foreignHoldSeenOn = Optional.empty();

    Cockpit(ControlPanelState state, Dialogs dialogs) {
        this.state = state;
        this.dialogs = dialogs;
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
        this.inclusions = new InclusionsPane(state, dialogs, folders, this::loadFiles);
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
        root.setLeft(sidebarPane());
        // the download panel floats over the content at its top right and moves nothing beneath it (ADR-430 §7)
        StackPane over = new StackPane(mainPane(), downloads.node());
        over.setPickOnBounds(false);
        root.setCenter(over);
        readNext();
        loadFiles();
        showModelsInUse();
        showCommandLines();
        showBadges();
        readModelsInForce();
        readFieldValues();
        refresh();
        // a .vespera folder of the current directory added to the list as the window opens says so (ADR-436 §7)
        state.dotVesperaLine().ifPresent(this::say);
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), tick -> refresh()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    Parent root() {
        return root;
    }

    // ---- the main pane

    private Node mainPane() {
        // the status line and the stale mark stand under the database's size while an invocation is watched (ADR-432 §8)
        VBox titles = new VBox(where, child, databaseSize, live.statusLine(), live.staleMark());
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox header = new HBox(titles, checkList.node(), ThemeSwitch.of(root, state));
        header.setAlignment(Pos.TOP_RIGHT);
        header.getStyleClass().add("header");
        where.setId("where");
        child.setId("child");
        databaseSize.setId("database-size");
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
                publishTo);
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
        VBox main = new VBox(header, outcomeLine, actionCard, split);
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
        return new ControlPanelState.Plan(valuesOf(passed, seed), valuesOf(kept, seed), passedOptions, ticked,
                chosen == null ? "" : chosen.invocation());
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
        showCommandLines();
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
        boolean toConfluence = plan.destinations().contains("confluence");
        boolean toTheWebsite = plan.destinations().contains("website");
        if (kind == ControlPanelState.Start.PUBLISH && chosen != null && !chosen.latest()
                && (toConfluence || toTheWebsite)) {
            // an earlier deliverable replaces what is published, and is asked once, before the token (ADR-439 §7)
            String where = toConfluence && toTheWebsite ? "Confluence and the website"
                    : toConfluence ? "Confluence" : "the website";
            if (!dialogs.confirm("Publish an earlier deliverable", "The deliverable of " + chosen.started()
                    + " replaces what is published to " + where + ", and what it does not hold is taken off there.",
                    "Publish", "Cancel")) {
                say(words + " is not started: it was cancelled");
                return;
            }
        }
        if (kind == ControlPanelState.Start.PUBLISH && toConfluence) {
            token = dialogs.masked("Publish to Confluence", "The API token of the Confluence account, which is passed"
                    + " to this publish alone and kept nowhere:").filter(typed -> !typed.isBlank());
            if (token.isEmpty()) {
                say(words + " is not started: no API token was typed");
                return;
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
        refresh();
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
        Optional<ProfileEdit.Stated> inFile;
        try {
            inFile = Optional.ofNullable(ProfileRow.statedIn(folder).get(ProfileKey.CONFLUENCE_FOLDER_TITLE));
        } catch (IOException | RuntimeException unreadable) {
            return Optional.of(unreadable.getMessage() == null ? ProfileEdit.FILE_NAME + " cannot be read"
                    : unreadable.getMessage());
        }
        Optional<String> provenance = ProfileEdit.provenanceToSave(ProfileKey.CONFLUENCE_FOLDER_TITLE, title, inFile);
        if (provenance.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> refused = ProfileEdit.refusalOfSave(ProfileKey.CONFLUENCE_FOLDER_TITLE, title,
                provenance.get(), inFile, Optional.empty());
        if (refused.isPresent()) {
            return refused;
        }
        return state.write(folder, ProfileEdit.FILE_NAME, current -> ProfileEdit.rewrite(current,
                ProfileKey.CONFLUENCE_FOLDER_TITLE, title, provenance.get()));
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
                refresh();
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
                refresh();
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

    /** Reads the models in force:the working directory's {@code profile.yaml}'s, else the sources' (ADR-430 §3). */
    private void readModelsInForce() {
        String embedding = "";
        String generative = "";
        try {
            Optional<String> text = folders.readFile(ProfileEdit.FILE_NAME);
            if (text.isPresent()) {
                Map<ProfileKey, ProfileEdit.Stated> stated = ProfileEdit.read(text.get());
                embedding = statedModel(stated.get(ProfileKey.EMBEDDING_MODEL));
                generative = statedModel(stated.get(ProfileKey.GENERATION_MODEL));
            }
        } catch (IOException | RuntimeException unreadable) {
            // a file that cannot be read names no model: the sources' do
        }
        StartingValues.Sources sources = state.sources();
        if (embedding.isEmpty()) {
            embedding = StartingValues.of("spring.ai.ollama.embedding.options.model", sources).value().strip();
        }
        if (generative.isEmpty()) {
            generative = StartingValues.of("spring.ai.ollama.chat.options.model", sources).value().strip();
        }
        DockerControl.Models read = new DockerControl.Models(embedding, generative);
        if (!read.equals(modelsInForce)) {
            modelsInForce = read;
            if (checkList != null) {
                checkList.show(lastCheck, lastCheck == null ? read : checkedModels);
            }
        }
    }

    private static String statedModel(ProfileEdit.Stated stated) {
        return stated == null || stated.value() == null ? "" : stated.value().strip();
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
        section("preflight", "Preflight", preflight.pane());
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
        corpus.input.textProperty().addListener((observed, was, now) -> {
            where();
            inclusions.draw();
        });
        working.input.textProperty().addListener((observed, was, now) -> {
            where();
            showModelsInUse();
            analysisReportsWindow.close();
            // the rows drawn for another working directory start as they first do (ADR-377 section 3)
            List.of(profileOpen, seedOpen, wantedOpen).forEach(ProfileRow.OpenKeys::forget);
            settleTheEditBeforeLoading();
            // the rows are the new directory's own, drawn before loadFiles() loads them (ADR-404 section 2)
            readNext();
            loadFiles();
            if (!sameFolder(Optional.ofNullable(childFolder), workingDirectory())) {
                // the child's ending is shown only until another working directory is chosen (ADR-417 §2)
                childIsStillTheLast = false;
            }
            showTheEnding();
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
        rows.forEach(this::readRow);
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
        earlierRead = folder;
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
                    .map(each -> EarlierDeliverable.read(each, ZoneId.systemDefault()))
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
        if (!keepsARun) {
            return state.destinationsDrawn(workingDirectory(), fields.get("vespera.deliverable-root").text());
        }
        EarlierDeliverable chosen = earlierDeliverables.getSelectionModel().getSelectedItem();
        if (chosen != null) {
            return chosen.destinations();
        }
        return earlierDeliverables.getItems().stream().filter(EarlierDeliverable::latest).findFirst()
                .map(EarlierDeliverable::destinations).orElse(List.of());
    }

    /** What a row says, on one line: its name and the parts of ADR-393 §5. */
    private String wordsOfRow(Path folder) {
        WorkingDirectoryRow row = rowsRead.computeIfAbsent(folder, each -> WorkingDirectoryRow.read(each, ZoneId.systemDefault()));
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

    private void readRow(Path folder) {
        rowsRead.put(folder, WorkingDirectoryRow.read(folder, ZoneId.systemDefault()));
    }

    /** Reads every row again, as the window's child ends (ADR-393 §5). */
    private void readTheRowsAgain() {
        List<Path> shown = List.copyOf(workingDirectoryList.getItems());
        rowsRead.clear();
        shown.forEach(this::readRow);
        workingDirectoryList.refresh();
    }

    /** Draws the rows as the state lists them, and chooses {@code chosen} where given, else the row chosen already. */
    private void drawTheRows(Optional<Path> chosen) {
        Path was = workingDirectoryList.getSelectionModel().getSelectedItem();
        List<Path> rows = state.workingDirectories().rows();
        chosen.ifPresent(this::readRow);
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
                readRow(folder);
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
        workingDirectoryRemove.setDisable(runs || chosen == null || state.workingDirectories().isTheDefault(chosen));
    }

    private void where() {
        where.setText("Corpus root: " + shown(fields.get("vespera.corpus-root")) + "    Working directory: "
                + shown(fields.get("vespera.working-dir")));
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

    /** Reads the file again, for the working directory chosen now, and says the naming model and the label model it names. */
    private void showModelsInUse() {
        namingModel.setText(modelInUse("vespera.naming.model"));
        labelModel.setText(modelInUse("vespera.label.model"));
        options.showPresets(state.effectiveValues(folders.workingDirectory()));
    }

    /** What the working directory's file says of the model {@code key} names, or that the jar has not said yet. */
    private String modelInUse(String key) {
        return state.effectiveValues(folders.workingDirectory()).flatMap(values -> values.named(key))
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

    /** Reads the working directory's files into the profile form, the seed folder, the code sets and the tree. */
    private void loadFiles() {
        if (seedRow == null) {
            return;
        }
        boolean settled = asked;
        asked = false;
        boolean drawTheProfile = true;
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
                drawTheProfile = false;
            } else if (answer.equals("Discard")) {
                profile.discardNow();
            } else {
                drawTheProfile = false;
            }
        }
        Map<ProfileKey, ProfileEdit.Stated> stated = Map.of();
        String problem = "";
        Optional<ProfileRepair.Analysis> notInForm = Optional.empty();
        String text = null;
        try {
            text = folders.readFile(ProfileEdit.FILE_NAME).orElse(null);
            if (text != null) {
                notInForm = ProfileRepair.analyse(text);
                if (notInForm.isEmpty()) {
                    stated = ProfileEdit.read(text);
                }
            }
        } catch (IOException | IllegalArgumentException unreadable) {
            problem = String.valueOf(unreadable.getMessage());
        }
        Map<String, Boolean> written = folders.writtenReports();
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
        inclusions.draw();
        reports.draw();
        where();
        showBadges();
        readStepCharts();
    }

    /**
     * Reads the fifteen files the jar keeps the steps' charts in, at the top of the working directory, and draws each
     * chart from its file: as the window opens, whenever another working directory is named and at each reading of
     * the report (ADR-432 §4). A file not there, not readable, not that JSON, of another format or naming another step
     * leaves its chart empty under its title, and nothing is said; a stage's file an earlier version wrote is read by
     * nothing.
     */
    private void readStepCharts() {
        Map<String, StepChartFile.Chart> kept = new HashMap<>();
        Optional<Path> folder = workingDirectory();
        if (folder.isPresent()) {
            for (Legs.Leg leg : Legs.ALL) {
                for (String step : leg.steps()) {
                    try {
                        Path file = folder.get().resolve(StepChartFile.nameOf(step));
                        if (Files.isRegularFile(file)) {
                            StepChartFile.read(step, Files.readString(file, StandardCharsets.UTF_8))
                                    .ifPresent(chart -> kept.put(step, chart));
                        }
                    } catch (IOException | RuntimeException unreadable) {
                        // drawn empty under its title
                    }
                }
            }
        }
        charts.show(kept);
    }

    /**
     * Writes the sum of the database file and its write-ahead log in the working directory, each read by a file system
     * call and never opened, as {@code AnalysisReportView.bytes} writes a size (ADR-382 §3); {@code none yet} where
     * neither is there.
     */
    private void showDatabaseSize() {
        long bytes = 0;
        boolean found = false;
        Optional<Path> folder = workingDirectory();
        if (folder.isPresent()) {
            for (String name : List.of("vespera.db", "vespera.db-wal")) {
                try {
                    bytes += Files.size(folder.get().resolve(name));
                    found = true;
                } catch (IOException | RuntimeException absent) {
                    // the log is there only while the database is open
                }
            }
        }
        databaseSize.setText("Database size: " + (found ? AnalysisReportView.bytes(java.math.BigDecimal.valueOf(bytes)) : "none yet"));
    }

    // ---- the ticks of the clock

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

    private void refresh() {
        boolean showing = root.getScene() != null && root.getScene().getWindow() != null
                && root.getScene().getWindow().isShowing();
        if (showing) {
            wasShown = true;
        } else if (wasShown) {
            timeline.stop();
            return;
        }
        showDatabaseSize();
        state.workingDirectories().keepWhatWasMade();
        Optional<Ending> ending = state.ending();
        boolean runs = runs(ending);
        showTheListsButtons(runs);
        ending.ifPresent(this::warnOfTheParentsTitle);
        ControlPanelState.Holders holders = state.holders(workingDirectory(), corpusRoot());
        runsNow = runs;
        holdersNow = holders;
        readModelsInForce();
        readFieldValues();
        showEnablement();
        if (earlierRead == null || !earlierRead.equals(workingDirectory())) {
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
        child.setText(childWords(runs, ending));
        readReport(runs, ending, holders);
        outputPanel.tick(state::held);
        child.setText(childWords(runs, ending));
        if (ending.isPresent() && ending.get() != wantedFor) {
            wantedFor = ending.get();
            // the child ended: the check is done at once (ADR-430 §4)
            clock.now();
            readTheRowsAgain();
            readEarlierDeliverables();
            showModelsInUse();
            Map<String, Boolean> written = folders.writtenReports();
            profile.showReports(written);
            wanted.showReports(written);
            seedRow.showReports(written);
            reports.draw();
            // however the child ended (ADR-404 section 5)
            readNext();
        }
        readNextWhereAForeignHoldEnded(holders);
        showTheEnding(runs, ending, holders);
        preflight.draw();
        wasShown = wasShown || showing;
    }

    /**
     * Whether the child runs, by {@code ending}, the one look at it the window draws from: a look of its own asking
     * whether it runs, taken a moment before, could find running a child the look at its ending then finds ended, and
     * the tick draw it running beside its own ending (ADR-278 section 5).
     */
    private boolean runs(Optional<Ending> ending) {
        return ending.isEmpty() && state.childWasStarted();
    }

    private String childWords(boolean runs, Optional<Ending> ending) {
        if (runs) {
            return "Running: " + state.childCommand();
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
        return state.childCommand() + ": " + how + line.map(each -> " (" + each + ")").orElse("");
    }

    /**
     * Reads the file on the tick where a foreign hold seen on the working directory shown is gone (ADR-404 section 5).
     */
    private void readNextWhereAForeignHoldEnded(ControlPanelState.Holders holders) {
        Optional<Path> shown = workingDirectory();
        // the window's own child writes its pid into the holder line: its hold is no foreign one (ADR-404 section 5)
        Optional<Long> ownChild = state.watchedChild().map(ControlPanelState.Watched::pid);
        boolean foreign = holders.workingDirectory().isPresent()
                && state.watchedHolder(shown).filter(held -> !ownChild.equals(Optional.of(held.pid()))).isPresent();
        if (foreign && shown.isPresent()) {
            foreignHoldSeenOn = shown;
            // another process held the working directory since: the child's ending is no longer its last (ADR-417 §2)
            childIsStillTheLast = false;
            return;
        }
        Optional<Path> seen = foreignHoldSeenOn;
        foreignHoldSeenOn = Optional.empty();
        if (seen.isPresent() && shown.isPresent()
                && ControlPanelState.namesTheSameFolder(seen.get().toString(), shown.get().toString())) {
            readNext();
        }
    }

    private void readNext() {
        Optional<Path> folder = workingDirectory();
        if (folder.isEmpty()) {
            return;
        }
        Optional<NextInvocation> next;
        try {
            next = NextInvocation.read(folder.get());
        } catch (IOException | IllegalArgumentException unreadable) {
            next = Optional.empty();
        }
        wanted.draw(next);
        profile.ask(next.map(NextInvocation::wants).orElse(List.of()));
    }

    // ---- the ending panel (ADR-417)

    /** What {@code endingReadFor} holds while the panel says no working directory is chosen (ADR-436 §4); no path is it. */
    private static final String NONE_IS_CHOSEN_READ = "\0no working directory is chosen";

    /** Reads the ending again where the working directory chosen changed, outside the clock's tick. */
    private void showTheEnding() {
        Optional<Path> folder = workingDirectory();
        Optional<Ending> ending = state.ending();
        showTheEnding(runs(ending), ending, state.holders(folder, corpusRoot()));
    }

    /**
     * Shows the last ending of the working directory chosen, in the Last invocation tab (ADR-417 §2, ADR-454): the
     * window's own child's once it has ended, else the ending {@code report.json} records.
     * While an invocation runs, the window's own or another process's hold, the panel keeps the ending it showed under
     * a heading, its tab titled "Previous invocation" and the output's selected, and reads nothing again; where it
     * showed none, or where the working directory held is not the one whose ending it showed, its tab is not there (ADR-460 §1 to §7). It
     * reads again only where what it is read for changed: the window opening, another working directory chosen, a child
     * ended, or a hold gone.
     */
    private void showTheEnding(boolean runs, Optional<Ending> ending, ControlPanelState.Holders holders) {
        if (ending.isPresent() && ending.get() != noticedEnding) {
            noticedEnding = ending.get();
            noticedAt = Instant.now();
        }
        Optional<Path> folder = workingDirectory();
        Optional<ControlPanelState.Watched> watchedChild = state.watchedChild();
        if (watchedChild.isPresent() && watchedChild.get().pid() != childSeenPid) {
            // a child this window started, seen as it runs or as it has ended: its ending is the last of the working directory now chosen
            childSeenPid = watchedChild.get().pid();
            childFolder = folder.orElse(null);
            childIsStillTheLast = true;
        }
        if (folder.isEmpty() && !runs) {
            // no working directory is chosen, and nothing runs: the panel says so, and what to press (ADR-436 §4)
            if (!(NONE_IS_CHOSEN_READ.equals(endingReadFor) && !endingCleared)) {
                endingCleared = false;
                endingReadOf = null;
                endingReadFor = NONE_IS_CHOSEN_READ;
                endingClearedFor = null;
                keptEndingFor = null;
                endingPanel.showsThatNoneIsChosen();
                showTheEndingsTab();
            }
            return;
        }
        boolean cleared = runs || holders.workingDirectory().isPresent() || folder.isEmpty();
        Ending own = !cleared && ending.isPresent() && childIsStillTheLast
                && sameFolder(Optional.ofNullable(childFolder), folder) ? ending.get() : null;
        String readFor = cleared ? null : folder.get().toAbsolutePath().normalize().toString();
        String clearedFor = cleared && folder.isPresent() ? folder.get().toAbsolutePath().normalize().toString() : null;
        if (cleared == endingCleared && own == endingReadOf && Objects.equals(readFor, endingReadFor)
                && Objects.equals(clearedFor, endingClearedFor)) {
            return;
        }
        if (cleared) {
            endingCleared = true;
            endingReadOf = own;
            endingReadFor = readFor;
            endingClearedFor = clearedFor;
            if (keptEndingFor != null && keptEndingFor.equals(clearedFor)) {
                keepTheEndingPanel();
            } else {
                // nothing shown for this working directory before it was held, or another was chosen (ADR-460 §3, §7)
                keptEndingFor = null;
                takeTheEndingPanelAway();
            }
            return;
        }
        endingClearedFor = null;
        Optional<EndingPanel.Said> said;
        if (own != null) {
            Optional<InvocationReportFile.Report> report = state.watchedChild()
                    .flatMap(child -> theChildsOwnReport(folder.get(), child));
            said = Optional.of(EndingPanel.ofTheChild(own, report, noticedAt, ZoneId.systemDefault()));
        } else {
            Optional<EndingPanel.Said> earlier;
            try {
                Optional<InvocationReportFile.Report> report = theReportAtTheTop(folder.get());
                earlier = report.flatMap(each -> EndingPanel.ofAnEarlier(each, ZoneId.systemDefault()));
            } catch (RuntimeException unreadable) {
                // a report that cannot be read or drawn is no panel, and must not leave the last folder's ending standing
                earlier = Optional.empty();
            }
            said = earlier;
        }
        // cached only once the reading is worked out, so a throw above cannot leave a stale reading standing
        endingCleared = false;
        endingReadOf = own;
        endingReadFor = readFor;
        if (said.isEmpty()) {
            takeTheEndingPanelAway();
            return;
        }
        endingPanel.shows(said.get(), folder.get());
        keptEndingFor = readFor;
        showTheEndingsTab();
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

    /** The working directory's {@code report.json}, empty where it is not there, cannot be read, is not that JSON or is of a format not read. */
    private static Optional<InvocationReportFile.Report> theReportAtTheTop(Path folder) {
        try {
            Path file = folder.resolve(InvocationReportFile.FILE_NAME);
            if (!Files.isRegularFile(file)) {
                return Optional.empty();
            }
            InvocationReportFile.Report report = InvocationReportFile.read(Files.readString(file, StandardCharsets.UTF_8));
            return isThatJson(report) ? Optional.of(report) : Optional.empty();
        } catch (IOException | IllegalArgumentException | UncheckedIOException unreadable) {
            return Optional.empty();
        }
    }

    /**
     * Whether {@code report}, read as of the format, is that JSON as far as the window draws it (ADR-362 §8): an
     * invocation with its start and its last write, every step named and every fault typed.
     */
    private static boolean isThatJson(InvocationReportFile.Report report) {
        return report.invocation() != null
                && report.invocation().started() != null
                && report.invocation().writtenAt() != null
                && (report.steps() == null || report.steps().stream().allMatch(each -> each != null && each.name() != null))
                && (report.faults() == null || report.faults().stream().allMatch(each -> each != null && each.type() != null));
    }

    /** The report at the top of {@code folder} where it is {@code child}'s own, as ADR-362 §8 accepts it. */
    private static Optional<InvocationReportFile.Report> theChildsOwnReport(Path folder, ControlPanelState.Watched child) {
        return theReportAtTheTop(folder).filter(report -> report.invocation() != null
                && report.invocation().pid() == child.pid()
                && !report.invocation().started().isBefore(child.notBefore().truncatedTo(ChronoUnit.MILLIS)));
    }

    /**
     * Reads the working directory's {@code report.json} for the invocation the window watches (ADR-362 §8): its own
     * child's while that runs, once as it ends, and a foreign holder's while its holder line is held. A report is drawn
     * only where it is that invocation's; until then the rows, the legs and the charts stand as before any report.
     */
    private void readReport(boolean runs, Optional<Ending> ending, ControlPanelState.Holders holders) {
        Optional<Path> folder = workingDirectory();
        if (folder.isEmpty()) {
            return;
        }
        Optional<ControlPanelState.Watched> child = state.watchedChild();
        boolean justEnded = ending.isPresent() && ending.get() != reportedEnding;
        ControlPanelState.Watched who;
        boolean ownChild = child.isPresent() && (runs || justEnded);
        if (ownChild) {
            who = child.get();
        } else {
            Optional<ControlPanelState.Watched> foreign = state.watchedHolder(folder);
            if (foreign.isEmpty()) {
                // no invocation is watched: its holder let go, or it ended; nothing of it stands in the header (ADR-432 §8)
                live.hide();
                watching = null;
                return;
            }
            who = foreign.get();
        }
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
            readStepCharts();
            live.says(InvocationsStatusLine.WAITING);
            ticksSinceProgress = options.intervalSeconds();
        }
        if (!ownChild) {
            justEnded = false;
        }
        ticksSinceProgress++;
        if (!fresh && !justEnded && ticksSinceProgress < options.intervalSeconds()) {
            live.refreshStale(Instant.now());
            return;
        }
        ticksSinceProgress = 0;
        String how = ownChild && ending.isPresent() ? childWords(false, ending)
                : ownChild ? "" : "held by " + holders.workingDirectory().orElse("another invocation");
        readStepCharts();
        boolean drawn = readOnce(folder.get(), who, justEnded, how, ownChild ? ending : Optional.empty());
        watchedReportDrawn = watchedReportDrawn || drawn;
        if (justEnded) {
            reportedEnding = ending.get();
            // the ending panel says how it ended, whether or not a report of its own was drawn (ADR-432 §8)
            live.hide();
        }
    }

    /** Reads the file once; whether a report that is the watched invocation's was drawn. */
    private boolean readOnce(Path folder, ControlPanelState.Watched who, boolean childEnded, String howItEnded,
            Optional<Ending> endingOfItsChild) {
        try {
            Path file = folder.resolve(InvocationReportFile.FILE_NAME);
            if (!Files.isRegularFile(file)) {
                return false;
            }
            InvocationReportFile.Report report = InvocationReportFile.read(Files.readString(file, StandardCharsets.UTF_8));
            if (!isThatJson(report)) {
                return false;
            }
            InvocationReportFile.Invocation invocation = report.invocation();
            if (invocation.pid() != who.pid()
                    || invocation.started().isBefore(who.notBefore().truncatedTo(ChronoUnit.MILLIS))) {
                return false;
            }
            if (endingOfItsChild.isPresent() && report.closing() != null) {
                // how its child ended is the closing line of the report it wrote, not the last line of its output (ADR-362 section 8)
                closedAs = endingOfItsChild.get();
                closingOfItsReport = report.closing();
                howItEnded = childWords(false, endingOfItsChild);
            }
            outputPanel.fileNamedBy(folder, invocation.id(), state::letGo);
            // a child that ended before its last write leaves no step of its report running (ADR-387 section 1)
            String endedAs = childEnded && endingOfItsChild.isPresent() && !report.ended()
                    ? endingOfItsChild.get().howItEnded() == HowItEnded.STOPPED ? StepsChart.STOPPED : StepsChart.FAILED
                    : null;
            steps.show(report, endedAs);
            architectureWindow.show(report, endedAs);
            live.shows(report, Instant.now(), childEnded);
            return true;
        } catch (InvocationReportFile.FormatNotKnownException notKnown) {
            say(notKnown.getMessage());
        } catch (IOException | IllegalArgumentException unreadable) {
            // a file not there, not readable or not that JSON leaves the window as it was
        }
        return false;
    }

    /** Whether the child runs now, which closing the window asks about once (ADR-344 §7). */
    boolean childRuns() {
        return state.childRuns();
    }

    /** Whether the window may close, as far as an unsaved edit of the profile is concerned: asked over the window (ADR-389 §4). */
    boolean profileAllowsClosing() {
        return profileWindow.mayClose(dialogs);
    }

    /** Where the window is closed: the clock stops with it. */
    void closed() {
        timeline.stop();
        clock.stop();
        profileWindow.close();
        analysisReportsWindow.close();
        architectureWindow.close();
    }
}
