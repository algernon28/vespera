package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.JOB_START;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.NO_SCHEDULED_WRITE_MEANWHILE;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aClock;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aJob;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aReport;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.aStep;
import static io.algernon.vespera.engine.pipeline.SixJobsForTests.at;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.Runs;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.core.step.StepExecution;
import picocli.CommandLine;
import tools.jackson.databind.JsonNode;

/**
 * The report of a {@code vespera run} that goes on once more from embedding scoring (ADR-461 section 3.5), whose two
 * jobs are one invocation (ADR-470 section 1): between the two the report says the invocation is running, the first
 * job's last reading ending nothing (section 2); an invocation that has ended is not taken up again (section 3); a
 * second job that cannot be started ends it failed (section 4); and what the job's listener holds is each job's own, so
 * that a step the first job finished is drawn by the second from the chart the first kept under its run (section 5).
 *
 * <p>The job's listener is driven as Spring Batch drives it, with executions built by hand on a fixed clock, as the
 * report's own tests drive it; the two jobs of one invocation share one listener and one report, as they share one
 * process. A first job that goes on once more carries in its context the mark the relevance report writes there. Where
 * the command itself is run, its job operator is a stand-in that drives the listener through the first job and throws
 * as the second is started.
 */
@Epic("Pipeline")
@Feature("The invocation report")
@Issue("989")
@Link(name = "ADR-470", url = Adr.AN_INVOCATION_THAT_GOES_ON_ONCE_MORE_RUNS_A_SECOND_JOB, type = "adr")
@Link(name = "ADR-461", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
@Link(name = "ADR-265", url = Adr.THE_RUN_REWRITES_A_PROGRESS_PAGE_WHILE_IT_RUNS, type = "adr")
class TheReportOfAnInvocationThatGoesOnOnceMoreTest {

    /** The exit code of an invocation that failed. */
    private static final int FAILED = CommandLine.ExitCode.SOFTWARE;

    /** The id the report mints for an invocation begun on {@link SixJobsForTests#aClock}. */
    private static final String THE_INVOCATION = "20261106T080140Z";

    /** The extraction's run, which both jobs of the invocation reach. */
    private static final String THE_RUN = "aa11bb22cc33dd44ee55ff6600778899aa11bb22cc33dd44ee55ff6600778899";

    /** The extraction's counter: four documents to read, all read by the first job. */
    private static final long TO_READ = 4;

    /** The second at which the first job's extraction ends, and the one at which the second's goes through finished. */
    private static final long FIRST_EXTRACTION_ENDS = 50;

    private static final long SECOND_EXTRACTION_ENDS = 52;

    @TempDir
    Path workingDirectory;

    /** The corpus root the command is given, which its stand-in job operator walks nothing of. */
    @TempDir
    Path corpusRoot;

    /** ADR-470 section 2, and ADR-265 section 2: no write of the running invocation lands over one that ended it. */
    @Test
    @Story("An invocation that goes on once more is one invocation")
    @DisplayName("Between the job of a run and the job that goes on once more, the report says the run is still running, and it ends completed after the second")
    void betweenItsTwoJobsTheInvocationIsRunning() throws IOException {
        InvocationReport report = aReport(workingDirectory);
        JobSampler sampler = aSamplerHandingTo(report);
        report.begins(InvocationReport.RUN);

        JobExecution first = aJob();
        aStep(first, StepNames.CENSUS, BatchStatus.COMPLETED, 0, 1L);
        sampler.beforeJob(first);
        ComputedValues.goOnOnceMore(first.getExecutionContext());
        first.setStatus(BatchStatus.COMPLETED);
        sampler.afterJob(first);
        JsonNode between = TheReportFile.in(workingDirectory);
        String copyBetween = Files.readString(TheReportFile.copyOf(workingDirectory, between), UTF_8);

        JobExecution second = theJobThatGoesOnOnceMore();
        sampler.beforeJob(second);
        second.setStatus(BatchStatus.COMPLETED);
        sampler.afterJob(second);
        report.runEnds(CommandLine.ExitCode.OK, null, null);
        JsonNode afterTheSecond = TheReportFile.in(workingDirectory).get("invocation");

        claim("once the first job has ended and the invocation goes on once more, report.json says the invocation is"
                        + " running, with no outcome, no exit code and no end",
                () -> {
                    JsonNode invocation = between.get("invocation");
                    assertThat(invocation.get("state").asString())
                            .as("the invocation's state between its two jobs").isEqualTo("running");
                    assertThat(invocation.get("outcome").isNull())
                            .as("no outcome between the two jobs, but report.json says %s", invocation.get("outcome"))
                            .isTrue();
                    assertThat(invocation.get("exitCode").isNull())
                            .as("no exit code between the two jobs, but report.json says %s", invocation.get("exitCode"))
                            .isTrue();
                    assertThat(invocation.get("ended").isNull())
                            .as("no end between the two jobs, but report.json says %s", invocation.get("ended"))
                            .isTrue();
                });
        claim("and the invocation's copy in logs says the same, written in the same write",
                () -> assertThat(TheReportFile.parse(copyBetween)).isEqualTo(between));
        claim("after the second job and the command's end, the one invocation has ended, completed, with exit code 0",
                () -> {
                    assertThat(afterTheSecond.get("id").asString()).isEqualTo(THE_INVOCATION);
                    assertThat(afterTheSecond.get("state").asString()).isEqualTo("ended");
                    assertThat(afterTheSecond.get("outcome").asString()).isEqualTo("completed");
                    assertThat(afterTheSecond.get("exitCode").asLong()).isZero();
                });
    }

    /** ADR-470 section 2: only a job that did not end unsuccessful goes on once more, whatever its context carries. */
    @Test
    @Story("An invocation that goes on once more is one invocation")
    @DisplayName("A first job that failed ends the run as failed, though it had found that the run should go on once more")
    void aFirstJobThatFailedEndsTheInvocationThoughItCarriesTheMark() throws IOException {
        InvocationReport report = aReport(workingDirectory);
        JobSampler sampler = aSamplerHandingTo(report);
        report.begins(InvocationReport.RUN);

        JobExecution first = aJob();
        aStep(first, StepNames.CENSUS, BatchStatus.FAILED, 0, 1L);
        sampler.beforeJob(first);
        ComputedValues.goOnOnceMore(first.getExecutionContext());
        first.setStatus(BatchStatus.FAILED);
        sampler.afterJob(first);
        JsonNode invocation = TheReportFile.in(workingDirectory).get("invocation");

        claim("the job that failed ends the invocation as it ends: failed, with exit code 1 and its end, though its"
                        + " context says the invocation would go on once more",
                () -> {
                    assertThat(invocation.get("state").asString()).isEqualTo("ended");
                    assertThat(invocation.get("outcome").asString()).isEqualTo("failed");
                    assertThat(invocation.get("exitCode").asLong()).isEqualTo(FAILED);
                    assertThat(invocation.get("ended").isNull()).as("whether the end is missing").isFalse();
                });
    }

    /** ADR-470 section 3, and ADR-265 section 2: a report that says the invocation ended is its last write. */
    @Test
    @Story("An invocation that goes on once more is one invocation")
    @DisplayName("A run that has ended is not taken up again: a job started after it, even one going on once more, is a new run with an id of its own")
    void anInvocationThatHasEndedIsNotTakenUpAgain() throws IOException {
        List<String> begun = new ArrayList<>();
        InvocationReport report = aReport(workingDirectory, begun::add);
        JobSampler sampler = aSamplerHandingTo(report);
        report.begins(InvocationReport.RUN);

        JobExecution ending = aJob();
        aStep(ending, StepNames.CENSUS, BatchStatus.COMPLETED, 0, 1L);
        sampler.beforeJob(ending);
        ending.setStatus(BatchStatus.COMPLETED);
        sampler.afterJob(ending);
        String ended = TheReportFile.in(workingDirectory).get("invocation").get("state").asString();

        JobExecution after = theJobThatGoesOnOnceMore();
        sampler.beforeJob(after);
        JsonNode invocation = TheReportFile.in(workingDirectory).get("invocation");

        claim("the first job, which does not go on once more, ends the invocation",
                () -> assertThat(ended).isEqualTo("ended"));
        claim("the job started after it is an invocation of its own: an id minted again, the output begun a second time,"
                        + " and the ended invocation's copy left beside the new one's",
                () -> {
                    assertThat(invocation.get("id").asString()).isEqualTo(THE_INVOCATION + "-2");
                    assertThat(begun).containsExactly(THE_INVOCATION, THE_INVOCATION + "-2");
                    assertThat(TheReportFile.copiesIn(workingDirectory)).hasSize(2);
                });
    }

    /** ADR-470 section 4: the running invocation is ended by the command, failed, where its second job cannot start. */
    @Test
    @Story("An invocation that goes on once more is one invocation")
    @DisplayName("Where the job that goes on once more cannot be started, the run ends as failed with exit code 1, not as completed")
    void whereTheSecondJobCannotBeStartedTheInvocationEndsFailed() throws IOException {
        InvocationReport report = aReport(workingDirectory);
        JobSampler sampler = aSamplerHandingTo(report);
        IllegalStateException cannotStart = new IllegalStateException("the second job could not be started");
        AtomicInteger starts = new AtomicInteger();
        JobOperator operator = (JobOperator) Proxy.newProxyInstance(
                JobOperator.class.getClassLoader(), new Class<?>[] {JobOperator.class}, (proxy, method, arguments) -> {
                    if (!method.getName().equals("start") || arguments == null || arguments.length != 2
                            || !(arguments[1] instanceof JobParameters parameters)) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    if (starts.incrementAndGet() > 1) {
                        throw cannotStart;
                    }
                    JobExecution first = new JobExecution(1L, new JobInstance(1L, VesperaJobConfiguration.JOB_NAME),
                            parameters);
                    first.setStartTime(at(0));
                    first.setStatus(BatchStatus.STARTED);
                    aStep(first, StepNames.CENSUS, BatchStatus.COMPLETED, 0, 1L);
                    sampler.beforeJob(first);
                    ComputedValues.goOnOnceMore(first.getExecutionContext());
                    first.setStatus(BatchStatus.COMPLETED);
                    sampler.afterJob(first);
                    return first;
                });
        VesperaCommand.Run run = new VesperaCommand.Run(operator, null, null, workingDirectory, corpusRoot.toString());
        run.writeTheReportWith(report);

        Throwable thrown = catchThrowable(run::call);
        JsonNode invocation = TheReportFile.in(workingDirectory).get("invocation");

        claim("the command started the job twice, and the second start threw",
                () -> {
                    assertThat(starts.get()).isEqualTo(2);
                    assertThat(thrown).isSameAs(cannotStart);
                });
        claim("the report says the invocation ended failed, with exit code 1, not completed",
                () -> {
                    assertThat(invocation.get("state").asString()).isEqualTo("ended");
                    assertThat(invocation.get("outcome").asString()).isEqualTo("failed");
                    assertThat(invocation.get("exitCode").asLong()).isEqualTo(FAILED);
                });
    }

    /**
     * ADR-470 section 5, ADR-438 section 2: the runs reading made as the second job begins lists the extraction finished
     * by the first under the run the second reaches again, so the second freezes its chart holding the chart the first
     * kept under that run, and writes nothing over that chart.
     */
    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("A step the first job of a run finished is drawn, as the job that goes on once more runs, from the chart the first job kept, which is left as it was")
    void aStepTheFirstJobFinishedIsDrawnByTheSecondFromTheChartItKept() throws IOException {
        AtomicReference<JobSampler.RunsRead> runs =
                new AtomicReference<>(new JobSampler.RunsRead(List.of(), Map.of(), Map.of()));
        JobSampler sampler = new JobSampler(workingDirectory, NO_SCHEDULED_WRITE_MEANWHILE, aClock(), Map::of, runs::get);
        InvocationReport report = aReport(workingDirectory);
        sampler.handTo(report);
        report.begins(InvocationReport.RUN);
        Path beside = workingDirectory.resolve("chart-step-" + StepNames.EXTRACTION + ".json");
        Path kept = workingDirectory.resolve("charts").resolve(THE_RUN).resolve("chart-step-" + StepNames.EXTRACTION + ".json");

        JobExecution first = aJob();
        sampler.beforeJob(first);
        StepExecution extraction = extractionUnder(first);
        readsEveryDocument(extraction);
        ended(extraction, FIRST_EXTRACTION_ENDS);
        ComputedValues.goOnOnceMore(first.getExecutionContext());
        first.setStatus(BatchStatus.COMPLETED);
        sampler.afterJob(first);
        String keptByTheFirst = Files.readString(kept, UTF_8);

        runs.set(new JobSampler.RunsRead(
                List.of(new Runs.Listed(THE_RUN, "extraction", 1L)),
                Map.of(THE_RUN, Set.of(StepNames.EXTRACTION)),
                Map.of(THE_RUN, Map.of())));
        JobExecution second = theJobThatGoesOnOnceMore();
        sampler.beforeJob(second);
        ended(extractionUnder(second), SECOND_EXTRACTION_ENDS);
        second.setStatus(BatchStatus.COMPLETED);
        sampler.afterJob(second);
        JsonNode drawn = TheReportFile.parse(Files.readString(beside, UTF_8));
        JsonNode keptChart = TheReportFile.parse(keptByTheFirst);

        claim("the first job kept the extraction's chart under its run as it froze it, at the second "
                        + FIRST_EXTRACTION_ENDS + " the extraction ended, not marked finished before its job",
                () -> {
                    assertThat(keptChart.get("finishedAt").asString())
                            .isEqualTo(JOB_START.plusSeconds(FIRST_EXTRACTION_ENDS).toString());
                    assertThat(keptChart.get("finishedEarlier").asBoolean()).isFalse();
                });
        claim("the second job draws the extraction's chart from the one the first kept: its end and its lines, marked"
                        + " finished before the job began",
                () -> {
                    assertThat(drawn.get("finishedEarlier").asBoolean())
                            .as("whether the chart is marked finished before its job").isTrue();
                    assertThat(drawn.get("finishedAt")).isEqualTo(keptChart.get("finishedAt"));
                    assertThat(drawn.get("lines")).isEqualTo(keptChart.get("lines"));
                });
        claim("and leaves the chart kept under the run as the first job wrote it",
                () -> assertThat(Files.readString(kept, UTF_8)).isEqualTo(keptByTheFirst));
    }

    private JobSampler aSamplerHandingTo(InvocationReport report) {
        JobSampler sampler = new JobSampler(workingDirectory, NO_SCHEDULED_WRITE_MEANWHILE, aClock());
        sampler.handTo(report);
        return sampler;
    }

    /** The job {@code vespera run} starts a second time, with the job parameter that says it goes on once more. */
    private static JobExecution theJobThatGoesOnOnceMore() {
        JobExecution job = new JobExecution(2L, new JobInstance(2L, VesperaJobConfiguration.JOB_NAME),
                new JobParametersBuilder().addString(VesperaCommand.Run.ONCE_MORE, "true").toJobParameters());
        job.setStartTime(at(SECOND_EXTRACTION_ENDS - 1));
        job.setStatus(BatchStatus.STARTED);
        return job;
    }

    /** The extraction's step, started 10 s into {@code job}, under {@link #THE_RUN}, which the job records as it reaches it. */
    private static StepExecution extractionUnder(JobExecution job) {
        new InvocationRuns(job.getExecutionContext()).record("extraction", new RunId(THE_RUN));
        return aStep(job, StepNames.EXTRACTION, BatchStatus.STARTED, 10, null);
    }

    /** The extraction's counter over its four documents, every one read, said on this thread with its step bound to it. */
    private static void readsEveryDocument(StepExecution step) {
        StepSynchronizationManager.register(step);
        try {
            StageProgress progress = StageProgress.over("Stage 2 (extraction)", TO_READ);
            for (int i = 0; i < TO_READ; i++) {
                progress.itemDone();
            }
        } finally {
            StepSynchronizationManager.close();
        }
    }

    private static void ended(StepExecution step, long second) {
        step.setStatus(BatchStatus.COMPLETED);
        step.setEndTime(at(second));
    }
}
