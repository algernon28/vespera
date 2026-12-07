package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * What the control panel says of a step that waits for a value the operator gives: plain words, the value named by its
 * title and its key, on the steps' rows and legs, in the Architecture window and in the ending panel, while the report
 * the words are drawn from keeps its own value.
 */
@Epic("Operation")
@Feature("The control panel")
@Link(name = "ADR-461", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
class AStepWaitingForAValueSaysSoInPlainWordsTest {

    /** The step that waits: the seed corpus comparison, for the seed folder. */
    private static final String WAITING_STEP = "seed-corpus-comparison";

    /** The state the report gives the step that waits, which stays as it is written. */
    private static final String THE_REPORTS_VALUE = "stopped at a gate";

    private static final String PLAIN = "waiting for you";

    @Test
    @Story("A step waiting for a value says so in plain words")
    @DisplayName("The Architecture window draws the waiting stage as waiting for you, and its line says which step waits and the value it needs, by its title and its key")
    void theArchitectureWindowSaysWhichStepIsWaitingForYouAndWhatItNeeds() {
        InvocationReportFile.Report report = aJobWaitingAtTheSeedFolder();
        Architecture.Lighting lit = Architecture.light(new Architecture.Reading(report, null,
                new Architecture.Child(ControlPanelState.Start.RUN, false, Optional.of(HowItEnded.ENDED), List.of()),
                null, false));

        claim("the stage holding the step that waits is drawn as waiting, and its word, short enough for a stage's box, is needs you",
                () -> {
                    assertThat(lit.of(Architecture.Part.STAGE_5)).isEqualTo(Architecture.Lit.GATE);
                    assertThat(Architecture.Lit.GATE.words()).isEqualTo("⏸ needs you");
                });
        claim("the line above the drawing says vespera run is waiting for you at the step, and that it needs the seed"
                        + " folder, by its title and its key",
                () -> assertThat(lit.now()).isEqualTo("Ended: vespera run is waiting for you at step " + WAITING_STEP
                        + " (stage 5): it needs Seed folder (seedFolder)."));
        claim("and none of the window's words says gate",
                () -> assertThat(List.of(lit.now(), Architecture.Lit.GATE.words())).noneMatch(
                        words -> words.contains("gate")));
    }

    @Test
    @Story("A step waiting for a value says so in plain words")
    @DisplayName("The step that waits and the leg holding it read waiting for you on the steps chart")
    void theStepThatWaitsAndItsLegReadWaitingForYou() throws Exception {
        InvocationReportFile.Report report = aJobWaitingAtTheSeedFolder();
        Map<String, String> words = HeadlessToolkit.onTheToolkit(() -> {
            StepsChart chart = new StepsChart(() -> { }, new ProgressCharts());
            new Scene(chart);
            chart.applyCss();
            chart.show(report);
            return Map.of(
                    "step", stateWordsOf(chart, WAITING_STEP),
                    "leg", ((Label) chart.lookup("#leg-state-relevance")).getText(),
                    "finished step", stateWordsOf(chart, "seed-extraction"));
        });

        claim("the row of the step that waits reads waiting for you",
                () -> assertThat(words.get("step")).isEqualTo(PLAIN));
        claim("the relevance leg, which holds it, reads waiting for you",
                () -> assertThat(words.get("leg")).isEqualTo(PLAIN));
        claim("a step that finished still reads finished",
                () -> assertThat(words.get("finished step")).isEqualTo("finished"));
        claim("and the report the chart drew from still gives the step's state as it was written",
                () -> assertThat(report.steps()).anySatisfy(step -> {
                    assertThat(step.name()).isEqualTo(WAITING_STEP);
                    assertThat(step.state()).isEqualTo(THE_REPORTS_VALUE);
                }));
    }

    @Test
    @Story("A step waiting for a value says so in plain words")
    @DisplayName("The ending panel's line of each step that waits says it is waiting for you and the value it needs, by its title and its key, with the analysis reports to read it off")
    void theEndingPanelsLineOfEachStepThatWaitsSaysWhatItNeeds() {
        InvocationReportFile.Report base = aJobWaitingAtTheSeedFolder();
        InvocationReportFile.Report report = new InvocationReportFile.Report(base.format(), base.invocation(), null,
                null, null, base.steps(), List.of(), List.of(), List.of(
                        new InvocationReportFile.Gate(WAITING_STEP, "seedFolder", List.of()),
                        new InvocationReportFile.Gate("redundancy-signature", "boilerplateDocumentFrequencyFloor",
                                List.of("document-frequency")),
                        new InvocationReportFile.Gate("relevance-floor", null, List.of())),
                List.of(), List.of(), null, null, List.of(), List.of());

        List<String> gates = EndingPanel.ofAnEarlier(report, ZoneOffset.UTC).orElseThrow().gates();

        claim("each step that waits is said waiting for you, the value it needs named by its title and its key, the"
                        + " analysis reports it is read off after it, and a step with no key recorded said waiting alone",
                () -> assertThat(gates).containsExactly(
                        WAITING_STEP + " is waiting for you: it needs Seed folder (seedFolder)",
                        "redundancy-signature is waiting for you: it needs Repeated text"
                                + " (boilerplateDocumentFrequencyFloor), read off document-frequency",
                        "relevance-floor is waiting for you"));
        claim("and no line says gate",
                () -> assertThat(gates).noneMatch(line -> line.contains("gate")));
    }

    // ---- the fixtures

    /** The words a step's row draws after its bar: the fourth of its parts, after its stage, its name and its bar. */
    private static String stateWordsOf(Parent chart, String step) {
        Parent row = (Parent) chart.lookup("#step-" + step);
        return ((TextInputControl) row.getChildrenUnmodifiable().get(3)).getText();
    }

    /**
     * The report of a `vespera run` that ended with exit code 0 at the seed corpus comparison for want of the seed
     * folder: the deduplication leg and the seed extraction finished, the comparison stopped for the value, the rest not
     * started.
     */
    private static InvocationReportFile.Report aJobWaitingAtTheSeedFolder() {
        List<InvocationReportFile.Step> steps = new ArrayList<>();
        for (String name : Legs.ALL.getFirst().steps()) {
            steps.add(step(name, "finished"));
        }
        steps.add(step("seed-extraction", "finished"));
        steps.add(step(WAITING_STEP, THE_REPORTS_VALUE));
        InvocationReportFile.Report none = InvocationReportFile.Report.none();
        InvocationReportFile.Invocation invocation = new InvocationReportFile.Invocation("20261206T000000Z", 1L,
                "run", Instant.EPOCH, Instant.EPOCH.plusSeconds(60), "ended", "completed", 0, Instant.EPOCH.plusSeconds(60),
                1L);
        return new InvocationReportFile.Report(none.format(), invocation, null, null, null, List.copyOf(steps),
                List.of(), List.of(), List.of(new InvocationReportFile.Gate(WAITING_STEP, "seedFolder", List.of())),
                List.of(), List.of(), null, null, List.of(), List.of());
    }

    private static InvocationReportFile.Step step(String name, String state) {
        return new InvocationReportFile.Step(name, null, state, null, null);
    }
}
