package io.algernon.vespera.engine.pipeline;

import io.algernon.vespera.engine.corpus.Walk;
import io.algernon.vespera.engine.embedding.FloorReach;
import io.algernon.vespera.engine.embedding.LabelledSpread;
import io.algernon.vespera.engine.embedding.RelevanceDistribution;
import io.algernon.vespera.engine.embedding.RelevanceLabel;
import io.algernon.vespera.engine.embedding.RelevanceLabels;
import io.algernon.vespera.engine.extraction.DoclingExtractor;
import io.algernon.vespera.engine.extraction.ExtractionCacheKeys;
import io.algernon.vespera.engine.extraction.ExtractorIdentity;
import io.algernon.vespera.engine.extraction.HybridChunker;
import io.algernon.vespera.engine.ledger.Ledger;
import io.algernon.vespera.engine.ledger.OccurrenceFacts;
import io.algernon.vespera.engine.ledger.OccurrenceId;
import io.algernon.vespera.engine.ledger.OccurrencePath;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.WalkId;
import io.algernon.vespera.engine.profile.Measurement;
import io.algernon.vespera.engine.profile.Profile;
import io.algernon.vespera.engine.profile.ProfileStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Stage 5's last step (ADR-088, #110): everything a person needs in order to choose a relevance
 * threshold, and no choice of its own.
 *
 * <p>Two files beside the database and the profile, never inside the corpus (ADR-054): a page
 * showing how the scores are spread and which documents to judge (sixty as shipped), and a label file with one
 * answer per document, blank unless an answer is already recorded for the seed set (ADR-169). The
 * profile's threshold key is pointed at the page. Where the key is unset, or Vespera's, the local labeller then
 * labels the file's documents no label is recorded for and the floor is set by ADR-197's rule (ADR-461 section 3);
 * where the floor written is not the one the scoring run was minted under, the invocation goes on once more from
 * embedding scoring. Where it cannot be computed, the invocation stops here, in plain words (section 6).
 *
 * <p><b>It never declines to proceed.</b> Whatever shape the distribution turns out to have, this
 * step writes the page and finishes: the go/no-go ADR-028 asked for is a human reading of it, and a
 * mechanical shape test would be an unmeasured threshold of its own.
 *
 * <p>Gated exactly as the scoring step before it is, and for the same reason: with no model named,
 * no seed folder, no usable seed, or a seed file that would not open, no score exists to be spread
 * across bands, so there is nothing to put to a person. Since ADR-160 that is literally the same
 * preamble, and not only the same outcome.
 *
 * <p><b>There is no {@code finishStep} call in this class.</b> ADR-118 names this step and {@code
 * relevance-floor} as the only two that read the answers a person gave, and takes them out of
 * ADR-116's list for the reason ADR-116's own governing clause gives: a completion record is safe only
 * where a run's identity names everything the step consumes. Answers are keyed by path and seed set
 * (ADR-097) and no run names them -- deliberately, since a run id that moved when someone answered the
 * page would re-score the corpus in reply to its own question. So this step keeps only the second of
 * ADR-116's two rules: it does its work again on every invocation, and rewriting a file is its own
 * discard.
 */
@Component
@StepScope
class RelevanceReportTasklet implements Tasklet {

    private static final Logger LOG = LoggerFactory.getLogger(RelevanceReportTasklet.class);

    /** The report's own name, which its statement lines open with. */
    private static final String STAGE = "Stage 5 (relevance report)";

    private final DocumentOpening documentOpening;
    private final SeedGate seedGate;
    private final UsableSeedGate usableSeedGate;
    private final StageRuns stageRuns;
    private final RelevanceDistribution relevanceDistribution;
    private final RelevanceLabels relevanceLabels;
    private final RelevanceFloor relevanceFloor;
    private final Ledger ledger;
    private final ProfileStore profileStore;
    private final Path workingDirectory;

    /** The labelling the floor is computed from, where the build wires a labeller (ADR-461 section 3). */
    private ObjectProvider<AutoLabelling> autoLabelling;
    private ModelPull modelPull;
    private String labelModel;
    private Set<String> computedEarlier = Set.of();

    RelevanceReportTasklet(
            SeedGate seedGate,
            UsableSeedGate usableSeedGate,
            StageRuns stageRuns,
            RelevanceDistribution relevanceDistribution,
            RelevanceLabels relevanceLabels,
            RelevanceFloor relevanceFloor,
            Ledger ledger,
            DoclingExtractor extractor,
            ExtractorIdentity extractorIdentity,
            HybridChunker hybridChunker,
            ProfileStore profileStore,
            JdbcTemplate jdbcTemplate,
            @Value("${vespera.working-dir}") Path workingDirectory) {
        this.documentOpening =
                new DocumentOpening(extractor, extractorIdentity, hybridChunker, new ExtractionCacheKeys(jdbcTemplate));
        this.seedGate = seedGate;
        this.usableSeedGate = usableSeedGate;
        this.stageRuns = stageRuns;
        this.relevanceDistribution = relevanceDistribution;
        this.relevanceLabels = relevanceLabels;
        this.relevanceFloor = relevanceFloor;
        this.ledger = ledger;
        this.profileStore = profileStore;
        this.workingDirectory = workingDirectory;
    }

    /**
     * What computing the relevance floor needs (ADR-461 section 3): the labelling {@code vespera label --auto} does,
     * the pull of the label model, which {@code OllamaRelevanceLabeller} resolves as {@code labelModel} does here, and
     * the keys an earlier job of this invocation computed, which are not computed again.
     */
    @Autowired
    void computeTheFloorWith(
            ObjectProvider<AutoLabelling> autoLabelling,
            ObjectProvider<ModelPull> modelPull,
            @Value("${vespera.label.model:${spring.ai.ollama.chat.options.model:qwen3:8b}}") String labelModel,
            @Value("#{jobParameters['" + ComputedValues.COMPUTED_EARLIER + "']}") String computedEarlier) {
        this.autoLabelling = autoLabelling;
        this.modelPull = modelPull.getIfAvailable();
        this.labelModel = labelModel;
        this.computedEarlier = ComputedValues.computedEarlier(computedEarlier);
    }

    /**
     * Every gate the scoring half consults is checked before anything resolves a run, and neither seed
     * gate is optional here (#141, ADR-160).
     *
     * <p><b>Both seed-usability questions are asked here too, not left to the missing scores.</b> This
     * step used to consult only the model and the seed walk, on the reasoning that with no usable seed
     * no survivor carries a score and the step shuts on that itself. It did shut, but only after
     * resolving the scoring run (then {@code ScoringRun}) to learn which run had no scores, and that
     * resolution minted a scoring run and a seed measurement run behind ADR-083's gate, which ADR-080
     * forbids -- and a scoring run behind ADR-155's, over a seed set missing a file (#309). So with a
     * model named, this step now shuts on either fact in the sentence its siblings use, and mints
     * nothing. Its own no-scores line below is for the state it was written for: every gate open, and
     * nothing scored.
     *
     * <p>{@link StageRuns#embeddingScoring} resolves the seed-measurement run, which refuses to exist
     * while the seed gate is shut. So a model named with no seed folder -- ADR-098's invocation 2 for
     * an operator who never took step zero -- threw out of this step and failed the whole job, in a
     * state every other step in stage 5 reports as gated and exits 0 on. A mistyped folder arrived the
     * same way: {@link SeedGate} swallows the resolution failure deliberately, because census already
     * recorded it and carried on (ADR-064), and this step turned that back into a failed invocation two
     * steps later.
     */
    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        StageFiveGates.Preamble preamble = StageFiveGates.modelSeedWalkUsable(
                "stage 5's relevance-report step", stageRuns, seedGate, usableSeedGate);
        if (!preamble.isOpen()) {
            LOG.info(preamble.shutSentence().orElseThrow());
            ShutGates.in(chunkContext).record(StepNames.RELEVANCE_REPORT, preamble.key().orElse(null), preamble.stop().orElse(null));
            return RepeatStatus.FINISHED;
        }

        RunId scoring = stageRuns.embeddingScoring();
        String modelName = stageRuns.embeddingModelName();

        RelevanceDistribution.Distribution distribution;
        TimedStatement.Started readingTheScores = TimedStatement.begin(STAGE, "reading", "read", "the scores");
        try {
            distribution = relevanceDistribution.measure(scoring, stageRuns.sampleBands(), stageRuns.sampledPerBand());
            readingTheScores.end();
        } catch (java.util.NoSuchElementException nothingScored) {
            // The read finished and found no score: that is the gate's answer, not a statement that failed.
            readingTheScores.end();
            LOG.info("stage 5's relevance-report step is gated: no survivor carries a relevance score"
                    + " under {}, so there is no spread to report. Nothing was drawn to label.",
                    scoring.value());
            ShutGates.in(chunkContext).record(StepNames.RELEVANCE_REPORT);
            return RepeatStatus.FINISHED;
        }

        // A sampled survivor's opening is read back from the extraction cache under the key stage 2 recorded
        // for it (ADR-206, amending ADR-152): the file is not opened and nothing is converted, so a page for
        // a person to read spends no Docling call, and shows the text its score was computed from.
        RunId extractionRun = stageRuns.upstream(StageModules.EXTRACTION);
        List<RelevanceLabellingReport.Preview> previews = new ArrayList<>();
        List<RelevanceLabelFile.Entry> entries = new ArrayList<>();
        StageProgress sampledOpened = StageProgress.over(
                "Stage 5 (relevance report, sampled survivors)", distribution.sample().size());
        for (RelevanceDistribution.Sampled sampled : distribution.sample()) {
            String path = pathOf(sampled.occurrenceId());
            String seedPath = pathOf(sampled.winningSeedOccurrenceId());
            String opening = documentOpening
                    .of(sampled.occurrenceId(), extractionRun, "occurrence " + sampled.occurrenceId().value())
                    .text();
            previews.add(new RelevanceLabellingReport.Preview(sampled.occurrenceId(), path, seedPath, opening));
            entries.add(new RelevanceLabelFile.Entry(path, sampled, seedPath));
            sampledOpened.itemDone();
        }

        // The answers already given, re-banded against this run's own scores. That is ADR-088's
        // headline consequence made executable: a label is a fact about a document, so a re-score under
        // a new model re-reads what a person already answered rather than asking them again.
        Optional<String> seedSet = seedSet();
        Map<OccurrenceId, Boolean> answers =
                seedSet.map(set -> answersInThisWalk(set, scoring)).orElseGet(Map::of);

        LabelledSpread.Spread spread = TimedStatement.of(
                STAGE, "reading", "read",
                "the scores against the labels",
                () -> relevanceDistribution.spreadOf(
                        scoring, answers, stageRuns.sampleBands(), stageRuns.sampledPerBand()));
        try {
            RelevanceLabellingReport.write(
                    workingDirectory, distribution, previews, spread, ignoredFloor().orElse(null), Instant.now());
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "could not write " + workingDirectory.resolve(RelevanceLabellingReport.FILE_NAME) + " and its JSON", e);
        }
        // Labels typed into the file and not recorded are a person's: the file is not written over them, and the floor
        // is not computed (ADR-461 sections 3.1 and 6).
        boolean computing = floorMayBeComputed();
        AutoLabelling labelling = computing && autoLabelling != null ? autoLabelling.getIfAvailable() : null;
        int typed = labelling == null ? 0 : labelling.unrecordedInTheFile();
        if (typed > 0) {
            LOG.info("Stage 5 (relevance report) left {} as it is: it holds {} label(s) typed and not recorded",
                    RelevanceLabelFile.FILE_NAME, typed);
            ShutGates.in(chunkContext).record(StepNames.RELEVANCE_REPORT, ComputedValues.RELEVANCE_FLOOR,
                    NextAction.labelsTypedNotRecorded(typed));
            return RepeatStatus.FINISHED;
        }
        String scale = stageRuns.relevanceScale(TimedStatement.of(
                        STAGE, "reading", "read", "the embedder identities", () -> relevanceDistribution.embedderIdentityFor(
                                modelName, stageRuns.embeddingModelArtefact()))
                .orElse(modelName));
        write(
                RelevanceLabelFile.FILE_NAME,
                RelevanceLabelFile.render(
                        scoring.value(),
                        // The scale the answers are recorded under: the embedder identity, and the number of
                        // similarities after it where that is not the shipped 3 (ADR-330 section 9).
                        scale,
                        // The preamble's seed-walk gate is open, and SeedGate opens it only for a seed
                        // folder the profile names and that canonicalises, so this is always present
                        // (ADR-169 §4).
                        seedSet.orElseThrow(),
                        entries,
                        answers,
                        modelAnswersInThisWalk(seedSet.orElseThrow(), scoring)));
        pointTheThresholdKeyAtThePage();
        if (computing) {
            computeTheFloor(chunkContext, labelling, seedSet.orElseThrow(), scale);
        }

        LOG.info(
                "Stage 5 (relevance report) finished under scoring run {}: {} scored document(s) spread"
                        + " over {} bands, {} drawn to label",
                scoring.value(),
                distribution.scoredDocumentCount(),
                distribution.bands().size(),
                distribution.sample().size());
        return RepeatStatus.FINISHED;
    }

    /** Whether this step computes the relevance floor: it is unset or Vespera's, and not computed earlier (§3.5). */
    private boolean floorMayBeComputed() {
        return !computedEarlier.contains(ComputedValues.RELEVANCE_FLOOR)
                && ComputedValues.mayBeComputed(profileStore.load().relevanceScoreFloor());
    }

    /**
     * ADR-461 section 3: the label file's documents no label is recorded for are put to the local labeller, the floor
     * is set by ADR-197's rule over the labels {@code seedSet} holds under {@code scale} and written into the profile,
     * and the invocation goes on once more where it is not the floor the scoring run was minted under; or the
     * invocation stops here, saying why, the labels recorded before it stopped kept.
     */
    private void computeTheFloor(ChunkContext chunkContext, AutoLabelling labelling, String seedSet, String scale) {
        if (labelling == null) {
            // only a context built without the labelling, as a slice of the job is: the jar always wires it
            LOG.info("Stage 5 (relevance report) computes no relevanceScoreFloor: no labelling is wired in");
            return;
        }
        if (labelling.asksOllama() && modelPull != null) {
            Optional<String> refusal = modelPull.refusalOf(STAGE, labelModel);
            if (refusal.isPresent()) {
                stop(chunkContext, NextAction.labellerRefused(refusal.get()));
                return;
            }
        }
        AutoLabelling.Labelling labelled = labelling.labelTheFile(false);
        switch (labelled) {
            case AutoLabelling.Refused refused -> stop(chunkContext, NextAction.labellerRefused(refused.reason()));
            case AutoLabelling.Unrecorded unrecorded ->
                    stop(chunkContext, NextAction.labelsTypedNotRecorded(unrecorded.count()));
            case AutoLabelling.Unanswered unanswered ->
                    stop(chunkContext, NextAction.ollamaDidNotAnswer(unanswered.labeller(), unanswered.message()));
            case AutoLabelling.Labelled counts -> {
                Optional<AutoLabelling.FloorByTheRule> floor = labelling.floorByTheRule(seedSet, scale);
                if (floor.isEmpty()) {
                    long labels = relevanceLabels.forSeedSet(seedSet).stream()
                            .filter(label -> label.embedderIdentity().equals(scale))
                            .count();
                    stop(chunkContext, NextAction.noLabelRelevant((int) labels));
                    return;
                }
                String value = Double.toString(floor.get().floor());
                Profile profile = profileStore.load();
                Profile written = ComputedValues.relevanceFloor(profile, value, floor.get().provenance());
                if (written != profile) {
                    profileStore.save(written);
                }
                org.springframework.batch.infrastructure.item.ExecutionContext job =
                        chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
                ComputedValues.record(job, ComputedValues.RELEVANCE_FLOOR, value, written != profile);
                LOG.info("Stage 5 (relevance report) computed relevanceScoreFloor {}: {}", value,
                        floor.get().provenance());
                OptionalDouble scoredUnder = stageRuns.relevanceScoreFloor();
                if (scoredUnder.isEmpty() || scoredUnder.getAsDouble() != floor.get().floor()) {
                    ComputedValues.goOnOnceMore(job);
                }
            }
        }
    }

    /** Records that the invocation stops at this step for want of the relevance floor (ADR-461 section 6). */
    private static void stop(ChunkContext chunkContext, ShutGates.Stop stop) {
        LOG.info("Stage 5 (relevance report) could not compute relevanceScoreFloor: {}", stop.line());
        ShutGates.in(chunkContext).record(StepNames.RELEVANCE_REPORT, ComputedValues.RELEVANCE_FLOOR, stop);
    }

    /**
     * The floor this run declined to apply, where there is one.
     *
     * <p>Only a number the reach removes nothing below produces a notice. An unset floor needs no
     * explanation — the whole page is the explanation — and one that removes was applied, so saying
     * anything about it here would describe a removal the reader can see in the counts.
     */
    private Optional<RelevanceLabellingReport.IgnoredFloor> ignoredFloor() {
        String modelName = stageRuns.embeddingModelName();
        Optional<String> currentIdentity = TimedStatement.<Optional<String>>of(
                STAGE, "reading", "read", "the embedder identities", () -> relevanceDistribution.embedderIdentityFor(modelName, stageRuns.embeddingModelArtefact()))
                .map(stageRuns::relevanceScale);
        if (currentIdentity.isEmpty()) {
            return Optional.empty();
        }
        FloorReach reach = relevanceFloor.reachFor(currentIdentity, STAGE, stageRuns.relevanceScoreFloor());
        if (reach.floor().isPresent() && reach.removesBelow().isEmpty()) {
            return Optional.of(new RelevanceLabellingReport.IgnoredFloor(
                    reach.floor().getAsDouble(), String.join(", ", reach.answeredUnder()), currentIdentity.get()));
        }
        return Optional.empty();
    }

    /**
     * Every answer given about {@code seedSet}, keyed by the occurrence this run knows each document
     * as.
     *
     * <p><b>This is the resolution ADR-097 leaves to whoever joins labels to scores.</b> A label is
     * keyed by the path, because that is what survives the re-walk census performs every invocation;
     * the scores it is banded against are keyed by occurrence, because they were derived under this
     * run. Bridging the two here is what makes an answer given weeks ago count today, and it is the
     * only place an occurrence id is wanted at all.
     *
     * <p><b>A path this walk does not hold drops out, and the page reports it as unanswered.</b> That
     * is the document renamed or removed since the question was put, and it is the failure direction
     * ADR-097 chose: a rename costs a re-question, where matching on content would have discarded an
     * answer that was still true every time a document was re-scanned or re-exported.
     */
    private Map<OccurrenceId, Boolean> answersInThisWalk(String seedSet, RunId runId) {
        Optional<WalkId> walk = ledger.runs().walkOf(runId);
        if (walk.isEmpty()) {
            return Map.of();
        }
        Map<OccurrenceId, Boolean> answers = new LinkedHashMap<>();
        List<RelevanceLabel> recorded =
                TimedStatement.of(STAGE, "reading", "read", "the recorded labels", () -> relevanceLabels.forSeedSet(seedSet));
        StageProgress matched = StageProgress.over("Stage 5 (relevance report, labels matched)", recorded.size());
        for (RelevanceLabel label : recorded) {
            ledger.occurrences().occurrenceId(walk.get(), label.path())
                    .ifPresent(occurrence -> answers.putIfAbsent(occurrence, label.relevant()));
            matched.itemDone();
        }
        return answers;
    }

    /**
     * Which of the answers in this walk a local model set, by the model's name (ADR-197 §3). It counts
     * each lookup under {@code Stage 5 (relevance report, model labels matched)}, over the labels a
     * model set for the seed set, matched to this walk or not (ADR-205).
     */
    private Map<OccurrenceId, String> modelAnswersInThisWalk(String seedSet, RunId runId) {
        Optional<WalkId> walk = ledger.runs().walkOf(runId);
        if (walk.isEmpty()) {
            return Map.of();
        }
        Map<OccurrenceId, String> byOccurrence = new LinkedHashMap<>();
        Map<String, String> modelAnswers =
                TimedStatement.of(STAGE, "reading", "read", "the labels a model set", () -> relevanceLabels.modelAnswers(seedSet));
        StageProgress matched =
                StageProgress.over("Stage 5 (relevance report, model labels matched)", modelAnswers.size());
        for (Map.Entry<String, String> answer : modelAnswers.entrySet()) {
            ledger.occurrences().occurrenceId(walk.get(), new OccurrencePath(answer.getKey()))
                    .ifPresent(occurrence -> byOccurrence.put(occurrence, answer.getValue()));
            matched.itemDone();
        }
        return byOccurrence;
    }

    /** The seed folder the answers are about, canonicalised the way every other reader of it is. */
    private Optional<String> seedSet() {
        Profile profile = profileStore.load();
        if (!profile.seedFolder().isSet()) {
            return Optional.empty();
        }
        return Optional.of(Walk.canonicalRoot(Path.of(profile.seedFolder().value())).toString());
    }

    private String pathOf(OccurrenceId occurrenceId) {
        return ledger.occurrences().factsFor(occurrenceId)
                .map(OccurrenceFacts::path)
                .map(path -> path.value())
                .orElse("(path not recorded)");
    }

    /**
     * Points the threshold key at the page the number is read off, and answers nothing (ADR-075's
     * shape, ADR-088's rule).
     */
    private void pointTheThresholdKeyAtThePage() {
        profileStore.save(profileStore
                .load()
                .withRelevanceScoreFloorMeasurement(
                        new Measurement(RelevanceLabellingReport.FILE_NAME, Instant.now())));
    }

    private void write(String fileName, String content) {
        Path file = workingDirectory.resolve(fileName);
        try {
            Files.createDirectories(workingDirectory);
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not write " + file, e);
        }
    }
}
