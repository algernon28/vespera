package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.algernon.vespera.Adr;
import io.algernon.vespera.WholeRun;
import io.algernon.vespera.engine.corpus.Walk;
import io.algernon.vespera.engine.ledger.Ledger;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.pipeline.GenerationScriptedBeans.ScriptedAnswer;
import io.algernon.vespera.engine.profile.ProfileFixture;
import io.algernon.vespera.engine.profile.ProfileStore;
import io.algernon.vespera.engine.synthesis.ClusterFaultKind;
import io.algernon.vespera.engine.synthesis.ListedFault;
import io.algernon.vespera.publish.confluence.Publisher;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/**
 * Where generation's first walk leaves a cluster turned down on a first fault, and nothing unsendable and no question
 * longer than the room stands, the same invocation walks once more over those clusters alone, so a second turn-down is
 * a repeated fault and the step records completion (ADR-479 §1 to §3); a question longer than the room is not asked
 * again; the closing line says why each cluster is left unwritten and whether the deliverable is finished (§4); a
 * publish refuses an unfinished deliverable in words saying so (§5); and a run an earlier version left with a cluster
 * turned down once is finished by one run (§7).
 *
 * <p>Each test builds its own archive under a working directory the class shares, as {@link
 * RepeatedFaultInvocationTest} does: of one cluster, the fixture's, or, where a claim turns on several clusters in one
 * walk, of clusters of one document each written into the arrangement before it is approved, as {@link
 * GenerationBreakerInvocationTest} writes them. What a test reads of the closing line is read from the copy of the
 * report its invocation wrote. The words say <em>group</em> where the code says cluster (ADR-122).
 */
@CascadeSliceTest
@Import(SeedScriptedExtractionBeans.class)
@Epic("Synthesis")
@Feature("Writing over the groups")
@Issue("1011")
@Link(name = "ADR-479", url = Adr.A_CLUSTER_TURNED_DOWN_ONCE_IS_ASKED_ONCE_MORE_IN_THE_SAME_INVOCATION, type = "adr")
class AClusterTurnedDownOnceIsAskedOnceMoreTest {

    /** The window every call in this class reads in, so an answer reporting more read than it is one past the room. */
    private static final String THE_READING_WINDOW = "4096";

    private static final int THE_WINDOW = 4096;

    /** A count past the window: more of the question read than the window holds. */
    private static final int A_COUNT_PAST_THE_ROOM = THE_WINDOW + 904;

    /** Writing ending with a closing brace that belongs to no opening one, which is turned down for its shape. */
    private static final String WRITING_ENDING_WITH_A_STRAY_BRACE = GenerationScriptedBeans.GENERATED_PROSE + " }";

    /** The one question a cluster is asked once. */
    private static final int ONE_QUESTION = 1;

    /** The two questions a cluster turned down once is asked in one run: the first, and the one more. */
    private static final int TWO_QUESTIONS = 2;

    /** The line the page of a cluster that stands without writing carries beneath its reason. */
    private static final String THE_STANDING_LINE = "Its answer was turned down each time it was asked, so this group"
            + " stands without writing; running the same command again asks nothing more about it.";

    /** What the last line says after the count, of a cluster turned down twice in a row. */
    private static final String ONE_CLUSTER_TURNED_DOWN_TWICE = "with 1 group left unwritten (1 turned down twice in a row)";

    /** What the last line says after the count, of a cluster whose question came to more than the room. */
    private static final String ONE_CLUSTER_TOO_LONG = "with 1 group left unwritten (1 too long for the reading window)";

    /** What the last line ends with where the writing is not finished and a cluster was too long for the room. */
    private static final String NOT_FINISHED_AND_TOO_LONG = " This deliverable is not finished, so vespera publish"
            + " refuses it. A group too long for the reading window is written only under a wider"
            + " generationContextWindow, as another deliverable.";

    /** The words the last line uses, and only it, where the writing is not finished. */
    private static final String NOT_FINISHED = "This deliverable is not finished";

    /** What the last line ends with where the writing is not finished and no cluster was too long for the room. */
    private static final String NOT_FINISHED_ALONE = " This deliverable is not finished, so vespera publish refuses it.";

    /**
     * What the last line says after the count, of one cluster turned down once and one whose question came to more than
     * the room.
     */
    private static final String ONE_TURNED_DOWN_ONCE_AND_ONE_TOO_LONG = "with 2 groups left unwritten (1 turned down"
            + " once, to be asked again by the next vespera run; 1 too long for the reading window)";

    /** What the last line says after the count, of one cluster turned down once and one nothing could be read of. */
    private static final String ONE_TURNED_DOWN_ONCE_AND_ONE_UNREADABLE = "with 2 groups left unwritten (1 turned down"
            + " once, to be asked again by the next vespera run; 1 with no document that could be read)";

    /**
     * The names the clusters a test writes into the arrangement are given, in the order they are written over. Each is
     * scripted for by name, so no name reads as part of another.
     */
    private static final List<String> CLUSTER_NAMES =
            List.of("Group one", "Group two", "Group three", "Group four", "Group five", "Group six");

    /** Given to the fixture by a test whose clusters all hold a document that can be sent. */
    private static final int EVERY_CLUSTER_HOLDS_A_DOCUMENT = -1;

    /**
     * An approval of twelve hexadecimal digits that names no arrangement, so the invocation that arranges stops at the
     * approval and writes nothing, and a test may rearrange before it approves (ADR-317, ADR-461 §4).
     */
    private static final String AN_APPROVAL_NAMING_NOTHING = "000000000000";

    /** How many turned-down answers in a row stop a walk, and with it the step (ADR-111). */
    private static final int THE_STREAK_THAT_STOPS_THE_STEP = 5;

    /**
     * Six clusters, the fifth believed and the other five turned down for their shape: the first walk meets four in a
     * row, then a believed answer, then one more, and so is never stopped, ending on one turned down.
     */
    private static final int FOUR_TURNED_DOWN_ONE_BELIEVED_ONE_TURNED_DOWN = 6;

    /** Three clusters of one document each, the first turned down each time it is asked, the other two believed. */
    private static final int THREE_CLUSTERS_THE_FIRST_TURNED_DOWN = 3;

    /** The label generation's walk counts the clusters on, its main counter. */
    private static final String GENERATIONS_CLUSTERS = "Stage 6b (generation, clusters)";

    /** The label the second walk counts the clusters it asks once more on. */
    private static final String ASKED_ONCE_MORE = "Stage 6b (generation, clusters asked once more)";

    /** Where the believed answer sits among those six, counting from one. */
    private static final int THE_BELIEVED_ANSWER_IS_THE_FIFTH = 5;

    /** A bare publish's one line where the deliverable the last run reached is not finished. */
    private static final String THE_REFUSAL_OF_AN_UNFINISHED_DELIVERABLE = "vespera publish sent nothing: the"
            + " deliverable the last vespera run reached is not finished. Run vespera run, whose last line says what is"
            + " left unwritten and why, and publish again once its deliverable is finished.";

    @TempDir
    static Path workingDirectory;

    @DynamicPropertySource
    static void workingDirectory(DynamicPropertyRegistry registry) {
        registry.add("vespera.working-dir", workingDirectory::toString);
    }

    @Autowired
    private VesperaCli cli;

    @Autowired
    private ProfileStore profileStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ListAppender<ILoggingEvent> operatorLines;

    @BeforeEach
    void forgetWhatAnEarlierTestScriptedAndHearTheOperatorsLines() {
        GenerationScriptedBeans.forgetScriptedAnswers();
        operatorLines = new ListAppender<>();
        operatorLines.start();
        ((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(OperatorLines.LOGGER_NAME)).addAppender(operatorLines);
    }

    @AfterEach
    void forgetWhatWasScripted() {
        ((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(OperatorLines.LOGGER_NAME))
                .detachAppender(operatorLines);
        operatorLines.stop();
        GenerationScriptedBeans.forgetScriptedAnswers();
    }

    @Test
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("A group turned down once and believed the second time is written in the same run, and the work is done")
    void aClusterTurnedDownOnceAndBelievedTheSecondTimeIsWrittenAndTheWorkIsDone(
            @TempDir Path root, @TempDir Path seeds) throws IOException {
        anApprovedCorpus(root, seeds);
        GenerationScriptedBeans.answersInTurnFor(theOnlyCluster(), anAnswerEndingWithAStrayBrace(), anOrdinaryAnswer());

        Invoked invoked = anInvocationOver(root);

        claim("the run succeeded and asked the group " + TWO_QUESTIONS + " times: its first answer, ending with a"
                        + " closing brace that belongs to nothing, was turned down, and the same run asked it once more",
                () -> {
                    assertThat(invoked.exitCode()).isZero();
                    assertThat(GenerationScriptedBeans.callsMade()).isEqualTo(TWO_QUESTIONS);
                });
        claim("the second answer was believed: the group is written, no reason is kept against it, and the work is"
                        + " recorded as done under the one writing run",
                () -> {
                    assertThat(WholeRun.synthesisDocs(jdbcTemplate, theRunOf(root))).hasSize(1);
                    assertThat(reasonsKept(root)).isEmpty();
                    assertThat(theWorkIsRecordedAsFinished(root)).isTrue();
                });
        claim("and the last line says no group is left unwritten, gives no reason, and says nothing is unfinished",
                () -> assertThat(invoked.closing())
                        .contains("with 0 groups left unwritten")
                        .doesNotContain("left unwritten (")
                        .doesNotContain(NOT_FINISHED));
    }

    @Test
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("A group turned down twice in one run stands, the work is done, the last line says why, and it is published")
    void aClusterTurnedDownTwiceInOneInvocationStandsAndItsDeliverableIsPublished(
            @TempDir Path root, @TempDir Path seeds) throws IOException {
        anApprovedCorpus(root, seeds);
        GenerationScriptedBeans.answerFor(theOnlyCluster(), anAnswerEndingWithAStrayBrace());

        Invoked invoked = anInvocationOver(root);
        Path page = UnwrittenPage.pageHeadedBy(theTreeOf(root), theOnlyCluster());
        List<String> published = new ArrayList<>();
        int publishExit = new VesperaCommand.Publish(
                new Ledger(jdbcTemplate), new Recording(published), workingDirectory, "").call();

        claim("the run succeeded and asked the group " + TWO_QUESTIONS + " times, turned down for the same brace each"
                        + " time, and keeps one reason, the second's",
                () -> {
                    assertThat(invoked.exitCode()).isZero();
                    assertThat(GenerationScriptedBeans.callsMade()).isEqualTo(TWO_QUESTIONS);
                    assertThat(reasonsKept(root)).singleElement().satisfies(kept ->
                            assertThat(kept.fault().kind()).isEqualTo(ClusterFaultKind.SCHEMA_VIOLATION));
                });
        claim("the work is recorded as done in that one run, and the group's page says it stands without writing",
                () -> {
                    assertThat(theWorkIsRecordedAsFinished(root)).isTrue();
                    assertThat(UnwrittenPage.lineUnderTheReasonOf(page)).isEqualTo(THE_STANDING_LINE);
                });
        claim("the last line says the one group left unwritten was turned down twice in a row, and nothing is"
                        + " unfinished",
                () -> assertThat(invoked.closing()).contains(ONE_CLUSTER_TURNED_DOWN_TWICE).doesNotContain(NOT_FINISHED));
        claim("and a publish after it delivers that run's pages, at once",
                () -> {
                    assertThat(publishExit).isZero();
                    assertThat(published).containsExactly(theRunOf(root).value());
                });
    }

    @Test
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("A group whose question is longer than the room is not asked again, and the last line says why and that the work is unfinished")
    void aQuestionLongerThanTheRoomIsNotAskedAgainAndTheClosingLineSaysWhy(@TempDir Path root, @TempDir Path seeds)
            throws IOException {
        anApprovedCorpus(root, seeds);
        GenerationScriptedBeans.answerFor(theOnlyCluster(), anOrdinaryAnswer().havingRead(A_COUNT_PAST_THE_ROOM));

        Invoked invoked = anInvocationOver(root);

        claim("the run succeeded and asked the group " + ONE_QUESTION + " time: the same question is as long each time,"
                        + " so asking it again in the same window would be turned down again",
                () -> {
                    assertThat(invoked.exitCode()).isZero();
                    assertThat(GenerationScriptedBeans.callsMade()).isEqualTo(ONE_QUESTION);
                });
        claim("the work is not recorded as done",
                () -> assertThat(theWorkIsRecordedAsFinished(root)).isFalse());
        claim("and the last line says the one group left unwritten is too long for the reading window, that the"
                        + " deliverable is not finished and a publish refuses it, and that a wider window writes it as"
                        + " another deliverable",
                () -> assertThat(invoked.closing()).contains(ONE_CLUSTER_TOO_LONG).endsWith(NOT_FINISHED_AND_TOO_LONG));
    }

    @Test
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("A deliverable an earlier version left with a group turned down once is refused as unfinished, then finished by one run and published")
    void aRunAnEarlierVersionLeftWithAClusterTurnedDownOnceIsRefusedThenFinishedByOneRun(
            @TempDir Path root, @TempDir Path seeds) throws IOException {
        anApprovedCorpus(root, seeds);
        GenerationScriptedBeans.answerFor(theOnlyCluster(), anOrdinaryAnswer().havingRead(A_COUNT_PAST_THE_ROOM));
        anInvocationOver(root);
        asAnEarlierVersionLeftIt(theRunOf(root));
        List<String> refusedAsked = new ArrayList<>();
        int refusedExit = new VesperaCommand.Publish(
                new Ledger(jdbcTemplate), new Recording(refusedAsked), workingDirectory, "").call();
        List<String> refusals = linesAt(Level.WARN);
        GenerationScriptedBeans.forgetScriptedAnswers();
        GenerationScriptedBeans.answerFor(theOnlyCluster(), anAnswerEndingWithAStrayBrace());

        Invoked finishing = anInvocationOver(root);
        List<String> published = new ArrayList<>();
        int publishExit = new VesperaCommand.Publish(
                new Ledger(jdbcTemplate), new Recording(published), workingDirectory, "").call();

        claim("before the next run, the work left with one group turned down once is not recorded as done, and a"
                        + " publish refuses it with exit 1, delivering nothing, in a line saying the deliverable is not"
                        + " finished and what to do",
                () -> {
                    assertThat(refusedExit).isEqualTo(picocli.CommandLine.ExitCode.SOFTWARE);
                    assertThat(refusedAsked).isEmpty();
                    assertThat(refusals).contains(THE_REFUSAL_OF_AN_UNFINISHED_DELIVERABLE);
                });
        claim("the next run asked the group " + ONE_QUESTION + " time, under the same writing run: a reason stood"
                        + " against it, so its answer turned down again is the second in a row",
                () -> {
                    assertThat(finishing.exitCode()).isZero();
                    assertThat(GenerationScriptedBeans.callsMade()).isEqualTo(ONE_QUESTION);
                    assertThat(generationRuns(root)).hasSize(1);
                });
        claim("the work is now recorded as done, the last line says why the group is left unwritten, and the publish"
                        + " delivers that run's pages",
                () -> {
                    assertThat(theWorkIsRecordedAsFinished(root)).isTrue();
                    assertThat(finishing.closing()).contains(ONE_CLUSTER_TURNED_DOWN_TWICE).doesNotContain(NOT_FINISHED);
                    assertThat(publishExit).isZero();
                    assertThat(published).containsExactly(theRunOf(root).value());
                });
    }

    /**
     * Holds §2's third bullet and §4's words for a first fault: a question longer than the room standing beside a
     * cluster turned down once makes no second walk, since the step could not finish whatever the second answer.
     */
    @Test
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("A group turned down once beside one too long for the room is not asked again, and the last line gives both reasons")
    void aClusterTurnedDownOnceBesideAQuestionLongerThanTheRoomIsNotAskedAgain(@TempDir Path root, @TempDir Path seeds)
            throws IOException {
        anApprovedArrangementOf(2, EVERY_CLUSTER_HOLDS_A_DOCUMENT, root, seeds);
        GenerationScriptedBeans.answerFor(CLUSTER_NAMES.get(0), anAnswerEndingWithAStrayBrace());
        GenerationScriptedBeans.answerFor(
                CLUSTER_NAMES.get(1), anOrdinaryAnswer().havingRead(A_COUNT_PAST_THE_ROOM));

        Invoked invoked = anInvocationOver(root);

        claim("the run succeeded and asked each of the two groups once, " + TWO_QUESTIONS + " questions in all: the"
                        + " group too long for the room keeps the work unfinished whatever a second answer would be,"
                        + " so the group turned down once is not asked again in this run",
                () -> {
                    assertThat(invoked.exitCode()).isZero();
                    assertThat(GenerationScriptedBeans.callsMade()).isEqualTo(TWO_QUESTIONS);
                });
        claim("the work is not recorded as done",
                () -> assertThat(theWorkIsRecordedAsFinished(root)).isFalse());
        claim("and the last line says one group was turned down once and is asked by the next run, one is too long for"
                        + " the reading window, that the deliverable is not finished and a publish refuses it, and that"
                        + " a wider window writes it as another deliverable",
                () -> assertThat(invoked.closing())
                        .contains(ONE_TURNED_DOWN_ONCE_AND_ONE_TOO_LONG)
                        .endsWith(NOT_FINISHED_AND_TOO_LONG));
    }

    /**
     * Holds §2's second bullet and §4's words for a cluster nothing could be read of (ADR-121): such a cluster standing
     * beside one turned down once makes no second walk.
     */
    @Test
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("A group turned down once beside one with nothing that could be read is not asked again, and the last line gives both reasons")
    void aClusterTurnedDownOnceBesideOneWithNothingToSendIsNotAskedAgain(@TempDir Path root, @TempDir Path seeds)
            throws IOException {
        anApprovedArrangementOf(2, 1, root, seeds);
        GenerationScriptedBeans.answerFor(CLUSTER_NAMES.get(0), anAnswerEndingWithAStrayBrace());

        Invoked invoked = anInvocationOver(root);

        claim("the run succeeded and asked " + ONE_QUESTION + " question, of the group turned down once: the group"
                        + " none of whose documents could be read costs no question and keeps the work unfinished"
                        + " whatever a second answer would be, so the other is not asked again in this run",
                () -> {
                    assertThat(invoked.exitCode()).isZero();
                    assertThat(GenerationScriptedBeans.callsMade()).isEqualTo(ONE_QUESTION);
                });
        claim("the work is not recorded as done",
                () -> assertThat(theWorkIsRecordedAsFinished(root)).isFalse());
        claim("and the last line says one group was turned down once and is asked by the next run, one has no"
                        + " document that could be read, and that the deliverable is not finished and a publish refuses"
                        + " it, saying nothing of a wider window",
                () -> assertThat(invoked.closing())
                        .contains(ONE_TURNED_DOWN_ONCE_AND_ONE_UNREADABLE)
                        .endsWith(NOT_FINISHED_ALONE)
                        .doesNotContain("too long for the reading window"));
    }

    /**
     * Holds §2's five-in-a-row stop counted within each walk: the first walk ends on a turned-down answer, so a count
     * carried into the second would stop it at its fourth question, and the step stops at its fifth.
     */
    @Test
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("Five groups turned down once, and again when asked once more, stop the step on the fifth of the second asking")
    void fiveTurnedDownAgainInTheSecondWalkStopTheStep(@TempDir Path root, @TempDir Path seeds) throws IOException {
        anApprovedArrangementOf(FOUR_TURNED_DOWN_ONE_BELIEVED_ONE_TURNED_DOWN, EVERY_CLUSTER_HOLDS_A_DOCUMENT, root, seeds);
        for (int cluster = 1; cluster <= FOUR_TURNED_DOWN_ONE_BELIEVED_ONE_TURNED_DOWN; cluster++) {
            if (cluster != THE_BELIEVED_ANSWER_IS_THE_FIFTH) {
                GenerationScriptedBeans.answerFor(CLUSTER_NAMES.get(cluster - 1), anAnswerEndingWithAStrayBrace());
            }
        }

        cli.run("run", root.toString());

        claim("the run reports failure: the five groups turned down once were asked once more and turned down again,"
                        + " five in a row, which stops the step",
                () -> assertThat(cli.getExitCode()).isNotZero());
        claim("exactly " + (FOUR_TURNED_DOWN_ONE_BELIEVED_ONE_TURNED_DOWN + THE_STREAK_THAT_STOPS_THE_STEP)
                        + " questions were asked, " + FOUR_TURNED_DOWN_ONE_BELIEVED_ONE_TURNED_DOWN + " in the first"
                        + " walk and " + THE_STREAK_THAT_STOPS_THE_STEP + " in the second: the first walk ended on a"
                        + " turned-down answer, and the second counted its own from nothing",
                () -> assertThat(GenerationScriptedBeans.callsMade())
                        .isEqualTo(FOUR_TURNED_DOWN_ONE_BELIEVED_ONE_TURNED_DOWN + THE_STREAK_THAT_STOPS_THE_STEP));
        claim("the one believed group is written, a reason is kept for each of the other five, and the work is not"
                        + " recorded as done",
                () -> {
                    assertThat(WholeRun.synthesisDocs(jdbcTemplate, theRunOf(root))).hasSize(1);
                    assertThat(reasonsKept(root)).hasSize(THE_STREAK_THAT_STOPS_THE_STEP);
                    assertThat(theWorkIsRecordedAsFinished(root)).isFalse();
                });
    }

    /**
     * ADR-481 §1 and §2, end to end: three clusters, the first turned down each time it is asked, the other two believed,
     * so the first walk goes through all three and the second asks the first once more. The lines are those
     * {@code StageProgress} says during the invocation that writes; the chart and the report, those it leaves once its
     * job has ended.
     */
    @Test
    @Issue("1013")
    @Link(name = "ADR-481", url = Adr.GENERATIONS_CHART_AND_BAR_COUNT_THE_CLUSTERS_IT_GOES_THROUGH, type = "adr")
    @Story("A group turned down once is asked once more before the run ends")
    @DisplayName("The second asking counts its groups apart, and the writing's chart and bar end at the groups the first pass went through")
    void theSecondWalkCountsOnItsOwnCounterAndGenerationsDoneEndsAtTheClustersItWentThrough(
            @TempDir Path root, @TempDir Path seeds) throws IOException {
        anApprovedArrangementOf(THREE_CLUSTERS_THE_FIRST_TURNED_DOWN, EVERY_CLUSTER_HOLDS_A_DOCUMENT, root, seeds);
        GenerationScriptedBeans.answerFor(CLUSTER_NAMES.getFirst(), anAnswerEndingWithAStrayBrace());
        ListAppender<ILoggingEvent> counted = new ListAppender<>();
        counted.start();
        ch.qos.logback.classic.Logger counters = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(StageProgress.class);
        counters.addAppender(counted);
        try {
            cli.run("run", root.toString());
        } finally {
            counters.detachAppender(counted);
            counted.stop();
        }
        List<String> said = counted.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
        JsonNode chart = TheReportFile.parse(Files.readString(
                workingDirectory.resolve("chart-step-" + StepNames.GENERATION + ".json")));
        List<Double> done = new ArrayList<>();
        for (JsonNode line : chart.path("lines")) {
            if ("done".equals(line.path("name").asString())) {
                line.path("values").forEach(value -> done.add(value.asDouble()));
            }
        }
        JsonNode generation = null;
        for (JsonNode step : TheReportFile.parse(Files.readString(workingDirectory.resolve(InvocationReport.FILE_NAME)))
                .path("steps")) {
            if (StepNames.GENERATION.equals(step.path("name").asString())) {
                generation = step.path("progress");
            }
        }
        JsonNode progress = generation;

        claim("the run asked " + (THREE_CLUSTERS_THE_FIRST_TURNED_DOWN + 1) + " questions: each of the three groups once,"
                        + " and the first, turned down, once more",
                () -> assertThat(GenerationScriptedBeans.callsMade()).isEqualTo(THREE_CLUSTERS_THE_FIRST_TURNED_DOWN + 1));
        claim("the groups' counter said 1, 2 and 3 of 3, the first pass alone, and was not opened again",
                () -> assertThat(said.stream().filter(line -> line.startsWith(GENERATIONS_CLUSTERS + ": ")))
                        .containsExactly(GENERATIONS_CLUSTERS + ": 1 of 3 (33%)", GENERATIONS_CLUSTERS + ": 2 of 3 (66%)",
                                GENERATIONS_CLUSTERS + ": 3 of 3 (100%)"));
        claim("the second asking said its one group on a counter of its own, 1 of 1",
                () -> assertThat(said.stream().filter(line -> line.startsWith(ASKED_ONCE_MORE + ": ")))
                        .containsExactly(ASKED_ONCE_MORE + ": 1 of 1 (100%)"));
        claim("the writing's frozen chart counts done without ever falling, ending at the 3 groups the first pass went"
                        + " through, and the report gives the step 3 of 3",
                () -> {
                    assertThat(done).as("the chart's count done").isNotEmpty().isSorted();
                    assertThat(done.getLast()).as("its last point").isEqualTo((double) THREE_CLUSTERS_THE_FIRST_TURNED_DOWN);
                    assertThat(progress.path("done").asLong()).as("the report's count")
                            .isEqualTo(THREE_CLUSTERS_THE_FIRST_TURNED_DOWN);
                    assertThat(progress.path("total").asLong()).as("the report's total")
                            .isEqualTo(THREE_CLUSTERS_THE_FIRST_TURNED_DOWN);
                });
    }

    /**
     * A corpus of {@code clusters} documents, arranged by one invocation that stops at the approval, then rearranged into
     * {@code clusters} clusters of one document each, named from {@link #CLUSTER_NAMES} in order, and approved: the next
     * invocation is the first to reach the writing, as {@link #anApprovedCorpus}'s is.
     *
     * @param theClusterHoldingNothing where the cluster whose one document's conversion and chunks are taken off the
     *     record sits, so nothing of it can be sent (ADR-121), or {@link #EVERY_CLUSTER_HOLDS_A_DOCUMENT}
     */
    private void anApprovedArrangementOf(int clusters, int theClusterHoldingNothing, Path root, Path seeds)
            throws IOException {
        for (int document = 1; document <= clusters; document++) {
            Files.writeString(root.resolve("corpus-" + document + ".txt"),
                    "corpus document " + document + " of " + root.getFileName());
        }
        Files.writeString(seeds.resolve("seed.txt"), "a seed document");
        EveryGateOpen.throughStageFiveWithTheFloorSet(profileStore, seeds);
        profileStore.save(ProfileFixture.profileFrom(profileStore.load())
                .generationContextWindow(THE_READING_WINDOW, "set by this test, so every test here reads in the same window")
                .arrangementApproved(AN_APPROVAL_NAMING_NOTHING, "set by this test, so the first run writes nothing")
                .build());
        cli.run("run", root.toString());
        RunId arrangement = new RunsOver(jdbcTemplate, root).latest("arrangement");
        profileStore.save(ProfileFixture.profileFrom(profileStore.load())
                .arrangementApproved(ArrangementGate.shortNameOf(arrangement), "read by this test")
                .build());
        oneClusterPerDocument(arrangement, clusters, theClusterHoldingNothing, root);
    }

    /**
     * Replaces the arranged clusters with {@code clusters} clusters of one document each, as {@link
     * GenerationBreakerInvocationTest} does and for its reasons: every document the fixture converts carries the same
     * text, so nothing put in the corpus arranges itself into several clusters. Only this walk's documents are placed,
     * every other one under the scoring run being moved to an ordinal no cluster is arranged at.
     */
    private void oneClusterPerDocument(RunId arrangement, int clusters, int theClusterHoldingNothing, Path root)
            throws IOException {
        String scoring = jdbcTemplate.queryForObject(
                "SELECT upstream_run_id FROM run_upstream WHERE run_id = ?", String.class, arrangement.value());
        List<Long> documents = jdbcTemplate.queryForList(
                "SELECT dc.occurrence_id FROM cluster_member dc"
                        + " JOIN file_occurrence fo ON fo.id = dc.occurrence_id"
                        + " JOIN walk w ON w.id = fo.walk_id"
                        + " WHERE dc.run_id = ? AND w.root = ? ORDER BY dc.occurrence_id",
                Long.class,
                scoring,
                Walk.canonicalRoot(root).toString());
        if (documents.size() < clusters) {
            throw new IllegalStateException("this fixture needs " + clusters + " documents in the arrangement to make "
                    + clusters + " groups, and this walk produced " + documents.size());
        }
        Map<String, Object> topic = jdbcTemplate.queryForMap(
                "SELECT topic_seed_path, topic_chunk_index FROM cluster_member WHERE run_id = ? AND occurrence_id = ?",
                scoring,
                documents.getFirst());
        jdbcTemplate.update("UPDATE cluster_member SET cluster_ordinal = ? WHERE run_id = ?", clusters, scoring);
        for (int cluster = 0; cluster < clusters; cluster++) {
            jdbcTemplate.update(
                    "UPDATE cluster_member SET cluster_ordinal = ?, topic_seed_path = ?, topic_chunk_index = ?,"
                            + " subtopic_ordinal = -1 WHERE run_id = ? AND occurrence_id = ?",
                    cluster,
                    topic.get("topic_seed_path"),
                    topic.get("topic_chunk_index"),
                    scoring,
                    documents.get(cluster));
        }
        jdbcTemplate.update("DELETE FROM arranged_cluster WHERE run_id = ?", arrangement.value());
        for (int cluster = 0; cluster < clusters; cluster++) {
            jdbcTemplate.update(
                    "INSERT INTO arranged_cluster (run_id, topic_seed_path, topic_chunk_index, subtopic_ordinal,"
                            + " cluster_ordinal, label, document_count, topic_order, subtopic_order, cluster_order)"
                            + " VALUES (?, ?, ?, -1, ?, ?, ?, 1, 0, ?)",
                    arrangement.value(),
                    topic.get("topic_seed_path"),
                    topic.get("topic_chunk_index"),
                    cluster,
                    CLUSTER_NAMES.get(cluster),
                    1,
                    cluster + 1);
        }
        if (theClusterHoldingNothing != EVERY_CLUSTER_HOLDS_A_DOCUMENT) {
            ConversionOffTheRecordFixture.takenOffTheRecord(
                    jdbcTemplate,
                    root.resolve(jdbcTemplate.queryForObject(
                            "SELECT path FROM file_occurrence WHERE id = ?",
                            String.class,
                            documents.get(theClusterHoldingNothing))));
        }
    }

    /** What one invocation left that a test reads after it: its exit code and its last line, from its report's copy. */
    private record Invoked(int exitCode, String closing) {}

    /** One invocation over {@code root}, its exit code and the closing line its copy of the report holds. */
    private Invoked anInvocationOver(Path root) throws IOException {
        List<Path> before = TheReportFile.copiesIn(workingDirectory);
        cli.run("run", root.toString());
        int exit = cli.getExitCode();
        List<Path> written = TheReportFile.copiesIn(workingDirectory).stream()
                .filter(file -> !before.contains(file))
                .toList();
        if (written.size() != 1) {
            throw new IllegalStateException("expected the invocation to write one copy, found " + written.size());
        }
        return new Invoked(exit, TheReportFile.parse(Files.readString(written.getFirst())).path("closing").asString());
    }

    /**
     * Makes the reason kept against the run's one cluster one of the three that judge what an answer wrote, as an earlier
     * version left a run whose cluster was turned down once for its shape, its work unfinished.
     */
    private void asAnEarlierVersionLeftIt(RunId generation) {
        jdbcTemplate.update("UPDATE standing_cluster_fault SET kind = ?, detail = ? WHERE run_id = ?",
                ClusterFaultKind.SCHEMA_VIOLATION.name(),
                "the answer's writing ends with a closing brace that belongs to no opening one",
                generation.value());
    }

    /** The operator's lines logged at {@code level} since the test began, each whole. */
    private List<String> linesAt(Level level) {
        return operatorLines.list.stream()
                .filter(event -> event.getLevel() == level)
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }

    /** A publisher that sends nothing, writing down which run it was asked to publish. */
    private static final class Recording extends Publisher {
        private final List<String> asked;

        Recording(List<String> asked) {
            super("", "", "", "");
            this.asked = asked;
        }

        @Override
        public Outcome publish(Path confluence, String generationRun, Path workingDirectory, Consumer<String> out) {
            asked.add(generationRun);
            return new Outcome(true, "published");
        }
    }

    /** The fixture's one cluster, named by the title every document it converts carries. */
    private static String theOnlyCluster() {
        return SeedScriptedExtractionBeans.STUBBED_TITLE;
    }

    private static ScriptedAnswer anAnswerEndingWithAStrayBrace() {
        return ScriptedAnswer.saying(GenerationScriptedBeans.GENERATED_TITLE, WRITING_ENDING_WITH_A_STRAY_BRACE);
    }

    private static ScriptedAnswer anOrdinaryAnswer() {
        return ScriptedAnswer.saying(GenerationScriptedBeans.GENERATED_TITLE, GenerationScriptedBeans.GENERATED_PROSE);
    }

    /**
     * A corpus of two documents in this class's window, the relevance floor set by the operator, so that an invocation
     * labels nothing, approves the arrangement it computes, and goes on to write: the invocation a test makes is the
     * first to reach the writing, and its last line speaks of the deliverable and of no value to set.
     */
    private void anApprovedCorpus(Path root, Path seeds) throws IOException {
        Files.writeString(root.resolve("corpus.txt"), "a corpus document");
        Files.writeString(root.resolve("another-corpus-document.txt"), "a second corpus document");
        Files.writeString(seeds.resolve("seed.txt"), "a seed document");
        EveryGateOpen.throughStageFiveWithTheFloorSet(profileStore, seeds);
        profileStore.save(ProfileFixture.profileFrom(profileStore.load())
                .generationContextWindow(THE_READING_WINDOW, "set by this test, so every test here reads in the same window")
                .build());
    }

    /** The one generation run over {@code root}. */
    private RunId theRunOf(Path root) {
        return new RunId(generationRuns(root).getLast());
    }

    private Path theTreeOf(Path root) {
        return UnwrittenPage.treeOf(workingDirectory, generationRuns(root).getLast());
    }

    private List<ListedFault> reasonsKept(Path root) {
        return generationRuns(root).stream()
                .map(RunId::new)
                .flatMap(run -> WholeRun.clusterFaults(jdbcTemplate, run).stream())
                .toList();
    }

    /** Whether the generation step's own work is recorded as complete under a run of {@code root}. */
    private boolean theWorkIsRecordedAsFinished(Path root) {
        return generationRuns(root).stream()
                .anyMatch(run -> jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM finished_step WHERE run_id = ? AND step = ?",
                                Integer.class,
                                run,
                                StepNames.GENERATION)
                        > 0);
    }

    /** Every generation run over {@code root}, oldest first, scoped to its walk since the database serves the class. */
    private List<String> generationRuns(Path root) {
        return jdbcTemplate.queryForList(
                "SELECT r.id FROM run r JOIN walk w ON w.id = r.walk_id"
                        + " WHERE r.stage = ? AND w.root = ? ORDER BY r.rowid",
                String.class,
                "generation",
                Walk.canonicalRoot(root).toString());
    }
}
