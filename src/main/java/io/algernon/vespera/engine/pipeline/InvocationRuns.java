package io.algernon.vespera.engine.pipeline;

import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.WalkId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.batch.infrastructure.item.ExecutionContext;

/**
 * The record of the runs this invocation minted or continued, one id per stage (ADR-154 §1).
 *
 * <p>{@link RunMint} records every run here at the moment {@code Runs.startRun} returns (ADR-157 §2)
 * -- including stage 1's inline mint in {@link ByteLevelReductionTasklet}, which builds a {@code
 * RunMint} of its own. A later stage that
 * needs an upstream run's id, or a place that reports what this invocation arrived at ({@link
 * NextAction}, {@link ArrangementGate}), reads it from here rather than looking it up over the walk
 * (ADR-099's rule) or recomputing it. This is the "job-execution-context handoff" ADR-099 refused and
 * ADR-154 §1 now relies on: since ADR-115, every invocation starts at census and passes through every
 * step in order, so the run of a stage before it that this invocation minted or continued is always in
 * hand by the time a later stage asks for it (ADR-154, Context §3).
 *
 * <p>Backed by the job execution's own {@link ExecutionContext} rather than a bean of its own: one
 * {@link org.springframework.batch.core.job.JobExecution} is one invocation under a resourceless job
 * repository (ADR-036), with no restarts, so its execution context already lives and dies with exactly
 * the scope this record needs, and is already shared by reference across every step of the job.
 * Instantiated inline wherever it is needed -- the same shape {@link UpstreamRuns} already uses for
 * {@code Ledger} -- rather than registered as a Spring bean, so nothing has to be added to a test
 * slice's wiring for it to be reachable.
 *
 * <p>One instance per caller, sharing the one {@link ExecutionContext} the constructor is handed. No id
 * is ever replaced within an invocation: each stage mints or continues its run at most once per job
 * execution, so a key is written at most once.
 */
class InvocationRuns {

    /** Namespaced so this record's keys cannot collide with anything else a step writes into the context. */
    private static final String KEY_PREFIX = "vespera.invocation-run.";

    /** Where the count of documents not copied is handed to the closing line; outside {@link #KEY_PREFIX}, which {@link #all} reads as runs. */
    private static final String DOCUMENTS_NOT_COPIED = "vespera.deliverable.documents-not-copied";

    /** Where what an earlier drawing left in the tree is handed to the closing line (ADR-280 §4). */
    private static final String DOCUMENTS_FOLDER_LEFT_BEHIND = "vespera.deliverable.documents-folder-left-behind";

    private static final String FOLDERS_LEFT_BEHIND = "vespera.deliverable.folders-left-behind";
    private static final String FILES_LEFT_BEHIND = "vespera.deliverable.files-left-behind";

    /** Where what the tree's code sets came to is handed to the closing line (ADR-296 §6, ADR-377 §9). */
    private static final String CODE_FILES_NOT_COPIED = "vespera.deliverable.code-files-not-copied";

    /** Where the plugins whose drawing failed are handed to the closing line, one {@code name:type} to a line (ADR-333 §11). */
    private static final String RENDERINGS_NOT_DRAWN = "vespera.deliverable.renderings-not-drawn";

    /** Where the count of clusters standing without writing is handed to the account (ADR-319 §5.2). */
    private static final String CLUSTERS_STANDING = "vespera.generation.clusters-standing-without-writing";

    /** Where whether the generation step's work is recorded finished is handed to the closing line (ADR-479 §3). */
    private static final String WORK_FINISHED = "vespera.generation.work-finished";

    /** Where the counts of clusters left unwritten, by reason, are handed to the closing line (ADR-479 §3). */
    private static final String UNWRITTEN_TURNED_DOWN_TWICE = "vespera.generation.unwritten-turned-down-twice";

    private static final String UNWRITTEN_TURNED_DOWN_ONCE = "vespera.generation.unwritten-turned-down-once";
    private static final String UNWRITTEN_TOO_LONG = "vespera.generation.unwritten-too-long";
    private static final String UNWRITTEN_NOTHING_READ = "vespera.generation.unwritten-nothing-read";

    /** Where the corpus root's walk is handed to the job; outside {@link #KEY_PREFIX}, which {@link #all} reads as runs (ADR-382 §7). */
    private static final String CORPUS_WALK = "vespera.invocation-walk.corpus";

    private final ExecutionContext executionContext;

    InvocationRuns(ExecutionContext executionContext) {
        this.executionContext = executionContext;
    }

    /** Records {@code runId} as the run this invocation minted or continued for {@code stage}. */
    void record(String stage, RunId runId) {
        executionContext.putString(KEY_PREFIX + stage, runId.value());
    }

    /**
     * Records {@code walkId} as the walk of the corpus root that the census walked or continued, which the job keeps
     * stage 0's chart under (ADR-382 §7). Written by the census once the corpus root's walk is done.
     */
    void recordCorpusWalk(WalkId walkId) {
        executionContext.putLong(CORPUS_WALK, walkId.value());
    }

    /** The walk {@link #recordCorpusWalk} recorded, or empty where the census has not walked the corpus root yet. */
    Optional<WalkId> corpusWalk() {
        return executionContext.containsKey(CORPUS_WALK)
                ? Optional.of(new WalkId(executionContext.getLong(CORPUS_WALK)))
                : Optional.empty();
    }

    /** Every run this invocation minted or continued so far, by stage name (ADR-198). */
    Map<String, String> all() {
        Map<String, String> runs = new TreeMap<>();
        for (Map.Entry<String, Object> entry : executionContext.entrySet()) {
            if (entry.getKey().startsWith(KEY_PREFIX) && entry.getValue() instanceof String id) {
                runs.put(entry.getKey().substring(KEY_PREFIX.length()), id);
            }
        }
        return runs;
    }

    /**
     * Records how many documents' copies do not stand in the tree this invocation wrote, for the closing line
     * (ADR-274 §7). Written at most once, by the generation step.
     */
    void recordDocumentsNotCopied(int documents) {
        executionContext.putInt(DOCUMENTS_NOT_COPIED, documents);
    }

    /** The count {@link #recordDocumentsNotCopied} recorded, or empty where this invocation wrote no tree. */
    OptionalInt documentsNotCopied() {
        return executionContext.containsKey(DOCUMENTS_NOT_COPIED)
                ? OptionalInt.of(executionContext.getInt(DOCUMENTS_NOT_COPIED))
                : OptionalInt.empty();
    }

    /**
     * Records what the drawing found an earlier one left in the tree, for the closing line (ADR-280 §4, ADR-286 §4):
     * counts, never names.
     */
    void recordLeftBehind(boolean documentsFolder, int otherFolders, int files) {
        executionContext.putString(DOCUMENTS_FOLDER_LEFT_BEHIND, String.valueOf(documentsFolder));
        executionContext.putInt(FOLDERS_LEFT_BEHIND, otherFolders);
        executionContext.putInt(FILES_LEFT_BEHIND, files);
    }

    /** The count of files {@link #recordLeftBehind} recorded; 0 where none was recorded. */
    int filesLeftBehind() {
        return executionContext.getInt(FILES_LEFT_BEHIND, 0);
    }

    /** Whether {@link #recordLeftBehind} recorded a {@code documents/} folder; false where none was recorded. */
    boolean documentsFolderLeftBehind() {
        return Boolean.parseBoolean(executionContext.getString(DOCUMENTS_FOLDER_LEFT_BEHIND, "false"));
    }

    /** The count of other folders {@link #recordLeftBehind} recorded; 0 where none was recorded. */
    int foldersLeftBehind() {
        return executionContext.getInt(FOLDERS_LEFT_BEHIND, 0);
    }

    /**
     * Records how many files of code have no copy standing in the tree this invocation wrote, for the closing line;
     * not called where the tree has no code set (ADR-296 §6.1).
     */
    void recordCodeFilesNotCopied(int files) {
        executionContext.putInt(CODE_FILES_NOT_COPIED, files);
    }

    /** The count {@link #recordCodeFilesNotCopied} recorded, or empty where the tree has no code set. */
    OptionalInt codeFilesNotCopied() {
        return executionContext.containsKey(CODE_FILES_NOT_COPIED)
                ? OptionalInt.of(executionContext.getInt(CODE_FILES_NOT_COPIED))
                : OptionalInt.empty();
    }

    /**
     * Records the plugins whose drawing failed in the tree this invocation wrote, in the order the drawing told them,
     * for the closing line: each a name of ours and the simple name of a type, never a message (ADR-333 §11).
     */
    void recordRenderingsNotDrawn(List<NextAction.RenderingNotDrawn> renderings) {
        executionContext.putString(
                RENDERINGS_NOT_DRAWN,
                renderings.stream()
                        .map(rendering -> rendering.plugin() + ":" + rendering.exceptionType())
                        .collect(Collectors.joining("\n")));
    }

    /** The plugins {@link #recordRenderingsNotDrawn} recorded; none where none was recorded. */
    List<NextAction.RenderingNotDrawn> renderingsNotDrawn() {
        String recorded = executionContext.getString(RENDERINGS_NOT_DRAWN, "");
        if (recorded.isEmpty()) {
            return List.of();
        }
        return recorded.lines()
                .map(line -> new NextAction.RenderingNotDrawn(
                        line.substring(0, line.indexOf(':')), line.substring(line.indexOf(':') + 1)))
                .toList();
    }

    /**
     * Records how many clusters stand without writing in the run whose generation step this invocation ended on
     * recorded finished, for the account (ADR-319 §5.2). Written at most once, by the generation step.
     */
    void recordClustersStanding(int clusters) {
        executionContext.putInt(CLUSTERS_STANDING, clusters);
    }

    /** The count {@link #recordClustersStanding} recorded; 0 where none was recorded. */
    int clustersStanding() {
        return executionContext.getInt(CLUSTERS_STANDING, 0);
    }

    /**
     * Records whether the generation step's work under its run is recorded finished, or was found so, and how many
     * clusters are left unwritten for each reason, for the closing line (ADR-479 §3, §4).
     */
    void recordWhatIsLeftUnwritten(boolean workFinished, NextAction.UnwrittenReasons reasons) {
        executionContext.putString(WORK_FINISHED, String.valueOf(workFinished));
        executionContext.putInt(UNWRITTEN_TURNED_DOWN_TWICE, reasons.turnedDownTwice());
        executionContext.putInt(UNWRITTEN_TURNED_DOWN_ONCE, reasons.turnedDownOnce());
        executionContext.putInt(UNWRITTEN_TOO_LONG, reasons.tooLong());
        executionContext.putInt(UNWRITTEN_NOTHING_READ, reasons.nothingRead());
    }

    /** Whether the work is recorded finished; true where {@link #recordWhatIsLeftUnwritten} recorded nothing. */
    boolean workIsFinished() {
        return Boolean.parseBoolean(executionContext.getString(WORK_FINISHED, "true"));
    }

    /** The counts {@link #recordWhatIsLeftUnwritten} recorded; none where it recorded nothing. */
    NextAction.UnwrittenReasons unwrittenReasons() {
        return new NextAction.UnwrittenReasons(
                executionContext.getInt(UNWRITTEN_TURNED_DOWN_TWICE, 0),
                executionContext.getInt(UNWRITTEN_TURNED_DOWN_ONCE, 0),
                executionContext.getInt(UNWRITTEN_TOO_LONG, 0),
                executionContext.getInt(UNWRITTEN_NOTHING_READ, 0));
    }

    /** The run this invocation minted or continued for {@code stage}, if it has run yet this invocation. */
    Optional<RunId> runOf(String stage) {
        return Optional.ofNullable(executionContext.getString(KEY_PREFIX + stage, null)).map(RunId::new);
    }
}
