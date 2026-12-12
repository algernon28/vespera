package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Accordion;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.assertj.core.api.Assumptions;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Architecture window (ADR-442 §1, §3, §5 to §7): opened from the sidebar's last section, a stage of its own with
 * no owner and no modality, the same one brought back and placed where it was left, closed with the cockpit; lit by the
 * report the cockpit reads, its line saying what runs, every text a selectable text at 4.5:1 against its box in either
 * theme as the switch moves; moving with motion on and not off nor while hidden; scaled to the window, or at its own
 * size with the 100% toggle.
 *
 * <p>Each test shows the cockpit as the control panel shows it, on the Headless platform (ADR-342 §6), and finds the
 * Architecture window among the toolkit's windows by its drawing. That opening it again brings it to the front and
 * gives it the focus is held by no test: the Headless platform reports every window focused and keeps no order of
 * windows a test can read. That *Motion: as the system* follows the system is held by none either: the Headless
 * platform reports no reduced motion and offers no way to set it.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("878")
@Link(name = "ADR-442", url = Adr.THE_ARCHITECTURE_WINDOW_LIGHTS_WHAT_RUNS, type = "adr")
class TheArchitectureWindowTest {

    private static final String ITS_TITLE = "Architecture";

    /** Where the test moves the window to, and how large it makes it: inside the Headless platform's screen. */
    private static final Placed MOVED_TO = new Placed(40, 30, 700, 500);

    /** The report the sleeping child is said to have written: extraction running, 37 of 100 done. */
    private static final String EXTRACTING = "{\"ended\": false, \"steps\": ["
            + "{\"name\": \"census\", \"state\": \"finished\", \"done\": null, \"total\": null},"
            + "{\"name\": \"byte-level-reduction\", \"state\": \"finished\", \"done\": null, \"total\": null},"
            + "{\"name\": \"extraction\", \"state\": \"running\", \"done\": 37, \"total\": 100}], \"charts\": []}";

    /** The report of a run stopped at a gate in content redundancy, its signatures waiting on a value: ended. */
    private static final String AT_A_GATE = "{\"ended\": true, \"steps\": ["
            + "{\"name\": \"census\", \"state\": \"finished\", \"done\": null, \"total\": null},"
            + "{\"name\": \"byte-level-reduction\", \"state\": \"finished\", \"done\": null, \"total\": null},"
            + "{\"name\": \"extraction\", \"state\": \"finished\", \"done\": null, \"total\": null},"
            + "{\"name\": \"content-census\", \"state\": \"finished\", \"done\": null, \"total\": null},"
            + "{\"name\": \"redundancy-signature\", \"state\": \"stopped at a gate\", \"done\": null,"
            + " \"total\": null}], \"charts\": []}";

    /** The faintest a running outline gets as it pulses, half way through its cycle, and a gate's, half as deep. */
    private static final double RUNNING_AT_ITS_FAINTEST = 0.35;

    private static final double AT_A_GATE_AT_ITS_FAINTEST = 1 - (1 - RUNNING_AT_ITS_FAINTEST) / 2;

    /** A generation run's folder, as the trees under the working directory's {@code deliverable} folder are named. */
    private static final String A_RUN = "abcdef0123456789";

    /** WCAG AA's least contrast for text. */
    private static final double AA = 4.5;

    /** Where a window stands and how large it is. */
    private record Placed(double x, double y, double width, double height) {
    }

    /**
     * How far inside its box every text and logo of a part lies: the thickest outline a state draws, the inner line of
     * a part at a gate, 2 px wide and 4 px inside the edge, ends 6 px inside it.
     */
    private static final double CLEAR_OF_THE_OUTLINE = 6;

    /** How far a running stage has got as every part is drawn running: the most the steps chart says while it runs. */
    private static final String HOW_FAR = "99%";

    /**
     * Each logo the drawing carries, by its name, and the colour its brand records, empty for Docling's, a picture of
     * many colours: in the order of the parts that carry them, the Docker group's last.
     */
    private static final Map<String, String> BRANDS = brands();

    /** The part each logo but Docker's stands in, by the logo's name. */
    private static final Map<String, Architecture.Part> CARRIED_BY = Map.of("docling", Architecture.Part.DOCLING,
            "ollama", Architecture.Part.OLLAMA, "sqlite", Architecture.Part.LEDGER, "nvidia", Architecture.Part.GPU,
            "confluence", Architecture.Part.CONFLUENCE);

    /**
     * A logo as drawn: whether it lies where it belongs, whether its mark is drawn, the colour of its mark, null for a
     * picture, the colour of its tile, and whether it lies inside its box's padding and over none of the texts beside it.
     */
    private record Logo(String name, boolean inItsPlace, boolean drawn, Color mark, Color tile, boolean clearOfTexts) {
    }

    private static Map<String, String> brands() {
        Map<String, String> brands = new java.util.LinkedHashMap<>();
        brands.put("docling", "");
        brands.put("ollama", "#000000");
        brands.put("sqlite", "#003b57");
        brands.put("nvidia", "#76b900");
        brands.put("confluence", "#172b4d");
        brands.put("docker", "#2496ed");
        return java.util.Collections.unmodifiableMap(brands);
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("The sidebar's last section opens the Architecture window, apart from the control panel's and not modal, the same one brought back where it was left, and closing the control panel closes it")
    void theArchitectureOpensFromTheLastSectionInAWindowOfItsOwn(@TempDir Path folder) throws Exception {
        int before;
        String lastSection;
        Stage opened;
        Object owner;
        Modality modality;
        boolean resizable;
        String title;
        boolean showingAfterClosingIt;
        List<Stage> afterOpeningAgain;
        Placed placedAgain;
        boolean cockpitShowing;
        boolean architectureShowing;
        try (WindowForTests window = WindowForTests.shown(aStateOver(folder))) {
            before = window.architectureWindows().size();
            lastSection = window.read(root -> WindowForTests.node(root, "sidebar", Accordion.class).getPanes()
                    .getLast().getId());
            window.openArchitecture();
            opened = window.architectureWindow();
            owner = HeadlessToolkit.onTheToolkit(opened::getOwner);
            modality = HeadlessToolkit.onTheToolkit(opened::getModality);
            resizable = HeadlessToolkit.onTheToolkit(opened::isResizable);
            title = HeadlessToolkit.onTheToolkit(opened::getTitle);
            HeadlessToolkit.onTheToolkit(() -> {
                opened.setX(MOVED_TO.x());
                opened.setY(MOVED_TO.y());
                opened.setWidth(MOVED_TO.width());
                opened.setHeight(MOVED_TO.height());
                return null;
            });
            showingAfterClosingIt = WindowForTests.closeAsTheOperatorDoes(opened);
            window.openArchitecture();
            afterOpeningAgain = window.architectureWindows();
            placedAgain = HeadlessToolkit.onTheToolkit(() -> placeOf(opened));
            cockpitShowing = window.closedAsTheOperatorDoesAndAwaited();
            architectureShowing = HeadlessToolkit.onTheToolkit(opened::isShowing);
        }

        claim("no Architecture window was open before it was asked for, and Architecture is the sidebar's last section",
                () -> {
                    assertThat(before).isZero();
                    assertThat(lastSection).isEqualTo("architecture");
                });
        claim("its button opens one window apart from the control panel's, with no owner and no modality, resizable"
                        + " and titled Architecture",
                () -> {
                    assertThat(owner).isNull();
                    assertThat(modality).isEqualTo(Modality.NONE);
                    assertThat(resizable).isTrue();
                    assertThat(title).isEqualTo(ITS_TITLE);
                });
        claim("closed by its close button, asking nothing, it closes; opened again, it is the same window, where and"
                        + " as large as it was left",
                () -> {
                    assertThat(showingAfterClosingIt).isFalse();
                    assertThat(afterOpeningAgain).containsExactly(opened);
                    assertThat(placedAgain).isEqualTo(MOVED_TO);
                });
        claim("closing the control panel's window closes the Architecture window with it",
                () -> {
                    assertThat(cockpitShowing).isFalse();
                    assertThat(architectureShowing).isFalse();
                });
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("A report the control panel reads with extraction running lights its stage, with its word and how far it has got, and the line names the step; every text is selectable and stands at AA against its box, in the light and the dark theme")
    void aReportReadLightsTheDrawingAndTheLine(@TempDir Path folder) throws Exception {
        List<String> stageTwo;
        String words;
        String now;
        List<String> stageThree;
        List<String> labels;
        List<String> editable;
        int selectable;
        boolean darkAtFirst;
        boolean darkWithTheCockpit;
        double leastLight;
        double leastDark;
        try (WindowForTests window = WindowForTests.readingEverySecond(folder)) {
            window.reportWritten(folder, EXTRACTING);
            window.awaiting(root -> WindowForTests.node(root, "step-extraction", Node.class).lookupAll(".text-field")
                    .stream().map(each -> ((TextInputControl) each).getText()).toList(),
                    texts -> texts.stream().anyMatch(text -> text.startsWith("running")));
            window.openArchitecture();
            stageTwo = window.awaitingArchitecture(root -> styleOf(root, "stage-2"),
                    classes -> classes.contains("lit-running"));
            words = window.readArchitecture(root -> textOf(root, "architecture-words-stage-2"));
            now = window.readArchitecture(root -> textOf(root, "architecture-now"));
            stageThree = window.readArchitecture(root -> styleOf(root, "stage-3"));
            labels = window.readArchitecture(root -> outsideAControl(root).stream()
                    .filter(Label.class::isInstance).map(each -> ((Label) each).getText())
                    .filter(text -> text != null && !text.isBlank()).toList());
            editable = window.readArchitecture(root -> HeadlessToolkit.everyNodeUnder(root).stream()
                    .filter(TextInputControl.class::isInstance).map(TextInputControl.class::cast)
                    .filter(text -> !(text instanceof SelectableText) || text.isEditable()).map(TextInputControl::getText)
                    .toList());
            selectable = window.readArchitecture(root -> (int) HeadlessToolkit.everyNodeUnder(root).stream()
                    .filter(SelectableText.class::isInstance).count());
            darkAtFirst = window.readArchitecture(TheArchitectureWindowTest::dark);
            leastLight = window.readArchitecture(TheArchitectureWindowTest::leastContrastInABox);
            window.act(root -> WindowForTests.node(root, "theme-toggle", ToggleButton.class).setSelected(true));
            darkWithTheCockpit = window.readArchitecture(TheArchitectureWindowTest::dark);
            leastDark = window.readArchitecture(TheArchitectureWindowTest::leastContrastInABox);
        }

        claim("stage 2 reads running, with the running word, and stage 3, whose steps have not begun, does not",
                () -> {
                    assertThat(stageTwo).contains("lit-running");
                    assertThat(words).isEqualTo(Architecture.Lit.RUNNING.words());
                    assertThat(stageThree).doesNotContain("lit-running").contains("lit-waiting");
                });
        claim("the line above the drawing names the stage, the step and how far it has got, 37 of 100",
                () -> assertThat(now).startsWith("Now: stage 2 Extraction, step extraction 37%"));
        claim("the window shows no label with words, and every text input in it is a selectable text, not editable,"
                        + " the drawing's texts among them",
                () -> {
                    assertThat(labels).isEmpty();
                    assertThat(editable).isEmpty();
                    assertThat(selectable).isGreaterThan(Architecture.Part.values().length);
                });
        claim("the window follows the control panel's theme switch into the dark theme",
                () -> assertThat(List.of(darkAtFirst, darkWithTheCockpit)).containsExactly(false, true));
        claim("every text drawn in a part stands at 4.5:1 or more against the part's fill, in the light theme and in"
                        + " the dark",
                () -> {
                    assertThat(leastLight).isGreaterThanOrEqualTo(AA);
                    assertThat(leastDark).isGreaterThanOrEqualTo(AA);
                });
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("The drawing moves with motion on and not with it off, stops while the window is hidden, and is scaled to the window, or drawn at its own size with 100%")
    void motionFollowsTheSwitchStopsWhileHiddenAndTheDrawingFitsOrStandsAtFullSize(@TempDir Path folder)
            throws Exception {
        boolean asTheSystem;
        boolean off;
        boolean on;
        boolean hidden;
        double fitted;
        double fullSize;
        ScrollPane.ScrollBarPolicy barsFitted;
        ScrollPane.ScrollBarPolicy barsAtFullSize;
        try (WindowForTests window = WindowForTests.shown(aStateOver(folder))) {
            window.openArchitecture();
            Stage opened = window.architectureWindow();
            asTheSystem = window.readArchitecture(root -> drawing(root).moving());
            off = window.readArchitecture(root -> {
                motion(root).getSelectionModel().select(ArchitectureWindow.MOTION_OFF);
                return drawing(root).moving();
            });
            on = window.readArchitecture(root -> {
                motion(root).getSelectionModel().select(ArchitectureWindow.MOTION_ON);
                return drawing(root).moving();
            });
            HeadlessToolkit.onTheToolkit(() -> {
                opened.setWidth(MOVED_TO.width());
                opened.setHeight(MOVED_TO.height());
                return null;
            });
            // the platform lays the smaller window out on a pulse of its own, so the scale is read until it follows
            fitted = window.awaitingArchitecture(root -> drawing(root).scale(), scale -> scale < 1);
            barsFitted = window.readArchitecture(root -> scroll(root).getHbarPolicy());
            fullSize = window.readArchitecture(root -> {
                WindowForTests.node(root, "architecture-full-size", ToggleButton.class).setSelected(true);
                return drawing(root).scale();
            });
            barsAtFullSize = window.readArchitecture(root -> scroll(root).getHbarPolicy());
            ArchitectureView view = window.readArchitecture(TheArchitectureWindowTest::drawing);
            WindowForTests.closeAsTheOperatorDoes(opened);
            hidden = HeadlessToolkit.onTheToolkit(view::moving);
        }

        claim("as the system, which reports no reduced motion here, the drawing moves; with motion off it stands still,"
                        + " and with it on it moves again",
                () -> assertThat(List.of(asTheSystem, off, on)).containsExactly(true, false, true));
        claim("the window hidden, the drawing stands still though motion is on", () -> assertThat(hidden).isFalse());
        claim("in a window smaller than the drawing, the drawing is scaled down to fit it, with no scroll bar",
                () -> {
                    assertThat(fitted).isLessThan(1);
                    assertThat(barsFitted).isEqualTo(ScrollPane.ScrollBarPolicy.NEVER);
                });
        claim("with 100% pressed, it is drawn at its own size and the window scrolls over it",
                () -> {
                    assertThat(fullSize).isEqualTo(1);
                    assertThat(barsAtFullSize).isEqualTo(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                });
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("Each wire points the way data goes, and while it carries data its arrows run that way, both ways to a container")
    void dataRunsAlongItsWiresAsArrowsTheWayItGoes(@TempDir Path folder) throws Exception {
        List<String> arrowsFlowing;
        List<String> backArrows;
        List<Runner> doclingThereEarly;
        List<Runner> doclingThereLater;
        List<Runner> doclingBackEarly;
        List<Runner> doclingBackLater;
        List<Runner> archive;
        List<Runner> ollama;
        try (WindowForTests window = WindowForTests.readingEverySecond(folder)) {
            window.reportWritten(folder, EXTRACTING);
            window.awaiting(root -> WindowForTests.node(root, "step-extraction", Node.class).lookupAll(".text-field")
                    .stream().map(each -> ((TextInputControl) each).getText()).toList(),
                    texts -> texts.stream().anyMatch(text -> text.startsWith("running")));
            window.openArchitecture();
            window.awaitingArchitecture(root -> styleOf(root, "stage-2"), classes -> classes.contains("lit-running"));
            // with motion off the drawing is posed by hand, a quarter and then half of a pulse's cycle on, each pose
            // read in the same pass as it is set, before the once-a-second reading draws the drawing again
            window.readArchitecture(root -> {
                motion(root).getSelectionModel().select(ArchitectureWindow.MOTION_OFF);
                return null;
            });
            arrowsFlowing = window.readArchitecture(root -> HeadlessToolkit.everyNodeUnder(root).stream()
                    .filter(node -> node.getStyleClass().contains("architecture-arrow"))
                    .filter(node -> node.getStyleClass().contains("flowing")).map(Node::getId).sorted().toList());
            backArrows = window.readArchitecture(root -> HeadlessToolkit.everyNodeUnder(root).stream()
                    .map(Node::getId).filter(id -> id != null && id.startsWith("architecture-arrow-")
                            && id.endsWith("-back")).sorted().toList());
            doclingThereEarly = window.readArchitecture(root -> runners(root, 0.25, "docling"));
            doclingBackEarly = window.readArchitecture(root -> runners(root, 0.25, "docling-back"));
            archive = window.readArchitecture(root -> runners(root, 0.25, "archive"));
            ollama = window.readArchitecture(root -> runners(root, 0.25, "ollama"));
            doclingThereLater = window.readArchitecture(root -> runners(root, 0.5, "docling"));
            doclingBackLater = window.readArchitecture(root -> runners(root, 0.5, "docling-back"));
        }

        claim("extraction running, the arrowheads in the accent are those of the wires it sends data along: from the"
                        + " archive into the application, from stage 2 to the ledger, to the reports, and to Docling and"
                        + " back; not Ollama's, nor Ollama's to the GPU, Ollama standing idle",
                () -> assertThat(arrowsFlowing).contains("architecture-arrow-archive", "architecture-arrow-stage-2",
                        "architecture-arrow-reports", "architecture-arrow-docling", "architecture-arrow-docling-back")
                        .doesNotContain("architecture-arrow-ollama", "architecture-arrow-stage-3",
                                "architecture-arrow-ollama-gpu", "architecture-arrow-deliverable"));
        claim("each wire data goes along both ways has its second arrowhead, the short one between Ollama and the GPU"
                        + " too",
                () -> assertThat(backArrows).containsExactlyInAnyOrder("architecture-arrow-docling-back",
                        "architecture-arrow-ollama-back", "architecture-arrow-docling-gpu-back",
                        "architecture-arrow-ollama-gpu-back"));
        claim("the archive's runners point right, into the application",
                () -> assertThat(shown(archive)).isNotEmpty().allMatch(runner -> runner.rotate() == 0));
        claim("Docling's runners point down to it in one lane and up from it in the other, beside each other",
                () -> {
                    assertThat(shown(doclingThereEarly)).isNotEmpty().allMatch(runner -> runner.rotate() == 90);
                    assertThat(shown(doclingBackEarly)).isNotEmpty().allMatch(runner -> runner.rotate() == -90);
                    assertThat(shown(doclingThereEarly).getFirst().x())
                            .isNotEqualTo(shown(doclingBackEarly).getFirst().x());
                });
        claim("as the cycle goes on, the runners to Docling move down and those back move up",
                () -> {
                    assertThat(doclingThereLater.get(1).y()).isGreaterThan(doclingThereEarly.get(1).y());
                    assertThat(doclingBackLater.get(1).y()).isLessThan(doclingBackEarly.get(1).y());
                });
        claim("Ollama, which extraction does not call, shows no runner", () -> assertThat(shown(ollama)).isEmpty());
    }

    @Test
    @Story("The Architecture window lights what runs")
    @Link(name = "ADR-451", url = Adr.A_PART_STOPPED_AT_A_GATE_PULSES, type = "adr")
    @DisplayName("A part stopped at a gate pulses half as deep as a running one with motion on, no arrow running, and stands still with motion off")
    void aPartAtAGatePulsesHalfAsDeepAsARunningOneAndStandsStillWithMotionOff(@TempDir Path folder)
            throws Exception {
        double gateHalfWay;
        List<Double> finishedHalfWay;
        List<Runner> runnersShown;
        List<Double> gateWithMotionOff;
        try (WindowForTests window = WindowForTests.readingEverySecond(folder)) {
            window.reportWritten(folder, AT_A_GATE);
            window.openArchitecture();
            window.awaitingArchitecture(root -> styleOf(root, "stage-4"), classes -> classes.contains("lit-gate"));
            // each pose is read in the same pass as it is set, before the timeline or the reading moves it again
            gateHalfWay = window.readArchitecture(root -> {
                motion(root).getSelectionModel().select(ArchitectureWindow.MOTION_ON);
                drawing(root).pose(0.5);
                return outlineOf(root, "stage-4");
            });
            finishedHalfWay = window.readArchitecture(root -> {
                drawing(root).pose(0.5);
                return List.of(outlineOf(root, "stage-0"), outlineOf(root, "stage-1"), outlineOf(root, "stage-2"),
                        outlineOf(root, "stage-3"));
            });
            runnersShown = window.readArchitecture(root -> HeadlessToolkit.everyNodeUnder(root).stream()
                    .filter(node -> node.getId() != null && node.getId().startsWith("architecture-runners-"))
                    .map(node -> node.getId().substring("architecture-runners-".length()))
                    .flatMap(lane -> shown(runners(root, 0.5, lane)).stream()).toList());
            gateWithMotionOff = window.readArchitecture(root -> {
                motion(root).getSelectionModel().select(ArchitectureWindow.MOTION_OFF);
                List<Double> opacities = new ArrayList<>();
                for (double at : new double[] {0, 0.25, 0.5, 0.75}) {
                    drawing(root).pose(at);
                    opacities.add(outlineOf(root, "stage-4"));
                }
                return opacities;
            });
        }

        claim("with motion on, half way through its cycle, content redundancy's outline, at a gate, stands at "
                        + AT_A_GATE_AT_ITS_FAINTEST + ", half as deep as a running outline's " + RUNNING_AT_ITS_FAINTEST,
                () -> assertThat(gateHalfWay).isCloseTo(AT_A_GATE_AT_ITS_FAINTEST, Offset.offset(1e-9)));
        claim("the four stages finished before it stand at their full opacity",
                () -> assertThat(finishedHalfWay).containsOnly(1.0));
        claim("no wire carries data at a gate, so no runner shows", () -> assertThat(runnersShown).isEmpty());
        claim("with motion off, its outline stands at its full opacity at every point of the cycle",
                () -> assertThat(gateWithMotionOff).containsOnly(1.0));
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("A publish lights the destinations it was started with, and no box ticked while it runs")
    void aPublishLightsTheDestinationsItWasStartedWithAndNoBoxTickedSince(@TempDir Path folder) throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        for (String destination : List.of("confluence", "website")) {
            Path rendering = Files.createDirectories(working.resolve("deliverable").resolve(A_RUN).resolve(destination));
            Files.writeString(rendering.resolve(ChildCommand.DESTINATION_LISTS.get(destination)), "{}");
        }
        // every Confluence value a publish reads, so that Confluence's box is enabled and ticked (ADR-487 §2)
        String profile = null;
        for (Map.Entry<ProfileKey, String> value : List.of(
                Map.entry(ProfileKey.CONFLUENCE_BASE_URL, "https://example.atlassian.net"),
                Map.entry(ProfileKey.CONFLUENCE_SPACE_KEY, "KT"),
                Map.entry(ProfileKey.CONFLUENCE_FOLDER_TITLE, "Release notes"),
                Map.entry(ProfileKey.CONFLUENCE_EMAIL, "someone@example.com"))) {
            profile = ProfileEdit.rewrite(Optional.ofNullable(profile), value.getKey(), value.getValue(), "set by the test");
        }
        Files.writeString(working.resolve(ProfileEdit.FILE_NAME), profile);
        List<String> confluence;
        List<String> websiteAfterTicking;
        try (WindowForTests window = WindowForTests.shown(aStateOver(folder))) {
            window.dialogs.typed = Optional.of("a-token");
            window.awaiting(root -> root.lookup("#publish-to-website") != null
                    && root.lookup("#publish-to-confluence") instanceof CheckBox box && !box.isDisabled()
                    && box.isSelected(), drawn -> drawn);
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            window.openArchitecture();
            confluence = window.awaitingArchitecture(root -> styleOf(root, "confluence"),
                    classes -> classes.contains("lit-running"));
            window.act(root -> WindowForTests.node(root, "publish-to-website", CheckBox.class).setSelected(true));
            // the window reads what it lights once a second: two readings pass before the website is looked at
            Thread.sleep(2_500);
            websiteAfterTicking = window.readArchitecture(root -> styleOf(root, "website"));
        }

        claim("a publish started with Confluence alone ticked lights Confluence running",
                () -> assertThat(confluence).contains("lit-running"));
        claim("the website's box ticked while it runs lights nothing: the publish never named it",
                () -> assertThat(websiteAfterTicking).contains("lit-idle"));
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("A new invocation watched clears the drawing, as it clears the steps chart, until its own report is read")
    void aNewInvocationClearsTheDrawingAsItClearsTheStepsChart(@TempDir Path folder) throws Exception {
        List<String> running;
        List<String> stopped;
        List<String> afterTheNextStart;
        try (WindowForTests window = WindowForTests.readingEverySecond(folder)) {
            window.reportWritten(folder, EXTRACTING);
            window.openArchitecture();
            running = window.awaitingArchitecture(root -> styleOf(root, "stage-2"),
                    classes -> classes.contains("lit-running"));
            window.state.stop();
            stopped = window.awaitingArchitecture(root -> styleOf(root, "stage-2"),
                    classes -> classes.contains("lit-stopped"));
            Optional<String> refusal = window.state.start(ControlPanelState.Start.RUN, new ArrayList<>());
            Assumptions.assumeThat(refusal).as("the second sleeping child is started").isEmpty();
            // the new child writes no report: what the drawing shows is what the cockpit cleared it to
            afterTheNextStart = window.awaitingArchitecture(root -> styleOf(root, "stage-2"),
                    classes -> classes.contains("lit-waiting"));
        }

        claim("the stopped run's stage 2 reads stopped",
                () -> {
                    assertThat(running).contains("lit-running");
                    assertThat(stopped).contains("lit-stopped");
                });
        claim("a new run watched, its report not yet read, leaves stage 2 waiting and not the stopped run's",
                () -> assertThat(afterTheNextStart).contains("lit-waiting").doesNotContain("lit-stopped"));
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("In every state a part can be in, every text of every part fits inside its box, clear of its outline, and none is cut")
    @Link(name = "ADR-447", url = Adr.THE_ARCHITECTURE_WINDOWS_TEXTS_FIT_AND_THE_PRODUCTS_CARRY_THEIR_LOGOS, type = "adr")
    void everyTextOfAPartFitsItsBoxClearOfItsOutlineInEveryState(@TempDir Path folder) throws Exception {
        Map<Architecture.Lit, List<String>> misfits = new EnumMap<>(Architecture.Lit.class);
        try (WindowForTests window = WindowForTests.shown(aStateOver(folder))) {
            window.openArchitecture();
            for (Architecture.Lit lit : Architecture.Lit.values()) {
                misfits.put(lit, window.readArchitecture(root -> misfitsOfEveryPartLit(root, lit)));
            }
        }

        claim("in each of the " + Architecture.Lit.values().length + " states a part can be in, every part drawn in it"
                        + " and a running stage showing how far it has got, every text of every part lies "
                        + CLEAR_OF_THE_OUTLINE + " px or more inside its box, clear of the thickest outline a state draws,"
                        + " and no text shows the mark of a line cut short",
                () -> assertThat(misfits).allSatisfy((lit, found) -> assertThat(found)
                        .as("the texts that do not fit with every part %s", lit.name().toLowerCase(java.util.Locale.ROOT))
                        .isEmpty()));
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("Docling, Ollama, the SQLite ledger, the GPU, Confluence and the Docker group carry their official logos, in their brands' colours on a white tile in either theme")
    @Link(name = "ADR-447", url = Adr.THE_ARCHITECTURE_WINDOWS_TEXTS_FIT_AND_THE_PRODUCTS_CARRY_THEIR_LOGOS, type = "adr")
    void theProductsPartsCarryTheirOfficialLogosOnAWhiteTile(@TempDir Path folder) throws Exception {
        List<Logo> light;
        List<Logo> dark;
        try (WindowForTests window = WindowForTests.shown(aStateOver(folder))) {
            window.openArchitecture();
            light = window.readArchitecture(TheArchitectureWindowTest::logosOf);
            window.act(root -> WindowForTests.node(root, "theme-toggle", ToggleButton.class).setSelected(true));
            dark = window.readArchitecture(TheArchitectureWindowTest::logosOf);
        }

        claim("Docling, Ollama, the ledger, the GPU and Confluence each hold their product's logo inside their box, and"
                        + " the Docker group its own left of its title",
                () -> assertThat(light).extracting(Logo::name, Logo::inItsPlace).containsExactlyElementsOf(
                        BRANDS.keySet().stream().map(name -> org.assertj.core.groups.Tuple.tuple(name, true)).toList()));
        claim("each logo is drawn: Docling's picture loaded, and each other mark filled with its brand's own colour",
                () -> {
                    assertThat(light).allMatch(Logo::drawn, "drawn");
                    assertThat(light).extracting(Logo::name, Logo::mark).containsExactlyElementsOf(BRANDS.entrySet()
                            .stream().map(brand -> org.assertj.core.groups.Tuple.tuple(brand.getKey(),
                                    brand.getValue().isEmpty() ? null : Color.web(brand.getValue())))
                            .toList());
                });
        claim("each logo stands on a white tile, in the light theme and in the dark, and keeps its brand's colour in both",
                () -> {
                    assertThat(light).extracting(Logo::tile).containsOnly(Color.WHITE);
                    assertThat(dark).extracting(Logo::tile).containsOnly(Color.WHITE);
                    assertThat(dark).extracting(Logo::mark).containsExactlyElementsOf(
                            light.stream().map(Logo::mark).toList());
                });
        claim("each logo lies " + CLEAR_OF_THE_OUTLINE + " px or more inside its box and over none of its texts, the"
                        + " Docker group's over none of its title",
                () -> assertThat(light).allMatch(Logo::clearOfTexts, "clear of the texts"));
    }

    @Test
    @Story("The Architecture window lights what runs")
    @DisplayName("A window nothing holds any more is let go: the system's motion setting it follows does not hold it")
    void aWindowNothingHoldsIsLetGo() throws Exception {
        WeakReference<ArchitectureWindow> held = HeadlessToolkit.onTheToolkit(() -> new WeakReference<>(
                new ArchitectureWindow(new BorderPane(), () -> Architecture.Child.NONE, () -> null, () -> false)));
        boolean letGo = false;
        for (int tries = 0; tries < 50 && !letGo; tries++) {
            System.gc();
            Thread.sleep(20);
            letGo = held.get() == null;
        }
        boolean collected = letGo;

        claim("a window built and then held by nothing is collected, so that each control panel a run builds goes with"
                + " its own, and none piles up behind the system's setting", () -> assertThat(collected).isTrue());
    }

    // ---- what the tests share

    private static ControlPanelState aStateOver(Path folder) throws IOException {
        ControlPanelState state = WindowForTests.aState(folder, SleepingJar.runtime());
        state.hold(new LaunchValues(Files.createDirectories(folder.resolve("corpus")).toString(),
                Files.createDirectories(folder.resolve("working")).toString(), "", "", "", "", "", ""));
        return state;
    }

    /** A runner of a wire's lane as drawn: whether it shows, where, and which way it points, in degrees from right. */
    private record Runner(boolean visible, double x, double y, double rotate) {
    }

    /** The runners of the lane {@code architecture-runners-<lane>}, in their order along it, the drawing posed {@code at}. */
    private static List<Runner> runners(Parent root, double at, String lane) {
        drawing(root).pose(at);
        return WindowForTests.node(root, "architecture-runners-" + lane, Group.class).getChildren().stream()
                .map(node -> new Runner(node.isVisible(), node.getLayoutX(), node.getLayoutY(), node.getRotate()))
                .toList();
    }

    private static List<Runner> shown(List<Runner> runners) {
        return runners.stream().filter(Runner::visible).toList();
    }

    /** The opacity of part {@code part}'s outline, the one that pulses. */
    private static double outlineOf(Parent root, String part) {
        return WindowForTests.node(root, "architecture-" + part, Node.class).lookup(".architecture-outline")
                .getOpacity();
    }

    private static ArchitectureView drawing(Parent root) {
        return WindowForTests.node(root, WindowForTests.ARCHITECTURE_DRAWING, ArchitectureView.class);
    }

    @SuppressWarnings("unchecked")
    private static ChoiceBox<String> motion(Parent root) {
        return WindowForTests.node(root, "architecture-motion", ChoiceBox.class);
    }

    private static ScrollPane scroll(Parent root) {
        return WindowForTests.node(root, "architecture-scroll", ScrollPane.class);
    }

    private static List<String> styleOf(Parent root, String part) {
        return List.copyOf(WindowForTests.node(root, "architecture-" + part, Node.class).getStyleClass());
    }

    private static String textOf(Parent root, String id) {
        return WindowForTests.node(root, id, TextInputControl.class).getText();
    }

    /**
     * Every node under {@code root} that lies outside a control, a scroll's content being outside it: the texts of a
     * control, as a choice box's, are the control's own (ADR-364 §8).
     */
    private static List<Node> outsideAControl(Parent root) {
        List<Node> reached = new ArrayList<>();
        List<Node> toVisit = new ArrayList<>(List.of(root));
        while (!toVisit.isEmpty()) {
            Node node = toVisit.removeLast();
            reached.add(node);
            if (node instanceof ScrollPane scrolled) {
                toVisit.add(scrolled.getContent());
            } else if (!(node instanceof javafx.scene.control.Control) && node instanceof Parent parent) {
                toVisit.addAll(parent.getChildrenUnmodifiable());
            }
        }
        return reached;
    }

    /**
     * Every part drawn {@code lit}, a running stage showing {@link #HOW_FAR}, and each text of a part that lies less than
     * {@link #CLEAR_OF_THE_OUTLINE} inside its box or shows the mark of a line cut short, as its part, its text and where
     * it lies in its box.
     */
    private static List<String> misfitsOfEveryPartLit(Parent root, Architecture.Lit lit) {
        ArchitectureView drawing = drawing(root);
        Map<Architecture.Part, Architecture.Lit> parts = new EnumMap<>(Architecture.Part.class);
        for (Architecture.Part part : Architecture.Part.values()) {
            parts.put(part, lit);
        }
        drawing.draw(new Architecture.Lighting(Map.copyOf(parts), "", HOW_FAR));
        List<String> misfits = new ArrayList<>();
        for (Architecture.Part part : Architecture.Part.values()) {
            Region box = WindowForTests.node(root, "architecture-" + part.id(), Region.class);
            box.applyCss();
            box.layout();
            for (Node node : HeadlessToolkit.everyNodeUnder(box)) {
                if (node instanceof SelectableText.Line line && line.isVisible() && !line.getText().isBlank()) {
                    Bounds in = within(box, line);
                    if (!clear(box, in) || line.ellipsis().isVisible()) {
                        misfits.add(part.id() + " \"" + line.getText() + "\" from (" + Math.round(in.getMinX()) + ", "
                                + Math.round(in.getMinY()) + ") to (" + Math.round(in.getMaxX()) + ", "
                                + Math.round(in.getMaxY()) + ") in a box " + Math.round(box.getWidth()) + " by "
                                + Math.round(box.getHeight()) + (line.ellipsis().isVisible() ? ", cut short" : ""));
                    }
                }
            }
        }
        return misfits;
    }

    /** Each logo of {@link #BRANDS}, in its order, as drawn under {@code root}. */
    private static List<Logo> logosOf(Parent root) {
        List<Logo> logos = new ArrayList<>();
        for (String name : BRANDS.keySet()) {
            Optional<Node> found = HeadlessToolkit.nodeWithId(root, "architecture-logo-" + name);
            if (found.isEmpty() || !(found.get() instanceof Region tile)) {
                logos.add(new Logo(name, false, false, null, null, false));
                continue;
            }
            List<Node> under = HeadlessToolkit.everyNodeUnder(tile);
            boolean drawn = under.stream().anyMatch(node -> node instanceof ImageView picture && picture.getImage() != null
                    && !picture.getImage().isError() && picture.getImage().getWidth() > 0)
                    || under.stream().anyMatch(node -> node instanceof SVGPath path && path.getContent() != null
                            && !path.getContent().isBlank());
            Color mark = under.stream().filter(SVGPath.class::isInstance).map(node -> ((SVGPath) node).getFill())
                    .filter(Color.class::isInstance).map(Color.class::cast).findFirst().orElse(null);
            Color fill = tile.getBackground() == null || tile.getBackground().getFills().isEmpty() ? null
                    : tile.getBackground().getFills().getFirst().getFill() instanceof Color colour ? colour : null;
            boolean inItsPlace;
            boolean clear;
            if (CARRIED_BY.containsKey(name)) {
                Region box = WindowForTests.node(root, "architecture-" + CARRIED_BY.get(name).id(), Region.class);
                inItsPlace = HeadlessToolkit.everyNodeUnder(box).contains(tile);
                Bounds itsBounds = within(box, tile);
                clear = inItsPlace && clear(box, itsBounds) && HeadlessToolkit.everyNodeUnder(box).stream()
                        .filter(SelectableText.Line.class::isInstance).map(SelectableText.Line.class::cast)
                        .filter(line -> line.isVisible() && !line.getText().isBlank())
                        .noneMatch(line -> within(box, line).intersects(itsBounds));
            } else {
                Node title = WindowForTests.node(root, "architecture-group-" + name, Node.class);
                Bounds itsBounds = tile.localToScene(tile.getBoundsInLocal());
                Bounds titles = title.localToScene(title.getBoundsInLocal());
                inItsPlace = itsBounds.getMaxX() <= titles.getMinX() && itsBounds.getMaxY() > titles.getMinY()
                        && itsBounds.getMinY() < titles.getMaxY();
                clear = !itsBounds.intersects(titles);
            }
            logos.add(new Logo(name, inItsPlace, drawn, mark, fill, clear));
        }
        return logos;
    }

    /** Where {@code node} lies in {@code box}'s own coordinates, whatever scale the drawing is drawn at. */
    private static Bounds within(Region box, Node node) {
        return box.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
    }

    /** Whether {@code bounds}, in {@code box}'s coordinates, lie {@link #CLEAR_OF_THE_OUTLINE} or more inside it. */
    private static boolean clear(Region box, Bounds bounds) {
        double tolerance = 0.5;
        return bounds.getMinX() >= CLEAR_OF_THE_OUTLINE - tolerance && bounds.getMinY() >= CLEAR_OF_THE_OUTLINE - tolerance
                && bounds.getMaxX() <= box.getWidth() - CLEAR_OF_THE_OUTLINE + tolerance
                && bounds.getMaxY() <= box.getHeight() - CLEAR_OF_THE_OUTLINE + tolerance;
    }

    private static boolean dark(Parent root) {
        return root.getStyleClass().contains("dark");
    }

    /** The least contrast of a text drawn in a part against the part's fill, over every part. */
    private static double leastContrastInABox(Parent root) {
        List<Double> contrasts = new ArrayList<>();
        for (Architecture.Part part : Architecture.Part.values()) {
            Region box = WindowForTests.node(root, "architecture-" + part.id(), Region.class);
            Color fill = (Color) box.getBackground().getFills().getFirst().getFill();
            for (Node node : HeadlessToolkit.everyNodeUnder(box)) {
                if (node instanceof Text text && text.isVisible() && text.getText() != null && !text.getText().isBlank()
                        && text.getFill() instanceof Color ink) {
                    contrasts.add(contrast(ink, fill));
                }
            }
        }
        return contrasts.stream().mapToDouble(Double::doubleValue).min().orElse(0);
    }

    private static double contrast(Color one, Color other) {
        double lighter = Math.max(luminance(one), luminance(other));
        double darker = Math.min(luminance(one), luminance(other));
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double luminance(Color colour) {
        return 0.2126 * channel(colour.getRed()) + 0.7152 * channel(colour.getGreen())
                + 0.0722 * channel(colour.getBlue());
    }

    private static double channel(double value) {
        return value <= 0.03928 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private static Placed placeOf(Stage window) {
        return new Placed(window.getX(), window.getY(), window.getWidth(), window.getHeight());
    }
}
