package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static io.algernon.vespera.engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest.A_RUN_OF;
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
import io.algernon.vespera.engine.ledger.Runs;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * ADR-467, issue 975: embedding scoring's chart {@code done}, and its {@code done} and {@code total} in
 * {@code report.json}, are the letters and digits it has embedded and embeds in all, read at every reading off the
 * measure {@code CharactersEmbedded} the step tells as it chunks an occurrence, embeds each chunk and finishes the
 * occurrence; its main counter keeps its lines and moves none of them; and its chart's file names its {@code done} in
 * characters.
 *
 * <p>The job's listener is driven as {@code EachStepsDoneIsItsMainCountersCountAtEveryReadingTest} drives it:
 * executions built by hand, the measure and the counters made and told on the test's thread with the step bound to it,
 * as the step's own thread makes and tells them, and the reading the sampler's own thread makes at each interval made on
 * the test's thread, on a clock the test moves on.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("975")
@Link(name = "ADR-467", url = Adr.EMBEDDING_SCORINGS_DONE_IS_THE_CHARACTERS_IT_HAS_EMBEDDED, type = "adr")
@Link(name = "ADR-459", url = Adr.A_STEPS_DONE_IS_ITS_MAIN_COUNTERS_COUNT_AT_EVERY_READING, type = "adr")
class EmbeddingScoringsDoneIsTheCharactersItHasEmbeddedTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** How far the test moves the sampler's clock on between two of its readings, in seconds. */
    private static final long BETWEEN_READINGS = 10;

    /** Embedding scoring's main counter's label (ADR-446 section 1), which keeps its lines. */
    private static final String THE_MAIN_COUNTERS_LABEL = "Stage 5c (embedding scoring, corpus survivors)";

    /** Relevance scoring's main counter's label, a step whose {@code done} stays its main counter's. */
    private static final String RELEVANCE_SCORINGS_LABEL = "Stage 5d (relevance scoring, corpus survivors)";

    /**
     * Three corpus survivors: a short one of 1,000 letters and digits cut into one chunk, a long one of 48,000 cut into
     * 12, so that each of its chunks is 4,000 of them, and another short one of 2,000.
     */
    private static final long A_SHORT_SURVIVOR = 1_000;

    private static final long A_LONG_SURVIVOR = 48_000;

    private static final int THE_LONG_SURVIVORS_CHUNKS = 12;

    private static final long ANOTHER_SHORT_SURVIVOR = 2_000;

    private static final long THREE_SURVIVORS = 3;

    /** What the three survivors hold in all: 1,000 + 48,000 + 2,000. */
    private static final long THREE_SURVIVORS_CHARACTERS = A_SHORT_SURVIVOR + A_LONG_SURVIVOR + ANOTHER_SHORT_SURVIVOR;

    /** How many of the long survivor's chunks the first test embeds, a reading after each. */
    private static final int CHUNKS_READ_AT = 3;

    /**
     * Two survivors, the short one and the long one, then a usable seed of 2,000 letters and digits cut into three
     * chunks, the first of which stands for 666 of them, 2,000 / 3 rounded down.
     */
    private static final long A_SEED = 2_000;

    private static final int THE_SEEDS_CHUNKS = 3;

    private static final long TWO_SURVIVORS = 2;

    private static final long TWO_SURVIVORS_AND_A_SEED = A_SHORT_SURVIVOR + A_LONG_SURVIVOR + A_SEED;

    /** The second at which the step ends, between the reading after the seed's first chunk and the one that freezes. */
    private static final long THE_STEP_ENDS = 25;

    /** Relevance scoring's count in the test of the file's unit: 4 survivors of 20. */
    private static final long RELEVANCE_SCORINGS_TOTAL = 20;

    private static final int RELEVANCE_SCORINGS_COUNT = 4;

    /** The kept chart's done, in the test of a chart drawn from one kept: 10 at second 0 and 20 at second 5. */
    private static final List<Double> KEPT_SECONDS = List.of(0.0, 5.0);

    private static final List<Double> KEPT_VALUES = List.of(10.0, 20.0);

    /** When the kept chart's step finished. */
    private static final String KEPT_FINISHED_AT = "2026-11-30T09:15:00Z";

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

    /**
     * ADR-467 §2, §3: one survivor finished and counted on the main counter, which says its line; then three of the long
     * survivor's twelve chunks embedded, a reading after each, while no counter says another line.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Embedding scoring's done moves at each reading while one long survivor's chunks are embedded, before any counter says another line")
    void doneMovesAtEachReadingWhileOneSurvivorOfManyChunksIsEmbedded() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(workingDirectory, clock, noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);

        CharactersEmbedded characters = on(scoring, () -> CharactersEmbedded.over(THREE_SURVIVORS_CHARACTERS));
        StageProgress survivors = on(scoring, () -> StageProgress.over(THE_MAIN_COUNTERS_LABEL, THREE_SURVIVORS));
        // the short survivor, of one chunk, is embedded and finished, and the main counter counts it
        on(scoring, () -> {
            characters.occurrenceChunked(A_SHORT_SURVIVOR, 1);
            characters.chunkEmbedded();
            characters.occurrenceFinished();
            survivors.itemDone();
            // the long survivor is cut into its twelve chunks
            characters.occurrenceChunked(A_LONG_SURVIVOR, THE_LONG_SURVIVORS_CHUNKS);
            return null;
        });
        readsOnce(sampler);
        for (int chunk = 1; chunk <= CHUNKS_READ_AT; chunk++) {
            on(scoring, () -> {
                characters.chunkEmbedded();
                return null;
            });
            clock.moveOn(BETWEEN_READINGS);
            readsOnce(sampler);
        }

        long eachChunk = A_LONG_SURVIVOR / THE_LONG_SURVIVORS_CHUNKS;
        claim("the main counter said its one line, 1 of the 3 survivors, and no counter said another",
                () -> assertThat(linesSaid())
                        .containsExactly("Stage 5c (embedding scoring, corpus survivors): 1 of 3 (33%)"));
        claim("embedding scoring's done is the short survivor's 1,000 at second 0, then 4,000 more, a twelfth of the long"
                        + " survivor's 48,000, at each of seconds 10, 20 and 30",
                () -> assertThat(doneOf(Chart.in(fileOf(StepNames.EMBEDDING_SCORING)))).isEqualTo(new Line("done",
                        List.of(0.0, 10.0, 20.0, 30.0),
                        List.of((double) A_SHORT_SURVIVOR, (double) (A_SHORT_SURVIVOR + eachChunk),
                                (double) (A_SHORT_SURVIVOR + 2 * eachChunk),
                                (double) (A_SHORT_SURVIVOR + CHUNKS_READ_AT * eachChunk)))));
        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("the report's count of embedding scoring is 13,000 of the 51,000 its three survivors hold, the chart's last"
                        + " done, and not the 1 survivor its main counter counted",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count")
                            .isEqualTo(A_SHORT_SURVIVOR + CHUNKS_READ_AT * eachChunk);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(THREE_SURVIVORS_CHARACTERS);
                });
    }

    /**
     * ADR-467 §2: a reading at each boundary between two occurrences, one after the seed's first chunk, and the one that
     * freezes the chart once the step ends.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Embedding scoring's done is the characters of the survivors and seeds finished at each boundary between two of them, and the total once the step ends")
    void doneIsTheCharactersOfTheOccurrencesFinishedAtEachBoundaryAndTheTotalAtTheEnd() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(workingDirectory, clock, noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);

        CharactersEmbedded characters = on(scoring, () -> CharactersEmbedded.over(TWO_SURVIVORS_AND_A_SEED));
        StageProgress survivors = on(scoring, () -> StageProgress.over(THE_MAIN_COUNTERS_LABEL, TWO_SURVIVORS));
        embedsWhole(scoring, characters, A_SHORT_SURVIVOR, 1);
        on(scoring, () -> {
            survivors.itemDone();
            return null;
        });
        readsOnce(sampler);
        embedsWhole(scoring, characters, A_LONG_SURVIVOR, THE_LONG_SURVIVORS_CHUNKS);
        on(scoring, () -> {
            survivors.itemDone();
            return null;
        });
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        // the usable seed: its first chunk embedded, a reading, then its other two and the seed finished
        on(scoring, () -> {
            characters.occurrenceChunked(A_SEED, THE_SEEDS_CHUNKS);
            characters.chunkEmbedded();
            return null;
        });
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        on(scoring, () -> {
            for (int chunk = 2; chunk <= THE_SEEDS_CHUNKS; chunk++) {
                characters.chunkEmbedded();
            }
            characters.occurrenceFinished();
            return null;
        });
        scoring.setStatus(BatchStatus.COMPLETED);
        scoring.setEndTime(at(THE_STEP_ENDS));
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);

        claim("embedding scoring's done is 1,000 once the short survivor is finished, 49,000 once the long one is, 49,666"
                        + " after a third of the seed's 2,000, rounded down, and 51,000, the total, at the reading that"
                        + " froze the chart",
                () -> assertThat(doneOf(Chart.in(fileOf(StepNames.EMBEDDING_SCORING)))).isEqualTo(new Line("done",
                        List.of(0.0, 10.0, 20.0, 30.0),
                        List.of((double) A_SHORT_SURVIVOR, (double) (A_SHORT_SURVIVOR + A_LONG_SURVIVOR),
                                (double) (A_SHORT_SURVIVOR + A_LONG_SURVIVOR + A_SEED / THE_SEEDS_CHUNKS),
                                (double) TWO_SURVIVORS_AND_A_SEED))));
        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("the report's count of embedding scoring, the step ended, is its total, 51,000 of 51,000",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count").isEqualTo(TWO_SURVIVORS_AND_A_SEED);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(TWO_SURVIVORS_AND_A_SEED);
                });
    }

    /** ADR-467 §4: embedding scoring's file names its done in characters, and relevance scoring's names no unit. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Embedding scoring's chart file says its done counts characters, and relevance scoring's, which counts survivors, says nothing of a unit")
    void embeddingScoringsChartNamesItsDoneInCharactersAndAnotherStepsDoesNot() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(workingDirectory, clock, noRuns());
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);
        CharactersEmbedded characters = on(scoring, () -> CharactersEmbedded.over(THREE_SURVIVORS_CHARACTERS));
        embedsWhole(scoring, characters, A_SHORT_SURVIVOR, 1);
        readsOnce(sampler);
        scoring.setStatus(BatchStatus.COMPLETED);
        scoring.setEndTime(at(BETWEEN_READINGS / 2));
        StepExecution relevance = aStep(job, StepNames.RELEVANCE_SCORING, BatchStatus.STARTED, BETWEEN_READINGS / 2,
                null);
        StageProgress scored = on(relevance, () -> StageProgress.over(RELEVANCE_SCORINGS_LABEL, RELEVANCE_SCORINGS_TOTAL));
        on(relevance, () -> {
            for (int i = 0; i < RELEVANCE_SCORINGS_COUNT; i++) {
                scored.itemDone();
            }
            return null;
        });
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);

        JsonNode embedding = fileAsRead(fileOf(StepNames.EMBEDDING_SCORING));
        JsonNode relevanceFile = fileAsRead(fileOf(StepNames.RELEVANCE_SCORING));
        claim("embedding scoring's file names its done in characters",
                () -> assertThat(embedding.path("doneUnit").isString() ? embedding.path("doneUnit").asString() : null)
                        .isEqualTo("characters"));
        claim("relevance scoring's file, its done the 4 survivors its main counter counted, names no unit",
                () -> {
                    assertThat(doneOf(Chart.in(fileOf(StepNames.RELEVANCE_SCORING))).values()).as("its done")
                            .last().isEqualTo((double) RELEVANCE_SCORINGS_COUNT);
                    assertThat(relevanceFile.has("doneUnit")).as("whether it has a doneUnit").isFalse();
                });
    }

    /**
     * ADR-467 §4, its first bullet, with ADR-438: embedding scoring found finished under its run, in one working directory
     * whose run keeps a chart naming its done in characters and in another whose run keeps one drawn before the record,
     * naming none.
     */
    @Test
    @Link(name = "ADR-438", url = Adr.A_STEPS_CHART_IS_KEPT_UNDER_ITS_RUN_AS_IT_FREEZES, type = "adr")
    @Story("The window shows how each step has gone")
    @DisplayName("A chart drawn from the one its run kept says its done counts characters only where the kept chart says so")
    void aChartDrawnFromOneKeptUnderItsRunCarriesTheKeptChartsUnit() throws IOException {
        Path keptInCharacters = Files.createDirectories(workingDirectory.resolve("kept-in-characters"));
        Path keptBefore = Files.createDirectories(workingDirectory.resolve("kept-before"));
        keeps(keptInCharacters, ",\"doneUnit\":\"characters\"");
        keeps(keptBefore, "");

        foundFinished(keptInCharacters);
        foundFinished(keptBefore);

        JsonNode inCharacters = fileAsRead(keptInCharacters.resolve(chartFileName(StepNames.EMBEDDING_SCORING)));
        JsonNode before = fileAsRead(keptBefore.resolve(chartFileName(StepNames.EMBEDDING_SCORING)));
        Line keptDone = new Line("done", KEPT_SECONDS, KEPT_VALUES);
        claim("each chart beside the report is drawn from the chart its run kept, finished in an earlier invocation, its"
                        + " done 10 and 20 at seconds 0 and 5",
                () -> {
                    assertThat(inCharacters.path("finishedEarlier").asBoolean()).as("the first finished earlier").isTrue();
                    assertThat(before.path("finishedEarlier").asBoolean()).as("the second finished earlier").isTrue();
                    assertThat(doneOf(Chart.of(inCharacters))).as("the first's done").isEqualTo(keptDone);
                    assertThat(doneOf(Chart.of(before))).as("the second's done").isEqualTo(keptDone);
                });
        claim("the chart drawn from one kept naming its done in characters names it so",
                () -> assertThat(inCharacters.path("doneUnit").isString() ? inCharacters.path("doneUnit").asString() : null)
                        .isEqualTo("characters"));
        claim("the chart drawn from one kept before, naming no unit, names none",
                () -> assertThat(before.has("doneUnit")).as("whether it has a doneUnit").isFalse());
    }

    // ---- the job

    private static JobSampler aSampler(Path working, Clock clock, Supplier<JobSampler.RunsRead> runs) {
        JobSampler sampler = new JobSampler(working, NO_SCHEDULED_WRITE_MEANWHILE, clock, Map::of, runs);
        InvocationReport report = aReport(working);
        sampler.handTo(report);
        report.begins(InvocationReport.RUN);
        return sampler;
    }

    private static Supplier<JobSampler.RunsRead> noRuns() {
        return () -> new JobSampler.RunsRead(List.of(), Map.of(), Map.of());
    }

    /** Embedding scoring's step, started with {@code job}, under its run, which the job records as it mints it. */
    private static StepExecution embeddingScoringIn(JobExecution job) {
        new InvocationRuns(job.getExecutionContext()).record(StageModules.EMBEDDING_SCORING.stage(),
                new RunId(A_RUN_OF.get(StageModules.EMBEDDING_SCORING.stage())));
        return aStep(job, StepNames.EMBEDDING_SCORING, BatchStatus.STARTED, 0, null);
    }

    /** The run of {@code working}'s embedding scoring keeps a chart of it, its fields then {@code unit}, then its lines. */
    private static void keeps(Path working, String unit) throws IOException {
        String run = A_RUN_OF.get(StageModules.EMBEDDING_SCORING.stage());
        Path kept = working.resolve("charts").resolve(run).resolve(chartFileName(StepNames.EMBEDDING_SCORING));
        Files.createDirectories(kept.getParent());
        Files.writeString(kept, "{\"format\":1,\"step\":\"" + StepNames.EMBEDDING_SCORING + "\",\"key\":{\""
                + StageModules.EMBEDDING_SCORING.stage() + "\":\"" + run + "\"},\"finishedAt\":\"" + KEPT_FINISHED_AT
                + "\",\"finishedEarlier\":false" + unit
                + ",\"lines\":[{\"name\":\"done\",\"seconds\":[0,5],\"values\":[10,20]}]}", UTF_8);
    }

    /** One invocation over {@code working} that finds embedding scoring finished under its run, which goes through. */
    private static void foundFinished(Path working) {
        String run = A_RUN_OF.get(StageModules.EMBEDDING_SCORING.stage());
        JobSampler sampler = aSampler(working, Clock.fixed(JOB_START, ZONE),
                () -> new JobSampler.RunsRead(List.of(new Runs.Listed(run, StageModules.EMBEDDING_SCORING.stage(), 1L)),
                        Map.of(run, Set.of(StepNames.EMBEDDING_SCORING)), Map.of(run, Map.of())));
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);
        scoring.setStatus(BatchStatus.COMPLETED);
        scoring.setEndTime(at(1));
        job.setStatus(BatchStatus.COMPLETED);
        sampler.afterJob(job);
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

    /** An occurrence of {@code characters} cut into {@code chunks}, each embedded, and the occurrence finished. */
    private static void embedsWhole(StepExecution step, CharactersEmbedded measure, long characters, int chunks) {
        on(step, () -> {
            measure.occurrenceChunked(characters, chunks);
            for (int chunk = 0; chunk < chunks; chunk++) {
                measure.chunkEmbedded();
            }
            measure.occurrenceFinished();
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

    private static String chartFileName(String step) {
        return "chart-step-" + step + ".json";
    }

    private Path fileOf(String step) {
        return workingDirectory.resolve(chartFileName(step));
    }

    private static JsonNode fileAsRead(Path file) throws IOException {
        return JSON.readTree(Files.readString(file, UTF_8));
    }

    /** The progress {@code report.json} gives step {@code step}; the test fails where it gives none. */
    private JsonNode progressOf(String step) throws IOException {
        JsonNode report = fileAsRead(workingDirectory.resolve(InvocationReport.FILE_NAME));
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

    /** The {@code done} line of {@code chart}; the test fails where the chart holds none. */
    private static Line doneOf(Chart chart) {
        assertThat(chart).as("the step's chart file").isNotNull();
        return chart.lines().stream().filter(line -> line.name().equals("done")).findFirst()
                .orElseThrow(() -> new AssertionError("the step's chart holds no done line: " + chart));
    }

    /** One line of a step's chart: its name, and its points' seconds and values in order. */
    private record Line(String name, List<Double> seconds, List<Double> values) {
    }

    /** A step's file as read: its lines in order. */
    private record Chart(List<Line> lines) {

        static Chart in(Path file) throws IOException {
            return Files.isRegularFile(file) ? of(fileAsRead(file)) : null;
        }

        static Chart of(JsonNode read) {
            List<Line> lines = new ArrayList<>();
            for (JsonNode line : read.path("lines")) {
                lines.add(new Line(line.path("name").asString(), numbers(line.path("seconds")),
                        numbers(line.path("values"))));
            }
            return new Chart(List.copyOf(lines));
        }

        private static List<Double> numbers(JsonNode array) {
            List<Double> numbers = new ArrayList<>();
            for (JsonNode each : array) {
                numbers.add(each.asDouble());
            }
            return List.copyOf(numbers);
        }
    }
}
