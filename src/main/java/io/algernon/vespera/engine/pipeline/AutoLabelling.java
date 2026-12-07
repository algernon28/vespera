package io.algernon.vespera.engine.pipeline;

import io.algernon.vespera.engine.corpus.Walk;
import io.algernon.vespera.engine.embedding.LabelQuestion;
import io.algernon.vespera.engine.embedding.LoseNoDocumentationFloor;
import io.algernon.vespera.engine.embedding.RelevanceLabel;
import io.algernon.vespera.engine.embedding.RelevanceLabeller;
import io.algernon.vespera.engine.embedding.RelevanceLabels;
import io.algernon.vespera.engine.extraction.DoclingExtractor;
import io.algernon.vespera.engine.extraction.ExtractionCacheKeys;
import io.algernon.vespera.engine.extraction.ExtractorIdentity;
import io.algernon.vespera.engine.extraction.HybridChunker;
import io.algernon.vespera.engine.ledger.Ledger;
import io.algernon.vespera.engine.ledger.OccurrencePath;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.WalkId;
import io.algernon.vespera.engine.profile.Profile;
import io.algernon.vespera.engine.profile.ProfileStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * {@code vespera label --auto} (ADR-197): a local labeller answers the sample's questions, its answers
 * are recorded as the model's, the label file is rewritten so the operator can read and correct them,
 * and the floor is set by the rule that loses no documentation. The relevance report shares its asking, recording
 * and rewriting, and its rule, where it computes the floor (ADR-461 section 3), asking nothing a model answered.
 *
 * <p><b>A person's answer is never asked again and never replaced.</b> An entry is put to the labeller
 * only where nobody has answered it or a model has. <b>A floor a person wrote is never overwritten</b>:
 * the key is written only while it is unset or Vespera's (ADR-461 section 5).
 *
 * <p><b>Nothing is sent before the labeller says it may be used.</b> Its refusal ends the invocation
 * before the label file is read, let alone a document.
 */
@Component
class AutoLabelling {

    private static final Logger LOG = LoggerFactory.getLogger(AutoLabelling.class);

    /**
     * What the floor's provenance opened with when this rule wrote it before ADR-461, and so what still marks a floor
     * as Vespera's (ADR-461 section 5).
     */
    static final String FLOOR_PROVENANCE_PREFIX = "set by the rule that loses no documentation";

    /** What the floor's provenance opens with when this rule writes it now (ADR-461 sections 3 and 5). */
    static final String THE_RULES_WORDS = ComputedValues.MARK + ": the rule that loses no documentation";

    /** What labelling the file's documents came to (ADR-461 section 3), for {@code --auto} and the relevance report. */
    sealed interface Labelling permits Refused, Unrecorded, Unanswered, Labelled {}

    /** The labeller refused, or the file could not be used: nothing was asked. */
    record Refused(String reason) implements Labelling {}

    /** The file holds {@code count} labels typed and not recorded: nothing was asked (ADR-197 §3). */
    record Unrecorded(int count) implements Labelling {}

    /** The labeller's runtime did not answer; the labels recorded before it stopped are kept. */
    record Unanswered(String labeller, String message) implements Labelling {}

    /** Every document of the file that was to be asked was asked, and the file rewritten. */
    record Labelled(int questions, int relevant, int notRelevant, int blank, int byAPerson) implements Labelling {}

    /** The floor ADR-197 §4's rule gives over the labels, and what its provenance says of them. */
    record FloorByTheRule(double floor, String provenance, int relevantLabels) {}

    private static final YAMLMapper YAML = YAMLMapper.builder().build();

    /** What an invocation did, or why it did nothing. */
    record Outcome(boolean refused, String message, Map<String, Integer> counts) {

        static Outcome refused(String message) {
            return new Outcome(true, message, Map.of());
        }
    }

    private final RelevanceLabeller labeller;
    private final RelevanceLabels relevanceLabels;
    private final ProfileStore profileStore;
    private final Ledger ledger;
    private final DoclingExtractor extractor;
    /** Asked for only when openings are read: building it asks the converter what it is built from. */
    private final ObjectProvider<ExtractorIdentity> extractorIdentity;
    private final HybridChunker hybridChunker;
    private final ExtractionCacheKeys cacheKeys;
    private final Path workingDirectory;

    AutoLabelling(
            RelevanceLabeller labeller,
            RelevanceLabels relevanceLabels,
            ProfileStore profileStore,
            Ledger ledger,
            DoclingExtractor extractor,
            ObjectProvider<ExtractorIdentity> extractorIdentity,
            HybridChunker hybridChunker,
            JdbcTemplate jdbcTemplate,
            @Value("${vespera.working-dir}") Path workingDirectory) {
        this.labeller = labeller;
        this.relevanceLabels = relevanceLabels;
        this.profileStore = profileStore;
        this.ledger = ledger;
        this.extractor = extractor;
        this.extractorIdentity = extractorIdentity;
        this.hybridChunker = hybridChunker;
        this.cacheKeys = new ExtractionCacheKeys(jdbcTemplate);
        this.workingDirectory = workingDirectory;
    }

    Outcome run() {
        Labelling labelling = labelTheFile(true);
        return switch (labelling) {
            case Refused refused -> Outcome.refused(refused.reason());
            case Unrecorded unrecorded -> Outcome.refused("the label file holds " + unrecorded.count()
                    + " label(s) not yet recorded; run vespera label first");
            case Unanswered unanswered -> Outcome.refused(unanswered.labeller() + " did not answer: "
                    + unanswered.message() + ". Labels recorded before it stopped are kept; run the same command again.");
            case Labelled labelled -> {
                StringBuilder message = new StringBuilder("labelled ")
                        .append(labelled.relevant() + labelled.notRelevant())
                        .append(" of ")
                        .append(labelled.questions())
                        .append(" document(s) with ")
                        .append(labeller.identity())
                        .append(": ")
                        .append(labelled.relevant())
                        .append(" relevant, ")
                        .append(labelled.notRelevant())
                        .append(" not relevant; ")
                        .append(labelled.blank())
                        .append(" left blank because no opening could be read or the model gave no answer; ")
                        .append(labelled.byAPerson())
                        .append(" already labelled by a person and left as they are");
                Path file = workingDirectory.resolve(RelevanceLabelFile.FILE_NAME);
                JsonNode document = YAML.readTree(read(file));
                message.append('\n').append(setTheFloor(
                        text(document, "generatedUnderSeedSet"), text(document, "generatedUnderEmbedder")));
                LOG.info("{}", message);
                Map<String, Integer> counts = new java.util.LinkedHashMap<>();
                counts.put("relevant", labelled.relevant());
                counts.put("not relevant", labelled.notRelevant());
                counts.put("left blank", labelled.blank());
                counts.put("labelled by a person", labelled.byAPerson());
                yield new Outcome(false, message.toString(), counts);
            }
        };
    }

    /** The labeller's identity, as its answers are recorded under. */
    String labellerIdentity() {
        return labeller.identity();
    }

    /** Whether the labeller is Ollama's, whose model is pulled where Ollama does not serve it (ADR-329). */
    boolean asksOllama() {
        return labeller instanceof io.algernon.vespera.engine.embedding.OllamaRelevanceLabeller;
    }

    /**
     * How many labels the label file in the working directory holds that were typed and are not recorded for its seed
     * set, 0 where there is no file or it cannot be read (ADR-197 §3).
     */
    int unrecordedInTheFile() {
        Path file = workingDirectory.resolve(RelevanceLabelFile.FILE_NAME);
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        try {
            JsonNode document = YAML.readTree(read(file));
            String seedSet = text(document, "generatedUnderSeedSet");
            return seedSet == null ? 0 : unrecorded(document, seedSet);
        } catch (RuntimeException unreadable) {
            return 0;
        }
    }

    /**
     * Puts each document of the label file in the working directory to the local labeller, records its answers as the
     * model's and rewrites the file with every recorded label and who set it (ADR-197 §3). A label a person set is
     * never asked again; one a model set is asked again only where {@code askAgainWhatAModelSet}, as {@code --auto}
     * does and the relevance report does not (ADR-461 section 3).
     */
    Labelling labelTheFile(boolean askAgainWhatAModelSet) {
        Optional<String> refusal = labeller.refusal();
        if (refusal.isPresent()) {
            return new Refused(labeller.identity() + " must not be used: " + refusal.get());
        }
        Path file = workingDirectory.resolve(RelevanceLabelFile.FILE_NAME);
        if (!Files.isRegularFile(file)) {
            return new Refused(LabelIngestion.NO_FILE + " at " + file + ". A sample is written there by a"
                    + " scoring run; run vespera against the corpus first.");
        }
        JsonNode document;
        try {
            document = YAML.readTree(read(file));
        } catch (RuntimeException malformed) {
            return new Refused("the label file could not be read as YAML: " + malformed.getMessage());
        }
        String runName = text(document, "generatedUnderRun");
        String embedder = text(document, "generatedUnderEmbedder");
        String fileSeedSet = text(document, "generatedUnderSeedSet");
        if (runName == null || embedder == null || fileSeedSet == null) {
            return new Refused("the label file at " + file + " does not name its run, embedder and seed set."
                    + " Regenerate it by running vespera against the corpus.");
        }
        RunId run = new RunId(runName);
        if (ledger.runs().walkOf(run).isEmpty()) {
            return new Refused("the label file names run " + runName + ", which this database does not"
                    + " hold. Nothing was recorded.");
        }
        Profile profile = profileStore.load();
        if (!profile.seedFolder().isSet()
                || !Walk.canonicalRoot(Path.of(profile.seedFolder().value())).toString().equals(fileSeedSet)) {
            return new Refused("the label file was generated under the seed set at " + fileSeedSet
                    + ", which the profile does not name now. Nothing was recorded.");
        }

        // An answer typed into the file and not yet recorded is a person's, and asking the model about
        // its entry would overwrite it when the file is rewritten below (ADR-197 §3).
        int unrecorded = unrecorded(document, fileSeedSet);
        if (unrecorded > 0) {
            return new Unrecorded(unrecorded);
        }
        // This command runs no job, so it has no run of its own to read keys under: the stage-2 run is the one
        // the label file's scoring run was derived from, found by following the recorded upstream runs
        // (ADR-206 section 4), and the survivors are the occurrences of that run's walk. No file under the
        // corpus root is opened.
        RunId extractionRun = extractionRunUpstreamOf(run);
        WalkId walk = ledger.runs().walkOf(run)
                .orElseThrow(() -> new IllegalStateException("run " + run.value() + " has no walk recorded"));
        // The identity this invocation composes must be the one the run was converted under, or the conversions the
        // run read are out of reach: a question would go to the model blank, or over text the run did not score
        // (ADR-332 section 1).
        ExtractorIdentity composedNow = extractorIdentity.getObject();
        String convertedUnder = extractorIdentityOf(extractionRun);
        if (!composedNow.value().equals(convertedUnder)) {
            return new Refused("the label file's run was converted under the"
                    + " extractor identity " + convertedUnder + ", and this invocation composes " + composedNow.value()
                    + ", so none of the run's openings can be read under it. Nothing was asked. Name what the run was"
                    + " converted under,"
                    + " or run vespera under this one.");
        }
        DocumentOpening documentOpening = new DocumentOpening(extractor, composedNow, hybridChunker, cacheKeys);
        int questions = 0;
        int relevant = 0;
        int notRelevant = 0;
        int blank = 0;
        int byAPerson = 0;
        for (JsonNode entry : document.path("documents")) {
            questions++;
            OccurrencePath path = new OccurrencePath(entry.path("path").asString());
            if (relevanceLabels.answerFor(path, fileSeedSet).isPresent()) {
                if (relevanceLabels.labelledBy(path, fileSeedSet).isEmpty()) {
                    byAPerson++;
                    continue;
                }
                if (!askAgainWhatAModelSet) {
                    continue;
                }
            }
            Optional<String> opening = ledger.occurrences().occurrenceId(walk, path)
                    .map(occurrence -> documentOpening
                            .of(occurrence, extractionRun, "document " + path.value())
                            .asRead())
                    .orElseGet(() -> {
                        LOG.warn(
                                "document {} is in the label file but not in the walk of run {}, so its opening"
                                        + " is not shown",
                                path.value(),
                                run.value());
                        return Optional.empty();
                    });
            Optional<Boolean> answer;
            try {
                answer = labeller.answer(new LabelQuestion(path.value(), text(entry, "closestSeed"), opening));
            } catch (RuntimeException unreachable) {
                LOG.error("the local labeller {} did not answer", labeller.identity(), unreachable);
                return new Unanswered(labeller.identity(), unreachable.getMessage());
            }
            if (answer.isEmpty()) {
                blank++;
                continue;
            }
            relevanceLabels.recordByModel(
                    path,
                    fileSeedSet,
                    answer.get(),
                    run,
                    entry.path("score").asDouble(),
                    embedder,
                    labeller.identity());
            if (answer.get()) {
                relevant++;
            } else {
                notRelevant++;
            }
        }

        rewrite(file, document, fileSeedSet);
        return new Labelled(questions, relevant, notRelevant, blank, byAPerson);
    }

    /** How many labels {@code document} holds that were typed and are not recorded for {@code seedSet}. */
    private int unrecorded(JsonNode document, String seedSet) {
        int unrecorded = 0;
        for (JsonNode entry : document.path("documents")) {
            JsonNode typed = entry.path("relevant");
            if (typed.isMissingNode() || typed.isNull()) {
                continue;
            }
            Optional<Boolean> recorded =
                    relevanceLabels.answerFor(new OccurrencePath(entry.path("path").asString()), seedSet);
            if (recorded.isEmpty() || recorded.get() != typed.asBoolean()) {
                unrecorded++;
            }
        }
        return unrecorded;
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file, e);
        }
    }

    /**
     * The run of stage 2 that {@code scoring} was derived from, found by following {@code
     * Runs#upstreamRuns} breadth-first, however many steps back (ADR-048). It is where the key of every
     * survivor of {@code scoring}'s walk was recorded.
     */
    private RunId extractionRunUpstreamOf(RunId scoring) {
        Set<String> visited = new HashSet<>();
        Deque<RunId> toVisit = new ArrayDeque<>();
        toVisit.add(scoring);
        while (!toVisit.isEmpty()) {
            RunId current = toVisit.poll();
            if (!visited.add(current.value())) {
                continue;
            }
            if (ledger.runs().stageOf(current).filter(StageModules.EXTRACTION.stage()::equals).isPresent()) {
                return current;
            }
            toVisit.addAll(ledger.runs().upstreamRuns(current));
        }
        throw new IllegalStateException("run " + scoring.value()
                + " has no stage-2 run upstream of it, so no extraction cache key can be read for its documents");
    }

    /** The extractor identity stage 2's run was minted under: the first member of its configuration text. */
    private String extractorIdentityOf(RunId extractionRun) {
        String config = ledger.runs()
                .configConsumedOf(extractionRun)
                .orElseThrow(() -> new IllegalStateException("run " + extractionRun.value() + " is not recorded"));
        return YAML.readTree(config).path("extractorIdentity").asString();
    }

    /** The label file with every recorded answer in it and who set each one, so a person can read and correct. */
    private void rewrite(Path file, JsonNode document, String seedSet) {
        Map<String, String> modelAnswers = relevanceLabels.modelAnswers(seedSet);
        for (JsonNode entry : document.path("documents")) {
            ObjectNode question = (ObjectNode) entry;
            String path = entry.path("path").asString();
            relevanceLabels.answerFor(new OccurrencePath(path), seedSet).ifPresent(answer -> question.put("relevant", answer));
            String model = modelAnswers.get(path);
            if (model != null) {
                question.put("labelledBy", model);
            } else {
                question.remove("labelledBy");
            }
        }
        try {
            Files.writeString(file, YAML.writeValueAsString(document), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not write " + file, e);
        }
    }

    /** The rule of ADR-197 §4, written only over a key that is unset or Vespera's (ADR-461 section 5). */
    private String setTheFloor(String seedSet, String embedder) {
        Profile profile = profileStore.load();
        if (!ComputedValues.mayBeComputed(profile.relevanceScoreFloor())) {
            return "relevanceScoreFloor left as it is: it was written by a person";
        }
        Optional<FloorByTheRule> floor = floorByTheRule(seedSet, embedder);
        if (floor.isEmpty()) {
            return profile.relevanceScoreFloor().isSet()
                    ? "relevanceScoreFloor left as it is: no label says relevant any more"
                    : "relevanceScoreFloor left unset: no label says relevant";
        }
        profileStore.save(profile.withRelevanceScoreFloor(
                Double.toString(floor.get().floor()), floor.get().provenance() + ", by vespera label --auto"));
        return "relevanceScoreFloor set to " + floor.get().floor() + " by the rule that loses no documentation, over "
                + floor.get().relevantLabels() + " relevant label(s)";
    }

    /**
     * ADR-197 §4's rule over the labels {@code seedSet} holds under {@code embedder}, with the provenance it is written
     * with (ADR-461 section 3), or empty where no label says relevant.
     */
    Optional<FloorByTheRule> floorByTheRule(String seedSet, String embedder) {
        List<RelevanceLabel> labels = relevanceLabels.forSeedSet(seedSet);
        Optional<Double> floor = LoseNoDocumentationFloor.over(labels, embedder);
        if (floor.isEmpty()) {
            return Optional.empty();
        }
        Map<String, String> modelAnswers = relevanceLabels.modelAnswers(seedSet);
        List<RelevanceLabel> relevantLabels = labels.stream()
                .filter(RelevanceLabel::relevant)
                .filter(label -> label.embedderIdentity().equals(embedder))
                .toList();
        List<RelevanceLabel> bySomeModel = relevantLabels.stream()
                .filter(label -> modelAnswers.containsKey(label.path().value()))
                .toList();
        TreeSet<String> models = new TreeSet<>();
        bySomeModel.forEach(label -> models.add(modelAnswers.get(label.path().value())));
        int relevant = relevantLabels.size();
        String ofThem = bySomeModel.isEmpty()
                ? "none of them set by a model"
                : bySomeModel.size() + " of them set by " + String.join(", ", models);
        return Optional.of(new FloorByTheRule(
                floor.get(),
                THE_RULES_WORDS + ", the lowest score among " + relevant + " relevant label" + (relevant == 1 ? "" : "s")
                        + ", " + ofThem,
                relevant));
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asString();
    }
}
