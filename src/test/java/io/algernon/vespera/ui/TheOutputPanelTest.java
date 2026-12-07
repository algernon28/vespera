package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The output panel (ADR-364 sections 1 and 7): copyable text of the watched invocation's output, the child's held
 * lines until its report names an output file, then that file, growing a whole line at a time; and a view that follows
 * new lines only while it is at the bottom and nothing in it is selected. Since ADR-456 it holds the last
 * {@code Child.HELD_LINES} lines of its source under one line saying how many are not shown, and its button opens the
 * output file it shows.
 */
@Epic("Control panel")
@Feature("The output panel")
@Issue("776")
@Link(name = "ADR-364", url = Adr.THE_OUTPUT_PANEL_IS_COPYABLE_TEXT_AND_EVERY_LINE_GOES_THROUGH_LOGBACK, type = "adr")
class TheOutputPanelTest {

    /** An invocation id of ADR-362's form, naming an output file. */
    private static final String AN_ID = "20261110T120000Z";

    /** How many lines the child held before the panel first looked, past which some were let go unseen. */
    private static final int LINES_HELD = 3;

    /** How many lines are shown before the following and holding are tried: more than the panel's height shows. */
    private static final int MORE_LINES_THAN_THE_PANEL_SHOWS = 200;

    /** How many lines arrive while the view is held or followed. */
    private static final int FIFTY_LINES = 50;

    /** The panel's bound: the child's held lines' own, so the panel never holds more than the child keeps. */
    private static final int THE_BOUND = Child.HELD_LINES;

    /** How many lines of a source are past the bound, in the cases tried. */
    private static final int FOUR = 4;
    private static final int FIVE = 5;
    private static final int SEVEN = 7;
    private static final int TEN = 10;

    /** The size of the blocks a first load reads backwards from the file's end: 64 KiB. */
    private static final int BLOCK = 64 * 1024;

    /** How many euro signs, three bytes each, make the run the edge of the last block read falls in: more than a block. */
    private static final int EUROS = 25_000;

    /** How many lines lie before the kept ones, each {@link #BEFORE_LINE_WIDTH} characters: more than a block's bytes. */
    private static final int LINES_BEFORE = 1_000;

    private static final int BEFORE_LINE_WIDTH = 99;

    /** The file's last line, not yet ended at the first load. */
    private static final String UNENDED = "the last line, not yet ended";

    /** What the test's hand-off to the system throws where it is told to fail. */
    private static final String NO_APPLICATION = "no application opens it";

    /** A line selected that stays held as fifty more arrive, far from either end. */
    private static final String A_LINE_STILL_HELD = "line 6000";

    /** A line selected that the next fifty lines push past the bound: held from line 101, it is among the fifty taken. */
    private static final String A_LINE_THEN_TAKEN = "line 120";

    @TempDir
    Path workingDirectory;

    @BeforeAll
    static void toolkit() throws Exception {
        HeadlessToolkit.start();
    }

    @Test
    @Story("The output panel shows the whole output")
    @DisplayName("The panel shows the child's lines, says how many it never showed, then its report's output file whole, growing a whole line at a time; an id not of the report's form names no file")
    void itShowsTheChildsLinesThenTheOutputFileItsReportNames() throws Exception {
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Path outputFile = logs.resolve("output-" + AN_ID + ".log");
        Files.writeString(outputFile, "first line of the file\nsecond line of the file\n", StandardCharsets.UTF_8);
        Files.writeString(workingDirectory.resolve("elsewhere"), "a file the id below would name\n");
        AtomicReference<Child.Held> held = new AtomicReference<>(new Child.Held(7, List.of("five", "six", "seven")));
        List<Boolean> letGo = new ArrayList<>();

        TextArea area = HeadlessToolkit.onTheToolkit(() -> new TextArea());
        OutputPanel panel = new OutputPanel(area);
        String afterTheHeldLines = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsTheChild();
            panel.tick(held::get);
            held.set(new Child.Held(8, List.of("five", "six", "seven", "eight")));
            panel.tick(held::get);
            panel.tick(held::get);
            return area.getText();
        });
        String afterAnIdNotOfTheForm = HeadlessToolkit.onTheToolkit(() -> {
            panel.fileNamedBy(workingDirectory, "..\\..\\elsewhere", () -> letGo.add(true));
            panel.fileNamedBy(workingDirectory, "../elsewhere", () -> letGo.add(true));
            return area.getText();
        });
        List<Boolean> letGoByAnIdNotOfTheForm = List.copyOf(letGo);
        String afterTheFile = HeadlessToolkit.onTheToolkit(() -> {
            panel.fileNamedBy(workingDirectory, AN_ID, () -> letGo.add(true));
            return area.getText();
        });
        Files.writeString(outputFile, "third line\nfourth without its end", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        String afterAWholeLine = HeadlessToolkit.onTheToolkit(() -> {
            panel.tick(held::get);
            return area.getText();
        });
        Files.writeString(outputFile, "\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        String afterItsEnd = HeadlessToolkit.onTheToolkit(() -> {
            panel.tick(held::get);
            return area.getText();
        });

        claim("the child's held lines are shown each once and in order, the lines read before the first that was held"
                        + " said in one line in their place",
                () -> assertThat(afterTheHeldLines).isEqualTo(
                        "4 lines are not shown here; the output file and logs/vespera.log hold them\nfive\nsix\nseven\neight\n"));
        claim("an id holding a separator or a .. names no file: the panel stays on the child's lines and none are let go",
                () -> {
                    assertThat(afterAnIdNotOfTheForm).isEqualTo(afterTheHeldLines);
                    assertThat(letGoByAnIdNotOfTheForm).isEmpty();
                });
        claim("the output file the report names replaces the panel's text, once, whole, and the child's lines are let go",
                () -> {
                    assertThat(afterTheFile).isEqualTo("first line of the file\nsecond line of the file\n");
                    assertThat(letGo).containsExactly(true);
                });
        claim("the file's growth is appended a whole line at a time: a last line not yet ended waits for its end",
                () -> {
                    assertThat(afterAWholeLine).isEqualTo(afterTheFile + "third line\n");
                    assertThat(afterItsEnd).isEqualTo(afterTheFile + "third line\nfourth without its end\n");
                });
        claim("the panel is text that is selected and copied, not edited, wrapping no line",
                () -> assertThat(List.of(area.isEditable(), area.isWrapText())).containsExactly(false, false));
    }

    @Test
    @Story("The output panel shows the whole output")
    @DisplayName("The panel follows new lines at the bottom, and stays where it is, with its selection, when scrolled up or when text is selected")
    void itFollowsTheBottomOnlyWhileNothingHoldsIt() throws Exception {
        AtomicReference<Child.Held> held = new AtomicReference<>(new Child.Held(0, List.of()));
        TextArea area = HeadlessToolkit.onTheToolkit(() -> {
            TextArea text = new TextArea();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setScene(new Scene(new StackPane(text), 400, 200));
            stage.show();
            return text;
        });
        OutputPanel panel = new OutputPanel(area);
        HeadlessToolkit.onTheToolkit(() -> {
            panel.showsTheChild();
            return null;
        });

        double[] atTheBottom = HeadlessToolkit.onTheToolkit(() -> {
            linesUpTo(held, MORE_LINES_THAN_THE_PANEL_SHOWS);
            panel.tick(held::get);
            laidOut(area);
            double first = area.getScrollTop();
            linesUpTo(held, MORE_LINES_THAN_THE_PANEL_SHOWS + FIFTY_LINES);
            panel.tick(held::get);
            laidOut(area);
            return new double[] {first, area.getScrollTop()};
        });
        Object[] scrolledUp = HeadlessToolkit.onTheToolkit(() -> {
            area.setScrollTop(0);
            laidOut(area);
            linesUpTo(held, MORE_LINES_THAN_THE_PANEL_SHOWS + 2 * FIFTY_LINES);
            panel.tick(held::get);
            laidOut(area);
            return new Object[] {area.getScrollTop(), area.getText().endsWith("line " + (MORE_LINES_THAN_THE_PANEL_SHOWS + 2 * FIFTY_LINES) + "\n")};
        });
        Object[] selected = HeadlessToolkit.onTheToolkit(() -> {
            area.setScrollTop(Double.MAX_VALUE);
            laidOut(area);
            area.selectRange(10, 20);
            String selection = area.getSelectedText();
            double top = area.getScrollTop();
            linesUpTo(held, MORE_LINES_THAN_THE_PANEL_SHOWS + 3 * FIFTY_LINES);
            panel.tick(held::get);
            laidOut(area);
            return new Object[] {top, area.getScrollTop(), selection, area.getSelectedText(), area.getAnchor(), area.getCaretPosition()};
        });
        double[] followingAgain = HeadlessToolkit.onTheToolkit(() -> {
            area.deselect();
            area.setScrollTop(Double.MAX_VALUE);
            laidOut(area);
            double before = area.getScrollTop();
            linesUpTo(held, MORE_LINES_THAN_THE_PANEL_SHOWS + 4 * FIFTY_LINES);
            panel.tick(held::get);
            laidOut(area);
            return new double[] {before, area.getScrollTop()};
        });

        claim("the first tick of a panel standing empty leaves the view at the bottom of its lines, below the first screen",
                () -> assertThat(atTheBottom[0]).isGreaterThan(0.0));
        claim("at the bottom, each new tick's lines move the view down with them",
                () -> assertThat(atTheBottom[1]).isGreaterThan(atTheBottom[0]));
        claim("scrolled to the top, the view stays where it is and still takes the new lines",
                () -> assertThat(scrolledUp).containsExactly(0.0, true));
        claim("with text selected, neither the view nor the selection moves",
                () -> {
                    assertThat((double) selected[1]).isEqualTo((double) selected[0]);
                    assertThat(selected[3]).isEqualTo(selected[2]);
                    assertThat(List.of(selected[4], selected[5])).containsExactly(10, 20);
                });
        claim("back at the bottom with nothing selected, it follows again",
                () -> assertThat(followingAgain[1]).isGreaterThan(followingAgain[0]));
    }

    /**
     * The bound (ADR-456 sections 1 and 2): whatever its source, the panel holds the last {@link #THE_BOUND} lines,
     * under one head line saying how many of that source are not shown; an output file larger than the bound is shown
     * by its last lines from its first load.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The output panel holds the last lines of the output")
    @DisplayName("The panel holds the last ten thousand lines of the child's lines, of an output file and of a start's lines, its first line saying how many are not shown")
    void itHoldsTheLastLinesOfEachSourceAndSaysHowManyAreNotShown() throws Exception {
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Path outputFile = logs.resolve("output-" + AN_ID + ".log");
        Files.writeString(outputFile, numbered(1, THE_BOUND + SEVEN), StandardCharsets.UTF_8);
        AtomicReference<Child.Held> held = new AtomicReference<>(heldFrom(FIVE + 1, THE_BOUND + FIVE));
        TextArea area = HeadlessToolkit.onTheToolkit(() -> new TextArea());
        OutputPanel panel = new OutputPanel(area);

        Shape childsFirst = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsTheChild();
            panel.tick(held::get);
            return Shape.of(area.getText());
        });
        Shape childsThen = HeadlessToolkit.onTheToolkit(() -> {
            held.set(heldFrom(TEN + 1, THE_BOUND + TEN));
            panel.tick(held::get);
            return Shape.of(area.getText());
        });
        Shape fileFirst = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsNoChild();
            panel.fileNamedBy(workingDirectory, AN_ID, () -> {
            });
            return Shape.of(area.getText());
        });
        Files.writeString(outputFile, numbered(THE_BOUND + SEVEN + 1, THE_BOUND + TEN), StandardCharsets.UTF_8,
                StandardOpenOption.APPEND);
        Shape fileThen = HeadlessToolkit.onTheToolkit(() -> {
            panel.tick(held::get);
            return Shape.of(area.getText());
        });
        Shape pressed = HeadlessToolkit.onTheToolkit(() -> {
            OutputPanel.Press press = panel.showsAPress();
            for (int line = 1; line <= THE_BOUND + FOUR; line++) {
                press.accept("line " + line);
            }
            panel.tick(held::get);
            return Shape.of(area.getText());
        });

        claim("the child's held lines, the first " + FIVE + " dropped before the panel looked: one head line saying "
                        + FIVE + " are not shown, then its last " + THE_BOUND + " lines",
                () -> assertThat(childsFirst).isEqualTo(new Shape(THE_BOUND + 1, notShown(FIVE), FIVE + 1,
                        THE_BOUND + FIVE)));
        claim(TEN - FIVE + " more lines held: the oldest taken from the head, the head line's count now " + TEN
                        + ", and still " + THE_BOUND + " lines beneath it",
                () -> assertThat(childsThen).isEqualTo(new Shape(THE_BOUND + 1, notShown(TEN), TEN + 1,
                        THE_BOUND + TEN)));
        claim("an output file of " + (THE_BOUND + SEVEN) + " lines, at its first load: its last " + THE_BOUND
                        + " lines alone, under a head line saying the " + SEVEN + " before them are not shown",
                () -> assertThat(fileFirst).isEqualTo(new Shape(THE_BOUND + 1, notShown(SEVEN), SEVEN + 1,
                        THE_BOUND + SEVEN)));
        claim("the file grown by " + (TEN - SEVEN) + " lines: they are appended, as many taken from the head, the head"
                        + " line's count now " + TEN,
                () -> assertThat(fileThen).isEqualTo(new Shape(THE_BOUND + 1, notShown(TEN), TEN + 1,
                        THE_BOUND + TEN)));
        claim("a start that told " + (THE_BOUND + FOUR) + " lines: its last " + THE_BOUND + " alone, under its own head"
                        + " line saying " + FOUR + " are not shown, naming no file",
                () -> assertThat(pressed).isEqualTo(new Shape(THE_BOUND + 1, FOUR + " lines are not shown here",
                        FOUR + 1, THE_BOUND + FOUR)));
    }

    /**
     * Following, the selection and the caret as lines are taken from the head (ADR-456 section 3, keeping ADR-364
     * section 1's rule of following).
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The output panel holds the last lines of the output")
    @DisplayName("Past ten thousand lines the panel still follows at the bottom, keeps a selection of lines it still holds and the view on them, and clears a selection of lines it takes")
    void itFollowsAndKeepsTheSelectionWhileTheOldestLinesAreTaken() throws Exception {
        AtomicReference<Child.Held> held = new AtomicReference<>(heldFrom(1, THE_BOUND));
        TextArea area = HeadlessToolkit.onTheToolkit(() -> {
            TextArea text = new TextArea();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setScene(new Scene(new StackPane(text), 400, 200));
            stage.show();
            return text;
        });
        OutputPanel panel = new OutputPanel(area);
        HeadlessToolkit.onTheToolkit(() -> {
            panel.showsTheChild();
            panel.tick(held::get);
            laidOut(area);
            return null;
        });

        Object[] following = HeadlessToolkit.onTheToolkit(() -> {
            held.set(heldFrom(FIFTY_LINES + 1, THE_BOUND + FIFTY_LINES));
            panel.tick(held::get);
            laidOut(area);
            return new Object[] {area.getText().lines().count(), area.getCaretPosition() == area.getLength(),
                    area.getScrollTop() >= greatestScroll(area) - lineHeight(area)};
        });
        double[] heldView = new double[3];
        Object[] keptSelection = HeadlessToolkit.onTheToolkit(() -> {
            int at = area.getText().indexOf("\n" + A_LINE_STILL_HELD + "\n") + 1;
            area.setScrollTop(greatestScroll(area) / 2);
            laidOut(area);
            area.selectRange(at, at + A_LINE_STILL_HELD.length());
            laidOut(area);
            heldView[0] = area.getScrollTop();
            held.set(heldFrom(2 * FIFTY_LINES + 1, THE_BOUND + 2 * FIFTY_LINES));
            panel.tick(held::get);
            laidOut(area);
            heldView[1] = area.getScrollTop();
            heldView[2] = lineHeight(area);
            return new Object[] {area.getSelectedText(), area.getScrollTop() < greatestScroll(area) - lineHeight(area)};
        });
        Object[] clearedSelection = HeadlessToolkit.onTheToolkit(() -> {
            int at = area.getText().indexOf("\n" + A_LINE_THEN_TAKEN + "\n") + 1;
            area.selectRange(at, at + A_LINE_THEN_TAKEN.length());
            held.set(heldFrom(3 * FIFTY_LINES + 1, THE_BOUND + 3 * FIFTY_LINES));
            panel.tick(held::get);
            laidOut(area);
            int firstHeld = area.getText().indexOf('\n') + 1;
            return new Object[] {area.getSelection().getLength(), area.getCaretPosition() == firstHeld,
                    area.getText().startsWith("line " + (3 * FIFTY_LINES + 1) + "\n", firstHeld)};
        });
        Object[] followingAgain = HeadlessToolkit.onTheToolkit(() -> {
            area.deselect();
            area.setScrollTop(Double.MAX_VALUE);
            laidOut(area);
            held.set(heldFrom(4 * FIFTY_LINES + 1, THE_BOUND + 4 * FIFTY_LINES));
            panel.tick(held::get);
            laidOut(area);
            return new Object[] {area.getText().lines().count(),
                    area.getScrollTop() >= greatestScroll(area) - lineHeight(area)};
        });

        claim("at the bottom, past the bound, the view follows the new lines to the end, the caret at the end, and the"
                        + " panel holds its head line and " + THE_BOUND + " lines",
                () -> assertThat(following).containsExactly((long) THE_BOUND + 1, true, true));
        claim("scrolled up with a line still held selected, the selection keeps its text and the view does not move to"
                        + " the end",
                () -> assertThat(keptSelection).containsExactly(A_LINE_STILL_HELD, true));
        claim("and the view is set back by the height of the " + FIFTY_LINES + " lines taken from the head, within one"
                        + " line, so the lines in view stay in view",
                () -> assertThat(heldView[0] - heldView[1]).isCloseTo(FIFTY_LINES * heldView[2],
                        org.assertj.core.data.Offset.offset(heldView[2])));
        claim("a selected line that the bound then takes: the selection is cleared and the caret stands at the start of"
                        + " the first line still held",
                () -> assertThat(clearedSelection).containsExactly(0, true, true));
        claim("back at the bottom with nothing selected, it follows again and still holds " + THE_BOUND + " lines under"
                        + " its head line",
                () -> assertThat(followingAgain).containsExactly((long) THE_BOUND + 1, true));
    }

    /**
     * <i>Open the output file</i> (ADR-456 section 5): enabled only while the panel shows an output file, it hands that
     * file to the system to open, reading nothing; an open that fails is said, and nothing else changes. The hand-off
     * is the test's own, so no application is started.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The output panel holds the last lines of the output")
    @DisplayName("Open the output file is enabled only while the panel shows an output file, opens that file alone, and says why where it cannot")
    void openTheOutputFileIsEnabledOnlyWhileAFileIsShownAndOpensThatFile() throws Exception {
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Path outputFile = logs.resolve("output-" + AN_ID + ".log");
        Files.writeString(outputFile, numbered(1, LINES_HELD), StandardCharsets.UTF_8);
        AtomicReference<Child.Held> held = new AtomicReference<>(heldFrom(1, LINES_HELD));
        List<URI> handed = new ArrayList<>();
        List<String> said = new ArrayList<>();
        AtomicReference<RuntimeException> theHandOffThrows = new AtomicReference<>();
        TextArea area = HeadlessToolkit.onTheToolkit(() -> new TextArea());
        Button open = HeadlessToolkit.onTheToolkit(() -> new Button());
        OutputPanel panel = new OutputPanel(area, open, address -> {
            if (theHandOffThrows.get() != null) {
                throw theHandOffThrows.get();
            }
            handed.add(address);
        }, said::add);

        List<Boolean> disabledWithNothing = HeadlessToolkit.onTheToolkit(() -> List.of(open.isDisabled()));
        boolean disabledWithTheChildsLines = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsTheChild();
            panel.tick(held::get);
            open.fire();
            return open.isDisabled();
        });
        List<URI> handedBeforeTheFile = List.copyOf(handed);
        Object[] withTheFile = HeadlessToolkit.onTheToolkit(() -> {
            panel.fileNamedBy(workingDirectory, AN_ID, () -> {
            });
            String before = area.getText();
            open.fire();
            return new Object[] {open.isDisabled(), area.getText().equals(before)};
        });
        List<URI> handedWithTheFile = List.copyOf(handed);
        theHandOffThrows.set(new IllegalStateException(NO_APPLICATION));
        Object[] whenTheHandOffThrows = HeadlessToolkit.onTheToolkit(() -> {
            String before = area.getText();
            open.fire();
            return new Object[] {open.isDisabled(), area.getText().equals(before)};
        });
        theHandOffThrows.set(null);
        Files.delete(outputFile);
        Object[] withTheFileGone = HeadlessToolkit.onTheToolkit(() -> {
            String before = area.getText();
            open.fire();
            return new Object[] {open.isDisabled(), area.getText().equals(before)};
        });
        List<URI> handedAtTheEnd = List.copyOf(handed);
        boolean disabledWithAPress = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsAPress().accept("a line of the start");
            panel.tick(held::get);
            open.fire();
            return open.isDisabled();
        });
        boolean disabledWithNoChild = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsNoChild();
            return open.isDisabled();
        });

        claim("with nothing shown, and with the child's held lines shown, the button is disabled and a press hands"
                        + " nothing to the system",
                () -> {
                    assertThat(disabledWithNothing).containsExactly(true);
                    assertThat(disabledWithTheChildsLines).isTrue();
                    assertThat(handedBeforeTheFile).isEmpty();
                });
        claim("once the output file is shown the button is enabled, and a press hands the system that file's address"
                        + " alone, the panel's text unchanged",
                () -> {
                    assertThat(withTheFile).containsExactly(false, true);
                    assertThat(handedWithTheFile).containsExactly(outputFile.toUri());
                });
        claim("where the hand-off to the system fails, the panel says the file could not be opened and why, and"
                        + " nothing else changes",
                () -> {
                    assertThat(whenTheHandOffThrows).containsExactly(false, true);
                    assertThat(said).first().isEqualTo("the output file could not be opened: " + NO_APPLICATION);
                });
        claim("where the file is no longer there, a press hands nothing, says so naming the file, and nothing else"
                        + " changes",
                () -> {
                    assertThat(withTheFileGone).containsExactly(false, true);
                    assertThat(handedAtTheEnd).containsExactly(outputFile.toUri());
                    assertThat(said).containsExactly("the output file could not be opened: " + NO_APPLICATION,
                            "the output file could not be opened: " + outputFile + " is not there");
                });
        claim("with a start's lines shown, and with nothing shown again, the button is disabled",
                () -> assertThat(List.of(disabledWithAPress, disabledWithNoChild)).containsExactly(true, true));
    }

    /**
     * The view on the change at which the head line first appears (ADR-456 section 3): the head line is a line above
     * the rest, so where the change takes no line of its own, the view moves down by that one line to keep the lines in
     * it.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The output panel holds the last lines of the output")
    @DisplayName("Scrolled up, the view keeps its lines in view on the tick at which the line saying how many are not shown first appears")
    void scrolledUpTheViewKeepsItsLinesAsTheHeadLineFirstAppears() throws Exception {
        AtomicReference<Child.Held> held = new AtomicReference<>(heldFrom(1, MORE_LINES_THAN_THE_PANEL_SHOWS));
        TextArea area = HeadlessToolkit.onTheToolkit(() -> {
            TextArea text = new TextArea();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setScene(new Scene(new StackPane(text), 400, 200));
            stage.show();
            return text;
        });
        OutputPanel panel = new OutputPanel(area);
        HeadlessToolkit.onTheToolkit(() -> {
            panel.showsTheChild();
            panel.tick(held::get);
            laidOut(area);
            return null;
        });
        double[] scrolledUp = HeadlessToolkit.onTheToolkit(() -> {
            laidOut(area);
            area.setScrollTop(greatestScroll(area) / 2);
            laidOut(area);
            return new double[] {area.getScrollTop(), lineHeight(area), greatestScroll(area)};
        });
        double[] view = HeadlessToolkit.onTheToolkit(() -> {
            // the child read lines it no longer holds before the panel looked again: they are never shown
            held.set(heldFrom(MORE_LINES_THAN_THE_PANEL_SHOWS + TEN + 1, MORE_LINES_THAN_THE_PANEL_SHOWS + FIFTY_LINES));
            panel.tick(held::get);
            laidOut(area);
            return new double[] {scrolledUp[0], area.getScrollTop(), scrolledUp[1]};
        });
        assertThat(scrolledUp[0]).as("the view is scrolled up, well away from both ends, before the tick")
                .isGreaterThan(scrolledUp[1] * TEN).isLessThan(scrolledUp[2] - scrolledUp[1] * TEN);
        String head = area.getText().lines().findFirst().orElse("");

        claim("the tick writes the head line where there was none, saying the " + TEN + " lines never shown are not"
                        + " shown, and takes no line",
                () -> assertThat(head).isEqualTo(notShown(TEN)));
        claim("and the view moves down by that one line, within half a line, so the lines that were in view stay in"
                        + " view",
                () -> assertThat(view[1] - view[0]).isCloseTo(view[2],
                        org.assertj.core.data.Offset.offset(view[2] / 2)));
    }

    /**
     * A first load's reading of the file (ADR-456 section 2): carriage returns taken off, a last line not yet ended
     * waiting for its end, the lines before the kept ones counted across more than one block, and a character of three
     * bytes that the edge of the last block read cuts in two decoded whole.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The output panel holds the last lines of the output")
    @DisplayName("A first load of an output file takes off carriage returns, keeps an unended last line back, counts the lines before its last ones and decodes a character cut by a block's edge whole")
    void aFirstLoadReadsCarriageReturnsAnUnendedLineAndACharacterAcrossTwoBlocks() throws Exception {
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Path outputFile = logs.resolve("output-" + AN_ID + ".log");
        String run = "€".repeat(EUROS);
        String beforeTheRun = crlf("before ", 1, LINES_BEFORE, BEFORE_LINE_WIDTH)
                + crlf("line ", 1, THE_BOUND - TEN - 1, 0) + "line " + (THE_BOUND - TEN) + " ";
        String afterTheRun = "\r\n" + crlf("line ", THE_BOUND - TEN + 1, THE_BOUND, 0) + UNENDED;
        byte[] head = beforeTheRun.getBytes(StandardCharsets.UTF_8);
        byte[] tail = afterTheRun.getBytes(StandardCharsets.UTF_8);
        long size = head.length + 3L * EUROS + tail.length;
        // the edge of the last block read, counted from the file's end, falls inside the run: moved off a character's
        // start by one more byte after the run where it would fall on one
        boolean onAStart = (size - BLOCK - head.length) % 3 == 0;
        String padded = onAStart ? afterTheRun.replace("\r\nline " + (THE_BOUND - TEN + 1) + "\r\n",
                "\r\nline " + (THE_BOUND - TEN + 1) + " \r\n") : afterTheRun;
        Files.writeString(outputFile, beforeTheRun + run + padded, StandardCharsets.UTF_8);
        long written = Files.size(outputFile);
        long cut = written - BLOCK - head.length;
        TextArea area = HeadlessToolkit.onTheToolkit(() -> new TextArea());
        OutputPanel panel = new OutputPanel(area);

        String loaded = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsNoChild();
            panel.fileNamedBy(workingDirectory, AN_ID, () -> {
            });
            return area.getText();
        });
        Files.writeString(outputFile, "\r\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        String ended = HeadlessToolkit.onTheToolkit(() -> {
            panel.tick(() -> new Child.Held(0, List.of()));
            return area.getText();
        });

        claim("the file is laid out as the case wants: the edge of the last " + BLOCK + " bytes read cuts a character"
                        + " of three bytes in two, and more than " + BLOCK + " bytes lie before the kept lines",
                () -> {
                    assertThat(cut % 3).isNotZero();
                    assertThat(cut).isPositive().isLessThan(3L * EUROS);
                    assertThat(LINES_BEFORE * (long) BEFORE_LINE_WIDTH).isGreaterThan(BLOCK);
                });
        claim("at its first load, its last " + THE_BOUND + " whole lines under a head line counting the " + LINES_BEFORE
                        + " before them, with no carriage return and without the last line, not yet ended",
                () -> {
                    assertThat(Shape.of(loaded)).isEqualTo(new Shape(THE_BOUND + 1, notShown(LINES_BEFORE), 1,
                            THE_BOUND));
                    assertThat(loaded).doesNotContain("\r").doesNotContain(UNENDED);
                });
        claim("the line holding the character the block's edge cut is decoded whole",
                () -> assertThat(loaded).contains("\nline " + (THE_BOUND - TEN) + " " + run + "\n"));
        claim("once ended, the last line is appended once, without its carriage return, one more line taken from the"
                        + " head",
                () -> {
                    assertThat(ended).endsWith("\n" + UNENDED + "\n").doesNotContain("\r");
                    assertThat(ended.lines().filter(UNENDED::equals).count()).isEqualTo(1);
                    assertThat(ended.lines().findFirst()).hasValue(notShown(LINES_BEFORE + 1));
                });
    }

    /**
     * A first load that fails (ADR-456 sections 2 and 5): the file's open is refused once, as another process holding it
     * would refuse it. No file is shown and nothing of it is read as growth, the child's lines stay, and the next
     * reading that names the file loads its last lines alone.
     */
    @Test
    @Issue("957")
    @Link(name = "ADR-456", url = Adr.THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD, type = "adr")
    @Story("The output panel holds the last lines of the output")
    @DisplayName("A first load of the output file that fails shows no file and reads none of it, and the next reading loads its last lines")
    void aFirstLoadThatFailsShowsNoFileAndIsTriedAgain() throws Exception {
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Path outputFile = logs.resolve("output-" + AN_ID + ".log");
        Files.writeString(outputFile, numbered(1, THE_BOUND + SEVEN), StandardCharsets.UTF_8);
        AtomicReference<Child.Held> held = new AtomicReference<>(heldFrom(1, LINES_HELD));
        java.util.concurrent.atomic.AtomicInteger opensToRefuse = new java.util.concurrent.atomic.AtomicInteger(1);
        List<Boolean> letGo = new ArrayList<>();
        TextArea area = HeadlessToolkit.onTheToolkit(() -> new TextArea());
        Button open = HeadlessToolkit.onTheToolkit(() -> new Button());
        OutputPanel panel = new OutputPanel(area, open, address -> {
        }, line -> {
        }, file -> {
            if (opensToRefuse.getAndDecrement() > 0) {
                throw new java.io.IOException("the file is held by another process");
            }
            return java.nio.channels.FileChannel.open(file, StandardOpenOption.READ);
        });

        String childsLines = HeadlessToolkit.onTheToolkit(() -> {
            panel.showsTheChild();
            panel.tick(held::get);
            return area.getText();
        });
        Object[] afterTheFailure = HeadlessToolkit.onTheToolkit(() -> {
            panel.fileNamedBy(workingDirectory, AN_ID, () -> letGo.add(true));
            boolean shown = panel.showsAFile();
            boolean disabled = open.isDisabled();
            panel.tick(held::get);
            return new Object[] {shown, disabled, area.getText(), List.copyOf(letGo)};
        });
        Object[] afterTheRetry = HeadlessToolkit.onTheToolkit(() -> {
            panel.fileNamedBy(workingDirectory, AN_ID, () -> letGo.add(true));
            return new Object[] {panel.showsAFile(), open.isDisabled(), Shape.of(area.getText()), List.copyOf(letGo)};
        });

        claim("the first load refused: no file is shown, the button stays disabled, the child's lines stay and are not"
                        + " let go, and a tick reads nothing of the file",
                () -> assertThat(afterTheFailure).containsExactly(false, true, childsLines, List.of()));
        claim("the next reading that names the file loads its last " + THE_BOUND + " lines alone, under the head line"
                        + " counting the " + SEVEN + " before them, lets the child's lines go and enables the button",
                () -> assertThat(afterTheRetry).containsExactly(true, false,
                        new Shape(THE_BOUND + 1, notShown(SEVEN), SEVEN + 1, THE_BOUND + SEVEN), List.of(true)));
    }

    /** {@code <prefix><n>} for each {@code n} from {@code from} to {@code to}, padded with spaces to {@code width}, each ended by CRLF. */
    private static String crlf(String prefix, int from, int to, int width) {
        StringBuilder text = new StringBuilder();
        for (int line = from; line <= to; line++) {
            String words = prefix + line;
            text.append(words).append(" ".repeat(Math.max(0, width - words.length()))).append("\r\n");
        }
        return text.toString();
    }

    /** The first, second and last lines of a panel's text, and how many lines it has. */
    record Shape(int lines, String head, int firstNumbered, int lastNumbered) {

        /** The shape of {@code text}: its line count, its first line, and the numbers of its second and last lines. */
        static Shape of(String text) {
            List<String> lines = text.lines().toList();
            return new Shape(lines.size(), lines.isEmpty() ? "" : lines.getFirst(),
                    lines.size() < 2 ? -1 : numberOf(lines.get(1)), lines.isEmpty() ? -1 : numberOf(lines.getLast()));
        }

        private static int numberOf(String line) {
            return line.startsWith("line ") ? Integer.parseInt(line.substring("line ".length())) : -1;
        }
    }

    /** The head line of a child's held lines or an output file, saying {@code count} lines are not shown. */
    private static String notShown(int count) {
        return count + " lines are not shown here; the output file and logs/vespera.log hold them";
    }

    /** {@code line <from>} to {@code line <to>}, each ended. */
    private static String numbered(int from, int to) {
        StringBuilder text = new StringBuilder();
        for (int line = from; line <= to; line++) {
            text.append("line ").append(line).append('\n');
        }
        return text.toString();
    }

    /** What the child holds where it has read {@code to} lines and holds those from {@code from} on. */
    private static Child.Held heldFrom(int from, int to) {
        return new Child.Held(to, IntStream.rangeClosed(from, to).mapToObj(n -> "line " + n).toList());
    }

    /** The panel's greatest scroll, its text's height less its view's, as its skin lays it out. */
    private static double greatestScroll(TextArea area) {
        if (!(area.lookup(".scroll-pane") instanceof ScrollPane scroll) || !(scroll.getContent() instanceof Region content)) {
            throw new AssertionError("the panel's skin lays out no scroll");
        }
        return Math.max(0, content.getHeight() - scroll.getViewportBounds().getHeight());
    }

    /** One line's height as the panel lays its text out: its text's height over its lines. */
    private static double lineHeight(TextArea area) {
        if (!(area.lookup(".scroll-pane") instanceof ScrollPane scroll) || !(scroll.getContent() instanceof Region content)) {
            throw new AssertionError("the panel's skin lays out no scroll");
        }
        return content.getHeight() / Math.max(1, area.getText().lines().count());
    }

    /** The child holds every line from 1 to {@code last}, as {@code line <n>}. */
    private static void linesUpTo(AtomicReference<Child.Held> held, int last) {
        held.set(new Child.Held(last, IntStream.rangeClosed(1, last).mapToObj(n -> "line " + n).toList()));
    }

    private static void laidOut(TextArea area) {
        area.applyCss();
        area.layout();
        area.getScene().getRoot().applyCss();
        area.getScene().getRoot().layout();
    }
}
