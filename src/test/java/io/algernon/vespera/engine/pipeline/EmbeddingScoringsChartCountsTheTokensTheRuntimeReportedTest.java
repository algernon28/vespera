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
import java.util.List;
import java.util.Locale;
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
 * ADR-478, issue 1008: embedding scoring's chart {@code done} is the tokens the runtime reported for the chunks it has
 * embedded in this invocation, read at every reading off the measure {@code TokensEmbedded} the step tells after each
 * chunk, and its chart's file names its {@code done} in tokens; the report's {@code done} and {@code total} stay the
 * characters of ADR-467 while the step runs, and once it has finished are its tokens, named so, the frozen chart's last
 * point the same number and {@code report.html}'s progress cell giving it; a runtime that reports no tokens leaves the
 * chart with no point and the report in characters.
 *
 * <p>The job's listener is driven as {@code EmbeddingScoringsDoneIsTheCharactersItHasEmbeddedTest} drives it: executions
 * built by hand, the measures and the counters made and told on the test's thread with the step bound to it, as the
 * step's own thread makes and tells them, and the reading the sampler's own thread makes at each interval made on the
 * test's thread, on a clock the test moves on.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1008")
@Link(name = "ADR-478", url = Adr.EMBEDDING_SCORINGS_CHART_COUNTS_THE_TOKENS_THE_RUNTIME_REPORTED, type = "adr")
@Link(name = "ADR-467", url = Adr.EMBEDDING_SCORINGS_DONE_IS_THE_CHARACTERS_IT_HAS_EMBEDDED, type = "adr")
class EmbeddingScoringsChartCountsTheTokensTheRuntimeReportedTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** How far the test moves the sampler's clock on between two of its readings, in seconds. */
    private static final long BETWEEN_READINGS = 10;

    /** Embedding scoring's main counter's label (ADR-446 section 1), which keeps its lines. */
    private static final String THE_MAIN_COUNTERS_LABEL = "Stage 5c (embedding scoring, corpus survivors)";

    /** Relevance scoring's main counter's label, a step whose {@code done} stays its main counter's. */
    private static final String RELEVANCE_SCORINGS_LABEL = "Stage 5d (relevance scoring, corpus survivors)";

    /**
     * A short survivor of 1,000 letters and digits in one chunk, which the runtime reports at 250 tokens; a long one of
     * 48,000 in 12 chunks, each reported at 5,000; and a usable seed of 2,000 in three chunks, each reported at 250.
     */
    private static final long A_SHORT_SURVIVOR = 1_000;

    private static final long THE_SHORT_SURVIVORS_TOKENS = 250;

    private static final long A_LONG_SURVIVOR = 48_000;

    private static final int THE_LONG_SURVIVORS_CHUNKS = 12;

    private static final long EACH_LONG_CHUNKS_TOKENS = 5_000;

    private static final long A_SEED = 2_000;

    private static final int THE_SEEDS_CHUNKS = 3;

    private static final long EACH_SEED_CHUNKS_TOKENS = 250;

    /** What the three occurrences hold in all: 1,000 + 48,000 + 2,000 letters and digits. */
    private static final long THE_CHARACTERS = A_SHORT_SURVIVOR + A_LONG_SURVIVOR + A_SEED;

    /** The tokens of the three, reported chunk by chunk: 250 + 12 × 5,000 + 3 × 250, 61,000. */
    private static final long THE_TOKENS = THE_SHORT_SURVIVORS_TOKENS
            + THE_LONG_SURVIVORS_CHUNKS * EACH_LONG_CHUNKS_TOKENS + THE_SEEDS_CHUNKS * EACH_SEED_CHUNKS_TOKENS;

    /** How many of the long survivor's chunks the first test embeds, a reading after each. */
    private static final int CHUNKS_READ_AT = 3;

    /** The corpus survivors' count on the main counter: the short and the long one. */
    private static final long TWO_SURVIVORS = 2;

    /** The second at which the step ends, between the reading after the long survivor and the one that freezes. */
    private static final long THE_STEP_ENDS = 15;

    /** Relevance scoring's count in the test of the file's unit: 4 survivors of 20. */
    private static final long RELEVANCE_SCORINGS_TOTAL = 20;

    private static final int RELEVANCE_SCORINGS_COUNT = 4;

    @TempDir
    Path workingDirectory;

    /**
     * ADR-478 §2 and §3: the short survivor embedded and finished, then three of the long survivor's twelve chunks, a
     * reading after each; the step still runs.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("While embedding scoring runs its chart counts the tokens the runtime reported, and the report's count of it stays the characters embedded")
    void theChartsDoneIsTheTokensReportedWhileTheReportKeepsTheCharacters() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(workingDirectory, clock);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);

        CharactersEmbedded characters = on(scoring, () -> CharactersEmbedded.over(THE_CHARACTERS));
        TokensEmbedded tokens = on(scoring, TokensEmbedded::counting);
        embedsWhole(scoring, characters, tokens, A_SHORT_SURVIVOR, 1, THE_SHORT_SURVIVORS_TOKENS);
        on(scoring, () -> {
            characters.occurrenceChunked(A_LONG_SURVIVOR, THE_LONG_SURVIVORS_CHUNKS);
            return null;
        });
        readsOnce(sampler);
        for (int chunk = 1; chunk <= CHUNKS_READ_AT; chunk++) {
            on(scoring, () -> {
                characters.chunkEmbedded();
                tokens.reported(EACH_LONG_CHUNKS_TOKENS);
                return null;
            });
            clock.moveOn(BETWEEN_READINGS);
            readsOnce(sampler);
        }

        JsonNode file = fileAsRead(fileOf(StepNames.EMBEDDING_SCORING));
        claim("embedding scoring's chart counts the tokens reported: the short survivor's 250 at second 0, then 5,000 more"
                        + " for each of the long survivor's chunks at seconds 10, 20 and 30",
                () -> assertThat(doneOf(file)).isEqualTo(new Line(
                        List.of(0.0, 10.0, 20.0, 30.0),
                        List.of((double) THE_SHORT_SURVIVORS_TOKENS,
                                (double) (THE_SHORT_SURVIVORS_TOKENS + EACH_LONG_CHUNKS_TOKENS),
                                (double) (THE_SHORT_SURVIVORS_TOKENS + 2 * EACH_LONG_CHUNKS_TOKENS),
                                (double) (THE_SHORT_SURVIVORS_TOKENS + CHUNKS_READ_AT * EACH_LONG_CHUNKS_TOKENS)))));
        claim("its file names its done in tokens", () -> assertThat(doneUnitOf(file)).isEqualTo("tokens"));
        long eachLongChunksCharacters = A_LONG_SURVIVOR / THE_LONG_SURVIVORS_CHUNKS;
        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("the report's count of the running step, which the bar draws, stays the characters embedded: 13,000 of the"
                        + " 51,000 in all, the short survivor's 1,000 and a twelfth of the long one's 48,000 three times,"
                        + " naming no unit, since tokens have no total while the step runs",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count")
                            .isEqualTo(A_SHORT_SURVIVOR + CHUNKS_READ_AT * eachLongChunksCharacters);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(THE_CHARACTERS);
                    assertThat(progress.has("doneUnit")).as("whether it names a unit").isFalse();
                });
    }

    /**
     * ADR-478 §3 and §5: the two survivors and the seed embedded whole, a reading after each survivor, and the reading
     * that freezes the chart once the step has finished.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Once embedding scoring has finished, its tokens in all are the report's count and total of it, the frozen chart's last point and what report.html's progress cell gives")
    void onceTheStepFinishesItsTokensAreTheReportsDoneAndTotalAndTheChartsLastPoint() throws IOException {
        embeddingScoringFinishesReportingItsTokensIn(workingDirectory);

        JsonNode file = fileAsRead(fileOf(StepNames.EMBEDDING_SCORING));
        claim("the frozen chart counts 250 tokens after the short survivor, 60,250 after the long one, and 61,000, every"
                        + " chunk's, at the reading that froze it",
                () -> {
                    assertThat(file.path("finishedAt").isString()).as("whether it is frozen").isTrue();
                    assertThat(doneOf(file)).isEqualTo(new Line(List.of(0.0, 10.0, 20.0),
                            List.of((double) THE_SHORT_SURVIVORS_TOKENS,
                                    (double) (THE_SHORT_SURVIVORS_TOKENS
                                            + THE_LONG_SURVIVORS_CHUNKS * EACH_LONG_CHUNKS_TOKENS),
                                    (double) THE_TOKENS)));
                });
        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("the report's count and total of the finished step are its 61,000 tokens, the chart's last point, and its"
                        + " progress names them as tokens",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count").isEqualTo(THE_TOKENS);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(THE_TOKENS);
                    assertThat(progress.path("doneUnit").isString() ? progress.path("doneUnit").asString() : null)
                            .as("its unit").isEqualTo("tokens");
                });
        String line = progress.path("line").isString() ? progress.path("line").asString() : null;
        String cell = progressCellOf(StepNames.EMBEDDING_SCORING);
        claim("report.html's progress cell of the step gives its last line, then an em dash and the 61,000 tokens",
                () -> assertThat(cell).isEqualTo((line == null ? "" : line + " — ")
                        + String.format(Locale.ROOT, "%,d", THE_TOKENS) + " tokens"));
    }

    /** ADR-478 §6: every chunk reported at no token, and the step finished. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Where the runtime reports no tokens, embedding scoring's chart holds no point and the report's count of the finished step stays its characters, with no token total anywhere")
    void aRuntimeReportingNoTokensLeavesTheChartWithNoPointAndTheReportInCharacters() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(workingDirectory, clock);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);

        embedsTheThreeAndFinishes(sampler, clock, scoring, 0, 0, 0);

        JsonNode file = fileAsRead(fileOf(StepNames.EMBEDDING_SCORING));
        claim("the frozen chart's done holds no point, no token having been reported, and its file still names tokens",
                () -> {
                    assertThat(file.path("finishedAt").isString()).as("whether it is frozen").isTrue();
                    assertThat(doneOf(file).values()).as("its done's values").isEmpty();
                    assertThat(doneUnitOf(file)).as("its unit").isEqualTo("tokens");
                });
        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("the report's count and total of the finished step are the 51,000 characters, naming no unit",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count").isEqualTo(THE_CHARACTERS);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(THE_CHARACTERS);
                    assertThat(progress.has("doneUnit")).as("whether it names a unit").isFalse();
                });
        String cell = progressCellOf(StepNames.EMBEDDING_SCORING);
        claim("and report.html's progress cell of the step says nothing of tokens",
                () -> assertThat(cell).doesNotContain("tokens"));
    }

    /** ADR-478 §4: embedding scoring's file names its done in tokens, and relevance scoring's names no unit. */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Embedding scoring's chart file says its done counts tokens, and relevance scoring's, which counts survivors, says nothing of a unit")
    void embeddingScoringsChartNamesItsDoneInTokensAndAnotherStepsDoesNot() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(workingDirectory, clock);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);
        CharactersEmbedded characters = on(scoring, () -> CharactersEmbedded.over(THE_CHARACTERS));
        TokensEmbedded tokens = on(scoring, TokensEmbedded::counting);
        embedsWhole(scoring, characters, tokens, A_SHORT_SURVIVOR, 1, THE_SHORT_SURVIVORS_TOKENS);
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
        claim("embedding scoring's file names its done in tokens",
                () -> assertThat(doneUnitOf(embedding)).isEqualTo("tokens"));
        claim("relevance scoring's file, its done the 4 survivors its main counter counted, names no unit",
                () -> {
                    assertThat(doneOf(relevanceFile).values()).as("its done").last()
                            .isEqualTo((double) RELEVANCE_SCORINGS_COUNT);
                    assertThat(relevanceFile.has("doneUnit")).as("whether it has a doneUnit").isFalse();
                });
    }

    /**
     * ADR-478 §3, the race: the last chunk's tokens reported and the step turned finished between the sampler reading the
     * measure and deciding the step's state. The step execution's status, the first time it is asked after the test
     * arms it, which is the sampler deciding its state at the reading armed, first tells the measure the seed's last
     * chunk and then turns {@code COMPLETED}; a further reading follows. Were the measure read before the state, the
     * reading would freeze the chart, keep it under its run and give the report a count short of that last chunk.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Where embedding scoring's last chunk is reported and the step finishes as the sampler reads it, the frozen chart, the chart kept under its run and the report still all give every chunk's tokens")
    void theLastChunksTokensReportedAsTheStepFinishesAreInTheFrozenChartTheKeptChartAndTheReport() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(workingDirectory, clock);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        String run = A_RUN_OF.get(StageModules.EMBEDDING_SCORING.stage());
        new InvocationRuns(job.getExecutionContext()).record(StageModules.EMBEDDING_SCORING.stage(), new RunId(run));
        FinishingAsAsked scoring = new FinishingAsAsked(job);

        CharactersEmbedded characters = on(scoring, () -> CharactersEmbedded.over(THE_CHARACTERS));
        TokensEmbedded tokens = on(scoring, TokensEmbedded::counting);
        embedsWhole(scoring, characters, tokens, A_SHORT_SURVIVOR, 1, THE_SHORT_SURVIVORS_TOKENS);
        readsOnce(sampler);
        embedsWhole(scoring, characters, tokens, A_LONG_SURVIVOR, THE_LONG_SURVIVORS_CHUNKS, EACH_LONG_CHUNKS_TOKENS);
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        on(scoring, () -> {
            characters.occurrenceChunked(A_SEED, THE_SEEDS_CHUNKS);
            for (int chunk = 1; chunk < THE_SEEDS_CHUNKS; chunk++) {
                characters.chunkEmbedded();
                tokens.reported(EACH_SEED_CHUNKS_TOKENS);
            }
            return null;
        });
        scoring.whenNextAsked(() -> {
            on(scoring, () -> {
                characters.chunkEmbedded();
                tokens.reported(EACH_SEED_CHUNKS_TOKENS);
                characters.occurrenceFinished();
                return null;
            });
            scoring.setStatus(BatchStatus.COMPLETED);
            scoring.setEndTime(at(THE_STEP_ENDS));
        });
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        claim("the test's step was asked its status at the reading armed, and finished there",
                () -> assertThat(scoring.askedAsArmed()).isTrue());
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);

        JsonNode file = fileAsRead(fileOf(StepNames.EMBEDDING_SCORING));
        claim("the frozen chart's last done is the 61,000 tokens of every chunk, the seed's last one included",
                () -> {
                    assertThat(file.path("finishedAt").isString()).as("whether it is frozen").isTrue();
                    assertThat(doneOf(file).values()).as("its done").last().isEqualTo((double) THE_TOKENS);
                });
        Path kept = workingDirectory.resolve("charts").resolve(run)
                .resolve("chart-step-" + StepNames.EMBEDDING_SCORING + ".json");
        claim("the chart kept under the step's run ends at the same 61,000 tokens",
                () -> {
                    assertThat(kept).as("the kept chart").isRegularFile();
                    assertThat(doneOf(fileAsRead(kept)).values()).as("its done").last()
                            .isEqualTo((double) THE_TOKENS);
                });
        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        claim("the report's count and total of the finished step are the same 61,000 tokens",
                () -> {
                    assertThat(progress.get("done").asLong()).as("its count").isEqualTo(THE_TOKENS);
                    assertThat(progress.get("total").asLong()).as("its total").isEqualTo(THE_TOKENS);
                });
    }

    /**
     * Embedding scoring's step, started with the job at second 0, whose status, asked for the first time after
     * {@link #whenNextAsked} arms it, runs what it was armed with before it is given: the test's stand-in for the step's
     * thread finishing between two of the sampler's reads at one reading. StepExecution's status is not final.
     */
    private static final class FinishingAsAsked extends StepExecution {

        private volatile Runnable armed;

        private volatile boolean askedAsArmed;

        FinishingAsAsked(JobExecution job) {
            super(job.getStepExecutions().size() + 1L, StepNames.EMBEDDING_SCORING, job);
            setStatus(BatchStatus.STARTED);
            setStartTime(at(0));
            job.addStepExecution(this);
        }

        void whenNextAsked(Runnable finishing) {
            armed = finishing;
        }

        boolean askedAsArmed() {
            return askedAsArmed;
        }

        @Override
        public BatchStatus getStatus() {
            Runnable finishing = armed;
            if (finishing != null) {
                armed = null;
                askedAsArmed = true;
                finishing.run();
            }
            return super.getStatus();
        }
    }

    // ---- the job

    /**
     * Into {@code working}, the report and the charts of a job whose embedding scoring embeds the two survivors and the
     * seed whole, every chunk reported at its tokens, 61,000 in all, and finishes, a reading after each survivor and the
     * reading that freezes its chart: the report's step then names its {@code done} in tokens. Also driven by
     * {@code TheReportFollowsItsSchemaTest}, which holds that report to the schema.
     */
    static void embeddingScoringFinishesReportingItsTokensIn(Path working) {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(working, clock);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        StepExecution scoring = embeddingScoringIn(job);
        embedsTheThreeAndFinishes(sampler, clock, scoring, EACH_LONG_CHUNKS_TOKENS, THE_SHORT_SURVIVORS_TOKENS,
                EACH_SEED_CHUNKS_TOKENS);
    }

    /**
     * The short survivor, then the long one, each embedded whole and counted on the main counter, a reading after each;
     * then the seed embedded whole, the step finished at {@link #THE_STEP_ENDS}, and the reading that freezes the chart,
     * each chunk reported at the tokens given.
     */
    private static void embedsTheThreeAndFinishes(JobSampler sampler, MovingClock clock, StepExecution scoring,
            long eachLongChunksTokens, long theShortSurvivorsTokens, long eachSeedChunksTokens) {
        CharactersEmbedded characters = on(scoring, () -> CharactersEmbedded.over(THE_CHARACTERS));
        TokensEmbedded tokens = on(scoring, TokensEmbedded::counting);
        StageProgress survivors = on(scoring, () -> StageProgress.over(THE_MAIN_COUNTERS_LABEL, TWO_SURVIVORS));
        embedsWhole(scoring, characters, tokens, A_SHORT_SURVIVOR, 1, theShortSurvivorsTokens);
        on(scoring, () -> {
            survivors.itemDone();
            return null;
        });
        readsOnce(sampler);
        embedsWhole(scoring, characters, tokens, A_LONG_SURVIVOR, THE_LONG_SURVIVORS_CHUNKS, eachLongChunksTokens);
        on(scoring, () -> {
            survivors.itemDone();
            return null;
        });
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        embedsWhole(scoring, characters, tokens, A_SEED, THE_SEEDS_CHUNKS, eachSeedChunksTokens);
        scoring.setStatus(BatchStatus.COMPLETED);
        scoring.setEndTime(at(THE_STEP_ENDS));
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
    }

    private static JobSampler aSampler(Path working, Clock clock) {
        JobSampler sampler = new JobSampler(working, NO_SCHEDULED_WRITE_MEANWHILE, clock, Map::of,
                () -> new JobSampler.RunsRead(List.of(), Map.of(), Map.of()));
        InvocationReport report = aReport(working);
        sampler.handTo(report);
        report.begins(InvocationReport.RUN);
        return sampler;
    }

    /** Embedding scoring's step, started with {@code job}, under its run, which the job records as it mints it. */
    private static StepExecution embeddingScoringIn(JobExecution job) {
        new InvocationRuns(job.getExecutionContext()).record(StageModules.EMBEDDING_SCORING.stage(),
                new RunId(A_RUN_OF.get(StageModules.EMBEDDING_SCORING.stage())));
        return aStep(job, StepNames.EMBEDDING_SCORING, BatchStatus.STARTED, 0, null);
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

    /**
     * An occurrence of {@code occurrenceCharacters} cut into {@code chunks}, each embedded and reported at
     * {@code eachChunksTokens}, and the occurrence finished.
     */
    private static void embedsWhole(StepExecution step, CharactersEmbedded characters, TokensEmbedded tokens,
            long occurrenceCharacters, int chunks, long eachChunksTokens) {
        on(step, () -> {
            characters.occurrenceChunked(occurrenceCharacters, chunks);
            for (int chunk = 0; chunk < chunks; chunk++) {
                characters.chunkEmbedded();
                tokens.reported(eachChunksTokens);
            }
            characters.occurrenceFinished();
            return null;
        });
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

    private static JsonNode fileAsRead(Path file) throws IOException {
        return JSON.readTree(Files.readString(file, UTF_8));
    }

    /** The {@code doneUnit} {@code file} names, or null where it names none. */
    private static String doneUnitOf(JsonNode file) {
        return file.path("doneUnit").isString() ? file.path("doneUnit").asString() : null;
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

    /** The text of the last cell, its progress, of step {@code step}'s row in {@code report.html}'s table of steps. */
    private String progressCellOf(String step) throws IOException {
        String page = Files.readString(workingDirectory.resolve(ReportHtml.FILE_NAME), UTF_8);
        String opening = "<tr><td>" + step + "</td>";
        int start = page.indexOf(opening);
        assertThat(start).as("the row of " + step + " in report.html's table of steps").isNotNegative();
        String row = page.substring(start, page.indexOf("</tr>", start));
        int cell = row.lastIndexOf("<td>");
        return row.substring(cell + "<td>".length(), row.lastIndexOf("</td>"));
    }

    /** The {@code done} line of {@code file}; the test fails where the file holds none. */
    private static Line doneOf(JsonNode file) {
        for (JsonNode line : file.path("lines")) {
            if ("done".equals(line.path("name").asString())) {
                return new Line(numbers(line.path("seconds")), numbers(line.path("values")));
            }
        }
        throw new AssertionError("the step's chart holds no done line: " + file);
    }

    private static List<Double> numbers(JsonNode array) {
        List<Double> numbers = new ArrayList<>();
        for (JsonNode each : array) {
            numbers.add(each.asDouble());
        }
        return List.copyOf(numbers);
    }

    /** A chart's {@code done} line: its points' seconds and values in order. */
    private record Line(List<Double> seconds, List<Double> values) {
    }
}
