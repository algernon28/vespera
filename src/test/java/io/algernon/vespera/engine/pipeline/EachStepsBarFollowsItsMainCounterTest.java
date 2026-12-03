package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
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
 * step's bar, are read off its main counter's latest line once it has said one, and off its last line before; the
 * step's progress line stays its last line.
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

    /** Embedding scoring's corpus survivors: three scored of twenty. */
    private static final long SURVIVORS = 20;

    private static final int SURVIVORS_SCORED = 3;

    /** Its corpus survivor chunks, a running counter, which says its first line at its thousandth chunk. */
    private static final int CHUNKS_EMBEDDED = 1_000;

    /** Byte-level reduction's sizes read, said before its main counter: four of ten. */
    private static final long OCCURRENCES = 10;

    private static final int SIZES_READ = 4;

    @TempDir
    Path workingDirectory;

    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Once a step's main counter has said a count, the report's count and total of the step stay that counter's while another counter of no total speaks, its progress line the last said")
    void aStepsCountAndTotalStayItsMainCountersWhileAnotherCounterRunning() throws IOException {
        JobSampler sampler = aSampler();
        JobExecution job = aJob();
        sampler.beforeJob(job);
        new InvocationRuns(job.getExecutionContext()).record(StageModules.EMBEDDING_SCORING.stage(),
                new RunId("5c".repeat(32)));
        StepExecution scoring = aStep(job, StepNames.EMBEDDING_SCORING, BatchStatus.STARTED, 0, null);

        counts(scoring, StageProgress.over("Stage 5c (embedding scoring, corpus survivors)", SURVIVORS),
                SURVIVORS_SCORED);
        counts(scoring, StageProgress.running("Stage 5c (embedding scoring, corpus survivor chunks)"), CHUNKS_EMBEDDED);
        readsOnce(sampler);

        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("embedding scoring's count and total are its corpus survivors', 3 of 20, not the 1,000 chunks so far said"
                        + " after them, which carry no total",
                () -> {
                    assertThat(progress.get("done").asLong()).isEqualTo(SURVIVORS_SCORED);
                    assertThat(progress.get("total").asLong()).isEqualTo(SURVIVORS);
                });
        claim("its progress line is the last it said, the chunks'",
                () -> assertThat(progress.get("line").asString())
                        .isEqualTo("Stage 5c (embedding scoring, corpus survivor chunks): 1,000 so far"));
    }

    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Before a step's main counter speaks, the report's count and total of the step are its last line's")
    void beforeItsMainCounterSpeaksAStepsCountIsItsLastLines() throws IOException {
        JobSampler sampler = aSampler();
        JobExecution job = aJob();
        sampler.beforeJob(job);
        new InvocationRuns(job.getExecutionContext()).record(StageModules.BYTE_LEVEL_REDUCTION.stage(),
                new RunId("1".repeat(64)));
        StepExecution reduction = aStep(job, StepNames.BYTE_LEVEL_REDUCTION, BatchStatus.STARTED, 0, null);

        counts(reduction, StageProgress.over("Stage 1 (byte-level reduction, sizes read)", OCCURRENCES), SIZES_READ);
        readsOnce(sampler);

        JsonNode progress = progressOf(StepNames.BYTE_LEVEL_REDUCTION);
        claim("byte-level reduction, its content hash having said nothing, counts its sizes read: 4 of 10",
                () -> {
                    assertThat(progress.get("done").asLong()).isEqualTo(SIZES_READ);
                    assertThat(progress.get("total").asLong()).isEqualTo(OCCURRENCES);
                });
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
