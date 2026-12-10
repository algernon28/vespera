package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.JOB_START;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.NO_SCHEDULED_WRITE_MEANWHILE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.ZONE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aJob;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aReport;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aStep;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.at;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.corpus.WalkRecorder;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.WalkId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.core.step.StepExecution;
import tools.jackson.databind.json.JsonMapper;

/**
 * ADR-450 §4: a step's chart starts at its step's start, second 0, its {@code done} 0 there once a later sample holds a
 * {@code done}, so that a step going through between two readings draws a line from 0 to its count, not a lone point.
 * ADR-482 §1: a sample's second is counted in whole milliseconds, so that a step run within one second does too.
 *
 * <p>The job's listener is driven as {@code EachStepsChartIsKeptBesideTheReportTest} drives it, the sampler's one reading
 * made on the test's thread {@link #FIRST_READING} seconds after the job, and its steps, started.
 */
@Epic("Operation")
@Feature("The control panel")
@Link(name = "ADR-450", url = Adr.A_STEPS_BAR_FOLLOWS_ITS_MAIN_COUNTER_AND_A_CHART_WITH_NO_POINT_SHOWS_ITS_WORDS_ALONE,
        type = "adr")
class EachStepsChartStartsAtItsStepsStartTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** When the sampler's one reading falls, in seconds after the job and its step started. */
    private static final long FIRST_READING = 10;

    /** When the census ends, before that reading: it goes through between two readings. */
    private static final long CENSUS_ENDS = 3;

    /** The walk the census walks and hands the job, and the entries its last line says it walked. */
    private static final long THE_WALK = 46;

    private static final long WALKED = 45_000;

    /** Byte-level reduction's sizes read, said before its main counter has spoken: four of ten. */
    private static final long OCCURRENCES = 10;

    private static final int SIZES_READ = 4;

    @TempDir
    Path workingDirectory;

    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A census that walks between two readings draws its entries from 0 at its start to its count at the reading that freezes it")
    void aCensusThatWalksBetweenTwoReadingsDrawsALineFromZero() throws IOException {
        JobSampler sampler = aSampler();
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution census = aStep(job, StepNames.CENSUS, BatchStatus.STARTED, 0, null);
        LoggerFactory.getLogger(WalkRecorder.class).info(
                "Stage 0 (census): {} entries walked so far, {} directories entered, under walk {}",
                String.format(Locale.ROOT, "%,d", WALKED), String.format(Locale.ROOT, "%,d", WALKED / 10), THE_WALK);
        new InvocationRuns(job.getExecutionContext()).recordCorpusWalk(new WalkId(THE_WALK));
        census.setStatus(BatchStatus.COMPLETED);
        census.setEndTime(at(CENSUS_ENDS));
        readsOnce(sampler);

        Chart chart = Chart.in(fileOf(StepNames.CENSUS));
        claim("the census's chart is frozen at its end and its done runs from 0 entries at second 0, its start, to the"
                        + " 45,000 walked at second 10, the reading that froze it",
                () -> {
                    assertThat(chart.finishedAt()).isEqualTo(JOB_START.plusSeconds(CENSUS_ENDS).toString());
                    assertThat(chart.lines()).containsExactly(new Line("done", List.of(0.0, (double) FIRST_READING),
                            List.of(0.0, (double) WALKED)));
                });
    }

    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A step whose main counter has not spoken draws no done at its start, its kinds' lines starting there")
    void aStepWhoseMainCounterHasNotSpokenDrawsNoDoneAtItsStart() throws IOException {
        JobSampler sampler = aSampler();
        JobExecution job = aJob();
        sampler.beforeJob(job);
        new InvocationRuns(job.getExecutionContext()).record(StageModules.BYTE_LEVEL_REDUCTION.stage(),
                new RunId("1".repeat(64)));
        StepExecution reduction = aStep(job, StepNames.BYTE_LEVEL_REDUCTION, BatchStatus.STARTED, 0, null);
        StepSynchronizationManager.register(reduction);
        try {
            StageProgress sizes = StageProgress.over("Stage 1 (byte-level reduction, sizes read)", OCCURRENCES);
            for (int i = 0; i < SIZES_READ; i++) {
                sizes.itemDone();
            }
        } finally {
            StepSynchronizationManager.close();
        }
        readsOnce(sampler);

        Chart chart = Chart.in(fileOf(StepNames.BYTE_LEVEL_REDUCTION));
        claim("byte-level reduction's done holds no point, not even the 0 at its start, its content hash having said"
                        + " nothing",
                () -> assertThat(chart.lines().getFirst()).isEqualTo(new Line("done", List.of(), List.of())));
        claim("each of its five kinds' lines holds a point at second 0, its start, and at second 10, the reading",
                () -> assertThat(chart.lines().subList(1, chart.lines().size()))
                        .hasSize(5)
                        .allSatisfy(line -> assertThat(line.seconds()).containsExactly(0.0, (double) FIRST_READING)));
    }

    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A step that starts and finishes within one second, counting 0, draws a line from its start to the reading, not a lone point")
    @Link(name = "ADR-482", url = Adr.A_CHARTS_SECONDS_ARE_COUNTED_TO_THE_MILLISECOND_SO_THAT_A_STEP_RUN_WITHIN_ONE_SECOND_DRAWS_A_LINE,
            type = "adr")
    void aStepThatRunsWithinOneSecondDrawsALineNotALonePoint() throws IOException {
        JobSampler sampler = aSamplerReadingAfter(SUB_SECOND_READING);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution census = aStep(job, StepNames.CENSUS, BatchStatus.STARTED, 0, null);
        LoggerFactory.getLogger(WalkRecorder.class).info(
                "Stage 0 (census): {} entries walked so far, {} directories entered, under walk {}", 0, 0, THE_WALK);
        new InvocationRuns(job.getExecutionContext()).recordCorpusWalk(new WalkId(THE_WALK));
        census.setStatus(BatchStatus.COMPLETED);
        census.setEndTime(at(0));
        readsOnce(sampler);

        Chart chart = Chart.in(fileOf(StepNames.CENSUS));
        claim("the chart's done holds two samples of 0, at second 0 its start and at second 0.437 the reading 437.6 ms"
                        + " later, counted in whole milliseconds, so that its two points are apart and the window draws a"
                        + " line between them",
                () -> assertThat(chart.lines()).containsExactly(new Line("done",
                        List.of(0.0, SUB_SECOND_READING_AS_WRITTEN), List.of(0.0, 0.0))));
    }

    // ---- the job

    /**
     * A reading 437.6 ms after the job and its step started, within their first second, and not on a whole millisecond,
     * so that a second counted to a tenth (0.4), rounded (0.438) or past the millisecond (0.4376) is told apart.
     */
    private static final Duration SUB_SECOND_READING = Duration.ofMillis(437).plusNanos(600_000);

    /** The second that reading is written at: its whole milliseconds, 437, in seconds. */
    private static final double SUB_SECOND_READING_AS_WRITTEN = 0.437;

    private JobSampler aSampler() {
        return aSamplerReadingAfter(Duration.ofSeconds(FIRST_READING));
    }

    private JobSampler aSamplerReadingAfter(Duration afterTheJob) {
        JobSampler sampler = new JobSampler(workingDirectory, NO_SCHEDULED_WRITE_MEANWHILE,
                Clock.fixed(JOB_START.plus(afterTheJob), ZONE), Map::of,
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

    private Path fileOf(String step) {
        return workingDirectory.resolve("chart-step-" + step + ".json");
    }

    /** One line of a step's chart: its name, and its points' seconds and values in order. */
    private record Line(String name, List<Double> seconds, List<Double> values) {
    }

    /** A step's file as read: when it finished or null, and its lines in order. */
    private record Chart(String finishedAt, List<Line> lines) {

        @SuppressWarnings("unchecked")
        static Chart in(Path file) throws IOException {
            if (!Files.isRegularFile(file)) {
                throw new AssertionError("no chart is written at " + file.getFileName());
            }
            Map<String, Object> read = JSON.readValue(Files.readString(file, UTF_8), Map.class);
            List<Line> lines = new ArrayList<>();
            for (Object each : (List<Object>) read.getOrDefault("lines", List.of())) {
                Map<String, Object> line = (Map<String, Object>) each;
                lines.add(new Line((String) line.get("name"), numbers(line.get("seconds")), numbers(line.get("values"))));
            }
            return new Chart((String) read.get("finishedAt"), List.copyOf(lines));
        }

        @SuppressWarnings("unchecked")
        private static List<Double> numbers(Object array) {
            return ((List<Number>) array).stream().map(Number::doubleValue).toList();
        }
    }
}
