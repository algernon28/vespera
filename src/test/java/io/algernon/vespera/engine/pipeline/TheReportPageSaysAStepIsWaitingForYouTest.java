package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;

/**
 * What {@code report.html} draws for a step that waits for a value the operator gives: plain words in its steps, its
 * timeline, its section of the steps waiting and its steps tile, while {@code report.json} keeps the step's state as it
 * was written.
 */
@Epic("Pipeline")
@Feature("The invocation report")
@Link(name = "ADR-455", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
class TheReportPageSaysAStepIsWaitingForYouTest {

    private static final Instant T0 = Instant.parse("2026-12-06T08:00:00Z");

    private static final String WAITING_STEP = "seed-corpus-comparison";

    private static final String THE_REPORTS_VALUE = "stopped at a gate";

    @TempDir
    Path workingDirectory;

    @Test
    @Story("A step waiting for a value says so in plain words")
    @DisplayName("report.html says the step that waits, and its leg, are waiting for you and what the step needs, and report.json keeps the step's state as written")
    void reportHtmlSaysWaitingForYouAndReportJsonKeepsTheStepsState() throws IOException {
        InvocationReport report = new InvocationReport(workingDirectory, Duration.ofSeconds(7),
                Clock.fixed(T0.plusSeconds(600), ZoneOffset.UTC),
                () -> new DisplayPresence.Answer(true, "display-variable", null), "", "");
        report.begins("run");
        report.job(aJobWaitingAtTheSeedFolder());
        String page = Files.readString(workingDirectory.resolve("report.html"), StandardCharsets.UTF_8);
        // the attribute and the colour rule the page draws the state by keep the report's value: what is left is read
        String read = page.replace("\"" + THE_REPORTS_VALUE + "\"", "\"\"");
        JsonNode json = TheReportFile.in(workingDirectory);

        claim("the steps table gives the step that waits as waiting for you",
                () -> assertThat(page).contains("<td>" + WAITING_STEP + "</td><td>waiting for you</td>"));
        claim("the timeline gives the step and the relevance leg holding it as waiting for you",
                () -> assertThat(read.split(">waiting for you</text>", -1)).as("the timeline's states").hasSizeGreaterThan(2));
        claim("the section of the steps waiting is headed waiting for you, and says the step is waiting for you and"
                        + " needs the seed folder's key",
                () -> assertThat(page).contains("<h2>Waiting for you</h2>",
                        "Steps waiting for you, the value each needs and the analysis reports to read it from.",
                        WAITING_STEP + " is waiting for you: it needs <code>seedFolder</code>"));
        claim("the steps tile says, on hover, how many have finished or are waiting for you",
                // a hover text is escaped for the attribute it is written into, its apostrophe included (ADR-275 section 3)
                () -> assertThat(page).contains("How many of the job&#39;s steps have finished or are waiting for you."));
        claim("no word the page draws says gate",
                () -> assertThat(read).doesNotContain("at a gate").doesNotContain("<h2>Gates</h2>"));
        claim("report.json keeps the step's state, the relevance leg's and the gate's key as written",
                () -> {
                    assertThat(TheReportFile.step(json, WAITING_STEP).path("state").asString())
                            .isEqualTo(THE_REPORTS_VALUE);
                    assertThat(json.path("gates").get(0).path("key").asString()).isEqualTo("seedFolder");
                    List<String> relevance = new ArrayList<>();
                    json.path("legs").forEach(leg -> {
                        if ("relevance".equals(leg.path("name").asString())) {
                            relevance.add(leg.path("state").asString());
                        }
                    });
                    assertThat(relevance).containsExactly(THE_REPORTS_VALUE);
                });
    }

    /**
     * The job of a `vespera run` that ended at the seed corpus comparison for want of the seed folder: the steps before
     * it finished, the rest not started.
     */
    private static InvocationReport.Reading aJobWaitingAtTheSeedFolder() {
        List<InvocationReport.Step> steps = new ArrayList<>();
        List<String> order = InvocationReport.STEPS_IN_JOB_ORDER;
        int waiting = order.indexOf(WAITING_STEP);
        for (int i = 0; i < order.size(); i++) {
            String state = i < waiting ? "finished" : i == waiting ? THE_REPORTS_VALUE : "not started";
            Instant start = i <= waiting ? T0.plusSeconds(i * 30L) : null;
            Instant end = start == null ? null : start.plusSeconds(25);
            steps.add(new InvocationReport.Step(order.get(i), state, 10L, 10L, 0L, start, end,
                    start == null ? null : 25L, null, null, null));
        }
        return new InvocationReport.Reading(true, "completed", steps,
                Map.of(WAITING_STEP, Optional.of("seedFolder")), 2_000L, null, List.of(),
                new InvocationReport.Runs("none", List.of()), Map.of(), List.of());
    }
}
