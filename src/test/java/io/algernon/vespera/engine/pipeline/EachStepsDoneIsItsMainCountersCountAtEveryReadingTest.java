package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static io.algernon.vespera.engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest.A_RUN_OF;
import static io.algernon.vespera.engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest.THE_TABLE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.JOB_START;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.NO_SCHEDULED_WRITE_MEANWHILE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.ZONE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aJob;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aReport;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aStep;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.at;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.ledger.RunId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.core.step.StepExecution;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * ADR-459, issue 959: the {@code done} of a step's chart, {@code chart-step-<step>.json}, is the count its main counter
 * (ADR-446 section 1) has reached at each reading, once it has counted one item in the invocation, and not only the count
 * of the last line it said; the step's {@code done} and {@code total} in {@code report.json}, from which the control panel
 * draws its bar, follow the same count. Over a total of 20,000 a counter says its first line at its thousandth item
 * (ADR-093, ADR-192 section 8), so every counter here that counts fewer says none, which each test claims of the lines
 * {@code StageProgress} logged.
 *
 * <p>The job's listener is driven as {@code EachStepsDoneFollowsItsMainCounterAloneTest} drives it, whose table of the
 * thirteen steps' labels it shares: executions built by hand, counters made and counted on the test's thread with the
 * step bound to it, as the step's own thread makes and counts them, and the reading the sampler's own thread makes at
 * each interval made on the test's thread, on a clock the test moves on.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("959")
@Link(name = "ADR-459", url = Adr.A_STEPS_DONE_IS_ITS_MAIN_COUNTERS_COUNT_AT_EVERY_READING, type = "adr")
@Link(name = "ADR-446", url = Adr.A_STEPS_CHART_DRAWS_ITS_DONE_FROM_ITS_MAIN_COUNTER_ALONE, type = "adr")
@Link(name = "ADR-450", url = Adr.A_STEPS_BAR_FOLLOWS_ITS_MAIN_COUNTER_AND_A_CHART_WITH_NO_POINT_SHOWS_ITS_WORDS_ALONE,
        type = "adr")
class EachStepsDoneIsItsMainCountersCountAtEveryReadingTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** How far the test moves the sampler's clock on between two of its readings, in seconds. */
    private static final long BETWEEN_READINGS = 10;

    /**
     * A total over which a counter says its first line at its thousandth item: 5% of it is 1,000 and 1% of it 200, so
     * the line falls every {@code min(1,000, max(1,000, 200))} items.
     */
    private static final long A_LARGE_TOTAL = 20_000;

    /** The item at which a counter over {@link #A_LARGE_TOTAL} says its first line. */
    private static final int ITS_FIRST_LINE = 1_000;

    /** The extraction's first reading falls after 32 files read, its next after 15 more. */
    private static final int FIRST_READ = 32;

    private static final int MORE_READ = 15;

    /** What each step's other counter counts in the table's test: 17, a count no main counter reaches there. */
    private static final int OTHER_COUNTERS_DONE = 17;

    /**
     * A resumed extraction: its run's earlier invocations recorded 4,352 of its 20,000 survivors, so its main counter
     * counts over the 15,648 left, and their removals stand under the run, 940 failed and 1,256 degenerate.
     */
    private static final long COMMITTED_BEFORE = 4_352;

    private static final long LEFT_TO_READ = A_LARGE_TOTAL - COMMITTED_BEFORE;

    private static final long FAILED_BEFORE = 940;

    private static final long DEGENERATE_BEFORE = 1_256;

    /** The resumed extraction reads three files, and the first reading falls five seconds after the step's start. */
    private static final int RESUMED_READ = 3;

    private static final long FIRST_READING_AFTER_THE_START = 5;

    /** Byte-level reduction's sizes read, 4 of 10, each said in a line; then its content hash, 7 of 20,000, saying none. */
    private static final long SIZES_TOTAL = 10;

    private static final int SIZES_READ = 4;

    private static final int HASHED = 7;

    /** A counter of the seed-corpus comparison's shape, which the shipped step does not say: 3 compared of 20,000. */
    private static final int COMPARED = 3;

    @TempDir
    Path workingDirectory;

    private ListAppender<ILoggingEvent> logged;

    private Logger progressLogger;

    @BeforeEach
    void captureTheCountersLines() {
        logged = new ListAppender<>();
        logged.start();
        progressLogger = (Logger) LoggerFactory.getLogger(StageProgress.class);
        progressLogger.addAppender(logged);
    }

    @AfterEach
    void releaseTheCountersLines() {
        progressLogger.detachAppender(logged);
        logged.stop();
    }

    /** ADR-459 §1: the extraction's main counter counts, saying no line, and each reading draws its count. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A step's chart counts done from the first reading after its main counter's first item, before that counter says any line")
    void aStepDrawsDoneFromItsMainCountersFirstCountBeforeItSaysALine() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(clock, noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        recordsTheRun(job, StageModules.EXTRACTION);
        StepExecution extraction = aStep(job, StepNames.EXTRACTION, BatchStatus.STARTED, 0, null);

        // 32 files are read, and a reading falls; 15 more, and a reading 10 s on
        StageProgress read = on(extraction, () -> StageProgress.over("Stage 2 (extraction)", A_LARGE_TOTAL));
        itemsDone(extraction, read, FIRST_READ);
        readsOnce(sampler);
        Line atTheFirstReading = doneOf(Chart.in(fileOf(StepNames.EXTRACTION)));
        itemsDone(extraction, read, MORE_READ);
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);

        claim("the extraction's counter, 47 files read of 20,000, has said no line: its first falls at its 1,000th",
                () -> assertThat(linesSaid()).isEmpty());
        claim("at the reading after its first 32 files, the extraction's done holds 32 at second 0",
                () -> assertThat(atTheFirstReading).isEqualTo(new Line("done", List.of(0.0), List.of((double) FIRST_READ))));
        claim("at the reading 10 s on, after 15 more, its done holds 32 at second 0 and 47 at second 10",
                () -> assertThat(doneOf(Chart.in(fileOf(StepNames.EXTRACTION)))).isEqualTo(new Line("done",
                        List.of(0.0, (double) BETWEEN_READINGS),
                        List.of((double) FIRST_READ, (double) (FIRST_READ + MORE_READ)))));
    }

    /**
     * ADR-459 §1, §2: each of the thirteen steps' main counter counts, and then its other counter where the shipped step
     * says one, neither saying a line; a reading falls while it runs, and the next freezes its chart.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Each step's chart counts done from its main counter before it says any line, whatever another of its counters has counted")
    void everyStepsDoneIsItsMainCountersCountBeforeEitherOfItsCountersSaysALine() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(clock, noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);

        long second = 0;
        int mainsDone = 0;
        Map<String, List<Double>> expected = new LinkedHashMap<>();
        for (EachStepsDoneFollowsItsMainCounterAloneTest.Counted counted : THE_TABLE) {
            mainsDone++;
            new InvocationRuns(job.getExecutionContext()).record(counted.runStage(),
                    new RunId(A_RUN_OF.get(counted.runStage())));
            StepExecution step = aStep(job, counted.step(), BatchStatus.STARTED, second, null);
            int done = mainsDone;
            itemsDone(step, on(step, () -> StageProgress.over(counted.main(), A_LARGE_TOTAL)), done);
            if (counted.other() != null) {
                itemsDone(step, on(step, () -> StageProgress.over(counted.other(), A_LARGE_TOTAL)), OTHER_COUNTERS_DONE);
            }
            readsOnce(sampler);
            second += BETWEEN_READINGS;
            step.setStatus(BatchStatus.COMPLETED);
            step.setEndTime(at(second));
            clock.moveOn(BETWEEN_READINGS);
            readsOnce(sampler);
            expected.put(counted.step(), List.of((double) done, (double) done));
        }
        job.setStatus(BatchStatus.COMPLETED);
        sampler.afterJob(job);

        Map<String, List<Double>> drawn = new LinkedHashMap<>();
        for (EachStepsDoneFollowsItsMainCounterAloneTest.Counted counted : THE_TABLE) {
            drawn.put(counted.step(), doneOf(Chart.in(fileOf(counted.step()))).values());
        }
        claim("no counter of the thirteen steps said a line, none having counted 1,000 of its 20,000",
                () -> assertThat(linesSaid()).isEmpty());
        claim("each of the thirteen steps' done is its main counter's count, 1 to 13 in job order, at the reading while it"
                        + " ran and at the one that froze it, and never the 17 its other counter counted",
                () -> assertThat(drawn).isEqualTo(expected));
    }

    /** ADR-459 §1, its third bullet: the count drawn is the counter's own, so its first line moves the line drawn by one. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A step's done climbs one by one through its main counter's first line, the line said moving nothing but the count")
    void theDoneLineClimbsThroughTheMainCountersFirstLineWithoutAStep() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(clock, noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        recordsTheRun(job, StageModules.EXTRACTION);
        StepExecution extraction = aStep(job, StepNames.EXTRACTION, BatchStatus.STARTED, 0, null);
        StageProgress read = on(extraction, () -> StageProgress.over("Stage 2 (extraction)", A_LARGE_TOTAL));

        // 999 files are read, and a reading falls; the 1,000th, said in the counter's first line, and a reading 10 s on;
        // the 1,001st, and a reading 10 s on
        itemsDone(extraction, read, ITS_FIRST_LINE - 1);
        readsOnce(sampler);
        itemsDone(extraction, read, 1);
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        itemsDone(extraction, read, 1);
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);

        claim("the extraction's counter said one line, at its 1,000th file",
                () -> assertThat(linesSaid()).containsExactly("Stage 2 (extraction): 1,000 of 20,000 (5%)"));
        claim("its done holds 999, 1,000 and 1,001 at seconds 0, 10 and 20: the count at each reading, its line said at"
                        + " the second moving it by one",
                () -> assertThat(doneOf(Chart.in(fileOf(StepNames.EXTRACTION)))).isEqualTo(new Line("done",
                        List.of(0.0, (double) BETWEEN_READINGS, 2.0 * BETWEEN_READINGS),
                        List.of((double) ITS_FIRST_LINE - 1, (double) ITS_FIRST_LINE, (double) ITS_FIRST_LINE + 1))));
    }

    /**
     * ADR-459 §3: a resumed extraction's main counter counts over what its run has left to read; its chart's done starts
     * at 0 at the step's start and its bar's total is that count, while its kinds' lines hold what the run removed before.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A resumed extraction counts done from zero over what it has left to read, its removals standing from before")
    void aResumedExtractionCountsFromZeroOverWhatItHasLeftToRead() throws IOException {
        String run = A_RUN_OF.get(StageModules.EXTRACTION.stage());
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(clock, () -> new JobSampler.RunsRead(List.of(), Map.of(),
                Map.of(run, Map.of("extraction-failed", FAILED_BEFORE, "degenerate-output", DEGENERATE_BEFORE))));
        JobExecution job = aJob();
        sampler.beforeJob(job);
        recordsTheRun(job, StageModules.EXTRACTION);
        StepExecution extraction = aStep(job, StepNames.EXTRACTION, BatchStatus.STARTED, 0, null);

        // the counter counts over the survivors left to read, three are read, and a reading falls 5 s after the start
        StageProgress read = on(extraction, () -> StageProgress.over("Stage 2 (extraction)", LEFT_TO_READ));
        itemsDone(extraction, read, RESUMED_READ);
        clock.moveOn(FIRST_READING_AFTER_THE_START);
        readsOnce(sampler);

        Chart chart = Chart.in(fileOf(StepNames.EXTRACTION));
        JsonNode progress = progressOf(StepNames.EXTRACTION);
        List<Double> origin = List.of(0.0, (double) FIRST_READING_AFTER_THE_START);
        claim("the resumed extraction's done holds 0 at the step's start and 3 at the reading 5 s on, not the 4,352"
                        + " recorded before added to them",
                () -> assertThat(doneOf(chart)).isEqualTo(new Line("done", origin, List.of(0.0, (double) RESUMED_READ))));
        claim("its kinds hold what its run removed before at both points, 940 failed and 1,256 degenerate",
                () -> assertThat(chart.lines()).contains(
                        new Line("extraction-failed", origin, List.of((double) FAILED_BEFORE, (double) FAILED_BEFORE)),
                        new Line("degenerate-output", origin,
                                List.of((double) DEGENERATE_BEFORE, (double) DEGENERATE_BEFORE))));
        claim("the report's count of the step is 3 of the 15,648 left to read, the total its bar fills to",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count").isEqualTo(RESUMED_READ);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(LEFT_TO_READ);
                });
    }

    /** ADR-459 §4: the report's count and total of a step follow its main counter before the step says any line. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Before a step says any line, the report counts its main counter's items over its total, with no line")
    void theBarFollowsTheMainCountersCountBeforeTheStepSaysAnyLine() throws IOException {
        JobSampler sampler = aSampler(new MovingClock(), noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        recordsTheRun(job, StageModules.EXTRACTION);
        StepExecution extraction = aStep(job, StepNames.EXTRACTION, BatchStatus.STARTED, 0, null);

        StageProgress read = on(extraction, () -> StageProgress.over("Stage 2 (extraction)", A_LARGE_TOTAL));
        itemsDone(extraction, read, FIRST_READ);
        readsOnce(sampler);

        JsonNode progress = progressOf(StepNames.EXTRACTION);
        claim("the extraction has said no line", () -> assertThat(linesSaid()).isEmpty());
        claim("the report's count of the extraction is 32 of 20,000, and its line is null, none having been said",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count").isEqualTo(FIRST_READ);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(A_LARGE_TOTAL);
                    assertThat(progress.get("line").isNull()).as("whether its line is null").isTrue();
                });
    }

    /** ADR-459 §4: once the main counter has counted, its count stands over the last line another counter said. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Once a step's main counter has counted, the report counts it over the last line another of its counters said")
    void theBarTakesTheMainCountersCountOverAnotherCountersLastLine() throws IOException {
        JobSampler sampler = aSampler(new MovingClock(), noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        recordsTheRun(job, StageModules.BYTE_LEVEL_REDUCTION);
        StepExecution reduction = aStep(job, StepNames.BYTE_LEVEL_REDUCTION, BatchStatus.STARTED, 0, null);

        StageProgress sizes = on(reduction,
                () -> StageProgress.over("Stage 1 (byte-level reduction, sizes read)", SIZES_TOTAL));
        itemsDone(reduction, sizes, SIZES_READ);
        StageProgress hashed = on(reduction,
                () -> StageProgress.over("Stage 1 (byte-level reduction, content hash)", A_LARGE_TOTAL));
        itemsDone(reduction, hashed, HASHED);
        readsOnce(sampler);

        JsonNode progress = progressOf(StepNames.BYTE_LEVEL_REDUCTION);
        String sizesLast = "Stage 1 (byte-level reduction, sizes read): 4 of 10 (40%)";
        claim("the last line said is the sizes read's, 4 of 10, the content hash having said none",
                () -> assertThat(linesSaid()).last().isEqualTo(sizesLast));
        claim("the report's count of byte-level reduction is its content hash's, 7 of 20,000, and its line the sizes"
                        + " read's",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count").isEqualTo(HASHED);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(A_LARGE_TOTAL);
                    assertThat(progress.get("line").asString()).as("its line").isEqualTo(sizesLast);
                });
    }

    /** ADR-459 §2, ADR-446 §1: the seed-corpus comparison has no main counter, so a counter it counts draws no done. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A counter the seed-corpus comparison counts, which has no main counter, gives its chart no done")
    void aCounterOfTheSeedCorpusComparisonGivesItNoDone() throws IOException {
        JobSampler sampler = aSampler(new MovingClock(), noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        recordsTheRun(job, StageModules.SEED_MEASUREMENT);
        StepExecution comparison = aStep(job, StepNames.SEED_CORPUS_COMPARISON, BatchStatus.STARTED, 0, null);

        StageProgress compared = on(comparison,
                () -> StageProgress.over("Stage 5b (seed-corpus comparison)", A_LARGE_TOTAL));
        itemsDone(comparison, compared, COMPARED);
        readsOnce(sampler);

        claim("the seed-corpus comparison's done holds no point, not the 3 its counter counted",
                () -> assertThat(doneOf(Chart.in(fileOf(StepNames.SEED_CORPUS_COMPARISON))))
                        .isEqualTo(new Line("done", List.of(), List.of())));
    }

    /** ADR-459 §2, its last bullet: a counter of the step that is not its main one draws no done, counted or said. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Another counter of a step, counting while its main counter has counted nothing, gives the step no done and no count")
    void anotherCounterAloneGivesAStepNoDone() throws IOException {
        JobSampler sampler = aSampler(new MovingClock(), noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        recordsTheRun(job, StageModules.BYTE_LEVEL_REDUCTION);
        StepExecution reduction = aStep(job, StepNames.BYTE_LEVEL_REDUCTION, BatchStatus.STARTED, 0, null);

        StageProgress sizes = on(reduction,
                () -> StageProgress.over("Stage 1 (byte-level reduction, sizes read)", A_LARGE_TOTAL));
        itemsDone(reduction, sizes, SIZES_READ);
        readsOnce(sampler);

        claim("byte-level reduction's done holds no point, not the 4 sizes read",
                () -> assertThat(doneOf(Chart.in(fileOf(StepNames.BYTE_LEVEL_REDUCTION))))
                        .isEqualTo(new Line("done", List.of(), List.of())));
        claim("the report gives byte-level reduction no count, its sizes read having said no line",
                () -> assertThat(stepOf(StepNames.BYTE_LEVEL_REDUCTION).get("progress").isNull())
                        .as("whether its progress is null").isTrue());
    }

    // ---- the job

    private JobSampler aSampler(Clock clock, Supplier<JobSampler.RunsRead> runs) {
        JobSampler sampler = new JobSampler(workingDirectory, NO_SCHEDULED_WRITE_MEANWHILE, clock, Map::of, runs);
        InvocationReport report = aReport(workingDirectory);
        sampler.handTo(report);
        report.begins(InvocationReport.RUN);
        return sampler;
    }

    private static Supplier<JobSampler.RunsRead> noRuns() {
        return () -> new JobSampler.RunsRead(List.of(), Map.of(), Map.of());
    }

    private static void recordsTheRun(JobExecution job, StageModules stage) {
        new InvocationRuns(job.getExecutionContext()).record(stage.stage(), new RunId(A_RUN_OF.get(stage.stage())));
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

    /** What {@code said} gives, made on this thread with {@code step} bound to it, as the step's own thread makes it. */
    private static <T> T on(StepExecution step, Supplier<T> said) {
        StepSynchronizationManager.register(step);
        try {
            return said.get();
        } finally {
            StepSynchronizationManager.close();
        }
    }

    /** {@code items} more items of {@code progress} done, on this thread with {@code step} bound to it. */
    private static void itemsDone(StepExecution step, StageProgress progress, int items) {
        on(step, () -> {
            for (int i = 0; i < items; i++) {
                progress.itemDone();
            }
            return null;
        });
    }

    /** Every line {@code StageProgress} logged in this test, in order. */
    private List<String> linesSaid() {
        return logged.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    /** The sampler's clock, at the instant the report's clock stands at until the test moves it on. */
    private static final class MovingClock extends Clock {

        private volatile Instant now = JOB_START;

        void moveOn(long seconds) {
            now = now.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZONE;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    // ---- the files

    private Path fileOf(String step) {
        return workingDirectory.resolve("chart-step-" + step + ".json");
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

    /** The progress {@code report.json} gives step {@code step}; the test fails where it gives none. */
    private JsonNode progressOf(String step) throws IOException {
        JsonNode progress = stepOf(step).get("progress");
        if (progress == null || progress.isNull()) {
            throw new AssertionError("report.json gives step " + step + " no progress");
        }
        return progress;
    }

    /** The {@code done} line of {@code chart}; the test fails where the chart holds none. */
    private static Line doneOf(Chart chart) {
        assertThat(chart).as("the step's chart file").isNotNull();
        return chart.lines().stream().filter(line -> line.name().equals("done")).findFirst()
                .orElseThrow(() -> new AssertionError("the step's chart holds no done line: " + chart));
    }

    /** One line of a step's chart: its name, and its points' seconds and values in order. */
    private record Line(String name, List<Double> seconds, List<Double> values) {
    }

    /** A step's file as read: its key, when it finished or null, and its lines in order. */
    private record Chart(Map<String, String> key, String finishedAt, List<Line> lines) {

        static Chart in(Path file) throws IOException {
            return Files.isRegularFile(file) ? of(Files.readString(file, UTF_8)) : null;
        }

        @SuppressWarnings("unchecked")
        static Chart of(String text) {
            Map<String, Object> read = JSON.readValue(text, Map.class);
            Map<String, String> key = new LinkedHashMap<>();
            ((Map<String, Object>) read.getOrDefault("key", Map.of())).forEach((name, id) -> key.put(name, (String) id));
            List<Line> lines = new ArrayList<>();
            for (Object each : (List<Object>) read.getOrDefault("lines", List.of())) {
                Map<String, Object> line = (Map<String, Object>) each;
                lines.add(new Line((String) line.get("name"), numbers(line.get("seconds")), numbers(line.get("values"))));
            }
            return new Chart(Map.copyOf(key), (String) read.get("finishedAt"), List.copyOf(lines));
        }

        @SuppressWarnings("unchecked")
        private static List<Double> numbers(Object array) {
            return ((List<Number>) array).stream().map(Number::doubleValue).toList();
        }
    }
}
