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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The window's Earlier deliverables and Publish with a deliverable folder no kept report names (ADR-486): the list holds
 * each kept report's row once and the folder after them; chosen, the folder offers its own boxes, even where no run's
 * report is kept, Publish's command line names the folder by {@code --deliverable}, and pressed, Publish asks once in
 * the sentence naming the folder before anything starts, Cancel starting nothing and Publish starting the child; and
 * the deliverable root the list reads is the Output folder field's text, read again as that text changes.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1024")
@Issue("1028")
@Link(name = "ADR-486", url = Adr.EARLIER_DELIVERABLES_LISTS_A_DELIVERABLE_FOLDER_NO_KEPT_REPORT_NAMES, type = "adr")
@Link(name = "ADR-439", url = Adr.A_PUBLISH_MAY_NAME_AN_EARLIER_RUN_BY_ITS_INVOCATION, type = "adr")
class PublishDeliversAFolderNoReportNamesTest {

    /** The latest run, which reached the first generation, and an earlier one, which reached the second. */
    private static final String LATEST = "20261112T080000Z";

    private static final String LATEST_STARTED = "2026-11-12T08:00:00.000Z";

    private static final String EARLIER = "20261111T080000Z";

    private static final String EARLIER_STARTED = "2026-11-11T08:00:00.000Z";

    /** Three generation runs, by the folder names the unnamed root gives their trees; the third no kept run reached. */
    private static final String FIRST = "aaaa000000000001";

    private static final String SECOND = "bbbb000000000002";

    private static final String THIRD = "cccc000000000003";

    /** The corpus root each copy names. */
    private static final String CORPUS_ROOT = "/archives/Letters";

    /** The confirmation's title and answers (ADR-439 §7). */
    private static final String TITLE = "Publish an earlier deliverable";

    private static final String YES = "Publish";

    private static final String NO = "Cancel";

    /** The marker at the top of a tree, as the jar names it (ADR-276 §3). */
    private static final String MARKER = "vespera-deliverable.txt";

    @Test
    @Story("Publish delivers the earlier deliverable chosen")
    @DisplayName("A folder no kept report names is listed after the reports' rows, offers what it drew, names its folder on Publish's command line, and asks once before the child starts")
    void aFolderChosenNamesItsFolderAndAsksBeforeTheChildStarts(@TempDir Path folder) throws Exception {
        Path workingDirectory = Files.createDirectories(folder.resolve("working"));
        Path trees = workingDirectory.resolve("deliverable").toAbsolutePath().normalize();
        Path first = marked(trees.resolve(FIRST), workingDirectory, FIRST, "confluence", "website");
        Path second = marked(trees.resolve(SECOND), workingDirectory, SECOND, "website");
        Path third = marked(trees.resolve(THIRD), workingDirectory, THIRD, "website");
        copy(workingDirectory, EARLIER, EARLIER_STARTED, SECOND, trees.toString());
        copy(workingDirectory, LATEST, LATEST_STARTED, FIRST, trees.toString());
        ControlPanelState state = aStateOver(folder, workingDirectory, PrintingJars.refusedPublish());

        List<String> rows;
        List<String> boxesChosen;
        String lineChosen;
        List<AnsweringDialogs.Asked> cancelled;
        boolean startedOnCancel;
        List<AnsweringDialogs.Asked> asked;
        boolean started;
        try (WindowForTests window = WindowForTests.shown(state)) {
            rows = window.awaiting(PublishDeliversAFolderNoReportNamesTest::rows, each -> each.size() == 3);
            window.act(root -> list(root).getSelectionModel().select(2));
            boxesChosen = window.awaiting(PublishDeliversAFolderNoReportNamesTest::boxes,
                    boxes -> boxes.equals(List.of("website")));
            window.act(root -> WindowForTests.node(root, "publish-to-website", CheckBox.class).setSelected(true));
            lineChosen = window.read(PublishDeliversAFolderNoReportNamesTest::commandLine);
            window.dialogs.answer = false;
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            cancelled = List.copyOf(window.dialogs.asked);
            startedOnCancel = state.childWasStarted();
            window.dialogs.answer = true;
            window.act(root -> WindowForTests.node(root, "publish", Button.class).fire());
            asked = List.copyOf(window.dialogs.asked);
            started = window.awaiting(root -> state.childWasStarted(), each -> each);
        }
        String sentence = "The deliverable in " + third + ", which no kept report names, is sent as it was drawn, its"
                + " writing finished or not, and replaces what is published to the website; what it does not hold is"
                + " taken off there.";

        claim("the list holds the latest report's row, the earlier report's, each once though both folders carry a"
                        + " marker, then the folder no kept report names",
                () -> assertThat(rows).containsExactly(
                        new EarlierDeliverable(LATEST, local(LATEST_STARTED), CORPUS_ROOT, first,
                                List.of("confluence", "website"), true).words(),
                        new EarlierDeliverable(EARLIER, local(EARLIER_STARTED), CORPUS_ROOT, second,
                                List.of("website"), false).words(),
                        "no kept report names it — output folder: " + third + "; drawn: website"));
        claim("chosen, the folder offers the website alone, which is all it drew",
                () -> assertThat(boxesChosen).containsExactly("website"));
        claim("with the website ticked, Publish's command line names the folder by --deliverable before the"
                        + " destination, and names no invocation",
                () -> assertThat(lineChosen).startsWith("vespera publish --deliverable " + shown(third)
                        + " --to website ").doesNotContain("--invocation"));
        claim("pressed and cancelled, Publish asked once, in the confirmation's title, the sentence naming the folder"
                        + " and the two answers, and started nothing",
                () -> {
                    assertThat(cancelled).containsExactly(new AnsweringDialogs.Asked(TITLE, sentence, YES, NO));
                    assertThat(startedOnCancel).isFalse();
                });
        claim("pressed again and answered Publish, it asked the same once more and the child started",
                () -> {
                    assertThat(asked).containsExactly(new AnsweringDialogs.Asked(TITLE, sentence, YES, NO),
                            new AnsweringDialogs.Asked(TITLE, sentence, YES, NO));
                    assertThat(started).isTrue();
                });
    }

    @Test
    @Story("Publish delivers the earlier deliverable chosen")
    @DisplayName("In a working folder that keeps no run's report, a folder no kept report names, chosen, offers what it drew and not what any tree there drew")
    void aFolderChosenWhereNoRunsReportIsKeptOffersItsOwnBoxes(@TempDir Path folder) throws Exception {
        Path workingDirectory = Files.createDirectories(folder.resolve("working"));
        Path trees = workingDirectory.resolve("deliverable").toAbsolutePath().normalize();
        Path second = marked(trees.resolve(SECOND), workingDirectory, SECOND, "website");
        listsIn(trees.resolve(THIRD), "confluence");
        ControlPanelState state = aStateOver(folder, workingDirectory,
                new ChildRuntime(folder.resolve("no-java"), folder.resolve("no-vespera.jar")));

        List<String> boxesUnchosen;
        List<String> boxesChosen;
        String lineChosen;
        try (WindowForTests window = WindowForTests.shown(state)) {
            window.awaiting(PublishDeliversAFolderNoReportNamesTest::rows, each -> each.size() == 1);
            boxesUnchosen = window.awaiting(PublishDeliversAFolderNoReportNamesTest::boxes,
                    boxes -> boxes.equals(List.of("confluence", "website")));
            window.act(root -> list(root).getSelectionModel().select(0));
            boxesChosen = window.awaiting(PublishDeliversAFolderNoReportNamesTest::boxes,
                    boxes -> boxes.equals(List.of("website")));
            window.act(root -> WindowForTests.node(root, "publish-to-website", CheckBox.class).setSelected(true));
            lineChosen = window.read(PublishDeliversAFolderNoReportNamesTest::commandLine);
        }

        claim("with no row chosen, the boxes are those of every tree there, as where no run's report is kept",
                () -> assertThat(boxesUnchosen).containsExactly("confluence", "website"));
        claim("chosen, the folder offers the website alone, which is all it drew",
                () -> assertThat(boxesChosen).containsExactly("website"));
        claim("and Publish's command line names it by --deliverable",
                () -> assertThat(lineChosen).startsWith("vespera publish --deliverable " + shown(second)
                        + " --to website "));
    }

    @Test
    @Story("Publish delivers the earlier deliverable chosen")
    @DisplayName("A marked folder outside the working folder is listed once its path is typed into the Output folder field, and not once the field is blank again")
    void theOutputFolderFieldsTextIsTheDeliverableRootTheListReads(@TempDir Path folder) throws Exception {
        Path workingDirectory = Files.createDirectories(folder.resolve("working"));
        Path elsewhere = marked(folder.resolve("elsewhere").resolve(THIRD), workingDirectory, THIRD, "website")
                .toAbsolutePath().normalize();
        ControlPanelState state = aStateOver(folder, workingDirectory,
                new ChildRuntime(folder.resolve("no-java"), folder.resolve("no-vespera.jar")));

        List<String> rowsBlank;
        List<String> rowsTyped;
        List<String> rowsCleared;
        try (WindowForTests window = WindowForTests.shown(state)) {
            rowsBlank = window.read(PublishDeliversAFolderNoReportNamesTest::rows);
            window.act(root -> WindowForTests.node(root, "vespera.deliverable-root", TextInputControl.class)
                    .setText(elsewhere.toString()));
            rowsTyped = window.awaiting(PublishDeliversAFolderNoReportNamesTest::rows, each -> each.size() == 1);
            window.act(root -> WindowForTests.node(root, "vespera.deliverable-root", TextInputControl.class)
                    .setText(""));
            rowsCleared = window.awaiting(PublishDeliversAFolderNoReportNamesTest::rows, List::isEmpty);
        }

        claim("with the Output folder field blank and no folder under the working folder's deliverable, the list holds"
                        + " no row", () -> assertThat(rowsBlank).isEmpty());
        claim("with the folder's path typed into the Output folder field, the list holds its row alone, read as the"
                        + " field's text changed",
                () -> assertThat(rowsTyped).containsExactly(
                        "no kept report names it — output folder: " + elsewhere + "; drawn: website"));
        claim("with the field blank again, the list holds no row",
                () -> assertThat(rowsCleared).isEmpty());
    }

    /** {@code tree}, its marker naming {@code workingDirectory} and {@code run}, a list for each destination. */
    private static Path marked(Path tree, Path workingDirectory, String run, String... destinations)
            throws IOException {
        Files.createDirectories(tree);
        Files.writeString(tree.resolve(MARKER), "working-directory=" + workingDirectory.toRealPath()
                + "\ngeneration-run=" + run + "\nvespera=0-SNAPSHOT\n", StandardCharsets.UTF_8);
        listsIn(tree, destinations);
        return tree;
    }

    private static void listsIn(Path tree, String... destinations) throws IOException {
        for (String destination : destinations) {
            Files.writeString(Files.createDirectories(tree.resolve(destination))
                    .resolve(ChildCommand.DESTINATION_LISTS.get(destination)), "{}", StandardCharsets.UTF_8);
        }
    }

    /**
     * The copy {@code logs/report-<id>.json} of an ended {@code vespera run} that reached {@code generation} at {@code
     * root} and finished its writing, its runs reading saying so (ADR-479 §6).
     */
    private static void copy(Path workingDirectory, String id, String started, String generation, String root)
            throws IOException {
        String report = "{\"format\":" + InvocationReportFile.FORMAT + ",\"invocation\":{\"id\":\"" + id
                + "\",\"pid\":4242,\"command\":\"run\",\"started\":\"" + started + "\",\"ended\":\"" + started
                + "\",\"state\":\"ended\",\"outcome\":\"completed\",\"exitCode\":0,\"writtenAt\":\"" + started
                + "\",\"interval\":1},\"places\":{\"workingDirectory\":" + json(workingDirectory.toString())
                + ",\"corpusRoot\":" + json(CORPUS_ROOT) + ",\"deliverableRoot\":" + json(root) + "},\"steps\":[],"
                + "\"legs\":[],\"arrivedAt\":[{\"stage\":\"generation\",\"run\":\"" + generation + "\"}],"
                + "\"runs\":{\"read\":\"end\",\"rows\":[{\"walk\":1,\"stage\":\"generation\",\"ordinal\":1,"
                + "\"stepsFinished\":1,\"stepsOf\":1,\"state\":\"finished\",\"thisInvocation\":true,"
                + "\"verdicts\":{}}]},\"next\":null}";
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Files.writeString(logs.resolve("report-" + id + ".json"), report, StandardCharsets.UTF_8);
    }

    /** A state holding a corpus root and {@code workingDirectory} under {@code folder}, its child {@code runtime}'s. */
    private static ControlPanelState aStateOver(Path folder, Path workingDirectory, ChildRuntime runtime)
            throws IOException {
        Path corpusRoot = Files.createDirectories(folder.resolve("corpus"));
        ControlPanelState state = WindowForTests.aState(folder, runtime);
        state.hold(new LaunchValues(corpusRoot.toString(), workingDirectory.toString(), "", "", "", "", "", ""));
        return state;
    }

    /** {@code started} as a row shows it, to the minute in this machine's zone (ADR-439 §6). */
    private static String local(String started) {
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(Instant.parse(started).atZone(ZoneId.systemDefault()));
    }

    /** A path as the command line shows it, in double quotes where it holds a space (ADR-344 §4). */
    private static String shown(Path path) {
        String text = path.toString();
        return text.contains(" ") ? "\"" + text + "\"" : text;
    }

    @SuppressWarnings("unchecked")
    private static ListView<EarlierDeliverable> list(Parent root) {
        return WindowForTests.node(root, "earlier-deliverables", ListView.class);
    }

    /** The words of each row the list shows, in order; none where the list is not drawn. */
    private static List<String> rows(Parent root) {
        return HeadlessToolkit.nodeWithId(root, "earlier-deliverables").isEmpty() ? List.of()
                : list(root).getItems().stream().map(EarlierDeliverable::words).toList();
    }

    /** The destinations of the boxes {@code publish-to} holds, ticked or not, in order. */
    private static List<String> boxes(Parent root) {
        return HeadlessToolkit.nodeWithId(root, "publish-to")
                .map(HeadlessToolkit::everyNodeUnder)
                .orElse(List.of())
                .stream()
                .filter(CheckBox.class::isInstance)
                .map(CheckBox.class::cast)
                .map(box -> box.getId().substring("publish-to-".length()))
                .toList();
    }

    /** The line {@code command-line-publish} shows (ADR-344 §4). */
    private static String commandLine(Parent root) {
        Optional<Node> shown = HeadlessToolkit.nodeWithId(root, "command-line-publish");
        return shown.map(node -> node instanceof TextInputControl text ? text.getText()
                : node instanceof Labeled labeled ? labeled.getText() : "").orElse("");
    }

    private static String json(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
