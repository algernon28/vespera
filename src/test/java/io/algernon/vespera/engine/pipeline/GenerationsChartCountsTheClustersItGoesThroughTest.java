package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static io.algernon.vespera.engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest.A_RUN_OF;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.JOB_START;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.NO_SCHEDULED_WRITE_MEANWHILE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.ZONE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aJob;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aReport;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aStep;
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
 * ADR-481 sections 1 to 3, issue 1013: generation's chart counts as its {@code done} the clusters its first walk goes
 * through, from its first, and the report gives the step the same count over the same total, so its bar and its chart
 * agree while it writes, before any copy is made; the second walk of ADR-479, counting on a counter of its own, and the
 * copies leave {@code done} and the bar at the clusters the first walk went through.
 *
 * <p>The job's listener is driven as {@code EachStepsDoneFollowsItsMainCounterAloneTest} drives it: an execution built by
 * hand, counters made and counted on the test's thread with the step bound to it, as the step's own thread makes and
 * counts them, and the reading the sampler's own thread makes at each interval made on the test's thread, on a clock the
 * test moves on. Each label is the one the shipped step says.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1013")
@Link(name = "ADR-481", url = Adr.GENERATIONS_CHART_AND_BAR_COUNT_THE_CLUSTERS_IT_GOES_THROUGH, type = "adr")
class GenerationsChartCountsTheClustersItGoesThroughTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** How far the test moves the sampler's clock on between two of its readings, in seconds. */
    private static final long BETWEEN_READINGS = 10;

    private static final String CLUSTERS = "Stage 6b (generation, clusters)";

    private static final String DOCUMENTS_OPENED = "Stage 6b (generation, cluster documents opened)";

    private static final String ASKED_ONCE_MORE = "Stage 6b (generation, clusters asked once more)";

    private static final String SURVIVORS_COPIED = "Stage 6b (generation, survivors copied)";

    /** The arrangement's clusters in the writing test: 7 gone through by its first reading, 4 more by its second. */
    private static final long FORTY_CLUSTERS = 40;

    private static final int FIRST_GONE_THROUGH = 7;

    private static final int MORE_GONE_THROUGH = 4;

    /**
     * The clusters counter's lines over 40, said every 2 clusters (5% of 40): the last said by 7 clusters is at 6, and by
     * 11 at 10, so the line is not the count the bar is given.
     */
    private static final String LINE_BY_SEVEN = CLUSTERS + ": 6 of 40 (15%)";

    private static final String LINE_BY_ELEVEN = CLUSTERS + ": 10 of 40 (25%)";

    /** The cluster documents opened meanwhile, three a cluster, a running counter that says no line below 1,000. */
    private static final int DOCUMENTS_A_CLUSTER = 3;

    /** The arrangement's clusters in the second walk's test, the first walk going through all three. */
    private static final long THREE_CLUSTERS = 3;

    /** The one cluster the first walk turned down on a first fault, which the second walk asks once more. */
    private static final long ONE_ASKED_ONCE_MORE = 1;

    /** The survivors the drawing copies after the last walk. */
    private static final long FIVE_SURVIVORS = 5;

    @TempDir
    Path workingDirectory;

    /**
     * Section 1 and 3, the operator's case: generation writes its clusters, and no copy is made yet. Its chart's done
     * holds the clusters gone through at each reading, and the report gives the step that count over the arrangement's
     * clusters.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("While generation writes its groups, before any copy, its chart counts the groups it has gone through and its bar gives the same count over all its groups")
    void whileGenerationWritesItsClustersBeforeAnyCopyItsDoneHasPointsAndItsBarCountsThem() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(clock);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        new InvocationRuns(job.getExecutionContext()).record(StageModules.GENERATION.stage(),
                new RunId(A_RUN_OF.get(StageModules.GENERATION.stage())));
        StepExecution generation = aStep(job, StepNames.GENERATION, BatchStatus.STARTED, 0, null);

        // as the walk opens them: the documents opened, running, then the clusters over the arrangement's
        StageProgress opened = on(generation, () -> StageProgress.running(DOCUMENTS_OPENED));
        StageProgress clusters = on(generation, () -> StageProgress.over(CLUSTERS, FORTY_CLUSTERS));
        List<Reading> readings = new ArrayList<>();
        goesThrough(generation, opened, clusters, FIRST_GONE_THROUGH);
        readsOnce(sampler);
        readings.add(readingOfGeneration());
        goesThrough(generation, opened, clusters, MORE_GONE_THROUGH);
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        readings.add(readingOfGeneration());

        int gone = FIRST_GONE_THROUGH + MORE_GONE_THROUGH;
        claim("generation's chart, no copy made, holds its count done at both readings: 7 clusters gone through at second"
                        + " 0, and 11 at second 10, after 4 more",
                () -> assertThat(doneOfGeneration()).isEqualTo(new Line(
                        List.of(0.0, (double) BETWEEN_READINGS), List.of((double) FIRST_GONE_THROUGH, (double) gone))));
        claim("at each reading the report gives the step the chart's latest count done, 7 then 11, over the 40 clusters"
                        + " of the arrangement, its progress line the clusters' last, at 6 then at 10",
                () -> assertThat(readings).containsExactly(
                        new Reading((long) FIRST_GONE_THROUGH, FORTY_CLUSTERS, (long) FIRST_GONE_THROUGH, LINE_BY_SEVEN),
                        new Reading((long) gone, FORTY_CLUSTERS, (long) gone, LINE_BY_ELEVEN)));
    }

    /**
     * Section 2: the first walk goes through its three clusters; the second walk asks one once more on a counter of its
     * own; then the drawing copies five survivors. A reading falls after each.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A second asking and the copies after it leave generation's chart and bar at the groups the first pass went through, its progress line saying what it does")
    void theSecondWalkAndTheCopiesLeaveDoneAtTheClustersTheFirstWalkWentThrough() throws IOException {
        MovingClock clock = new MovingClock();
        JobSampler sampler = aSampler(clock);
        JobExecution job = aJob();
        sampler.beforeJob(job);
        new InvocationRuns(job.getExecutionContext()).record(StageModules.GENERATION.stage(),
                new RunId(A_RUN_OF.get(StageModules.GENERATION.stage())));
        StepExecution generation = aStep(job, StepNames.GENERATION, BatchStatus.STARTED, 0, null);
        List<Reading> readings = new ArrayList<>();

        // the first walk goes through every cluster
        StageProgress opened = on(generation, () -> StageProgress.running(DOCUMENTS_OPENED));
        StageProgress clusters = on(generation, () -> StageProgress.over(CLUSTERS, THREE_CLUSTERS));
        goesThrough(generation, opened, clusters, (int) THREE_CLUSTERS);
        readsOnce(sampler);
        readings.add(readingOfGeneration());

        // the second walk asks the one cluster turned down once, on its own counter
        StageProgress askedOnceMore = on(generation, () -> StageProgress.over(ASKED_ONCE_MORE, ONE_ASKED_ONCE_MORE));
        goesThrough(generation, opened, askedOnceMore, (int) ONE_ASKED_ONCE_MORE);
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        readings.add(readingOfGeneration());

        // the drawing copies the survivors
        StageProgress copied = on(generation, () -> StageProgress.over(SURVIVORS_COPIED, FIVE_SURVIVORS));
        itemsDone(generation, copied, (int) FIVE_SURVIVORS);
        clock.moveOn(BETWEEN_READINGS);
        readsOnce(sampler);
        readings.add(readingOfGeneration());

        claim("generation's count done holds the 3 clusters the first walk went through at seconds 0, 10 and 20: it"
                        + " neither falls to the 1 asked once more nor rises to the 5 survivors copied",
                () -> assertThat(doneOfGeneration()).isEqualTo(new Line(
                        List.of(0.0, (double) BETWEEN_READINGS, 2.0 * BETWEEN_READINGS),
                        List.of((double) THREE_CLUSTERS, (double) THREE_CLUSTERS, (double) THREE_CLUSTERS))));
        claim("the report gives the step 3 of 3 at each reading, the chart's latest count done, its progress line the"
                        + " first walk's last, then the second walk's, then the copies'",
                () -> assertThat(readings).containsExactly(
                        new Reading(THREE_CLUSTERS, THREE_CLUSTERS, THREE_CLUSTERS,
                                CLUSTERS + ": 3 of 3 (100%)"),
                        new Reading(THREE_CLUSTERS, THREE_CLUSTERS, THREE_CLUSTERS,
                                ASKED_ONCE_MORE + ": 1 of 1 (100%)"),
                        new Reading(THREE_CLUSTERS, THREE_CLUSTERS, THREE_CLUSTERS,
                                SURVIVORS_COPIED + ": 5 of 5 (100%)")));
    }

    // ---- the job

    private JobSampler aSampler(Clock clock) {
        JobSampler sampler = new JobSampler(workingDirectory, NO_SCHEDULED_WRITE_MEANWHILE, clock, Map::of,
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

    /** {@code clusters} clusters gone through on {@code counter}, each opening its documents first, as the walk does. */
    private static void goesThrough(StepExecution step, StageProgress opened, StageProgress counter, int clusters) {
        for (int cluster = 0; cluster < clusters; cluster++) {
            itemsDone(step, opened, DOCUMENTS_A_CLUSTER);
            itemsDone(step, counter, 1);
        }
    }

    // ---- the files

    /** The points of generation's chart's {@code done}: their seconds and values in order. */
    private record Line(List<Double> seconds, List<Double> values) {
    }

    /** What the report gives generation at a reading: its count and total, the chart's last done, and its progress line. */
    private record Reading(Long reportDone, Long reportTotal, Long chartDone, String line) {
    }

    private Line doneOfGeneration() throws IOException {
        JsonNode chart = JSON.readTree(Files.readString(
                workingDirectory.resolve("chart-step-" + StepNames.GENERATION + ".json"), UTF_8));
        for (JsonNode line : chart.path("lines")) {
            if ("done".equals(line.path("name").asString())) {
                List<Double> seconds = new ArrayList<>();
                line.path("seconds").forEach(second -> seconds.add(second.asDouble()));
                List<Double> values = new ArrayList<>();
                line.path("values").forEach(value -> values.add(value.asDouble()));
                return new Line(List.copyOf(seconds), List.copyOf(values));
            }
        }
        throw new AssertionError("generation's chart holds no done line: " + chart);
    }

    /** Generation's reading as {@code report.json} and its chart hold it now, null where either holds none. */
    private Reading readingOfGeneration() throws IOException {
        JsonNode report = JSON.readTree(Files.readString(workingDirectory.resolve(InvocationReport.FILE_NAME), UTF_8));
        JsonNode progress = null;
        for (JsonNode each : report.get("steps")) {
            if (each.get("name").asString().equals(StepNames.GENERATION)) {
                progress = each.get("progress");
            }
        }
        List<Double> drawn = doneOfGeneration().values();
        boolean given = progress != null && !progress.isNull();
        return new Reading(
                given && progress.path("done").isNumber() ? progress.path("done").asLong() : null,
                given && progress.path("total").isNumber() ? progress.path("total").asLong() : null,
                drawn.isEmpty() ? null : (long) drawn.getLast().doubleValue(),
                given && progress.path("line").isString() ? progress.path("line").asString() : null);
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
}
