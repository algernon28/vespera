package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.ListCell;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A caption opens over the control it explains, enabled or disabled (ADR-462): a caption the cockpit installs on a node
 * holding controls, a button's wrapper, a field's box, the image's choices or a refused topic's row, is also set on every
 * control under that node that carries none of its own, the tree's on each folder's tick box as its cell draws it, so
 * that the pointer resting on an enabled control, which takes the pointer's moves itself, opens it as resting on a
 * disabled one does (ADR-430 §8, ADR-458 §2).
 *
 * <p>Each window is shown on the Headless platform with a {@link RecordingDockerControl} whose check the test sets, or
 * with {@link SleepingJar}'s child running. The pointer is the platform's own, moved by {@link RestingPointer}, and
 * each claim is on the caption that opened, not on the one installed.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("970")
@Link(name = "ADR-462", url = Adr.A_CAPTION_OPENS_OVER_THE_CONTROL_IT_EXPLAINS, type = "adr")
class ACaptionOpensOverTheControlItExplainsTest {

    private static final DockerCheck.Mark OK = DockerCheck.Mark.OK;

    private static final DockerCheck.Mark KO = DockerCheck.Mark.KO;

    private static final DockerCheck.Mark NOT_ASKED = DockerCheck.Mark.NOT_ASKED;

    /** The seven buttons of the cockpit that stand on wrappers, by their ids: the action row's, the Labels section's and the output's. */
    private static final List<String> WRAPPED = List.of("run", "stop", "start-docker", "shut-down-docker", "label",
            "label-auto", "open-output-file");

    /** Run's caption while nothing holds it. */
    private static final String RUNS_CAPTION = "Starts vespera run.";

    /** A label model the test names in its field, so that Auto Label's caption, which names it, is read as it changes. */
    private static final String A_LABEL_MODEL = "a-labeller";

    /** Auto Label's caption with {@link #A_LABEL_MODEL} in the label model's field. */
    private static final String AUTO_LABEL_NAMING_THE_MODEL = "The local model, " + A_LABEL_MODEL + ", reads the"
            + " documents, sets their labels and the cut-off, and never replaces a label you set.";

    /** A folder of the corpus root, drawn as a row of the Folders section's tree. */
    private static final String A_FOLDER = "alpha";

    /** The profile's topics: the second names the first's topic again, so its row is refused and carries why. */
    private static final String TOPICS = "Billing\nbilling";

    /** The style class a refused topic's row carries. */
    private static final String REFUSED = "refused";

    /** The words of a caption of a control's own, which the caption of the node above it leaves as they are. */
    private static final String ITS_OWN = "a caption of the control's own";

    /** The words of the caption of the node holding the controls. */
    private static final String THE_HOLDERS = "the caption of the node holding the controls";

    @TempDir
    Path folder;

    @Test
    @Story("A caption opens over the control it explains")
    @DisplayName("With every row of the check OK and nothing running, resting on each button, Run, Shut down Docker, Save my labels and Auto Label enabled, Stop, Start Docker and Open the output file disabled, opens its caption")
    void withEveryRowOkAndNothingRunningEachButtonOpensItsCaption() throws Exception {
        Map<String, Boolean> enabled;
        Map<String, String> opened = new LinkedHashMap<>();
        try (WindowForTests window = shown(new RecordingDockerControl())) {
            window.awaiting(root -> enabledOf(root, List.of("run")), each -> each.get("run"));
            window.act(root -> {
                WindowForTests.node(root, "vespera.label.model", TextInputControl.class).setText(A_LABEL_MODEL);
                RestingPointer.openedAtOnce(root, "labels");
            });
            enabled = window.read(root -> enabledOf(root, WRAPPED));
            try {
                for (String id : WRAPPED) {
                    opened.put(id, RestingPointer.captionOpenedOver(window, window::act, id));
                }
            } finally {
                window.act(root -> RestingPointer.offEveryWindow());
            }
        }
        Map<String, Boolean> expectedEnabled = new LinkedHashMap<>();
        expectedEnabled.put("run", true);
        expectedEnabled.put("stop", false);
        expectedEnabled.put("start-docker", false);
        expectedEnabled.put("shut-down-docker", true);
        expectedEnabled.put("label", true);
        expectedEnabled.put("label-auto", true);
        expectedEnabled.put("open-output-file", false);
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("run", RUNS_CAPTION);
        expected.put("stop", ExplanationsAreCaptionsOnMouseOverTest.STOPS_CAPTION);
        expected.put("start-docker", ExplanationsAreCaptionsOnMouseOverTest.START_DOCKERS_CAPTION);
        expected.put("shut-down-docker", ExplanationsAreCaptionsOnMouseOverTest.SHUT_DOWNS_CAPTION);
        expected.put("label", ExplanationsAreCaptionsOnMouseOverTest.SAVE_MY_LABELS_WORDS);
        expected.put("label-auto", AUTO_LABEL_NAMING_THE_MODEL);
        expected.put("open-output-file", TheEndingPanelTest.OPEN_OUTPUT_FILE_CAPTION);

        claim("Run, Shut down Docker, Save my labels and Auto Label are enabled, and Stop, Start Docker and Open the"
                        + " output file disabled, with every row of the check OK, no invocation running and no output"
                        + " file shown",
                () -> assertThat(enabled).as("each button enabled, by its id").containsExactlyEntriesOf(expectedEnabled));
        claim("resting on each opens its caption, an enabled button's as a disabled one's, Auto Label's naming the label"
                        + " model typed after the window opened",
                () -> assertThat(opened).as("the caption opened over each button, by its id")
                        .containsExactlyEntriesOf(expected));
    }

    @Test
    @Story("A caption opens over the control it explains")
    @DisplayName("With the Docker daemon and Ollama down, resting on Start Docker, enabled, and on Run, Shut down Docker and Auto Label, disabled, opens each one's caption, Run's saying what holds it")
    void withTheDockerDaemonAndOllamaDownEachButtonOpensItsCaption() throws Exception {
        List<String> ids = List.of("run", "start-docker", "shut-down-docker", "label-auto");
        RecordingDockerControl docker = new RecordingDockerControl()
                .checkAnswering(RecordingDockerControl.everyRow(KO, OK, KO, NOT_ASKED, NOT_ASKED));
        Map<String, Boolean> enabled;
        Map<String, String> opened = new LinkedHashMap<>();
        try (WindowForTests window = shown(docker)) {
            window.awaiting(root -> enabledOf(root, List.of("start-docker")), each -> each.get("start-docker"));
            window.act(root -> RestingPointer.openedAtOnce(root, "labels"));
            enabled = window.read(root -> enabledOf(root, ids));
            try {
                for (String id : ids) {
                    opened.put(id, RestingPointer.captionOpenedOver(window, window::act, id));
                }
            } finally {
                window.act(root -> RestingPointer.offEveryWindow());
            }
        }
        Map<String, Boolean> expectedEnabled = new LinkedHashMap<>();
        expectedEnabled.put("run", false);
        expectedEnabled.put("start-docker", true);
        expectedEnabled.put("shut-down-docker", false);
        expectedEnabled.put("label-auto", false);
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("run", "Off until Docker daemon and Ollama show OK.");
        expected.put("start-docker", ExplanationsAreCaptionsOnMouseOverTest.START_DOCKERS_CAPTION);
        expected.put("shut-down-docker", ExplanationsAreCaptionsOnMouseOverTest.SHUT_DOWNS_CAPTION);
        expected.put("label-auto", ExplanationsAreCaptionsOnMouseOverTest.AUTO_LABEL_WORDS);

        claim("with the daemon and Ollama KO, Start Docker is enabled, and Run, Shut down Docker and Auto Label are"
                        + " disabled",
                () -> assertThat(enabled).as("each button enabled, by its id").containsExactlyEntriesOf(expectedEnabled));
        claim("resting on each opens its caption, Start Docker's though it is enabled, and Run's in the words that say"
                        + " what holds it",
                () -> assertThat(opened).as("the caption opened over each button, by its id")
                        .containsExactlyEntriesOf(expected));
    }

    @Test
    @Story("A caption opens over the control it explains")
    @DisplayName("While an invocation runs and its output file is shown, resting on Stop and Open the output file, enabled, and on Run, New, Save my labels and Auto Label, disabled, opens each one's caption")
    void whileAnInvocationRunsEachButtonOpensItsCaption() throws Exception {
        List<String> inTheMainColumn = List.of("stop", "open-output-file", "run", "working-directory-new");
        List<String> inTheLabelsSection = List.of("label", "label-auto");
        Map<String, Boolean> enabled = new LinkedHashMap<>();
        Map<String, String> opened = new LinkedHashMap<>();
        try (WindowForTests window = WindowForTests.readingEverySecond(folder)) {
            Path logs = Files.createDirectories(folder.resolve("working").resolve("logs"));
            Files.writeString(logs.resolve("output-" + ReportFixtures.INVOCATION_ID + ".log"), "a line of the output\n",
                    StandardCharsets.UTF_8);
            window.reportWritten(folder, "{\"ended\": false, \"steps\": [], \"charts\": []}");
            window.awaiting(root -> enabledOf(root, inTheMainColumn),
                    each -> each.get("stop") && each.get("open-output-file") && !each.get("working-directory-new"));
            window.act(root -> {
                WindowForTests.node(root, "vespera.label.model", TextInputControl.class).setText("");
                RestingPointer.openedAtOnce(root, "folders");
            });
            try {
                enabled.putAll(window.read(root -> enabledOf(root, inTheMainColumn)));
                for (String id : inTheMainColumn) {
                    opened.put(id, RestingPointer.captionOpenedOver(window, window::act, id));
                }
                window.act(root -> RestingPointer.openedAtOnce(root, "labels"));
                enabled.putAll(window.read(root -> enabledOf(root, inTheLabelsSection)));
                for (String id : inTheLabelsSection) {
                    opened.put(id, RestingPointer.captionOpenedOver(window, window::act, id));
                }
            } finally {
                window.act(root -> RestingPointer.offEveryWindow());
            }
        }
        Map<String, Boolean> expectedEnabled = new LinkedHashMap<>();
        expectedEnabled.put("stop", true);
        expectedEnabled.put("open-output-file", true);
        expectedEnabled.put("run", false);
        expectedEnabled.put("working-directory-new", false);
        expectedEnabled.put("label", false);
        expectedEnabled.put("label-auto", false);
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("stop", ExplanationsAreCaptionsOnMouseOverTest.STOPS_CAPTION);
        expected.put("open-output-file", TheEndingPanelTest.OPEN_OUTPUT_FILE_CAPTION);
        expected.put("run", "Off while an invocation runs.");
        expected.put("working-directory-new", LaunchValues.hintOf("vespera.working-dir"));
        expected.put("label", ExplanationsAreCaptionsOnMouseOverTest.SAVE_MY_LABELS_WORDS);
        expected.put("label-auto", ExplanationsAreCaptionsOnMouseOverTest.AUTO_LABEL_WORDS);

        claim("with the window's child running and its output file shown, Stop and Open the output file are enabled,"
                        + " and Run, the working directories' New, Save my labels and Auto Label disabled",
                () -> assertThat(enabled).as("each button enabled, by its id").containsExactlyEntriesOf(expectedEnabled));
        claim("resting on each opens its caption, New the caption of the working directory's box it lies in",
                () -> assertThat(opened).as("the caption opened over each button, by its id")
                        .containsExactlyEntriesOf(expected));
    }

    @Test
    @Story("A caption opens over the control it explains")
    @DisplayName("In the sidebar, resting on a field's input, button or line, on a working directory's row, on a folder's tick box or name in the tree, on an image's choice, or on a refused topic's name or its Remove, opens the caption of the box, tree or row it lies in")
    void inTheSidebarEachControlOpensTheCaptionOfWhatHoldsIt() throws Exception {
        Path corpus = Files.createDirectories(folder.resolve("corpus"));
        Files.createDirectories(corpus.resolve(A_FOLDER));
        Path working = Files.createDirectories(folder.resolve("working"));
        Files.writeString(working.resolve(ProfileEdit.FILE_NAME),
                ProfileEdit.rewrite(Optional.empty(), ProfileKey.TOPICS, TOPICS, "listed by hand"),
                StandardCharsets.UTF_8);
        String corpusRoot = LaunchValues.hintOf("vespera.corpus-root");
        String workingDirectory = LaunchValues.hintOf("vespera.working-dir");
        String image = LaunchValues.hintOf("vespera.docling.image");
        String refusal = TopicEntries.refusalsOf(TopicEntries.linesOf(TOPICS)).get(1).orElseThrow();

        Map<String, Section> where = new LinkedHashMap<>();
        where.put("the corpus root's field", new Section("folders", byId("vespera.corpus-root"), corpusRoot));
        where.put("the corpus root's Browse", new Section("folders", byId("vespera.corpus-root.browse"), corpusRoot));
        where.put("the corpus root's status line", new Section("folders", byId("status-vespera.corpus-root"), corpusRoot));
        where.put("the working directories' first row", new Section("folders",
                ACaptionOpensOverTheControlItExplainsTest::theFirstWorkingDirectory, workingDirectory));
        where.put("the working directories' New", new Section("folders", byId("working-directory-new"),
                workingDirectory));
        where.put("the output folder's field", new Section("folders", byId("vespera.deliverable-root"),
                LaunchValues.hintOf("vespera.deliverable-root")));
        where.put("a folder's tick box in the tree", new Section("folders",
                ACaptionOpensOverTheControlItExplainsTest::theTickBoxOfAFolder,
                ExplanationsAreCaptionsOnMouseOverTest.THE_TREES_WORDS));
        where.put("a folder's name in the tree", new Section("folders",
                ACaptionOpensOverTheControlItExplainsTest::theRowOfAFolder,
                ExplanationsAreCaptionsOnMouseOverTest.THE_TREES_WORDS));
        where.put("the GPU image's choice", new Section("services", byId("image-gpu"), image));
        where.put("the CPU image's choice", new Section("services", byId("image-cpu"), image));
        where.put("the converter's address", new Section("services", byId("vespera.docling.base-url"),
                LaunchValues.hintOf("vespera.docling.base-url")));
        where.put("Ollama's address", new Section("services", byId("spring.ai.ollama.base-url"),
                LaunchValues.hintOf("spring.ai.ollama.base-url")));
        where.put("the label model's field", new Section("services", byId("vespera.label.model"),
                LaunchValues.hintOf("vespera.label.model")));
        where.put("a refused topic's name", new Section("topics",
                root -> theRefusedTopic(root).getChildren().getFirst(), refusal));
        where.put("a refused topic's Remove", new Section("topics",
                root -> theRefusedTopic(root).getChildren().stream().filter(Button.class::isInstance).findFirst()
                        .orElseThrow(() -> new AssertionError("the refused topic's row holds no Remove")),
                refusal));

        Map<String, Boolean> enabled = new LinkedHashMap<>();
        Map<String, String> opened = new LinkedHashMap<>();
        Map<String, String> expected = new LinkedHashMap<>();
        try (WindowForTests window = shown(new RecordingDockerControl(), corpus, working)) {
            window.act(root -> WindowForTests.folder(root, A_FOLDER));
            try {
                for (Map.Entry<String, Section> each : where.entrySet()) {
                    Section at = each.getValue();
                    window.act(root -> RestingPointer.openedAtOnce(root, at.section()));
                    enabled.put(each.getKey(), window.read(root -> !at.finding().apply(root).isDisabled()));
                    opened.put(each.getKey(), RestingPointer.captionOpenedOver(window, window::act, at.finding()));
                    expected.put(each.getKey(), at.caption());
                }
            } finally {
                window.act(root -> RestingPointer.offEveryWindow());
            }
        }

        claim("every one of the " + where.size() + " controls is enabled, nothing running",
                () -> assertThat(enabled).as("each control enabled").hasSize(where.size()).doesNotContainValue(false));
        claim("resting on each opens the caption of the field's box, the image's choices, the tree or the refused"
                        + " topic's row it lies in",
                () -> assertThat(opened).as("the caption opened over each control").containsExactlyEntriesOf(expected));
    }

    @Test
    @Story("A control with a caption of its own keeps it")
    @DisplayName("Setting a node's caption on the controls under it gives that same caption to each control carrying none, a choice's and a number's editor included, and leaves a control's own caption as it was")
    void aControlWithACaptionOfItsOwnKeepsIt() throws Exception {
        Map<String, String> carried = HeadlessToolkit.onTheToolkit(() -> {
            Button keeps = new Button("Remove");
            keeps.setTooltip(Captions.of(ITS_OWN));
            TextField field = new TextField();
            CheckBox tick = new CheckBox();
            ComboBox<String> choice = new ComboBox<>();
            choice.setEditable(true);
            Spinner<Integer> number = new Spinner<>(0, 9, 1);
            number.setEditable(true);
            VBox holder = new VBox(field, new HBox(tick, keeps), choice, number);
            Tooltip caption = Captions.on(holder, THE_HOLDERS);
            Captions.onEveryControlUnder(holder, caption);
            Map<String, Control> controls = new LinkedHashMap<>();
            controls.put("the field", field);
            controls.put("the tick box", tick);
            controls.put("the choice", choice);
            controls.put("the choice's editor", choice.getEditor());
            controls.put("the number", number);
            controls.put("the number's editor", number.getEditor());
            controls.put("the button with a caption of its own", keeps);
            Map<String, String> each = new LinkedHashMap<>();
            controls.forEach((name, control) -> each.put(name, control.getTooltip() == caption ? "the holder's own tooltip"
                    : control.getTooltip() == null ? "<none>" : control.getTooltip().getText()));
            return each;
        });

        claim("each control under the node carrying none of its own carries the node's tooltip itself, so that its"
                        + " words read alike over the node and the control as they change, a choice's and a number's"
                        + " editor included; the button keeps its own",
                () -> assertThat(carried).containsExactlyInAnyOrderEntriesOf(Map.of(
                        "the field", "the holder's own tooltip",
                        "the tick box", "the holder's own tooltip",
                        "the choice", "the holder's own tooltip",
                        "the choice's editor", "the holder's own tooltip",
                        "the number", "the holder's own tooltip",
                        "the number's editor", "the holder's own tooltip",
                        "the button with a caption of its own", ITS_OWN)));
    }

    // ---- the windows

    /** Where a control lies: the sidebar's section to open, how it is found, and the caption that should open over it. */
    private record Section(String section, Function<Parent, Node> finding, String caption) {
    }

    /** The window over a corpus root and a working directory of their own under the test's folder, Docker being {@code docker}. */
    private WindowForTests shown(RecordingDockerControl docker) throws Exception {
        return shown(docker, Files.createDirectories(folder.resolve("corpus")),
                Files.createDirectories(folder.resolve("working")));
    }

    /** The window over {@code corpus} and {@code working}, Docker being {@code docker} and the models named by the sources. */
    private WindowForTests shown(RecordingDockerControl docker, Path corpus, Path working) throws Exception {
        ControlPanelState state = WindowForTests.aState(Files.createDirectories(folder.resolve("own")),
                SleepingJar.runtime(), docker);
        state.hold(new LaunchValues(corpus.toString(), working.toString(), "", "", "", "", "", ""));
        state.useSources(TheWindowChecksAndStartsNothingAsItOpensTest.withModels());
        return WindowForTests.shown(state);
    }

    /** Whether each node whose id is among {@code ids} is enabled, by its id, in order. */
    private static Map<String, Boolean> enabledOf(Parent root, List<String> ids) {
        Map<String, Boolean> each = new LinkedHashMap<>();
        ids.forEach(id -> each.put(id, !WindowForTests.node(root, id, Node.class).isDisabled()));
        return each;
    }

    private static Function<Parent, Node> byId(String id) {
        return root -> WindowForTests.node(root, id, Node.class);
    }

    /** The first row of the list of working directories that holds one. */
    private static Node theFirstWorkingDirectory(Parent root) {
        return WindowForTests.every(root, "working-directories", ListCell.class).stream()
                .filter(cell -> !cell.isEmpty() && cell.getItem() != null).findFirst()
                .orElseThrow(() -> new AssertionError("the list of working directories draws no row"));
    }

    /** The row the Folders section's tree draws for {@link #A_FOLDER}. */
    private static TreeCell<?> theRowOfAFolder(Parent root) {
        return WindowForTests.every(root, "inclusions-tree", TreeCell.class).stream()
                .filter(cell -> !cell.isEmpty() && A_FOLDER.equals(cell.getItem())).findFirst()
                .orElseThrow(() -> new AssertionError("the tree draws no row for " + A_FOLDER));
    }

    /** The tick box of {@link #A_FOLDER}'s row in the tree. */
    private static Node theTickBoxOfAFolder(Parent root) {
        return HeadlessToolkit.everyNodeUnder(theRowOfAFolder(root)).stream().filter(CheckBox.class::isInstance)
                .findFirst().orElseThrow(() -> new AssertionError("the row of " + A_FOLDER + " holds no tick box"));
    }

    /** The row of the Topics section's list that is refused. */
    private static HBox theRefusedTopic(Parent root) {
        return WindowForTests.every(root, "topic-list", HBox.class).stream()
                .filter(row -> row.getStyleClass().contains(REFUSED)).findFirst()
                .orElseThrow(() -> new AssertionError("the Topics section draws no refused row"));
    }
}
