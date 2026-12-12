package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Accordion;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import org.assertj.core.api.Assumptions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The cockpit's header spans the window above the sidebar and the main column, one row of five columns: the corpus
 * root, the working directory, the invocation and the database's size; Preflight's rows of the two folders and their
 * holders; the services, with Preflight's image and card rows beneath them; the models in force; and the theme switch.
 * It is as high as its tallest column, cuts nothing at the opening size and, too narrow, cuts only the paths, a
 * holder's words and a warning; and the sidebar holds no Preflight section (ADR-483).
 *
 * <p>One window, at the opening size over a corpus root and a working directory whose paths are each
 * {@value #PATH_LENGTH} characters, is shared by the claims that read it as it opens; a window whose check keeps another
 * image and whose card has no runtime and three warnings, and one made narrower, are each their own. The check is a
 * {@link RecordingDockerControl}'s, so nothing is asked of Docker.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1016")
@Link(name = "ADR-483", url = Adr.THE_HEADER_SPANS_THE_WINDOW_AND_HOLDS_PREFLIGHT_AND_THE_SIDEBAR_HOLDS_NO_PREFLIGHT_SECTION,
        type = "adr")
class TheHeaderSpansTheWindowTest {

    /** The longest path the opening size holds whole, the length of each folder's path here. */
    private static final int PATH_LENGTH = 64;

    /** How far two edges may lie apart and still be one, a pixel's rounding. */
    private static final double ONE_PIXEL = 1.0;

    /** A width too narrow for the header's five columns at their natural widths, wide enough for every text never cut. */
    private static final double TOO_NARROW = 1000;

    /** The five columns, left to right. */
    private static final List<String> COLUMNS = List.of("header-where", "header-preflight", "header-services",
            "header-models", "header-theme");

    /** The sidebar's sections, in order, Preflight not among them. */
    private static final List<String> ELEVEN_SECTIONS = List.of("profile", "folders", "services", "seed-folder",
            "topics", "labels", "code-sets", "outputs", "command-options", "reports", "architecture");

    /** The first column's lines, top to bottom, while no invocation is watched. */
    private static final List<String> THE_FIRST_COLUMNS_LINES = List.of("where-corpus-root", "where-working-directory",
            "child", "database-size");

    /** The first column's lines the status line and its stale mark may join, or that the header may still draw. */
    private static final List<String> LINES_A_FIRST_COLUMN_MAY_HOLD = List.of("where", "where-corpus-root",
            "where-working-directory", "child", "database-size", "report-status", "report-stale");

    /** The words of a folder found on a drive whose free space can be read (ADR-331 §6). */
    private static final String FOUND_WITH_FREE_SPACE = "Found, \\d+\\.\\d GiB free";

    /** The image Docling is said to run, which is not the one Run would use. */
    private static final String ANOTHER_IMAGE = "registry.example:5000/a-converter:1.1-cpu";

    /** The three warnings of the card the second window's Docker gives. */
    private static final List<String> WARNINGS = List.of("A first warning of the card's driver.",
            "A second warning of the card's driver.", "A third warning of the card's age.");

    /** The services' rows and Preflight's beneath them, top to bottom, for the GPU image with no runtime. */
    private static final List<String> THE_SERVICES_COLUMN = List.of("check-docker-daemon", "check-docling",
            "check-ollama", "preflight-docling-image", "preflight-graphics-card", "preflight-graphics-card-warning-1",
            "preflight-graphics-card-warning-2", "preflight-graphics-card-warning-3");

    @TempDir
    static Path shared;

    private static WindowForTests opened;

    private static Path corpus;

    private static Path working;

    @TempDir
    Path folder;

    @BeforeAll
    static void openTheWindowAtItsOpeningSize() throws Exception {
        corpus = Files.createDirectories(ofLength(shared, "c"));
        working = Files.createDirectories(ofLength(shared, "w"));
        opened = WindowForTests.shown(stateOver(shared.resolve("state"), corpus, working, "",
                new RecordingDockerControl()));
    }

    @AfterAll
    static void closeTheWindow() throws Exception {
        if (opened != null) {
            opened.close();
        }
    }

    // ---- where it stands (§1)

    @Test
    @Story("The header spans the window and holds Preflight")
    @DisplayName("The header spans the scene from its left edge to its right, and the sidebar, its grip and the actions all stand below it")
    void theHeaderSpansTheSceneAboveTheSidebarItsGripAndTheMainColumn() throws Exception {
        record Spanning(double sceneWidth, Optional<Bounds> header, Bounds sidebar, Bounds grip, Bounds actions) {
        }
        Spanning read = opened.read(root -> new Spanning(root.getScene().getWidth(),
                HeadlessToolkit.nodeWithId(root, "header").map(TheHeaderSpansTheWindowTest::inScene),
                inScene(WindowForTests.node(root, "sidebar", Node.class)),
                inScene(WindowForTests.node(root, "sidebar-grip", Node.class)),
                inScene(WindowForTests.node(root, "actions", Node.class))));

        claim("the window draws a header", () -> assertThat(read.header()).isPresent());
        Bounds header = read.header().orElseThrow();
        claim("its left edge is the scene's and its right edge the scene's, within a pixel",
                () -> {
                    assertThat(header.getMinX()).as("the header's left edge").isCloseTo(0, within(ONE_PIXEL));
                    assertThat(header.getMaxX()).as("the header's right edge").isCloseTo(read.sceneWidth(),
                            within(ONE_PIXEL));
                });
        claim("the sidebar, its grip and the card of the actions each start at or below the header's bottom edge",
                () -> assertThat(List.of(read.sidebar().getMinY(), read.grip().getMinY(), read.actions().getMinY()))
                        .allSatisfy(top -> assertThat(top).isGreaterThanOrEqualTo(header.getMaxY() - ONE_PIXEL)));
    }

    // ---- its five columns (§2)

    @Test
    @Story("The header spans the window and holds Preflight")
    @DisplayName("The header is one row of five columns: the folders and the invocation, Preflight's folders, the services, the models, the theme switch")
    void theHeadersFiveColumnsStandInOrderOnOneRow() throws Exception {
        record Columns(List<String> ids, List<Bounds> bounds, Map<String, String> columnOf, List<String> firstColumn,
                String corpusLine, String workingLine, boolean whereDrawn) {
        }
        List<String> placed = List.of("where-corpus-root", "where-working-directory", "child", "database-size",
                "preflight-list", "docker-check", "check-docker-daemon", "check-docling", "check-ollama",
                "models-check", "check-embedding-model", "check-generative-model", "theme-toggle");
        Columns read = opened.read(root -> {
            Optional<Node> header = HeadlessToolkit.nodeWithId(root, "header");
            List<Node> columns = header.map(found -> ((Parent) found).getChildrenUnmodifiable().stream()
                    .filter(child -> child.getId() != null).toList()).orElse(List.of());
            Map<String, String> columnOf = new LinkedHashMap<>();
            for (String id : placed) {
                columnOf.put(id, columnHolding(columns, HeadlessToolkit.nodeWithId(root, id)));
            }
            List<String> firstColumn = HeadlessToolkit.nodeWithId(root, "header-where")
                    .map(column -> linesTopToBottom(column, LINES_A_FIRST_COLUMN_MAY_HOLD)).orElse(List.of());
            return new Columns(columns.stream().map(Node::getId).toList(),
                    columns.stream().map(TheHeaderSpansTheWindowTest::inScene).toList(), columnOf, firstColumn,
                    textOf(root, "where-corpus-root"), textOf(root, "where-working-directory"),
                    HeadlessToolkit.nodeWithId(root, "where").isPresent());
        });

        claim("the header's columns are the five, in this order: the folders and the invocation, Preflight's, the"
                        + " services, the models and the theme switch",
                () -> assertThat(read.ids()).containsExactlyElementsOf(COLUMNS));
        claim("each column stands to the right of the one before it, and their tops are aligned on one row",
                () -> {
                    for (int at = 1; at < read.bounds().size(); at++) {
                        assertThat(read.bounds().get(at).getMinX()).as("the left edge of %s", read.ids().get(at))
                                .isGreaterThanOrEqualTo(read.bounds().get(at - 1).getMaxX() - ONE_PIXEL);
                        assertThat(read.bounds().get(at).getMinY()).as("the top of %s", read.ids().get(at))
                                .isCloseTo(read.bounds().getFirst().getMinY(), within(ONE_PIXEL));
                    }
                });
        claim("the first column holds, top to bottom, the corpus root's line, the working directory's, the invocation's"
                        + " and the database's size, and no line holds both folders",
                () -> {
                    assertThat(read.firstColumn()).containsExactlyElementsOf(THE_FIRST_COLUMNS_LINES);
                    assertThat(read.whereDrawn()).as("whether the line of both folders is drawn").isFalse();
                });
        claim("the corpus root's line and the working directory's each say their folder's path",
                () -> assertThat(List.of(read.corpusLine(), read.workingLine())).containsExactly(
                        "Corpus root: " + corpus, "Working directory: " + working));
        claim("Preflight's grid stands in the second column, the three services in the third, the two models in the"
                        + " fourth and the theme switch in the fifth",
                () -> assertThat(read.columnOf()).containsExactlyEntriesOf(expectedColumns()));
    }

    // ---- Preflight's rows, and no Preflight section (§3)

    @Test
    @Story("The header spans the window and holds Preflight")
    @DisplayName("Preflight's rows of the two folders stand in the header's second column, each a name, OK and its words, and the sidebar holds eleven sections and no Preflight")
    void theFoldersPreflightRowsStandInTheHeaderAndTheSidebarHoldsNoPreflightSection() throws Exception {
        record Folders(List<List<String>> rows, List<String> sections, boolean preflightDrawn) {
        }
        Folders read = opened.read(root -> new Folders(
                List.of(row(root, "corpus-root"), row(root, "working-directory")),
                WindowForTests.node(root, "sidebar", Accordion.class).getPanes().stream().map(Node::getId).toList(),
                HeadlessToolkit.nodeWithId(root, "preflight").isPresent()));

        claim("the corpus root's and the working directory's rows stand in the header's second column, each its name,"
                        + " OK in the class drawn green",
                () -> assertThat(read.rows()).extracting(row -> row.subList(0, 4)).containsExactly(
                        List.of("header-preflight", "Corpus root", "OK", "ok"),
                        List.of("header-preflight", "Working directory", "OK", "ok")));
        claim("each row's words say the folder is found and its drive's free space",
                () -> assertThat(read.rows()).extracting(row -> row.get(4))
                        .allSatisfy(words -> assertThat(words).matches(FOUND_WITH_FREE_SPACE)));
        claim("the sidebar's sections are eleven, Profile first and Architecture last, and Preflight is not among them",
                () -> assertThat(read.sections()).containsExactlyElementsOf(ELEVEN_SECTIONS));
        claim("and the window draws no Preflight section anywhere",
                () -> assertThat(read.preflightDrawn()).isFalse());
    }

    @Test
    @Story("The header spans the window and holds Preflight")
    @DisplayName("Docling's image and the graphics card's rows stand beneath the services in the third column, and the header is as high as its tallest column, with no scroll")
    void theImageAndTheCardsRowsStandBeneathTheServicesAndTheHeaderIsAsHighAsItsTallestColumn() throws Exception {
        RecordingDockerControl docker = new RecordingDockerControl().checkAnswering(keeping(ANOTHER_IMAGE))
                .graphicsCardAnswering(new DockerControl.CardCheck(Optional.of(false), WARNINGS));
        Path corpusHere = Files.createDirectories(folder.resolve("corpus"));
        Path workingHere = Files.createDirectories(folder.resolve("working"));
        record Height(List<String> servicesColumn, List<String> imageRow, double header, double tallestAndPadding,
                String tallest, boolean scroll) {
        }
        Height read;
        try (WindowForTests window = WindowForTests.shown(stateOver(folder.resolve("state"), corpusHere, workingHere,
                StartingValues.DOCLING_IMAGE_GPU, docker))) {
            window.awaiting(root -> HeadlessToolkit.nodeWithId(root, "preflight-graphics-card-warning-3").isPresent()
                    && HeadlessToolkit.nodeWithId(root, "preflight-docling-image").isPresent(), Boolean::booleanValue);
            read = window.read(root -> {
                Optional<Node> services = HeadlessToolkit.nodeWithId(root, "header-services");
                List<String> servicesColumn = services
                        .map(column -> linesTopToBottom(column, THE_SERVICES_COLUMN)).orElse(List.of());
                Optional<Node> header = HeadlessToolkit.nodeWithId(root, "header");
                double height = header.map(found -> ((Region) found).getHeight()).orElse(0.0);
                double padding = header.map(found -> ((Region) found).getInsets().getTop()
                        + ((Region) found).getInsets().getBottom()).orElse(0.0);
                List<Region> columns = header.map(found -> ((Parent) found).getChildrenUnmodifiable().stream()
                        .filter(Region.class::isInstance).map(Region.class::cast).toList()).orElse(List.of());
                Region tallest = columns.stream()
                        .max(Comparator.comparingDouble(column -> column.prefHeight(column.getWidth()))).orElse(null);
                boolean scroll = header.map(found -> HeadlessToolkit.everyNodeUnder(found).stream()
                        .anyMatch(ScrollPane.class::isInstance) || insideAScroll(found)).orElse(false);
                return new Height(servicesColumn, row(root, "docling-image"), height,
                        tallest == null ? 0 : tallest.prefHeight(tallest.getWidth()) + padding,
                        tallest == null ? "" : String.valueOf(tallest.getId()), scroll);
            });
        }

        claim("the third column holds, top to bottom, the Docker daemon, Docling and Ollama, then Docling's image, the"
                        + " graphics card and its three warnings",
                () -> assertThat(read.servicesColumn()).containsExactlyElementsOf(THE_SERVICES_COLUMN));
        claim("Docling's image's row reads KO, in the class drawn red, and both images whole",
                () -> assertThat(read.imageRow()).containsExactly("header-services", "Docling's image", "KO", "ko",
                        "runs " + ANOTHER_IMAGE + "; Run would use " + StartingValues.DOCLING_IMAGE_GPU));
        claim("with eight rows the third column is the tallest",
                () -> assertThat(read.tallest()).isEqualTo("header-services"));
        claim("and the header is as high as that column's natural height and its own padding, within a pixel",
                () -> assertThat(read.header()).isCloseTo(read.tallestAndPadding(), within(ONE_PIXEL)));
        claim("no scroll stands in the header or holds it", () -> assertThat(read.scroll()).isFalse());
    }

    // ---- what is cut (§5, §6)

    @Test
    @Story("The header spans the window and holds Preflight")
    @DisplayName("At the opening size, with paths of 64 characters, no text of the header is cut: the two folders' lines, the theme switch's words, every name and mark")
    void atTheOpeningSizeNoTextOfTheHeaderIsCut() throws Exception {
        record Opening(double width, List<String> cut, List<String> themeWords, String corpusLine,
                String workingLine) {
        }
        Opening read = opened.read(root -> new Opening(root.getScene().getWidth(),
                HeadlessToolkit.nodeWithId(root, "header").map(TheHeaderSpansTheWindowTest::cutUnder)
                        .orElse(List.of("no header")),
                HeadlessToolkit.nodeWithId(root, "header-theme").map(TheHeaderSpansTheWindowTest::wordsUnder)
                        .orElse(List.of()),
                textOf(root, "where-corpus-root"), textOf(root, "where-working-directory")));

        claim("the window stands at its opening width, with each folder's path " + PATH_LENGTH + " characters long",
                () -> {
                    assertThat(read.width()).isEqualTo(ControlPanelWindow.WIDTH);
                    assertThat(List.of(corpus.toString().length(), working.toString().length()))
                            .containsOnly(PATH_LENGTH);
                });
        claim("the corpus root's and the working directory's lines are drawn, each with its path",
                () -> assertThat(List.of(read.corpusLine(), read.workingLine())).containsExactly(
                        "Corpus root: " + corpus, "Working directory: " + working));
        claim("the theme switch's column reads Theme, Light and Dark",
                () -> assertThat(read.themeWords()).containsExactly("Theme", "Light", "Dark"));
        claim("no text of the header is cut: no line shows its ellipsis, and no name or mark draws less than its text",
                () -> assertThat(read.cut()).isEmpty());
    }

    @Test
    @Story("The header spans the window and holds Preflight")
    @DisplayName("Too narrow for the five columns, they stay on one row, the two paths are cut with the whole line on mouse over, and no mark, name or theme word is cut")
    void tooNarrowThePathsAreCutTheirLineTheCaptionAndNoMarkNameOrThemeWordIs() throws Exception {
        Path corpusHere = Files.createDirectories(ofLength(folder, "c"));
        Path workingHere = Files.createDirectories(ofLength(folder, "w"));
        record Narrow(double sceneWidth, List<String> cut, List<String> captions, List<String> lines,
                List<Double> tops) {
        }
        Narrow read;
        try (WindowForTests window = WindowForTests.shown(stateOver(folder.resolve("state"), corpusHere, workingHere,
                "", new RecordingDockerControl()))) {
            window.act(root -> window.stage.setWidth(TOO_NARROW));
            // the stage takes the width at once, its scene only once the toolkit has resized the window, a pulse later
            window.awaiting(root -> root.getScene().getWidth(), width -> width == TOO_NARROW);
            read = window.read(root -> {
                Optional<Node> header = HeadlessToolkit.nodeWithId(root, "header");
                List<String> paths = List.of("where-corpus-root", "where-working-directory");
                return new Narrow(root.getScene().getWidth(),
                        header.map(TheHeaderSpansTheWindowTest::cutUnder).orElse(List.of("no header")),
                        paths.stream().map(id -> HeadlessToolkit.nodeWithId(root, id).map(WindowForTests::caption)
                                .orElse("no " + id)).toList(),
                        paths.stream().map(id -> textOf(root, id)).toList(),
                        header.map(found -> ((Parent) found).getChildrenUnmodifiable().stream()
                                .map(column -> inScene(column).getMinY()).toList()).orElse(List.of()));
            });
        }

        claim("the scene is as narrow as the window was made",
                () -> assertThat(read.sceneWidth()).isEqualTo(TOO_NARROW));
        claim("the header's columns still stand on one row, their tops aligned",
                () -> assertThat(read.tops()).isNotEmpty().allSatisfy(top -> assertThat(top)
                        .isCloseTo(read.tops().getFirst(), within(ONE_PIXEL))));
        claim("the corpus root's and the working directory's lines are cut, each showing its ellipsis",
                () -> assertThat(read.cut()).contains("where-corpus-root", "where-working-directory"));
        claim("each carries its line whole as the caption shown on mouse over",
                () -> assertThat(read.captions()).containsExactlyElementsOf(read.lines())
                        .containsExactly("Corpus root: " + corpusHere, "Working directory: " + workingHere));
        claim("no mark, no name of a service or a model and no word of the theme switch is cut",
                () -> assertThat(read.cut()).noneMatch(TheHeaderSpansTheWindowTest::neverCut));
    }

    // ---- the window, and what it reads

    /** A path under {@code base} of {@link #PATH_LENGTH} characters, its last name {@code stem} followed by x's. */
    private static Path ofLength(Path base, String stem) {
        int left = PATH_LENGTH - base.toString().length() - 1 - stem.length();
        Assumptions.assumeThat(left).as("room under the temporary folder for a path of %d characters", PATH_LENGTH)
                .isNotNegative();
        return base.resolve(stem + "x".repeat(left));
    }

    /** A window's state over {@code root} and {@code directory}, the converter's image field {@code image}, the models named. */
    private static ControlPanelState stateOver(Path under, Path root, Path directory, String image,
            RecordingDockerControl docker) throws Exception {
        ControlPanelState state = WindowForTests.aState(under, SleepingJar.runtime(), docker);
        state.hold(new LaunchValues(root.toString(), directory.toString(), "", image, "", "", "", ""));
        state.useSources(TheWindowChecksAndStartsNothingAsItOpensTest.withModels());
        return state;
    }

    /** A check every row of which is OK, keeping {@code image} as the one Docling runs. */
    private static DockerCheck keeping(String image) {
        return new DockerCheck(DockerCheck.Mark.OK,
                new DockerCheck.Service(DockerCheck.Mark.OK, DockerCheck.Where.THIS_MACHINE,
                        RecordingDockerControl.DOCLING_HERE),
                new DockerCheck.Service(DockerCheck.Mark.OK, DockerCheck.Where.THIS_MACHINE,
                        RecordingDockerControl.OLLAMA_HERE),
                DockerCheck.Mark.OK, DockerCheck.Mark.OK, image, List.of());
    }

    /** Which column holds each node the five-columns test places. */
    private static Map<String, String> expectedColumns() {
        Map<String, String> expected = new LinkedHashMap<>();
        for (String id : List.of("where-corpus-root", "where-working-directory", "child", "database-size")) {
            expected.put(id, "header-where");
        }
        expected.put("preflight-list", "header-preflight");
        for (String id : List.of("docker-check", "check-docker-daemon", "check-docling", "check-ollama")) {
            expected.put(id, "header-services");
        }
        for (String id : List.of("models-check", "check-embedding-model", "check-generative-model")) {
            expected.put(id, "header-models");
        }
        expected.put("theme-toggle", "header-theme");
        return expected;
    }

    /** The id of the column among {@code columns} that holds {@code node}, or a word saying it is in none. */
    private static String columnHolding(List<Node> columns, Optional<Node> node) {
        if (node.isEmpty()) {
            return "not drawn";
        }
        for (Node column : columns) {
            if (HeadlessToolkit.everyNodeUnder(column).stream().anyMatch(each -> each == node.get())) {
                return column.getId();
            }
        }
        return "in no column";
    }

    /** The ids among {@code ids} of the nodes under {@code column} shown and laid out, top to bottom. */
    private static List<String> linesTopToBottom(Node column, List<String> ids) {
        return HeadlessToolkit.everyNodeUnder(column).stream()
                .filter(node -> node.getId() != null && ids.contains(node.getId()) && shown(node) && node.isManaged())
                .sorted(Comparator.comparingDouble(node -> inScene(node).getMinY())).map(Node::getId).toList();
    }

    /**
     * A Preflight row {@code preflight-<row>}: the header column holding it, its name, its mark, its mark's class and
     * its words; or the one word {@code not drawn}.
     */
    private static List<String> row(Parent root, String row) {
        Optional<Node> name = HeadlessToolkit.nodeWithId(root, "preflight-" + row);
        if (name.isEmpty()) {
            return List.of("not drawn");
        }
        List<Node> columns = HeadlessToolkit.nodeWithId(root, "header")
                .map(header -> ((Parent) header).getChildrenUnmodifiable().stream().toList()).orElse(List.of());
        Node mark = WindowForTests.node(root, "preflight-" + row + "-mark", Node.class);
        return List.of(columnHolding(columns, name), textOf(name.get()), textOf(mark),
                TheWindowChecksAndStartsNothingAsItOpensTest.markClass(mark),
                textOf(root, "preflight-" + row + "-words"));
    }

    /**
     * What is cut under {@code header}, each by its id, or a theme word by {@code theme:<its text>}: a selectable line
     * showing its ellipsis, or a name or mark drawing a text other than its own.
     */
    private static List<String> cutUnder(Node header) {
        Node theme = HeadlessToolkit.everyNodeUnder(header).stream().filter(node -> "header-theme".equals(node.getId()))
                .findFirst().orElse(null);
        List<Node> themes = theme == null ? List.of() : HeadlessToolkit.everyNodeUnder(theme);
        List<String> cut = new ArrayList<>();
        for (Node each : HeadlessToolkit.everyNodeUnder(header)) {
            if (!shown(each)) {
                continue;
            }
            boolean isCut = each instanceof SelectableText.Line line ? line.ellipsis().isVisible()
                    : each instanceof Labeled labeled && labeled.getText() != null && !labeled.getText().isEmpty()
                            && labeled.lookup(".text") instanceof Text drawn
                            && !labeled.getText().equals(drawn.getText());
            if (isCut) {
                boolean themeWord = themes.stream().anyMatch(node -> node == each);
                cut.add(themeWord ? "theme:" + textOf(each) : String.valueOf(each.getId()));
            }
        }
        return cut;
    }

    /** Whether what {@link #cutUnder} names is a text never to be cut: a mark, a service's or model's name, a theme word. */
    private static boolean neverCut(String named) {
        return named.startsWith("theme:") || named.endsWith("-mark") || named.endsWith("-progress")
                || named.startsWith("check-");
    }

    /** The texts of the selectable lines under {@code column}, in order. */
    private static List<String> wordsUnder(Node column) {
        return HeadlessToolkit.everyNodeUnder(column).stream().filter(SelectableText.Line.class::isInstance)
                .filter(TheHeaderSpansTheWindowTest::shown).map(TheHeaderSpansTheWindowTest::textOf).toList();
    }

    /** Whether {@code node} and every node above it is visible. */
    private static boolean shown(Node node) {
        for (Node at = node; at != null; at = at.getParent()) {
            if (!at.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static boolean insideAScroll(Node node) {
        for (Node at = node.getParent(); at != null; at = at.getParent()) {
            if (at instanceof ScrollPane) {
                return true;
            }
        }
        return false;
    }

    private static Bounds inScene(Node node) {
        return node.localToScene(node.getLayoutBounds());
    }

    /** The text of the node whose id is {@code id}, or the words {@code not drawn}. */
    private static String textOf(Parent root, String id) {
        return HeadlessToolkit.nodeWithId(root, id).map(TheHeaderSpansTheWindowTest::textOf).orElse("not drawn");
    }

    private static String textOf(Node node) {
        return node instanceof TextInputControl text ? text.getText()
                : node instanceof Labeled labeled ? labeled.getText() : node.getClass().getSimpleName();
    }
}
