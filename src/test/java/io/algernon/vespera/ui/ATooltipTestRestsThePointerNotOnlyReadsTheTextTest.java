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
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A test of the control panel that reads a caption's installed text proves what the caption says and nothing of
 * whether it opens for the operator, which is how a caption that never opened over an enabled control shipped green
 * (ADR-462), and ADR-464 holds the rule. So a test class under {@code src/test/java/io/algernon/vespera/ui} that reads one, by a control's
 * {@code getTooltip()}, by {@code WindowForTests.caption(}, or by the {@code javafx.scene.control.Tooltip} property
 * key, also uses {@link RestingPointer}, or is in {@link #READING_THE_WORDS_IS_ENOUGH_THERE}, each with the reason.
 *
 * <p>It reads the sources as text, so it sees the calls it looks for and no other way of reading a caption. A class
 * listed there that no longer reads a caption, or that has come to use {@code RestingPointer}, fails too, so the list
 * only shrinks to what is true.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("976")
@Link(name = "ADR-462", url = Adr.A_CAPTION_OPENS_OVER_THE_CONTROL_IT_EXPLAINS, type = "adr")
@Link(name = "ADR-464", url = Adr.A_TEST_OF_A_CAPTION_RESTS_THE_POINTER_AND_DOES_NOT_ONLY_READ_ITS_TEXT, type = "adr")
class ATooltipTestRestsThePointerNotOnlyReadsTheTextTest {

    private static final Path THE_CONTROL_PANELS_TESTS = Path.of("src/test/java/io/algernon/vespera/ui");

    /** What reads a caption's text: a control's tooltip, the helper that reads one, or the key a node's tooltip is kept under. */
    static final Pattern READS_A_CAPTION = Pattern.compile(
            "getTooltip\\(\\)|WindowForTests\\.caption\\(|\"javafx\\.scene\\.control\\.Tooltip\"");

    /** What shows the caption is opened: the shared pointer's name. */
    static final Pattern RESTS_THE_POINTER = Pattern.compile("\\bRestingPointer\\.");

    /** A block comment or a line comment, which names a class without using it; the {@code //} of a URL is not one. */
    private static final Pattern A_COMMENT = Pattern.compile("(?s:/\\*.*?\\*/)|(?<!:)//[^\\n]*");

    /** Classes that read the words only, each with why the words are all its claim is about. */
    static final Map<String, String> READING_THE_WORDS_IS_ENOUGH_THERE = Map.ofEntries(
            Map.entry("EachStepHasAChartBeneathItsLegTest",
                    "claims the value words a marker's caption holds, not that it opens"),
            Map.entry("EveryTooltipWrapsAtAReadableWidthTest",
                    "measures the width a tooltip draws at, opening it by mouse events fired at the node itself, "
                            + "which skip the picking RestingPointer's pointer does; moving it onto RestingPointer "
                            + "wants that to hand over the open tooltip, not its text"),
            Map.entry("ExplanationsAreCaptionsOnMouseOverTest",
                    "claims which controls carry a caption and what it says; opening over a control is held by "
                            + "ACaptionOpensOverTheControlItExplainsTest"),
            Map.entry("RunAndAutoLabelWaitForDoclingAndOllamaTest",
                    "reads what the run button's caption says of the wait; the claim is the wording"),
            Map.entry("TheCodeSetsSectionTest", "claims the words of one title's caption and where its value came from"),
            Map.entry("TheControlPanelsThemeTest", "reads a sample's caption only to check it is coloured by the theme"),
            Map.entry("TheControlPanelsWindowTest", "reads the label buttons' and a hint's words as the claim of what the window says"),
            Map.entry("TheDownloadPanelTest", "reads the run button's words beside the panel's, to claim what each says"),
            Map.entry("TheEndingPanelTest", "reads the open-logs caption's words, the claim being what it names"),
            Map.entry("TheGraphicsCardQuestionTest", "reads a caption's words; the claim is what the question says"),
            Map.entry("ThePreflightSectionTest", "reads a caption's words; the claim is the columns the section holds"),
            Map.entry("ThePresetsInUseAreShownAndNotEditedTest", "reads a row's caption words, the claim being the value and source it states"),
            Map.entry("TheProfileRowIsOneLineTest", "claims the row's layout; the tooltip read is the provenance's words"),
            Map.entry("TheProvenanceSavedWithAValueTest", "claims the provenance's words a save writes, not that a caption opens"),
            Map.entry("TheValuesTheNextInvocationWantsTest", "claims the provenance's words after a save"),
            Map.entry("TheValuesWantedFollowTheWorkingDirectoryTest", "reads the run button's words to claim which holder is named"),
            Map.entry("TheWindowAsksWhatItsServicesFieldsHoldTest", "reads the run and check buttons' words, the claim being what they say"),
            Map.entry("WhereTheModelsRunIsShownAndNotEditedTest", "claims the words saying the cloud is not supported"));

    @Test
    @Story("A caption is proven shown by a test that shows it")
    @DisplayName("Every test class of the control panel that reads a caption's text also rests the pointer, or is listed with why reading is enough")
    void everyClassReadingACaptionRestsThePointerOrSaysWhyNot() {
        Map<String, String> sources = sources();
        List<String> unproven = new ArrayList<>();
        List<String> staleEntries = new ArrayList<>();
        sources.forEach((name, text) -> {
            String code = A_COMMENT.matcher(text).replaceAll("");
            boolean reads = READS_A_CAPTION.matcher(code).find();
            boolean rests = RESTS_THE_POINTER.matcher(code).find();
            boolean listed = READING_THE_WORDS_IS_ENOUGH_THERE.containsKey(name);
            if (reads && !rests && !listed) {
                unproven.add(name);
            }
            if (listed && (!reads || rests)) {
                staleEntries.add(name);
            }
        });
        List<String> missing = READING_THE_WORDS_IS_ENOUGH_THERE.keySet().stream()
                .filter(name -> !sources.containsKey(name)).toList();
        claim("every class reading a caption's text uses RestingPointer or is listed with a reason; the others: " + unproven,
                () -> assertThat(unproven).isEmpty());
        claim("every listed class still reads a caption and still does not rest the pointer; the stale: " + staleEntries,
                () -> assertThat(staleEntries).isEmpty());
        claim("every listed class exists; the missing: " + missing, () -> assertThat(missing).isEmpty());
        claim("every listed class has a reason, so the list says why", () -> assertThat(
                READING_THE_WORDS_IS_ENOUGH_THERE.values()).allSatisfy(reason -> assertThat(reason).isNotBlank()));
    }

    @Test
    @Story("A caption is proven shown by a test that shows it")
    @DisplayName("The check reads a class that only reads the words as unproven, and one that rests the pointer as proven")
    void theCheckSeesAWordsOnlyClassAndAPointerRestingClass() {
        String wordsOnly = "assertThat(control.getTooltip().getText()).isEqualTo(\"x\");";
        String viaHelper = "String c = WindowForTests.caption(root, \"id\");";
        String viaKey = "node.getProperties().get(\"javafx.scene.control.Tooltip\");";
        String resting = wordsOnly + " RestingPointer.captionOpenedOver(window, on, \"id\");";
        String namedInAComment = wordsOnly + " // RestingPointer.captionOpenedOver is not used here";
        claim("a class reading the text through a control, the helper or the key reads a caption",
                () -> assertThat(List.of(wordsOnly, viaHelper, viaKey))
                        .allSatisfy(text -> assertThat(READS_A_CAPTION.matcher(text).find()).isTrue()));
        claim("a class naming RestingPointer rests the pointer, and one that does not, does not", () -> {
            assertThat(RESTS_THE_POINTER.matcher(resting).find()).isTrue();
            assertThat(RESTS_THE_POINTER.matcher(wordsOnly).find()).isFalse();
        });
        claim("a class naming RestingPointer only in a comment does not rest the pointer", () -> {
            String code = A_COMMENT.matcher(namedInAComment).replaceAll("");
            assertThat(RESTS_THE_POINTER.matcher(code).find()).isFalse();
            assertThat(READS_A_CAPTION.matcher(code).find()).isTrue();
        });
    }

    private static Map<String, String> sources() {
        Map<String, String> read = new TreeMap<>();
        try (Stream<Path> files = Files.list(THE_CONTROL_PANELS_TESTS)) {
            for (Path file : files.filter(f -> f.getFileName().toString().endsWith("Test.java")).toList()) {
                String name = file.getFileName().toString();
                if (!name.equals("ATooltipTestRestsThePointerNotOnlyReadsTheTextTest.java")) {
                    read.put(name.substring(0, name.length() - ".java".length()), Files.readString(file));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return read;
    }
}
