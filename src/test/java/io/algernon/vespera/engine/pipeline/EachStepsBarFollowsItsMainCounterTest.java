package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static io.algernon.vespera.engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest.A_RUN_OF;
import static io.algernon.vespera.engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest.THE_TABLE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.JOB_START;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.NO_SCHEDULED_WRITE_MEANWHILE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.WRITTEN_AT;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aJob;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aReport;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aStep;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.ledger.RunId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.core.step.StepExecution;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * ADR-450 §1: a step's {@code done} and {@code total} in {@code report.json}, from which the control panel draws the
 * step's bar, are its main counter's once it has counted, embedding scoring's its characters (ADR-467); before then,
 * by ADR-481 §3, the step is given neither, whatever line it said last, its main counter's or another's. The step's
 * progress line stays its last line.
 *
 * <p>The job's listener is driven as {@code EachStepsDoneFollowsItsMainCounterAloneTest} drives it: executions built by
 * hand, progress lines said on the test's thread with the step bound to it, and the sampler's reading made on the test's
 * thread. Each label is the one the shipped step says.
 */
@Epic("Operation")
@Feature("The control panel")
@Link(name = "ADR-450", url = Adr.A_STEPS_BAR_FOLLOWS_ITS_MAIN_COUNTER_AND_A_CHART_WITH_NO_POINT_SHOWS_ITS_WORDS_ALONE,
        type = "adr")
@Link(name = "ADR-446", url = Adr.A_STEPS_CHART_DRAWS_ITS_DONE_FROM_ITS_MAIN_COUNTER_ALONE, type = "adr")
class EachStepsBarFollowsItsMainCounterTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** Embedding scoring's corpus survivors, its main counter's label (ADR-446 section 1): three scored of twenty. */
    private static final long SURVIVORS = 20;

    private static final int SURVIVORS_SCORED = 3;

    /** Its corpus survivor chunks, a running counter, which says its first line at its thousandth chunk. */
    private static final int CHUNKS_EMBEDDED = 1_000;

    /** What each step's other counter counts in the table's test, its main counter counting nothing: four of ten, 40%. */
    private static final long OTHER_COUNTERS_TOTAL = 10;

    private static final int OTHER_COUNTERS_DONE = 4;

    @TempDir
    Path workingDirectory;

    /**
     * ADR-481 section 3, amending ADR-467 section 3: embedding scoring's survivors' counter, its main counter by
     * ADR-446 section 1, counting three of twenty and saying a line at each, then its chunks' counter a thousand and
     * saying its first line, no character and no token counted, at a reading while it runs. The shipped step counts an
     * occurrence's characters before either counter counts it (ADR-467 section 2), so it never stands here; the claim
     * is that no line is read for its count, its main counter's no more than another's.
     */
    @Test
    @Link(name = "ADR-481", url = Adr.GENERATIONS_CHART_AND_BAR_COUNT_THE_CLUSTERS_IT_GOES_THROUGH, type = "adr")
    @Link(name = "ADR-467", url = Adr.EMBEDDING_SCORINGS_DONE_IS_THE_CHARACTERS_IT_HAS_EMBEDDED, type = "adr")
    @Story("The window shows how each step has gone")
    @DisplayName("Before its first character is counted, embedding scoring is given no count and no total, whatever its survivors' and its chunks' counters said, its progress line the last said and its chart holding no count done")
    void embeddingScoringIsGivenNoCountBeforeItsCharactersCountWhateverItsCountersSaid() throws IOException {
        JobSampler sampler = aSampler();
        JobExecution job = aJob();
        sampler.beforeJob(job);
        new InvocationRuns(job.getExecutionContext()).record(StageModules.EMBEDDING_SCORING.stage(),
                new RunId("5c".repeat(32)));
        StepExecution scoring = aStep(job, StepNames.EMBEDDING_SCORING, BatchStatus.STARTED, 0, null);

        StageProgress survivors =
                on(scoring, () -> StageProgress.over("Stage 5c (embedding scoring, corpus survivors)", SURVIVORS));
        counts(scoring, survivors, SURVIVORS_SCORED);
        StageProgress chunks =
                on(scoring, () -> StageProgress.running("Stage 5c (embedding scoring, corpus survivor chunks)"));
        counts(scoring, chunks, CHUNKS_EMBEDDED);
        readsOnce(sampler);

        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("embedding scoring is given no count and no total: not the 3 of 20 its survivors' counter said, nor the"
                        + " 1,000 chunks said after them, no character having been counted",
                () -> {
                    assertThat(progress.path("done").isNumber()).as("a count given").isFalse();
                    assertThat(progress.path("total").isNumber()).as("a total given").isFalse();
                });
        claim("its progress line is the last it said, the chunks'",
                () -> assertThat(progress.get("line").asString())
                        .isEqualTo("Stage 5c (embedding scoring, corpus survivor chunks): 1,000 so far"));
        claim("its chart holds no point of its count done: the window draws a bar moving with no share beside a chart"
                        + " saying no count yet",
                () -> assertThat(donePointsOf(StepNames.EMBEDDING_SCORING)).isZero());
    }

    /**
     * ADR-481 section 3, amending ADR-450 section 1: each step of the shared table that says another counter, that counter
     * alone counting four of its ten and saying a line at each, its main counter having counted nothing, at a reading
     * while it runs. Each step is run by a sampler of its own, so that each reading is of that step alone.
     */
    @Test
    @Link(name = "ADR-481", url = Adr.GENERATIONS_CHART_AND_BAR_COUNT_THE_CLUSTERS_IT_GOES_THROUGH, type = "adr")
    @Story("The window shows how each step has gone")
    @DisplayName("Before its main counter has counted, no step is given a count or a total, whatever another of its counters said, and its chart holds no count done")
    void noStepIsGivenACountBeforeItsMainCounterCountsWhateverAnotherOfItsCountersSaid() throws IOException {
        Map<String, Given> expected = new LinkedHashMap<>();
        Map<String, Given> given = new LinkedHashMap<>();
        for (EachStepsDoneFollowsItsMainCounterAloneTest.Counted counted : THE_TABLE) {
            if (counted.other() == null) {
                continue;
            }
            JobSampler sampler = aSampler();
            JobExecution job = aJob();
            sampler.beforeJob(job);
            new InvocationRuns(job.getExecutionContext()).record(counted.runStage(),
                    new RunId(A_RUN_OF.get(counted.runStage())));
            StepExecution step = aStep(job, counted.step(), BatchStatus.STARTED, 0, null);

            StageProgress other = on(step, () -> StageProgress.over(counted.other(), OTHER_COUNTERS_TOTAL));
            counts(step, other, OTHER_COUNTERS_DONE);
            readsOnce(sampler);

            JsonNode progress = stepOf(counted.step()).get("progress");
            given.put(counted.step(), new Given(
                    progress != null && progress.path("line").isString() ? progress.path("line").asString() : null,
                    progress != null && progress.path("done").isNumber(),
                    progress != null && progress.path("total").isNumber(),
                    donePointsOf(counted.step())));
            expected.put(counted.step(), new Given(
                    counted.other() + ": " + OTHER_COUNTERS_DONE + " of " + OTHER_COUNTERS_TOTAL
                            + " (" + OTHER_COUNTERS_DONE * 100 / OTHER_COUNTERS_TOTAL + "%)",
                    false, false, 0));
        }
        claim("each of the steps that says another counter, that counter alone having counted 4 of 10 and said so in its"
                        + " lines, is given that line as its progress line, no count and no total, and its chart holds no"
                        + " point of its count done: the window draws a bar moving with no share beside a chart saying no"
                        + " count yet",
                () -> assertThat(given).isEqualTo(expected));
    }

    /** What the report and the chart give a step at a reading: its progress line, whether a count and a total are given, and the chart's points of done. */
    private record Given(String line, boolean countGiven, boolean totalGiven, int donePoints) {
    }

    // ---- the job

    private JobSampler aSampler() {
        JobSampler sampler = new JobSampler(workingDirectory, NO_SCHEDULED_WRITE_MEANWHILE, new StillClock(), Map::of,
                () -> new JobSampler.RunsRead(List.of(), Map.of(), Map.of()));
        InvocationReport report = aReport(workingDirectory);
        sampler.handTo(report);
        report.begins(InvocationReport.RUN);
        return sampler;
    }

    /** One reading as the sampler's own thread makes it at each interval, made on the test's thread. */
    private static void readsOnce(JobSampler sampler) {
        try {
            Method reading = JobSampler.class.getDeclaredMethod("scheduledWrite");
            reading.setAccessible(true);
            reading.invoke(sampler);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("the sampler's scheduled reading could not be made", e);
        }
    }

    private static <T> T on(StepExecution step, Supplier<T> said) {
        StepSynchronizationManager.register(step);
        try {
            return said.get();
        } finally {
            StepSynchronizationManager.close();
        }
    }

    /** {@code items} items of {@code progress} done, on this thread with {@code step} bound to it. */
    private static void counts(StepExecution step, StageProgress progress, int items) {
        on(step, () -> {
            for (int i = 0; i < items; i++) {
                progress.itemDone();
            }
            return null;
        });
    }

    /** The progress {@code report.json} gives step {@code step}; the test fails where it gives none. */
    private JsonNode progressOf(String step) throws IOException {
        JsonNode report = JSON.readTree(Files.readString(workingDirectory.resolve(InvocationReport.FILE_NAME), UTF_8));
        for (JsonNode each : report.get("steps")) {
            if (each.get("name").asString().equals(step)) {
                JsonNode progress = each.get("progress");
                if (progress == null || progress.isNull()) {
                    throw new AssertionError("report.json gives step " + step + " no progress");
                }
                return progress;
            }
        }
        throw new AssertionError("report.json lists no step " + step);
    }

    /** Step {@code step} as {@code report.json} lists it; the test fails where it lists none. */
    private JsonNode stepOf(String step) throws IOException {
        JsonNode report = JSON.readTree(Files.readString(workingDirectory.resolve(InvocationReport.FILE_NAME), UTF_8));
        for (JsonNode each : report.get("steps")) {
            if (each.get("name").asString().equals(step)) {
                return each;
            }
        }
        throw new AssertionError("report.json lists no step " + step);
    }

    /** How many points the {@code done} line of {@code step}'s chart holds; the test fails where it holds no such line. */
    private int donePointsOf(String step) throws IOException {
        JsonNode chart = JSON.readTree(Files.readString(workingDirectory.resolve("chart-step-" + step + ".json"), UTF_8));
        for (JsonNode line : chart.path("lines")) {
            if ("done".equals(line.path("name").asString())) {
                return line.path("values").size();
            }
        }
        throw new AssertionError("the chart of " + step + " holds no done line: " + chart);
    }

    /** The sampler's clock, at the instant the report's clock stands at. */
    private static final class StillClock extends Clock {

        @Override
        public ZoneId getZone() {
            return SixJobsForTests.ZONE;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return JOB_START.plusSeconds(WRITTEN_AT);
        }
    }
}
