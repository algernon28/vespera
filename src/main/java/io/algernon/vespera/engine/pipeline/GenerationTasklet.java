package io.algernon.vespera.engine.pipeline;

import io.algernon.vespera.engine.corpus.CodeSets;
import io.algernon.vespera.engine.corpus.DetectedFormats;
import io.algernon.vespera.engine.corpus.Walk;
import io.algernon.vespera.engine.embedding.DocumentCluster;
import io.algernon.vespera.engine.embedding.DocumentClusters;
import io.algernon.vespera.engine.embedding.EmbeddingStatement;
import io.algernon.vespera.engine.embedding.Placements;
import io.algernon.vespera.engine.embedding.RelevanceScoring;
import io.algernon.vespera.engine.extraction.Chunk;
import io.algernon.vespera.engine.extraction.DocumentPicture;
import io.algernon.vespera.engine.extraction.DocumentPictures;
import io.algernon.vespera.engine.extraction.ExtractionCacheKeys;
import io.algernon.vespera.engine.extraction.ExtractorIdentity;
import io.algernon.vespera.engine.extraction.LeadingChunks;
import io.algernon.vespera.engine.extraction.PicturePlace;
import io.algernon.vespera.engine.ledger.Ledger;
import io.algernon.vespera.engine.profile.TopicsValue;
import io.algernon.vespera.engine.ledger.OccurrenceFacts;
import io.algernon.vespera.engine.ledger.OccurrenceId;
import io.algernon.vespera.engine.ledger.OccurrencePath;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.WalkId;
import io.algernon.vespera.engine.profile.Profile;
import io.algernon.vespera.engine.profile.ProfileStore;
import io.algernon.vespera.engine.deliverable.ArrangedSurvivors;
import io.algernon.vespera.engine.deliverable.Deliverable;
import io.algernon.vespera.engine.deliverable.DeliverableProgress;
import io.algernon.vespera.engine.deliverable.DeliverableProvenance;
import io.algernon.vespera.engine.deliverable.DeliverableRoot;
import io.algernon.vespera.engine.deliverable.ListedCodeFile;
import io.algernon.vespera.engine.deliverable.ListedCodeSet;
import io.algernon.vespera.engine.deliverable.ListedCodeSets;
import io.algernon.vespera.engine.deliverable.ListedPicture;
import io.algernon.vespera.engine.deliverable.ListedOverview;
import io.algernon.vespera.engine.deliverable.ListedPicturePlace;
import io.algernon.vespera.engine.deliverable.ListedSeeAlso;
import io.algernon.vespera.engine.deliverable.ListedSubtopic;
import io.algernon.vespera.engine.deliverable.ListedSurvivor;
import io.algernon.vespera.engine.deliverable.ListedTopic;
import io.algernon.vespera.engine.deliverable.NamedValue;
import io.algernon.vespera.engine.deliverable.Outputs;
import io.algernon.vespera.engine.deliverable.Plugin;
import io.algernon.vespera.engine.deliverable.RecordInputs;
import io.algernon.vespera.engine.deliverable.SurvivorPictures;
import io.algernon.vespera.engine.deliverable.TreeLedger;
import io.algernon.vespera.engine.synthesis.ArrangedTopic;
import io.algernon.vespera.engine.synthesis.ClusterFault;
import io.algernon.vespera.engine.synthesis.ClusterFaultKind;
import io.algernon.vespera.engine.synthesis.ClusterFaults;
import io.algernon.vespera.engine.synthesis.ClusterExemplars;
import io.algernon.vespera.engine.synthesis.ClusterGeneration;
import io.algernon.vespera.engine.synthesis.ClusterSlot;
import io.algernon.vespera.engine.synthesis.ClusterMaterial;
import io.algernon.vespera.engine.synthesis.Clusters;
import io.algernon.vespera.engine.synthesis.DeliverableLanguage;
import io.algernon.vespera.engine.synthesis.GenerationOutcome;
import io.algernon.vespera.engine.synthesis.GenerationProgress;
import io.algernon.vespera.engine.synthesis.GivenName;
import io.algernon.vespera.engine.synthesis.OpeningText;
import io.algernon.vespera.engine.synthesis.OverviewCall;
import io.algernon.vespera.engine.synthesis.OverviewSource;
import io.algernon.vespera.engine.synthesis.OverviewUnwritten;
import io.algernon.vespera.engine.synthesis.RecordedCluster;
import io.algernon.vespera.engine.synthesis.SynthesisDoc;
import io.algernon.vespera.engine.synthesis.SynthesisDocs;
import io.algernon.vespera.engine.synthesis.SynthesisStatement;
import io.algernon.vespera.engine.synthesis.TopicKey;
import io.algernon.vespera.engine.synthesis.TopicNames;
import io.algernon.vespera.engine.synthesis.TopicOverviewOutcome;
import io.algernon.vespera.engine.synthesis.TopicOverviewSynthesis;
import io.algernon.vespera.engine.synthesis.TopicOverviews;
import io.algernon.vespera.engine.synthesis.Unwritten;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Stage 6b (ADR-107, ADR-108, ADR-110, ADR-114, #179, #180): one call per cluster of the approved
 * arrangement, and the answer kept.
 *
 * <p><b>A shut gate is not an error</b> (ADR-080's shape, applied a fifth time): the invocation ends,
 * the job succeeds, nothing is minted or removed. Unset and naming-no-arrangement are one outcome on
 * purpose — a typo that quietly generated over the latest arrangement would spend an approval it
 * never got.
 *
 * <p><b>The approval is matched against one arrangement</b> (ADR-154 §2): the one this invocation made
 * or continued, read from {@link InvocationRuns} and handed to {@link ArrangementGate} rather than
 * looked up over the walk. An approval naming an older arrangement of the walk closes the gate exactly
 * as an approval naming nothing does.
 *
 * <p><b>It gathers, and {@code synthesis} writes.</b> Which documents are in a cluster, how they
 * scored and what each opens with live in three modules {@code synthesis} may not name, so they are
 * read here and handed down one cluster at a time as plain values (ADR-110) — a composition root's
 * job.
 *
 * <p><b>It writes no verdict.</b> Generation removes nothing: its one way of failing is a fault
 * recorded against a cluster (ADR-111), where a verdict removes a document.
 *
 * <p><b>Completion needs two things, not one, bar one case</b> (ADR-116), and the walk's rule is {@link
 * ClusterGeneration}'s (ADR-190), which returns how the walk ended and leaves this step to act on it: every sendable
 * cluster carries a {@code cluster_synthesis_doc} row, <em>and</em> no {@code standing_cluster_fault} row stands under this run. The
 * one case (ADR-319 §2) is this step's own, decided by {@link RepeatedFaults}: the walk went through every cluster,
 * found none unsendable, and every fault standing is a repeated fault, a cluster whose answer was turned down the last
 * two times it was asked; the step then records completion, and those clusters stand without writing. A
 * turned-down cluster carries no {@code cluster_synthesis_doc} row, so the next invocation of this run asks
 * about it again, and its fault row is deleted the moment that answer is believed (ADR-111, #185) —
 * which is what makes completion reachable for it at all. An unsendable cluster is reached again too
 * and refused again: no call is ever made for a cluster nothing fits into (ADR-121), so no later
 * invocation can turn one into a {@code cluster_synthesis_doc} row and this step never records completion
 * for it. Widening the reading window is not the repair — the window is consumed into this run's own
 * id ({@link StageRuns#generation}), so an operator who widens it generates under a run of its own rather
 * than finishing this one. ADR-121 accepts that permanence rather than mitigating it, and #183
 * settled in the negative that such a cluster earns no {@code standing_cluster_fault} row of its own: the 6a
 * {@code arranged_cluster} row is the denominator, and the missing {@code cluster_synthesis_doc} row is the hole.
 *
 * <p><b>A cluster turned down once is asked once more by the same invocation</b> (ADR-479): where the first walk went
 * through every cluster, found none unsendable and no question longer than the room, and left a cluster turned down on
 * a first fault, the step walks a second time, in the same execution, over those clusters alone, so that a second
 * turn-down is a repeated fault and the step records completion without the operator running again. No third walk is
 * made, and the overviews and the tree follow the last.
 *
 * <p><b>Five turned down in a row stop the step</b> (ADR-111, #184), the count being {@link
 * ClusterGeneration}'s and the stop this step's own, and any answer that is believed
 * drops the count to nothing. One rejected answer costs its own cluster, which is the paragraph
 * above; five consecutive ones are not five unlucky clusters but the model, the word budget or the
 * imposed schema being wrong for this corpus, and every call after the fifth buys another copy of
 * the same wrong answer. It is what makes an empty deliverable unreachable rather than merely
 * detectable afterwards.
 *
 * <p><b>A generation model Ollama does not serve on this machine stops the step before a run is minted</b>
 * (ADR-202, ADR-114's third stop). Once the walk and arrangement gates are open, this step resolves the
 * generation model's name once, puts it through {@link ModelPull#refusalOf}, and sends every
 * question under that same name: the one it hands {@link ClusterGeneration}. A refusal is one line at
 * error level, the step failed and no exception thrown, as the five-in-a-row stop above does; no run is
 * minted, no digest is read, and no question is put. {@link StageRuns#generation} reads the name for the
 * run's identity on its own, and that read sends nothing.
 */
@Component
@StepScope
class GenerationTasklet implements Tasklet {

    private static final Logger LOG = LoggerFactory.getLogger(GenerationTasklet.class);

    /** Stage 6b's own name, which its statement lines open with. */
    private static final String STAGE = "Stage 6b (generation)";

    private final ArrangementGate arrangementGate;
    private final StageRuns stageRuns;
    private final GenerationModel generationModel;
    private final GenerationContextWindow generationContextWindow;
    private final Clusters clusters;
    private final DocumentClusters documentClusters;
    private final RelevanceScoring relevanceScoring;
    private final Placements placements;
    private final LeadingChunks leadingChunks;
    private final ExtractionCacheKeys cacheKeys;
    private final DocumentPictures documentPictures;
    private final TreeLedger treeLedger;
    private final ExtractorIdentity extractorIdentity;
    private final DetectedFormats detectedFormats;
    private final ClusterGeneration clusterGeneration;
    private final SynthesisDocs synthesisDocs;
    private final ClusterFaults clusterFaults;
    private final TopicNames topicNames;
    private final TopicOverviews topicOverviews;
    private final TopicOverviewSynthesis topicOverviewSynthesis;
    private final Ledger ledger;
    private final ProfileStore profileStore;
    private final ModelPull modelPull;
    private final ObjectProvider<Plugin> plugins;
    private final ObjectProvider<RecordInputsOf> recordInputs;
    private final Path root;
    private final Path workingDirectory;
    private final DeliverableRoot deliverableRoot;
    private final RecordedClosingLines recordedClosingLines;

    GenerationTasklet(
            ArrangementGate arrangementGate,
            StageRuns stageRuns,
            GenerationModel generationModel,
            GenerationContextWindow generationContextWindow,
            Clusters clusters,
            DocumentClusters documentClusters,
            RelevanceScoring relevanceScoring,
            Placements placements,
            LeadingChunks leadingChunks,
            ExtractorIdentity extractorIdentity,
            DetectedFormats detectedFormats,
            ClusterGeneration clusterGeneration,
            SynthesisDocs synthesisDocs,
            ClusterFaults clusterFaults,
            TopicNames topicNames,
            TopicOverviews topicOverviews,
            TopicOverviewSynthesis topicOverviewSynthesis,
            JdbcTemplate jdbcTemplate,
            Ledger ledger,
            ProfileStore profileStore,
            ModelPull modelPull,
            ObjectProvider<Plugin> plugins,
            ObjectProvider<RecordInputsOf> recordInputs,
            @Value("#{jobParameters['root']}") Path root,
            @Value("${" + WorkingDirectoryPreparer.PROPERTY + "}") Path workingDirectory,
            @Value("${" + VesperaCommand.Run.DELIVERABLE_ROOT_PROPERTY + ":}") String deliverableRoot,
            RecordedClosingLines recordedClosingLines) {
        this.recordedClosingLines = recordedClosingLines;
        this.deliverableRoot = DeliverableRoot.of(deliverableRoot);
        this.arrangementGate = arrangementGate;
        this.stageRuns = stageRuns;
        this.generationModel = generationModel;
        this.generationContextWindow = generationContextWindow;
        this.clusters = clusters;
        this.documentClusters = documentClusters;
        this.relevanceScoring = relevanceScoring;
        this.placements = placements;
        this.leadingChunks = leadingChunks;
        this.cacheKeys = new ExtractionCacheKeys(jdbcTemplate);
        this.extractorIdentity = extractorIdentity;
        this.detectedFormats = detectedFormats;
        this.clusterGeneration = clusterGeneration;
        this.synthesisDocs = synthesisDocs;
        this.clusterFaults = clusterFaults;
        this.topicNames = topicNames;
        this.topicOverviews = topicOverviews;
        this.topicOverviewSynthesis = topicOverviewSynthesis;
        // Built from the JdbcTemplate rather than injected (ADR-041 holds: only a picture's own reader
        // touches extraction_cache for it). A Spring-managed bean would force every invocation test that
        // already @Imports this class to name it too.
        this.documentPictures = new DocumentPictures(jdbcTemplate);
        this.treeLedger = new TreeLedger(jdbcTemplate);
        this.ledger = ledger;
        this.profileStore = profileStore;
        this.modelPull = modelPull;
        this.plugins = plugins;
        this.recordInputs = recordInputs;
        this.root = root;
        this.workingDirectory = workingDirectory;
    }

    /** The generation model's name for a closing line, or {@code null} where none is named (ADR-114). */
    private String generationModelOrNone() {
        try {
            return generationModel.name();
        } catch (NoGenerationModelNamedException nothingNamed) {
            return null;
        }
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        Path canonicalRoot = Walk.canonicalRoot(root);
        Optional<WalkId> walk = ledger.walks().finishedWalkFor(canonicalRoot);
        if (walk.isEmpty()) {
            LOG.info("the generation step is gated: no finished walk is recorded for {}. Nothing was"
                    + " generated.", canonicalRoot);
            ShutGates.in(chunkContext).record(StepNames.GENERATION);
            return RepeatStatus.FINISHED;
        }

        org.springframework.batch.infrastructure.item.ExecutionContext job =
                chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
        // The invocation goes on once more from embedding scoring, so this job writes nothing (ADR-461 section 3.5).
        if (ComputedValues.goesOnOnceMore(job)) {
            LOG.info("the generation step does nothing in this job: the invocation goes on once more from embedding"
                    + " scoring under the relevance cut-off computed");
            return RepeatStatus.FINISHED;
        }
        InvocationRuns invocationRuns = new InvocationRuns(job);
        // Never stageRuns.arrangement() itself, which would mint an arrangement behind the arrangement
        // step's own gate (ADR-154, Context §3) -- only the arrangement this invocation already
        // arrived at, if it arrived at one, is asked about.
        Optional<RunId> approved =
                arrangementGate.approvedArrangement(invocationRuns.runOf(StageModules.ARRANGEMENT.stage()));
        if (approved.isEmpty()) {
            LOG.info("the generation step is gated: no arrangement of this corpus has been approved --"
                    + " arrangementApproved is unset, or names an arrangement this invocation did not"
                    + " arrive at, or no arrangement was made to approve automatically. Nothing was generated.");
            // An approval the operator wrote naming another arrangement stops the invocation here, offering this one's
            // name or auto (ADR-461 section 6); one not computed for want of a relevance floor stopped it earlier.
            Optional<RunId> arrived = invocationRuns.runOf(StageModules.ARRANGEMENT.stage());
            Optional<String> approval = arrangementGate.approval();
            ShutGates.in(chunkContext).record(StepNames.GENERATION, "arrangementApproved",
                    arrived.isPresent() && approval.isPresent()
                            ? NextAction.approvalNamesAnother(approval.get(), ArrangementGate.shortNameOf(arrived.get()),
                                    generationModelOrNone())
                            : null);
            return RepeatStatus.FINISHED;
        }
        RunId arrangement = approved.get();
        // The byte-level-reduction run this invocation arrived at (ADR-154), which the picture lookup
        // reads a survivor's detected format under (ADR-150 §4). Resolved here, before any work is
        // recorded, so a missing upstream run stops the step before it can be marked finished.
        RunId byteLevelReductionRun = stageRuns.upstream(StageModules.BYTE_LEVEL_REDUCTION);

        // The generation model's name is read once, here, and every question is sent under it (ADR-202
        // section 2). Before the run is resolved, so a refusal mints no run and reads no digest.
        String modelName = generationModel.name();
        Optional<String> refusal = modelPull.refusalOf("Stage 6b (generation)", modelName);
        if (refusal.isPresent()) {
            stopOnAGenerationModelNotServedHere(contribution, chunkContext, modelName, refusal.get());
            return RepeatStatus.FINISHED;
        }

        RunId generation = stageRuns.generation();

        // Nothing is discarded (ADR-157 §5): stage 6b never discards its own rows, since a synthesis
        // doc is the most expensive call this system makes.
        return TaskletSteps.once(
                ledger,
                generation,
                StepNames.GENERATION,
                () -> {
                    LOG.info("the generation step was already recorded under run {}", generation.value());
                    // The tree is drawn again from the rows as they stand, and no question is put (ADR-274 §6).
                    // A recorded step has no cluster this invocation found unsendable: such a step never finishes.
                    RunId scoring = scoringRunBehind(arrangement);
                    List<ArrangedTopic> topics = readTopics(arrangement);
                    // The step is recorded finished, so every fault standing is a repeated fault (ADR-319 §2), and
                    // the pages say their groups stand (ADR-319 §5.1).
                    drawTree(
                            chunkContext, generation, walk.get(), byteLevelReductionRun, canonicalRoot,
                            arrangement, scoring, topics, placesOf(topics), Map.of(), true);
                    invocationRuns.recordClustersStanding(clusterFaults.countForRun(generation));
                    handOver(invocationRuns, true, generation, arrangement, topics, Map.of(), Set.of(), true);
                },
                () -> {},
                () -> {
                    RunId scoring = scoringRunBehind(arrangement);
                    List<ArrangedTopic> topics = readTopics(arrangement);
                    Map<TopicKey, Integer> places = placesOf(topics);
                    int contextWindow = generationContextWindow.size();
                    // A running counter: how many members a cluster has is known only as it is reached.
                    StageProgress documentsOpened =
                            StageProgress.running("Stage 6b (generation, cluster documents opened)");

                    // The clusters of one topic are read when the walk comes to the first of them, and
                    // its members when it first asks for an exemplar of a cluster of it that is not written
                    // (ADR-223 section 5, ADR-409 section 9); each is let go when the walk comes to the next topic.
                    Iterable<RecordedCluster> walkedClusters = () -> IntStream.range(0, topics.size())
                            .boxed()
                            .flatMap(topic -> TimedStatement.of(
                                    STAGE, "reading", "read",
                                    "the recorded clusters of topic " + (topic + 1) + " of " + topics.size(),
                                    () -> clusters.ofTopic(arrangement, topics.get(topic).topic()))
                                    .stream())
                            .iterator();
                    TopicKey[] heldFor = new TopicKey[1];
                    Map<ClusterSlot, List<DocumentCluster>> held = new HashMap<>();

                    RepeatedFaults repeatedFaults = new RepeatedFaults(clusterFaults, generation);
                    GenerationProgress progress = progressLines(documentsOpened, repeatedFaults, false);
                    ClusterExemplars exemplarsOf = recorded -> {
                                // The fault standing against the cluster is read before its question is put (ADR-319 §4).
                                repeatedFaults.asking(recorded);
                                TopicKey topic = recorded.cluster().topic();
                                if (!topic.equals(heldFor[0])) {
                                    held.clear();
                                    TimedStatement.of(
                                                    STAGE, "reading", "read",
                                                    "the members of " + whichTopic(places, topic, topics.size()),
                                                    () -> documentClusters.membersOf(scoring, embeddingKey(topic)))
                                            .forEach(member -> held.computeIfAbsent(
                                                            new ClusterSlot(
                                                                    topic, member.subtopic(), member.clusterOrdinal()),
                                                            slot -> new ArrayList<>())
                                                    .add(member));
                                    heldFor[0] = topic;
                                }
                                // Each member's score is read by its key as the member is reached (ADR-223 section 5).
                                // The question names the topic by the name recorded for it, never by its seed (ADR-409 section 6).
                                String topicName = topicNames
                                        .ofTopic(arrangement, topic)
                                        .map(GivenName::name)
                                        .orElseThrow(() -> new IllegalStateException("no name is recorded for topic "
                                                + topic.shown() + " under arrangement " + arrangement.value()));
                                return new ClusterMaterial(topicName, ClusterExemplars.gathered(
                                        held.getOrDefault(ClusterSlot.of(recorded), List.of()).stream()
                                                .map(DocumentCluster::occurrenceId)
                                                .toList(),
                                        member -> Optional.ofNullable(
                                                relevanceScoring.scoresFor(scoring, List.of(member)).get(member)),
                                        this::openingChunkOf,
                                        progress));
                            };
                    int documentsBefore = synthesisDocs.countForRun(generation);
                    GenerationOutcome outcome = clusterGeneration.write(
                            generation,
                            clusters.countForRun(arrangement),
                            walkedClusters,
                            exemplarsOf,
                            modelName,
                            contextWindow,
                            stageRuns.deliverableLanguage(),
                            progress);
                    boolean askedOnceMore = false;
                    if (outcome instanceof GenerationOutcome.LeftUnfinished first
                            && repeatedFaults.asksOnceMore(first)) {
                        // ADR-479 §1, §2: the same invocation asks, once more, each cluster it turned down on a first fault.
                        List<RepeatedFaults.FirstFault> asked = repeatedFaults.beginsTheSecondWalk();
                        LOG.info(
                                "the generation step asks {} cluster(s) once more, each turned down once by this"
                                        + " invocation: {}",
                                asked.size(),
                                RepeatedFaults.describeAsked(asked));
                        Set<ClusterSlot> askedSlots = asked.stream()
                                .map(each -> ClusterSlot.of(each.cluster()))
                                .collect(Collectors.toSet());
                        Set<TopicKey> askedTopics = askedSlots.stream()
                                .map(ClusterSlot::topic)
                                .collect(Collectors.toSet());
                        Iterable<RecordedCluster> walkedAgain = () -> topics.stream()
                                .filter(topic -> askedTopics.contains(topic.topic()))
                                .flatMap(topic -> TimedStatement.of(
                                        STAGE, "reading", "read",
                                        "the recorded clusters of topic " + whichTopic(places, topic.topic(), topics.size()),
                                        () -> clusters.ofTopic(arrangement, topic.topic()))
                                        .stream()
                                        .filter(recorded -> askedSlots.contains(ClusterSlot.of(recorded))))
                                .iterator();
                        outcome = clusterGeneration.write(
                                generation,
                                asked.size(),
                                walkedAgain,
                                exemplarsOf,
                                modelName,
                                contextWindow,
                                stageRuns.deliverableLanguage(),
                                progressLines(documentsOpened, repeatedFaults, true));
                        askedOnceMore = true;
                    }

                    // The step acts on the outcome (ADR-190): the walk, the stop and the completion
                    // rule (ADR-111, ADR-116) are ClusterGeneration's, bar the case ADR-319 §2 gives this step.
                    if (outcome instanceof GenerationOutcome.Stopped stopped) {
                        stopTheStep(contribution, chunkContext, stopped.turnedDownInARow(), generation);
                        drawTree(
                                chunkContext, generation, walk.get(), byteLevelReductionRun, canonicalRoot,
                                arrangement, scoring, topics, places, outcome.unsendable(),false);
                        handOver(invocationRuns, false, generation, arrangement, topics, outcome.unsendable(),
                                repeatedFaults.repeatedSlots(), false);
                        return false;
                    }
                    if (outcome instanceof GenerationOutcome.LeftUnfinished unfinished
                            && repeatedFaults.onlyRepeatedFaultsAreLeft(unfinished)) {
                        // Nothing unsendable, and every fault standing a repeated fault: the step is recorded finished
                        // by the caller, and the groups stand without writing (ADR-319 §2).
                        askTheOverviews(
                                generation, arrangement, topics, outcome.unsendable(), true, modelName, contextWindow);
                        Optional<Path> drawn = drawTree(
                                chunkContext, generation, walk.get(), byteLevelReductionRun, canonicalRoot,
                                arrangement, scoring, topics, places, outcome.unsendable(),true);
                        invocationRuns.recordClustersStanding(repeatedFaults.standing());
                        handOver(invocationRuns, true, generation, arrangement, topics, outcome.unsendable(),
                                repeatedFaults.repeatedSlots(), false);
                        LOG.info(
                                "The generation step finished under {}, over the arrangement approved as {}, with {}"
                                        + " cluster(s) standing without writing because their answers were turned"
                                        + " down the last two times they were asked: {}{}",
                                generation.value(),
                                ArrangementGate.shortNameOf(arrangement),
                                repeatedFaults.standing(),
                                repeatedFaults.describe() + overviewsCounted(generation),
                                drawn.map(tree -> " -- " + whereTheDeliverableIs(tree)).orElse(""));
                        return true;
                    }
                    if (outcome instanceof GenerationOutcome.LeftUnfinished unfinished) {
                        // The standing count, not this invocation's -- a repair invocation that turned
                        // nothing down itself still meets an earlier one's reason, and reporting its own
                        // two zeroes would say nothing went wrong and then refuse to finish.
                        LOG.warn(
                                "the generation step left {} cluster(s) unwritten and {} cluster(s)"
                                        + " standing with a fault ({} of them this invocation) under run"
                                        + " {}, so it is not recorded as finished and the next invocation"
                                        + " will attempt what is missing again",
                                unfinished.unsendable().size(),
                                unfinished.standingFaults(),
                                unfinished.faultedThisInvocation(),
                                generation.value());
                        askTheOverviews(
                                generation, arrangement, topics, outcome.unsendable(), false, modelName, contextWindow);
                        drawTree(
                                chunkContext, generation, walk.get(), byteLevelReductionRun, canonicalRoot,
                                arrangement, scoring, topics, places, outcome.unsendable(),false);
                        handOver(invocationRuns, false, generation, arrangement, topics, outcome.unsendable(),
                                repeatedFaults.repeatedSlots(), false);
                        return false;
                    }

                    GenerationOutcome.Finished finished = (GenerationOutcome.Finished) outcome;
                    askTheOverviews(
                            generation, arrangement, topics, outcome.unsendable(), true, modelName, contextWindow);
                    Optional<Path> drawn = drawTree(
                            chunkContext, generation, walk.get(), byteLevelReductionRun, canonicalRoot,
                            arrangement, scoring, topics, places, outcome.unsendable(),true);
                    handOver(invocationRuns, true, generation, arrangement, topics, outcome.unsendable(),
                            repeatedFaults.repeatedSlots(), false);
                    if (drawn.isEmpty()) {
                        // The work is done and recorded; the next invocation draws the tree again (ADR-276 §3).
                        return true;
                    }
                    Path tree = drawn.get();
                    // Both walks' writing is counted, beside what an earlier invocation recorded (ADR-479 §3).
                    int writtenByThisInvocation = askedOnceMore
                            ? synthesisDocs.countForRun(generation) - documentsBefore
                            : finished.written();
                    int alreadyWritten = askedOnceMore ? documentsBefore : finished.alreadyWritten();
                    LOG.info(
                            "The generation step finished under {}, over the arrangement approved as {}:"
                                    + " {} synthesis doc(s) written under model {} in a window of {}, {}"
                                    + " already recorded by an earlier invocation of this run and left as"
                                    + " they were{} -- {}",
                            generation.value(),
                            ArrangementGate.shortNameOf(arrangement),
                            writtenByThisInvocation,
                            modelName,
                            contextWindow,
                            alreadyWritten,
                            overviewsCounted(generation),
                            whereTheDeliverableIs(tree));
                    return true;
                });
    }

    /**
     * Hands the closing line whether the work is recorded finished and how many clusters are left unwritten for each
     * reason (ADR-479 §3, §4). Each cluster with no synthesis doc is counted once: under the finding that nothing could
     * be sent for it, else under the fault standing against it; where the step was found finished earlier, every one is a
     * repeated fault.
     */
    private void handOver(
            InvocationRuns invocationRuns,
            boolean workFinished,
            RunId generation,
            RunId arrangement,
            List<ArrangedTopic> topics,
            Map<ClusterSlot, Unwritten> unsendable,
            Set<ClusterSlot> repeated,
            boolean everyOneIsRepeated) {
        int twice = 0;
        int once = 0;
        int tooLong = 0;
        int nothingRead = 0;
        for (ArrangedTopic arranged : topics) {
            for (RecordedCluster recorded : clusters.ofTopic(arrangement, arranged.topic())) {
                ClusterSlot slot = ClusterSlot.of(recorded);
                if (synthesisDocs.isWritten(generation, slot)) {
                    continue;
                }
                if (everyOneIsRepeated) {
                    twice++;
                } else if (unsendable.containsKey(slot)) {
                    if (unsendable.get(slot) == Unwritten.NOTHING_FITS_THE_WINDOW) {
                        tooLong++;
                    } else {
                        nothingRead++;
                    }
                } else {
                    Optional<ClusterFault> standing = clusterFaults.forCluster(generation, slot);
                    if (standing.isEmpty()) {
                        continue;
                    }
                    if (standing.get().kind() == ClusterFaultKind.PROMPT_EVALUATION_CEILING) {
                        tooLong++;
                    } else if (repeated.contains(slot)) {
                        twice++;
                    } else {
                        once++;
                    }
                }
            }
        }
        invocationRuns.recordWhatIsLeftUnwritten(
                workFinished, new NextAction.UnwrittenReasons(twice, once, tooLong, nothingRead));
    }

    /** What 6b's closing lines say of the overviews recorded under {@code generation} (ADR-416 section 7). */
    private String overviewsCounted(RunId generation) {
        TopicOverviews.Counted counted = topicOverviews.countedUnder(generation);
        return "; " + counted.written() + " topic overview(s) written and " + counted.turnedDown() + " turned down";
    }

    /**
     * Asks each topic's overview, after the walk over the clusters, topic by topic in the topics' order, and records
     * each as it is answered (ADR-402 section 6, ADR-409 section 9).
     *
     * <p>A topic is asked once each of its clusters is settled: it has a synthesis doc, nothing could be sent for it,
     * or it carries a standing fault and {@code theStepFinishes}, which is where the walk leaves the step to be
     * recorded finished under ADR-319 §2. A topic with a row in either of the overview tables is not asked again, and
     * one with no written cluster has nothing to read, so no call is made for it. The numbers a question sends are the
     * clusters' places among the topic's clusters in the order the arrangement lists them.
     */
    private void askTheOverviews(
            RunId generation,
            RunId arrangement,
            List<ArrangedTopic> topics,
            Map<ClusterSlot, Unwritten> unsendable,
            boolean theStepFinishes,
            String modelName,
            int contextWindow) {
        DeliverableLanguage language = stageRuns.deliverableLanguage();
        for (ArrangedTopic arranged : topics) {
            TopicKey topic = arranged.topic();
            if (topicOverviews.isSettled(generation, topic)) {
                continue;
            }
            List<RecordedCluster> inOrder = clusters.ofTopic(arrangement, topic);
            List<ClusterSlot> slots = inOrder.stream().map(ClusterSlot::of).toList();
            List<OverviewSource> written = new ArrayList<>();
            boolean everyClusterIsSettled = true;
            for (int at = 0; at < inOrder.size(); at++) {
                ClusterSlot slot = slots.get(at);
                Optional<SynthesisDoc> doc = synthesisDocs.forCluster(generation, slot);
                if (doc.isPresent()) {
                    written.add(new OverviewSource(at + 1, doc.get().title(), doc.get().prose()));
                } else if (!isSettled(generation, slot, unsendable, theStepFinishes)) {
                    everyClusterIsSettled = false;
                }
            }
            if (!everyClusterIsSettled || written.isEmpty()) {
                continue;
            }
            String topicName = topicNames
                    .ofTopic(arrangement, topic)
                    .map(GivenName::name)
                    .orElseThrow(() -> new IllegalStateException("no name is recorded for topic "
                            + topic.shown() + " under arrangement " + arrangement.value()));
            TopicOverviewOutcome outcome = topicOverviewSynthesis.overviewFor(
                    new OverviewCall(topicName, written), modelName, contextWindow, language);
            if (outcome instanceof TopicOverviewOutcome.Written overview) {
                topicOverviews.recordWritten(generation, topic, overview, slots);
            } else if (outcome instanceof TopicOverviewOutcome.TurnedDown turnedDown) {
                topicOverviews.recordTurnedDown(generation, topic, turnedDown);
            }
        }
    }

    /**
     * The four lines the walk's progress earns, each about one cluster, written under this class's own
     * logger so that what the operator reads is unchanged by where the walk lives (ADR-093, ADR-190). It also
     * opens the counter of the given label when the walk announces its total, and ticks it
     * once at the end of each cluster's path (ADR-192 section 5). The first walk's label is
     * {@code Stage 6b (generation, clusters)}, generation's main counter; the second walk (ADR-479) counts on
     * {@code Stage 6b (generation, clusters asked once more)}, so the main counter is not reopened (ADR-481). And it writes the two lines of the walk's
     * one read, the standing faults, as {@code synthesis} reports them (ADR-193 section 7, ADR-204 section 3):
     * timed, and not reached where the walk stops on five answers turned down in a row.
     */
    private static GenerationProgress progressLines(
            StageProgress documentsOpened, RepeatedFaults repeatedFaults, boolean secondWalk) {
        ReportedStatements reads = ReportedStatements.saying()
                .timed(SynthesisStatement.STANDING_FAULTS, STAGE, "the standing faults")
                .build();
        return new GenerationProgress() {
            private StageProgress gone;

            @Override
            public void statementStarting(SynthesisStatement statement, OptionalLong rowsUpTo) {
                reads.statementStarting(statement, rowsUpTo);
            }

            @Override
            public void stepsTaken(SynthesisStatement statement, long steps) {
                reads.stepsTaken(statement, steps);
            }

            @Override
            public void statementEnded(SynthesisStatement statement) {
                reads.statementEnded(statement);
            }

            @Override
            public void toGoThrough(long clusters) {
                gone = secondWalk
                        ? StageProgress.over("Stage 6b (generation, clusters asked once more)", clusters)
                        : StageProgress.over("Stage 6b (generation, clusters)", clusters);
            }

            @Override
            public void clusterGoneThrough() {
                gone.itemDone();
            }

            @Override
            public void nothingChunkedFrom(OccurrenceId occurrence) {
                LOG.warn(
                        "occurrence {} is in a cluster being written over but nothing was ever chunked from"
                                + " it, so it is not among the documents this call was written from",
                        occurrence.value());
            }

            @Override
            public void occurrenceOpened() {
                documentsOpened.itemDone();
            }

            @Override
            public void noSendableDocument(RecordedCluster cluster) {
                LOG.warn(
                        "cluster {} of topic {} has no document this run can send --"
                                + " nothing it holds was ever chunked, or none of it could be"
                                + " read -- so no synthesis doc was written for it",
                        cluster.cluster().ordinal(),
                        cluster.cluster().topicOrder());
            }

            @Override
            public void nothingFitsTheWindow(RecordedCluster cluster, int documents, int contextWindow) {
                LOG.warn(
                        "cluster {} of topic {} has {} document(s) this run could open but"
                                + " a reading window of {} leaves room for none of them -- so"
                                + " no call was made and no synthesis doc was written for it",
                        cluster.cluster().ordinal(),
                        cluster.cluster().topicOrder(),
                        documents,
                        contextWindow);
            }

            @Override
            public void noDocumentCountedInsideTheRoom(RecordedCluster cluster, ClusterFault fault) {
                LOG.warn(
                        "cluster {} of topic {} has no document the serving engine"
                                + " counts inside the room for a question -- no answer was"
                                + " asked for -- {}: {}",
                        cluster.cluster().ordinal(),
                        cluster.cluster().topicOrder(),
                        fault.kind(),
                        fault.detail());
            }

            @Override
            public void answerTurnedDown(RecordedCluster cluster, ClusterFault fault) {
                repeatedFaults.turnedDown(cluster, fault);
                LOG.warn(
                        "cluster {} of topic {} had its answer turned down -- {}: {} --"
                                + " so no synthesis doc was written for it",
                        cluster.cluster().ordinal(),
                        cluster.cluster().topicOrder(),
                        fault.kind(),
                        fault.detail());
            }
        };
    }

    /** One row a topic, kept for the tree as well as for the walk (ADR-223 section 5, ADR-409 section 13). */
    private List<ArrangedTopic> readTopics(RunId arrangement) {
        List<ArrangedTopic> arranged = TimedStatement.of(
                STAGE, "reading", "read", "the topics of the arrangement",
                () -> clusters.topicsOf(arrangement));
        Optional<List<String>> listed = stageRuns.listedTopics();
        if (listed.isEmpty()) {
            return arranged;
        }
        // A listed topic no document is placed under has no cluster, and is drawn at its place all the same
        // (ADR-435 section 8); a listed topic's place is its place in the list.
        List<ArrangedTopic> withEveryListed = new ArrayList<>(arranged);
        List<String> names = listed.get();
        for (int place = 1; place <= names.size(); place++) {
            TopicKey key = new TopicKey(
                    TopicsValue.identityOf(names.get(place - 1)),
                    io.algernon.vespera.engine.embedding.TopicKey.LISTED_CHUNK_INDEX);
            if (arranged.stream().noneMatch(topic -> topic.topic().equals(key))) {
                withEveryListed.add(new ArrangedTopic(key, place, 0, 0));
            }
        }
        withEveryListed.sort(java.util.Comparator.comparingInt(ArrangedTopic::topicOrder));
        return withEveryListed;
    }

    /**
     * Each topic's place, counted from one, which every line of a read of one topic names and the tree's reads
     * name again (ADR-223 section 8).
     */
    private static Map<TopicKey, Integer> placesOf(List<ArrangedTopic> topics) {
        Map<TopicKey, Integer> places = new HashMap<>();
        for (ArrangedTopic topic : topics) {
            places.put(topic.topic(), places.size() + 1);
        }
        return places;
    }

    /** The key of a topic as {@code embedding} holds it, for the one read that asks it for a topic's members. */
    private static io.algernon.vespera.engine.embedding.TopicKey embeddingKey(TopicKey topic) {
        return new io.algernon.vespera.engine.embedding.TopicKey(
                new io.algernon.vespera.engine.embedding.SeedPassage(topic.seedPath(), topic.chunkIndex()));
    }

    /** The key of a topic as {@code synthesis} holds it, from the key {@code embedding} recorded it under. */
    private static TopicKey synthesisKey(io.algernon.vespera.engine.embedding.TopicKey topic) {
        return new TopicKey(topic.firstPassage().seedPath(), topic.firstPassage().chunkIndex());
    }

    /**
     * Draws the tree, hands the closing line how many documents' copies do not stand in it, and has the index
     * opened once it is in place (ADR-274 §6, §7). Every invocation that reaches the tree does this, the step
     * already recorded finished included, and none puts a question to the model.
     *
     * <p>Where the deliverable root refuses the drawing (ADR-276 §3) it writes that one line at error level, draws
     * nothing, opens no index, hands the closing line no count and answers none. It fails the step and throws
     * nothing, for {@link #stopTheStep}'s reason, so every row recorded stands.
     *
     * <p>Besides the refusal, which names the deliverable root as ADR-276 §3 writes it, what it writes is counts: no
     * document's path, file name or text, and no exception's message (ADR-274 §8).
     */
    private Optional<Path> drawTree(
            ChunkContext chunkContext,
            RunId generation,
            WalkId walkId,
            RunId byteLevelReductionRun,
            Path canonicalRoot,
            RunId arrangement,
            RunId scoring,
            List<ArrangedTopic> arranged,
            Map<TopicKey, Integer> places,
            Map<ClusterSlot, Unwritten> foundThisRun,
            boolean writingFinished) {
        Optional<String> refusal = deliverableRoot.refusalAtTheDrawing(workingDirectory, generation.value());
        if (refusal.isPresent()) {
            recordedClosingLines.record(chunkContext.getStepContext().getStepExecution(), refusal.get());
            chunkContext.getStepContext().getStepExecution().setStatus(BatchStatus.FAILED);
            return Optional.empty();
        }
        CopyCounts copies = new CopyCounts();
        Path tree = writeDeliverable(
                copies, generation, walkId, byteLevelReductionRun, canonicalRoot, arrangement, scoring, arranged,
                places, foundThisRun, writingFinished);
        // The tree's ledger, written once the tree is, on every path that draws it (ADR-429 section 2); a failure
        // to write it fails the drawing, as a tree that cannot be written does.
        treeLedger.writeInto(tree, generation);
        LOG.info(
                "Stage 6b (generation, copies): {} copied, {} already standing, {} changed since they were"
                        + " read, {} gone, {} with no room left on the drive, {} not copied for another reason;"
                        + " {} bytes copied",
                copies.copied, copies.alreadyStanding, copies.changed, copies.gone, copies.noRoom, copies.other,
                copies.bytes);
        new InvocationRuns(chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext())
                .recordDocumentsNotCopied(copies.notStanding());
        new InvocationRuns(chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext())
                .recordLeftBehind(
                        copies.documentsFolderLeftBehind,
                        Math.toIntExact(copies.foldersLeftBehind),
                        Math.toIntExact(copies.filesLeftBehind));
        InvocationRuns handedOver = new InvocationRuns(
                chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext());
        handedOver.recordRenderingsNotDrawn(copies.renderingsNotDrawn);
        if (copies.codeFiles > 0) {
            handedOver.recordCodeFilesNotCopied(copies.codeFilesNotStanding());
        }
        return Optional.of(tree);
    }

    /** What became of each survivor's copy, as the tree's writer told it, and how many bytes were copied (ADR-274 §2.5). */
    private static final class CopyCounts {
        long copied;
        long alreadyStanding;
        long changed;
        long gone;
        long noRoom;
        long other;
        long bytes;
        boolean documentsFolderLeftBehind;
        long foldersLeftBehind;
        long filesLeftBehind;
        long codeFiles;
        long codeCopied;
        long codeAlreadyStanding;
        long codeChanged;
        long codeGone;
        long codeNoRoom;
        long codeOther;
        long codeBytes;

        /** The plugins whose drawing failed, in the order the drawing told them (ADR-333 §11). */
        final List<NextAction.RenderingNotDrawn> renderingsNotDrawn = new ArrayList<>();

        /** The files of code whose copy does not stand: every outcome but a copy made or kept (ADR-296 §6.1). */
        int codeFilesNotStanding() {
            return Math.toIntExact(codeChanged + codeGone + codeNoRoom + codeOther);
        }

        /** The files of code told so far, whatever became of them. */
        long codeFilesTold() {
            return codeCopied + codeAlreadyStanding + codeChanged + codeGone + codeNoRoom + codeOther;
        }

        /** The survivors whose copy does not stand: every outcome but a copy made or kept. */
        int notStanding() {
            return Math.toIntExact(changed + gone + noRoom + other);
        }
    }

    /** The counters of the tree, told by {@code deliverable} what each loop's total is (ADR-192 section 5). */
    private static DeliverableProgress treeProgress(CopyCounts counts) {
        return new DeliverableProgress() {
            private StageProgress toCopy = StageProgress.over("Stage 6b (generation, survivors copied)", 0);
            private StageProgress pictures;
            private StageProgress topics;
            private StageProgress files;
            private StageProgress entries;
            private StageProgress manifest;
            private StageProgress codeCopied;

            @Override
            public void toListPictures(long survivors) {
                pictures = StageProgress.over("Stage 6b (generation, pictures listed)", survivors);
            }

            @Override
            public void picturesListed() {
                pictures.itemDone();
            }

            @Override
            public void toCopySurvivors(long survivors, long bytes, long usableBytes) {
                LOG.info(
                        "Stage 6b (generation, copies): about to copy {} document(s) holding {} bytes; the drive has"
                                + " {} bytes free",
                        survivors,
                        bytes,
                        usableBytes);
                toCopy = StageProgress.over("Stage 6b (generation, survivors copied)", survivors);
            }

            @Override
            public void survivorCopied(long bytes) {
                counts.copied++;
                counts.bytes += bytes;
                toCopy.itemDone();
            }

            @Override
            public void survivorAlreadyCopied() {
                counts.alreadyStanding++;
                toCopy.itemDone();
            }

            @Override
            public void survivorChanged() {
                counts.changed++;
                toCopy.itemDone();
            }

            @Override
            public void survivorGone() {
                counts.gone++;
                toCopy.itemDone();
            }

            @Override
            public void survivorWithNoRoom() {
                counts.noRoom++;
                toCopy.itemDone();
            }

            @Override
            public void survivorNotCopied() {
                counts.other++;
                toCopy.itemDone();
            }

            @Override
            public void toCopyCodeFiles(long sets, long files, long bytes, long usableBytes) {
                counts.codeFiles = files;
                LOG.info(
                        "Stage 6b (generation, code copies): about to copy {} code set(s), {} file(s) holding {} bytes"
                                + " recorded when the archive was walked; the drive has {} bytes free",
                        sets,
                        files,
                        bytes,
                        usableBytes);
                codeCopied = StageProgress.over("Stage 6b (generation, code copied)", files);
            }

            @Override
            public void codeFileCopied(long bytes) {
                counts.codeCopied++;
                counts.codeBytes += bytes;
                codeFileTold();
            }

            @Override
            public void codeFileAlreadyCopied() {
                counts.codeAlreadyStanding++;
                codeFileTold();
            }

            @Override
            public void codeFileChanged() {
                counts.codeChanged++;
                codeFileTold();
            }

            @Override
            public void codeFileGone() {
                counts.codeGone++;
                codeFileTold();
            }

            @Override
            public void codeFileWithNoRoom() {
                counts.codeNoRoom++;
                codeFileTold();
            }

            @Override
            public void codeFileNotCopied() {
                counts.codeOther++;
                codeFileTold();
            }

            /** Moves the counter on, and once the last file is told says how the copies came to be (ADR-296 §7). */
            private void codeFileTold() {
                codeCopied.itemDone();
                if (counts.codeFilesTold() == counts.codeFiles) {
                    LOG.info(
                            "Stage 6b (generation, code copies): {} copied, {} already standing, {} changed since the"
                                    + " archive was walked, {} gone, {} with no room left on the drive, {} not copied"
                                    + " for another reason; {} bytes copied",
                            counts.codeCopied,
                            counts.codeAlreadyStanding,
                            counts.codeChanged,
                            counts.codeGone,
                            counts.codeNoRoom,
                            counts.codeOther,
                            counts.codeBytes);
                }
            }

            @Override
            public void codeSetFolderChanged(String earlier, String now) {
                // Two folders of the tree's code/, the tree's own names and no path of the archive (ADR-377 §9).
                LOG.info(
                        "A code set's folder in code/ is now {}, no longer {}, which is left as it is.", now, earlier);
            }

            @Override
            public void pluginDrawingFailed(String plugin, String exceptionType) {
                counts.renderingsNotDrawn.add(new NextAction.RenderingNotDrawn(plugin, exceptionType));
                LOG.warn(
                        "Stage 6b (generation, plugins): the {} rendering could not be drawn ({}); the tree and the"
                                + " other renderings are drawn, and a publish to it is refused until a drawing finishes",
                        plugin,
                        exceptionType);
            }

            @Override
            public void copiesAtALongPath(long copies) {
                if (copies > 0) {
                    LOG.warn(
                            "Stage 6b (generation, copies): copies standing at a path longer than 259 characters,"
                                    + " which some programs on Windows cannot open: {}; name a shorter deliverable"
                                    + " root in vespera.deliverable-root",
                            copies);
                }
            }

            @Override
            public void leftBehind(boolean documentsFolder, long otherFolders) {
                counts.documentsFolderLeftBehind = documentsFolder;
                counts.foldersLeftBehind = otherFolders;
            }

            @Override
            public void filesLeftBehind(long files) {
                counts.filesLeftBehind = files;
            }

            @Override
            public void toWriteTopics(long total) {
                topics = StageProgress.over("Stage 6b (generation, topics written)", total);
            }

            @Override
            public void topicWritten() {
                topics.itemDone();
            }

            @Override
            public void toDrawClusters(long total) {
                files = StageProgress.over("Stage 6b (generation, cluster files written)", total);
            }

            @Override
            public void clusterDrawn() {
                files.itemDone();
            }

            @Override
            public void toWriteMembershipEntries(long total) {
                entries = StageProgress.over("Stage 6b (generation, membership entries)", total);
            }

            @Override
            public void membershipEntryWritten() {
                entries.itemDone();
            }

            @Override
            public void toWriteManifestRows(long total) {
                manifest = StageProgress.over("Stage 6b (generation, manifest rows)", total);
            }

            @Override
            public void manifestRowWritten() {
                manifest.itemDone();
            }
        };
    }

    /**
     * What the closing line says of where the drawing landed (ADR-434 §9): the tree, or, where {@code outputs} does not
     * name {@code tree}, the deliverable with no HTML tree drawn.
     */
    private String whereTheDeliverableIs(Path tree) {
        boolean drawsTheTree;
        try {
            drawsTheTree = Outputs.read(profileStore.load().outputs().value()).drawsTheTree();
        } catch (RuntimeException unreadable) {
            drawsTheTree = true;
        }
        return drawsTheTree
                ? "the deliverable tree is at " + tree
                : "the deliverable is at " + tree + ", with no HTML tree drawn";
    }

    /**
     * Writes the tree the operator is handed, over the whole arrangement as it stands now — every
     * invocation that reached this point writes one, faulted and unsendable clusters included, because
     * the deliverable is the report (ADR-111, ADR-103, #186).
     *
     * <p>{@code deliverable} may not read {@code Profile}, a stage, or {@code ledger}'s own tables
     * (ADR-110, ADR-274 section 4), so everything {@link Deliverable#writeTo} asks for is gathered here as plain values, a
     * topic at a time (ADR-223 section 6): every key of the profile, read off its record, and, as
     * the tree comes to them, each topic's clusters and survivors, with a survivor's path, content hash
     * and score, and a cluster's writing and the reason it has none. {@link ArrangedSurvivors#reading} takes
     * them as functions so that this class adds no class of its own.
     *
     * <p>The content hash is the key {@code extraction} recorded for each survivor, the one its conversion
     * is cached under (ADR-151, ADR-206). Stage 1 hashes only within size-matched groups, so its own record
     * covers only some survivors, and stage 2's covers every one. It is read again each time a survivor is
     * listed, in the first pass, the topic's listing and the manifest, with the survivor's score and path,
     * each a page of survivors at a time (ADR-240). Each survivor's original is opened, read only, by {@code deliverable}
     * to copy it (ADR-274 section 2).
     */
    private Path writeDeliverable(
            CopyCounts copies,
            RunId generation,
            WalkId walkId,
            RunId byteLevelReductionRun,
            Path canonicalRoot,
            RunId arrangement,
            RunId scoring,
            List<ArrangedTopic> arranged,
            Map<TopicKey, Integer> places,
            Map<ClusterSlot, Unwritten> foundThisRun,
            boolean writingFinished) {
        Profile profile = profileStore.load();
        DeliverableProvenance provenance = new DeliverableProvenance(
                generation.value(), walkId.value(), canonicalRoot.toString(), profileValues(profile));
        RunId extractionRun = stageRuns.upstream(StageModules.EXTRACTION);
        long survivorCount = arranged.stream().mapToLong(ArrangedTopic::memberCount).sum();
        // Each topic's recorded name, read once: the tree's folders and the manifest's topic column name it.
        Map<TopicKey, String> topicNameOf = new HashMap<>();
        arranged.forEach(topic -> topicNameOf.put(
                topic.topic(),
                topicNames
                        .ofTopic(arrangement, topic.topic())
                        .map(GivenName::name)
                        .orElseThrow(() -> new IllegalStateException("no name is recorded for topic "
                                + topic.topic().shown() + " under arrangement " + arrangement.value()))));
        StageProgress listed = StageProgress.over("Stage 6b (generation, survivors listed)", survivorCount);
        // The tree reads every arranged occurrence twice, a page at a time, once for the furniture rule's first
        // pass and once for the manifest; each read is registered and told under its own statement, so neither
        // is told apart by which comes first (ADR-223 section 6, section 13).
        ReportedStatements reads = ReportedStatements.saying()
                .paged(
                        EmbeddingStatement.ARRANGED_OCCURRENCES_FOR_PICTURES,
                        STAGE,
                        "the arranged occurrences, for their pictures",
                        "Stage 6b (generation, reading the arranged occurrences, for their pictures)")
                .paged(
                        EmbeddingStatement.ARRANGED_OCCURRENCES_FOR_THE_MANIFEST,
                        STAGE,
                        "the arranged occurrences, for the manifest",
                        "Stage 6b (generation, reading the arranged occurrences, for the manifest)")
                .build();
        ArrangedSurvivors source = ArrangedSurvivors.reading(
                () -> arranged.stream()
                        .map(topic -> new ListedTopic(
                                topic.topic(),
                                topicNameOf.get(topic.topic()),
                                topic.topicOrder(),
                                topic.clusterCount()))
                        .toList(),
                () -> survivorCount,
                topic -> TimedStatement.of(
                        STAGE, "reading", "read",
                        "the recorded clusters of " + whichTopic(places, topic.topic(), arranged.size()),
                        () -> clusters.ofTopic(arrangement, topic.topic())),
                topic -> survivorsOf(
                        TimedStatement.of(
                                STAGE, "reading", "read",
                                "the members of " + whichTopic(places, topic.topic(), arranged.size()),
                                () -> documentClusters.membersOf(scoring, embeddingKey(topic.topic()))),
                        scoring,
                        extractionRun,
                        topicNameOf::get,
                        listed::itemDone),
                slot -> synthesisDocs.forCluster(generation, slot),
                slot -> Optional.of(Unwritten.of(
                        Optional.ofNullable(foundThisRun.get(slot)),
                        () -> clusterFaults.forCluster(generation, slot))),
                slots -> clusters.placesOf(arrangement, slots),
                topic -> subtopicsOf(arrangement, topic),
                topic -> overviewOf(generation, arrangement, topic, foundThisRun, writingFinished),
                (topic, page) -> eachPageOfSeeAlso(scoring, arranged, topic, page),
                page -> eachPageOfSurvivors(
                        EmbeddingStatement.ARRANGED_OCCURRENCES_FOR_PICTURES,
                        reads, survivorCount, scoring, extractionRun, topicNameOf, page),
                page -> eachPageOfSurvivors(
                        EmbeddingStatement.ARRANGED_OCCURRENCES_FOR_THE_MANIFEST,
                        reads, survivorCount, scoring, extractionRun, topicNameOf, page),
                writingFinished,
                stageRuns.deliverableLanguage());
        return Deliverable.writeTo(
                workingDirectory,
                deliverableRoot,
                provenance,
                source,
                codeSetsOf(byteLevelReductionRun),
                survivorPictures(byteLevelReductionRun),
                ClusterPageByteCeiling.of(profile.clusterPageByteCeiling()).forTheTree(),
                plugins.orderedStream().toList(),
                Outputs.read(profile.outputs().value()),
                // Absent where the context holds none, as in a slice no plugin reads records in: asked of then, it refuses.
                recordInputs.stream().findFirst().map(RecordInputsOf::forOneDrawing).orElse(null),
                treeProgress(copies));
    }

    /**
     * A topic's subtopics in their order, each with its recorded name (ADR-415 section 11): the subtopics its recorded
     * clusters lie in, named from {@code synthesis}'s table of names. A topic whose clusters lie in none has none.
     */
    private List<ListedSubtopic> subtopicsOf(RunId arrangement, ListedTopic topic) {
        Map<Integer, Integer> orderOf = new java.util.TreeMap<>();
        for (RecordedCluster recorded : clusters.ofTopic(arrangement, topic.topic())) {
            recorded.cluster().subtopic().ifPresent(
                    subtopic -> orderOf.putIfAbsent(subtopic, recorded.cluster().subtopicOrder()));
        }
        List<ListedSubtopic> subtopics = new ArrayList<>();
        orderOf.forEach((subtopic, order) -> subtopics.add(new ListedSubtopic(
                subtopic,
                topicNames
                        .ofSubtopic(arrangement, topic.topic(), subtopic)
                        .map(GivenName::name)
                        .orElseThrow(() -> new IllegalStateException("no name is recorded for subtopic " + subtopic
                                + " of topic " + topic.topic().shown() + " under arrangement " + arrangement.value())),
                order)));
        subtopics.sort(java.util.Comparator.comparingInt(ListedSubtopic::subtopicOrder));
        return List.copyOf(subtopics);
    }

    /**
     * A topic's overview under the generation run, written with how many clusters it was written over, or the reason it
     * has none (ADR-415 section 11, ADR-402 section 7): the fault recorded for it where there is one, otherwise that
     * nothing was written over any of its clusters where none has a synthesis doc and every cluster is settled (the
     * same test the overviews are asked under), otherwise that the step did not reach it.
     */
    private ListedOverview overviewOf(
            RunId generation,
            RunId arrangement,
            ListedTopic topic,
            Map<ClusterSlot, Unwritten> foundThisRun,
            boolean writingFinished) {
        if (topic.clusterCount() == 0) {
            return new ListedOverview.Unwritten(OverviewUnwritten.NO_DOCUMENT_PLACED);
        }
        Optional<TopicOverviews.RecordedOverview> written = topicOverviews.writtenFor(generation, topic.topic());
        if (written.isPresent()) {
            return new ListedOverview.Written(written.get().writing(), written.get().clustersSent());
        }
        Optional<ClusterFaultKind> fault = topicOverviews.faultOf(generation, topic.topic());
        if (fault.isPresent()) {
            return new ListedOverview.Unwritten(OverviewUnwritten.of(fault.get()));
        }
        List<ClusterSlot> slots = clusters.ofTopic(arrangement, topic.topic()).stream()
                .map(ClusterSlot::of)
                .toList();
        boolean someClusterWritten = slots.stream().anyMatch(slot -> synthesisDocs.isWritten(generation, slot));
        boolean everyClusterIsSettled =
                slots.stream().allMatch(slot -> isSettled(generation, slot, foundThisRun, writingFinished));
        return new ListedOverview.Unwritten(
                !someClusterWritten && everyClusterIsSettled
                        ? OverviewUnwritten.NOTHING_WRITTEN_OVER_ANY_CLUSTER
                        : OverviewUnwritten.NOT_REACHED);
    }

    /**
     * Whether a cluster with no synthesis doc is settled: nothing could be sent for it, or it carries a standing fault
     * and the step finishes, which is where the walk leaves the step to be recorded finished under ADR-319 section 2.
     * A cluster with a synthesis doc is read as settled by the caller, which asks for the docs apart.
     */
    private boolean isSettled(
            RunId generation, ClusterSlot slot, Map<ClusterSlot, Unwritten> unsendable, boolean theStepFinishes) {
        return unsendable.containsKey(slot)
                || (theStepFinishes && clusterFaults.forCluster(generation, slot).isPresent());
    }

    /**
     * The survivors placed under another topic that fit {@code topic}, handed to {@code page} by the topic each is placed
     * under, in topic order, and within one topic in occurrence order (ADR-415 section 5, section 11): a read of the
     * topic's {@code see_also} rows for each topic in topic order, a page at a time, each page filtered to the
     * survivors of the scoring run and named by its path.
     */
    private void eachPageOfSeeAlso(
            RunId scoring,
            List<ArrangedTopic> arranged,
            ListedTopic topic,
            Consumer<List<ListedSeeAlso>> page) {
        for (ArrangedTopic placedUnder : arranged) {
            if (placedUnder.topic().equals(topic.topic())) {
                continue;
            }
            placements.eachPageOfSeeAlso(
                    scoring, embeddingKey(topic.topic()), embeddingKey(placedUnder.topic()), rows -> {
                        List<OccurrenceId> occurrences =
                                rows.stream().map(Placements.SeeAlsoRow::occurrence).toList();
                        java.util.Set<OccurrenceId> surviving = ledger.verdicts().survivingAmong(scoring, occurrences);
                        Map<OccurrenceId, OccurrencePath> paths = ledger.occurrences().pathsOf(surviving);
                        List<ListedSeeAlso> lines = new ArrayList<>();
                        for (Placements.SeeAlsoRow row : rows) {
                            if (surviving.contains(row.occurrence())) {
                                lines.add(new ListedSeeAlso(
                                        paths.get(row.occurrence()),
                                        new ClusterSlot(placedUnder.topic(), row.subtopic(), row.clusterOrdinal())));
                            }
                        }
                        if (!lines.isEmpty()) {
                            page.accept(lines);
                        }
                    });
        }
    }

    /**
     * The code sets of the stage-1 run upstream of the generation run, read from {@code corpus} and handed on as
     * values of {@code deliverable}'s own, which may not name it: the sets when asked for them, and one set's members
     * a page at a time when it is reached (ADR-296 §8, ADR-220).
     */
    private ListedCodeSets codeSetsOf(RunId stageOneRun) {
        CodeSets reader = detectedFormats.codeSets();
        return ListedCodeSets.reading(
                () -> reader.setsOf(stageOneRun).stream()
                        .map(set -> new ListedCodeSet(set.folder(), set.defaultName(), set.lowestMember()))
                        .toList(),
                set -> {
                    List<ListedCodeFile> members = new ArrayList<>();
                    reader.eachPageOfMembers(ledger, stageOneRun, set.folder(), page -> page.forEach(member ->
                            members.add(new ListedCodeFile(
                                    member.occurrence(),
                                    member.path(),
                                    member.folder(),
                                    member.role(),
                                    member.generator(),
                                    member.recordedSizeBytes(),
                                    member.recordedLastModified()))));
                    return members;
                });
    }

    /** Every survivor of the arrangement a page at a time, the read reported under {@code statement}. */
    private void eachPageOfSurvivors(
            EmbeddingStatement statement,
            ReportedStatements reads,
            long survivorCount,
            RunId scoring,
            RunId extractionRun,
            Map<TopicKey, String> topicNameOf,
            Consumer<List<ListedSurvivor>> page) {
        long[] rowsRead = {0};
        reads.statementStarting(
                statement, survivorCount == 0 ? OptionalLong.empty() : OptionalLong.of(survivorCount));
        documentClusters.eachPage(scoring, members -> {
            page.accept(survivorsOf(members, scoring, extractionRun, topicNameOf::get, () -> {}));
            rowsRead[0] += members.size();
            reads.rowsRead(statement, rowsRead[0]);
        });
        reads.statementEnded(statement);
    }

    /** {@code topic <place> of <of>}, as the lines of a read of one topic name it (ADR-223 section 8). */
    private static String whichTopic(Map<TopicKey, Integer> places, TopicKey topic, int of) {
        return "topic " + places.get(topic) + " of " + of;
    }

    /**
     * Where {@link Deliverable} asks for a survivor's pictures (ADR-149 §9): the same chain {@link
     * #openingChunkOf} follows to reach a document's cached conversion, joined to {@link
     * DocumentPictures} instead of {@link LeadingChunks}.
     *
     * <p><b>{@link ListedSurvivor#contentHash()} itself, and no hash of the file.</b>
     * Both the manifest's column and this lookup are keyed on the hash {@code extraction} recorded for
     * the survivor (ADR-151, ADR-206), which the listing read for its page of survivors and hands over with
     * the survivor (ADR-241).
     *
     * <p>The pixels themselves are not cached: {@link #picturesFor}'s query and decode run on every
     * call, so a document's decoded pictures live only for the one call that decodes them, and ADR-149
     * §9's one-document bound on memory holds regardless of how many times a survivor is asked about.
     *
     * <p>A survivor whose recorded format {@link DocumentPicture#listedFor} says lists no pictures shows
     * none, and its cached conversion is not read (ADR-150 §4, ADR-226).
     * The format is read under the byte-level-reduction run this invocation arrived at (ADR-154), which
     * {@link #execute} resolves once, rather than re-derived from the current implementation version,
     * which would match nothing after that version changes.
     */
    private SurvivorPictures survivorPictures(RunId byteLevelReductionRun) {
        return survivor -> {
            boolean showsNoPictures = detectedFormats
                    .formatFor(survivor.occurrence(), byteLevelReductionRun)
                    .filter(format -> !DocumentPicture.listedFor(format))
                    .isPresent();
            if (showsNoPictures) {
                return List.of();
            }
            return picturesFor(survivor.contentHash());
        };
    }

    /**
     * A survivor's pictures with pixels, read out of {@code extraction}'s cache through the content
     * hash stage 2 recorded for it. The query and the decode run on every call; nothing here is
     * cached, so a document's pixels never outlive the call that produced them (ADR-149 §9).
     */
    private List<ListedPicture> picturesFor(String contentHash) {
        return documentPictures.forContentHash(contentHash, extractorIdentity).stream()
                .map(picture -> new ListedPicture(
                        picture.mediaType(),
                        picture.pixels(),
                        picture.inFurnitureLayer(),
                        picture.caption(),
                        picture.place().map(GenerationTasklet::placeOf)))
                .toList();
    }

    /** {@code place}, mapped onto {@code synthesis}'s own place record, field for field (ADR-150 §5). */
    private static ListedPicturePlace placeOf(PicturePlace place) {
        return new ListedPicturePlace(place.page(), place.left(), place.top(), place.right(), place.bottom());
    }

    /**
     * Every {@link Profile} key the index states, one {@link NamedValue} per entry of {@link
     * Profile#keysTheIndexStates}, which owns the rule: declaration order, the key as {@code profile.yaml} names it,
     * nothing where it is unset, and none of the five Confluence keys (ADR-186, ADR-226, ADR-359 §7).
     */
    private static List<NamedValue> profileValues(Profile profile) {
        return profile.keysTheIndexStates().entrySet().stream()
                .map(key -> new NamedValue(key.getKey(), key.getValue()))
                .toList();
    }

    /**
     * Some of the arrangement's survivors, as {@code documents.csv} carries them (ADR-104, ADR-112):
     * gathered from {@code cluster_member}, the ledger's own facts, the content hash {@code extraction}
     * recorded for each (ADR-206) and the scores read for them, each listed through
     * {@link ListedSurvivor#of}, which decides what one with no score on record shows (ADR-226).
     *
     * @param topicNameOf a topic's recorded name, asked once for each survivor
     * @param listed called after each survivor is listed
     */
    private List<ListedSurvivor> survivorsOf(
            List<DocumentCluster> members,
            RunId scoring,
            RunId extractionRun,
            Function<TopicKey, String> topicNameOf,
            Runnable listed) {
        // What the tree lists of each, asked of a page of members at a time (ADR-240).
        List<OccurrenceId> occurrences = members.stream().map(DocumentCluster::occurrenceId).toList();
        Map<OccurrenceId, Double> scores = relevanceScoring.scoresFor(scoring, occurrences);
        Map<OccurrenceId, OccurrenceId> winningSeeds = relevanceScoring.winningSeedsFor(scoring, occurrences);
        Map<OccurrenceId, OccurrencePath> paths = ledger.occurrences().pathsOf(occurrences);
        Map<OccurrenceId, String> contentKeys = cacheKeys.requireForOccurrences(occurrences, extractionRun);
        List<ListedSurvivor> survivors = new ArrayList<>(members.size());
        for (DocumentCluster member : members) {
            OccurrencePath path = paths.get(member.occurrenceId());
            if (path == null) {
                throw new IllegalStateException("no facts recorded for occurrence " + member.occurrenceId().value());
            }
            TopicKey topic = synthesisKey(member.topic());
            survivors.add(ListedSurvivor.of(
                    member.occurrenceId(),
                    path,
                    contentKeys.get(member.occurrenceId()),
                    Optional.ofNullable(winningSeeds.get(member.occurrenceId())),
                    topic,
                    topicNameOf.apply(topic),
                    member.subtopic(),
                    member.clusterOrdinal(),
                    scores));
            listed.run();
        }
        return survivors;
    }

    /**
     * Stops the step on a streak of turned-down answers (ADR-111), and says what it stopped for.
     *
     * <p><b>It records the failure rather than throwing one.</b> Everything this step writes is inside
     * the step's own transaction, so an exception leaving {@code execute} would roll back the very
     * rows that say why it stopped — the five reasons recorded on the way here, and any writing an
     * earlier cluster of this invocation had already earned. Writing them through a second transaction
     * instead is not open either: SQLite locks the database file for a write, so a second connection
     * opening its own transaction while this one holds that lock blocks until SQLite's own busy
     * timeout — five minutes, set in the datasource URL (ADR-127) — and then fails; the journal mode
     * is {@code delete} rather than WAL, so there is no writer concurrency to fall back on. Hikari's
     * connection timeout plays no part: that times the wait for a connection from the pool, and the
     * pool has one to hand over. Failing the step on its own execution leaves the transaction to
     * commit normally, and Spring Batch's status is only ever upgraded afterwards, never lowered, so
     * the failure stands and the job ends unsuccessfully.
     *
     * <p><b>The line is a log line and not a row</b> (ADR-093): that the step stopped is a fact about
     * this pipeline's own execution, where the reason each answer was turned down is a fact about the
     * archive and is already a row.
     *
     * <p>It names the count and every reason in the streak, and nothing about why five is the number —
     * the operator's next move is to widen the reading window, raise the answer allowance, or name a
     * different generation model, and which of those the reasons are what say.
     */
    private void stopTheStep(
            StepContribution contribution,
            ChunkContext chunkContext,
            List<ClusterFault> turnedDownInARow,
            RunId generation) {
        String why = turnedDownInARow.size() + " answers in a row were turned down -- "
                + turnedDownInARow.stream()
                        .map(fault -> fault.kind() + ": " + fault.detail())
                        .collect(Collectors.joining("; "));
        StepExecution stepExecution = chunkContext.getStepContext().getStepExecution();
        recordedClosingLines.record(
                stepExecution,
                OperatorLines.format(
                        "the generation step stopped under run {}: {}. No cluster after them was asked about, and"
                                + " the reason kept for each is recorded against its cluster under that run",
                        generation.value(),
                        why));
        // This line alone is what carries the non-zero exit, and it is the one the tests pin.
        stepExecution.setStatus(BatchStatus.FAILED);
        // The line below changes no outcome and no test would notice its removal: the status above
        // already fails the step, and this job repository is resourceless (ADR-036), so the exit
        // description reaches no table to be read out of. It is kept because a step that failed and
        // says nothing about why in its own record is worse than one line of belt and braces --
        // deliberately, rather than left looking like something that was meant to be load-bearing.
        contribution.setExitStatus(ExitStatus.FAILED.addExitDescription(why));
    }

    /**
     * Stops the step on a generation model Ollama does not serve on this machine (ADR-202), and says why.
     *
     * <p>It records the failure rather than throwing one, for {@link #stopTheStep}'s reason: no stack trace
     * stands where the one line belongs. It is called before the run is resolved, so nothing is written
     * and the step's status is all that carries the non-zero exit.
     */
    private void stopOnAGenerationModelNotServedHere(
            StepContribution contribution, ChunkContext chunkContext, String modelName, String refusal) {
        recordedClosingLines.record(
                chunkContext.getStepContext().getStepExecution(),
                OperatorLines.format(
                        "the generation step stopped: the generation model {} was refused, so no question was put and"
                                + " no run was minted -- {}",
                        modelName,
                        refusal));
        chunkContext.getStepContext().getStepExecution().setStatus(BatchStatus.FAILED);
        contribution.setExitStatus(ExitStatus.FAILED.addExitDescription(refusal));
    }

    /**
     * The scoring run the approved arrangement was built over, looked up rather than re-derived: the
     * approval names one arrangement, and which measurements that arrangement rests on is already
     * recorded as its upstream (ADR-048). Re-deriving it here would be a second answer to a question
     * the ledger has already answered, and the two could disagree.
     */
    private RunId scoringRunBehind(RunId arrangement) {
        List<RunId> upstream = ledger.runs().upstreamRuns(arrangement);
        if (upstream.size() != 1) {
            throw new IllegalStateException("the approved arrangement " + arrangement.value() + " records "
                    + upstream.size() + " upstream runs; exactly one scoring run is expected");
        }
        return upstream.getFirst();
    }

    /**
     * The chunk one document opens with, or empty where nothing was ever chunked from it: a lookup, the
     * gathering that leaves such a document out being {@link ClusterExemplars#gathered}'s (ADR-226).
     *
     * <p>The cache is keyed by content hash, which is read from the key stage 2 recorded for the
     * occurrence (ADR-206): the file is not opened, so a document deleted, renamed or locked since the
     * walk is still sent, as it was converted.
     */
    private Optional<OpeningText> openingChunkOf(OccurrenceId occurrenceId) {
        String contentHash = cacheKeys.requireForOccurrence(occurrenceId, stageRuns.upstream(StageModules.EXTRACTION));
        Optional<Chunk> opening = leadingChunks.forContentHash(contentHash);
        return opening.map(chunk -> new OpeningText(chunk.text(), chunk.wordCount()));
    }

    private String pathOf(OccurrenceId occurrenceId) {
        return ledger.occurrences().factsFor(occurrenceId)
                .map(OccurrenceFacts::path)
                .orElseThrow(() -> new IllegalStateException(
                        "no facts recorded for occurrence " + occurrenceId.value()))
                .value();
    }
}
