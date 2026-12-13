package io.algernon.vespera;

/**
 * Links from a test to the decision it exists because of, for {@code @Link(type = "adr")}.
 *
 * <p>Why a constant per decision rather than an {@code allure.link.adr.pattern}: a pattern
 * substitutes one value into a URL, and an ADR file is named {@code NNNN-its-title.md}. The id
 * alone does not produce the path, so the id-to-file map has to exist somewhere — here, as the
 * docs renderer keeps its own copy read out of the ledger table.
 *
 * <p>Add an entry when a test needs one. A dead link here is a decision that was renamed, which is
 * worth noticing.
 *
 * <p>That the decision travels as a link at all, rather than as an id in a name a stranger has to
 * read, is ADR-052.
 *
 * <p>Lives in the root package for the same reason as {@link TestSteps}: a package of its own would
 * read as a further module to {@code ApplicationModules}, and {@code ModuleBoundariesTest} would
 * fail on it.
 */
public final class Adr {

    private static final String FILE = "https://github.com/algernon28/vespera/blob/main/docs/adr/";

    /** ADR-006 — census: measure before judging. */
    public static final String CENSUS_MEASURES_BEFORE_JUDGING = FILE + "0006-census-measure-before-judging.md";

    /** ADR-010 — extraction via Docling, with scanned PDFs in scope. */
    public static final String EXTRACTION_VIA_DOCLING = FILE + "0010-extraction-via-docling-scanned-pdfs-in-scope.md";

    /** ADR-011 — managed containers: the tool owns its sidecars. */
    public static final String THE_TOOL_OWNS_ITS_SIDECARS =
            FILE + "0011-managed-containers-the-tool-owns-its-sidecars.md";

    /** ADR-012 — the extraction engine is configurable: the serving runtime is config, not code. */
    public static final String EXTRACTION_ENGINE_IS_CONFIGURABLE =
            FILE + "0012-extraction-engine-is-configurable.md";

    /** ADR-013 — Ollama is the default extraction engine, and serves locally. */
    public static final String OLLAMA_IS_THE_DEFAULT_ENGINE = FILE + "0013-ollama-is-the-default-engine.md";

    /** ADR-015 — identity is a surrogate key per file occurrence. */
    public static final String IDENTITY_IS_A_SURROGATE_KEY =
            FILE + "0015-identity-is-a-surrogate-key-per-file-occurrence.md";

    /** ADR-018 — stage 4 uses MinHash with LSH banding. */
    public static final String STAGE_4_USES_MINHASH_WITH_LSH_BANDING =
            FILE + "0018-stage-4-uses-minhash-with-lsh-banding.md";

    /**
     * ADR-020 — the relevance scoring function: score = max over seeds of (mean top-3 chunk
     * similarity), storing which seed won.
     */
    public static final String RELEVANCE_SCORING_FUNCTION = FILE + "0020-relevance-scoring-function.md";

    /** ADR-029 — chunking: structure-first, with a measured LLM fallback. */
    public static final String CHUNKING_STRUCTURE_FIRST_WITH_A_MEASURED_LLM_FALLBACK =
            FILE + "0029-chunking-structure-first-with-a-measured-llm-fallback.md";

    /**
     * ADR-037 — the Spring Modulith event publication registry is dropped, and {@code starter-core} is
     * retained for boundary checks. The decision that keeps Modulith on the classpath at all, and so the
     * one that makes a boundary test possible.
     */
    public static final String MODULITH_RETAINED_FOR_BOUNDARY_CHECKS =
            FILE + "0037-spring-modulith-event-publication-registry-dropped.md";

    /** ADR-038 — shingling moves to stage 3; boilerplate is detected before it distorts anything. */
    public static final String SHINGLING_MOVES_TO_STAGE_3 =
            FILE + "0038-shingling-moves-to-stage-3-boilerplate-detected-before-it-distorts-anything.md";

    /** ADR-040 — modules are capability-shaped, not stage-shaped. */
    public static final String MODULES_ARE_CAPABILITY_SHAPED =
            FILE + "0040-modules-are-capability-shaped-not-stage-shaped.md";

    /** ADR-041 — the ledger owns identity and verdicts; capabilities own their own tables. */
    public static final String LEDGER_OWNS_IDENTITY_AND_VERDICTS =
            FILE + "0041-ledger-owns-identity-and-verdicts-capabilities-own-their-own-tables.md";

    /** ADR-044 — the bake-off re-chunks per candidate model. */
    public static final String THE_BAKE_OFF_RE_CHUNKS_PER_CANDIDATE_MODEL =
            FILE + "0044-the-bake-off-re-chunks-per-candidate-model.md";

    /** ADR-045 — clustering runs within each seed partition, never corpus-wide. */
    public static final String CLUSTERING_RUNS_WITHIN_EACH_SEED_PARTITION =
            FILE + "0045-clustering-runs-within-each-seed-partition.md";

    /** ADR-047 — the pipeline never blocks. */
    public static final String THE_PIPELINE_NEVER_BLOCKS = FILE + "0047-the-pipeline-never-blocks.md";

    /** ADR-048 — walk and run identity: a walk owns occurrences, a run owns verdicts. */
    public static final String WALK_AND_RUN_IDENTITY = FILE + "0048-walk-and-run-identity.md";

    /**
     * ADR-050 — the pipeline has exclusive access to the corpus. Also the record that scopes the
     * excludes-nothing claim: the walk is accountable for every entry beneath the root it was given,
     * and cannot know whether that tree is the whole archive.
     */
    public static final String PIPELINE_HAS_EXCLUSIVE_ACCESS =
            FILE + "0050-the-pipeline-has-exclusive-access-to-the-corpus.md";

    /** ADR-051 — a file occurrence is identified by its path relative to the corpus root. */
    public static final String OCCURRENCE_IDENTIFIED_BY_RELATIVE_PATH =
            FILE + "0051-a-file-occurrence-is-identified-by-its-path-relative-to-the-corpus-root.md";

    /** ADR-052 — the test report is written for a reader outside the project. */
    public static final String THE_REPORT_IS_WRITTEN_FOR_AN_OUTSIDE_READER =
            FILE + "0052-the-test-report-is-written-for-a-reader-outside-the-project.md";

    /** ADR-053 — the walk anomaly vocabulary is three kinds. */
    public static final String WALK_ANOMALY_VOCABULARY_IS_THREE_KINDS =
            FILE + "0053-the-walk-anomaly-vocabulary-is-three-kinds.md";

    /** ADR-054 — a corpus is its root path; the database lives in a configured working directory. */
    public static final String CORPUS_IS_ITS_ROOT_PATH =
            FILE + "0054-a-corpus-is-its-root-path-the-database-lives-in-a-configured-working-directory.md";

    /** ADR-055 — a walk is resumed under its own id until it finishes. */
    public static final String A_WALK_IS_RESUMED_UNDER_ITS_OWN_ID =
            FILE + "0055-a-walk-is-resumed-under-its-own-id-until-it-finishes.md";

    /** ADR-056 — excludes nothing is checked by reconciliation at finish. */
    public static final String EXCLUDES_NOTHING_IS_RECONCILED =
            FILE + "0056-excludes-nothing-is-checked-by-reconciliation-at-finish.md";

    /** ADR-057 — the verdict vocabulary is eight values, a closed enum edited by a pull request. */
    public static final String VERDICT_VOCABULARY_IS_EIGHT_VALUES =
            FILE + "0057-the-verdict-vocabulary-is-eight-values-a-closed-enum-edited-by-a-pr.md";

    /** ADR-058 — a stage implementation version is the last commit touching its module. */
    public static final String IMPLEMENTATION_VERSION_IS_THE_LAST_COMMIT =
            FILE + "0058-a-stages-implementation-version-is-the-last-commit-touching-its-module.md";

    /** ADR-059 — schema version is one row per module, checked and refused independently. */
    public static final String SCHEMA_VERSION_IS_ONE_ROW_PER_MODULE =
            FILE + "0059-schema-version-is-one-row-per-module-checked-and-refused-independently.md";

    /** ADR-060 — survivors is a ledger-owned item reader, not a view. */
    public static final String SURVIVORS_IS_AN_ITEM_READER =
            FILE + "0060-survivors-is-a-ledger-owned-item-reader-not-a-view.md";

    /** ADR-061 — the profile is YAML, typed Java records, one object per value. */
    public static final String PROFILE_IS_YAML_TYPED_RECORDS =
            FILE + "0061-the-profile-is-yaml-typed-java-records-one-object-per-value.md";

    /** ADR-062 — census merges new profile keys and never touches an existing value. */
    public static final String CENSUS_MERGES_AND_NEVER_OVERWRITES =
            FILE + "0062-census-merges-new-profile-keys-and-never-touches-an-existing-value.md";

    /** ADR-063 — census fixtures are generated in-test; scale is measured, not tested. */
    public static final String FIXTURES_ARE_GENERATED_IN_TEST =
            FILE + "0063-census-fixtures-are-generated-in-test-scale-is-measured-not-tested.md";

    /** ADR-064 — the walk instrument generalizes; a seed folder is walked too. */
    public static final String THE_WALK_INSTRUMENT_GENERALIZES =
            FILE + "0064-the-walk-instrument-generalizes-a-seed-folder-is-walked-too.md";

    /** ADR-065 — the walk algorithm is tested on an in-memory filesystem; identity stays on NTFS. */
    public static final String WALK_ALGORITHM_ON_AN_IN_MEMORY_FILESYSTEM =
            FILE + "0065-the-walk-algorithm-is-tested-on-an-in-memory-filesystem-identity-stays-on-ntfs.md";

    /** ADR-066 — the command line names the root; configuration is the fallback. */
    public static final String THE_COMMAND_LINE_NAMES_THE_ROOT =
            FILE + "0066-the-command-line-names-the-root-configuration-is-the-fallback.md";

    /** ADR-067 — content identity is a SHA-256 hash in corpus, computed within size-matched groups. */
    public static final String CONTENT_IDENTITY_IS_A_SHA_256_HASH =
            FILE + "0067-content-identity-is-a-sha-256-hash-in-corpus-computed-within-size-matched-groups.md";

    /** ADR-068 — broken is a cross-format floor plus per-format structural checks, no new dependency. */
    public static final String BROKEN_IS_A_CROSS_FORMAT_FLOOR_PLUS_PER_FORMAT_CHECKS =
            FILE + "0068-broken-is-a-cross-format-floor-plus-per-format-structural-checks-no-new-dependency.md";

    /** ADR-069 — a duplicate set resolves by earliest creation time, then path. */
    public static final String DUPLICATE_SET_RESOLVES_BY_EARLIEST_CREATION_TIME =
            FILE + "0069-a-duplicate-set-resolves-by-earliest-creation-time-then-path.md";

    /**
     * ADR-070 — extraction-failed splits on Docling's status, and degenerate output is a two-tier
     * floor. The record of which response fields carry the signal: {@code status}, {@code errors[]},
     * {@code confidence}, and a cache holding the whole response rather than extracted text.
     */
    public static final String EXTRACTION_FAILED_SPLITS_ON_DOCLINGS_STATUS =
            FILE + "0070-extraction-failed-splits-on-doclings-status-degenerate-output-is-a-two-tier-floor.md";

    /** ADR-071 — Docling's invocation contract: one sync call, a local timeout, two streak breakers. */
    public static final String DOCLING_INVOCATION_CONTRACT_IS_ONE_SYNC_CALL = FILE
            + "0071-doclings-invocation-contract-is-one-sync-call-a-local-timeout-and-two-consecutive-streak-breakers.md";

    /**
     * ADR-073 — stage 2 writes the derived-metric columns; tokenizer- and shingle-dependent values
     * live under their own identity. Settles the shingle table's key, granularity as a code default,
     * and that a stage's implementation version spans every module its pass writes into.
     */
    public static final String STAGE_2_WRITES_DERIVED_METRICS = FILE
            + "0073-stage-2-writes-the-derived-metric-columns-tokenizer-and-shingle-dependent-values-live-under-their-own-identity.md";

    /**
     * ADR-074 — stage 3 measures shingle document frequency; a boilerplate floor ships unset. The
     * decision settled by #58: the document-frequency pass over stage-2 survivors, the omission rule
     * for singleton hashes, the corpus-size denominator, and {@code boilerplateDocumentFrequencyFloor}
     * shipping unset per observe-before-enforce.
     */
    public static final String STAGE_3_MEASURES_SHINGLE_DOCUMENT_FREQUENCY = FILE
            + "0074-stage-3-measures-shingle-document-frequency-a-boilerplate-floor-ships-unset.md";

    /** ADR-075 — stage 3 writes a confidence-distribution report that calibrates tier 2. */
    public static final String STAGE_3_WRITES_A_CONFIDENCE_DISTRIBUTION_REPORT = FILE
            + "0075-stage-3-writes-a-confidence-distribution-report-that-calibrates-tier-2.md";

    /**
     * ADR-076 — exception types are named for the fault, and end in {@code Exception}. Also settles
     * what an exception message may say: the event, never the rule that fired and never a repeat of
     * the chained cause.
     */
    public static final String EXCEPTION_TYPES_ARE_NAMED_FOR_THE_FAULT =
            FILE + "0076-exception-types-are-named-for-the-fault-and-end-in-exception.md";

    /**
     * ADR-077 — a regenerated measurement is a fresh row set under its own run id, not an overwritten
     * table. Amends ADR-075's "Regenerated every run" clause for {@code confidence_distribution}; the
     * HTML file it also names is still overwritten in place.
     */
    public static final String A_REGENERATED_MEASUREMENT_IS_KEYED_PER_RUN =
            FILE + "0077-a-regenerated-measurement-is-a-fresh-row-set-under-its-own-run-id.md";

    /**
     * ADR-078 — tier 2 is a floor on the mean confidence score; {@code low_score} is not distributed.
     * Amends ADR-070's tier-2 definition and ADR-075's Decision sentence, both of which left the
     * threshold open to the worst-page score as well as the mean.
     */
    public static final String TIER_2_IS_A_FLOOR_ON_THE_MEAN_CONFIDENCE_SCORE = FILE
            + "0078-tier-2-is-a-floor-on-the-mean-confidence-score-low-score-is-not-distributed.md";

    /**
     * ADR-079 — {@code redundant-with} covers near-duplication and containment, and the fuller
     * rendering survives. Also fixes the direction: the contained document is redundant with its
     * container, never the reverse.
     */
    public static final String REDUNDANT_WITH_COVERS_NEAR_DUPLICATION_AND_CONTAINMENT = FILE
            + "0079-redundant-with-covers-near-duplication-and-containment-the-fuller-rendering-survives.md";

    /**
     * ADR-080 — the boilerplate floor is a gate, applied before signatures are computed. Also settles
     * that an absent {@code shingle_document_frequency} row is never boilerplate, and that an
     * all-boilerplate document is empty rather than redundant.
     */
    public static final String THE_BOILERPLATE_FLOOR_IS_A_GATE =
            FILE + "0080-the-boilerplate-floor-is-a-gate-applied-before-signatures-are-computed.md";

    /**
     * ADR-081 — MinHash retrieves, shingle sets judge; 128 permutations in 16 bands, and containment
     * gets its own index over each document's rarest shared shingles.
     */
    public static final String MINHASH_RETRIEVES_SHINGLE_SETS_JUDGE =
            FILE + "0081-minhash-retrieves-shingle-sets-judge-128-permutations-in-16-bands.md";

    /**
     * ADR-082 — stage 4 judges on its first run; its thresholds are code defaults, and it ships no
     * report. Also settles that only the pairs behind a verdict are stored.
     */
    public static final String STAGE_4_JUDGES_ON_ITS_FIRST_RUN = FILE
            + "0082-stage-4-judges-on-its-first-run-its-thresholds-are-code-defaults-and-it-ships-no-report.md";

    /**
     * ADR-083 — the seed set is extracted by stage 5, and an unusable seed is recorded rather than
     * gated on: no verdict is ever written against a seed occurrence, and scoring proceeds against
     * whatever survived extraction.
     */
    public static final String THE_SEED_SET_IS_EXTRACTED_BY_STAGE_5 = FILE
            + "0083-the-seed-set-is-extracted-by-stage-5-and-an-unusable-seed-is-recorded-not-a-gate.md";

    /**
     * ADR-084 — the embedding model is a profile gate, and a vector carries its whole embedder
     * identity rather than only the model's name.
     */
    public static final String THE_EMBEDDING_MODEL_IS_A_PROFILE_GATE = FILE
            + "0084-the-embedding-model-is-a-profile-gate-and-a-vector-carries-its-whole-embedder-identity.md";

    /**
     * ADR-085 — vectors live in a content-addressed SQLite cache with no run id, and the pairwise
     * distance matrix is never materialised.
     */
    public static final String VECTORS_LIVE_IN_SQLITE = FILE
            + "0085-vectors-live-in-sqlite-and-the-pairwise-matrix-is-never-materialised.md";

    /**
     * ADR-086 — how far the seed set resembles the survivors it will be scored against is measured
     * before the embedding model is named, and reported rather than enforced: no verdict, no gate, no
     * single summarising figure.
     */
    public static final String SEED_CORPUS_MISMATCH_IS_MEASURED_AND_REPORTED = FILE
            + "0086-seed-corpus-mismatch-is-measured-before-the-model-gate-and-reported-never-enforced.md";

    /** ADR-087 — clusters are modularity communities over a k-nearest-neighbour graph, built in blocks. */
    public static final String CLUSTERS_ARE_MODULARITY_COMMUNITIES = FILE
            + "0087-clusters-are-modularity-communities-over-a-k-nearest-neighbour-graph-built-in-blocks.md";

    /**
     * ADR-088 — the relevance threshold is read off a stratified sample of sixty labels, and an unset
     * floor does not stop the run.
     */
    public static final String RELEVANCE_THRESHOLD_IS_SIXTY_LABELS = FILE
            + "0088-the-relevance-threshold-is-read-off-a-stratified-sample-of-sixty-labels-and-an-unset-floor-does-not-stop-the-run.md";

    /**
     * ADR-089 — a stage's run names the immediately preceding stage's run upstream, because blocking
     * verdicts are cumulative across runs, so any pass over survivors is determined by every
     * verdict-writing run before it. A verdict-free stage stays in the chain.
     */
    public static final String A_RUN_NAMES_ITS_IMMEDIATE_PREDECESSOR_UPSTREAM = FILE
            + "0089-a-stages-run-names-the-immediately-preceding-stages-run-upstream-because-verdicts-are-cumulative.md";

    /**
     * ADR-090 — the extractor identity is the sidecar's version map and the options the client sends,
     * never its URL.
     */
    public static final String THE_EXTRACTOR_IDENTITY_IS_THE_VERSION_MAP = FILE
            + "0090-the-extractor-identity-is-the-sidecars-version-map-and-the-options-the-client-sends-never-its-url.md";

    /**
     * ADR-091 — there is no tokenizer: the runtime counts tokens behind {@code truncate: false}, the
     * chunker enforces a deterministic word budget, and the embedder identity is what Ollama reports
     * plus what we send.
     */
    public static final String THERE_IS_NO_TOKENIZER = FILE
            + "0091-there-is-no-tokenizer-the-runtime-counts-tokens-and-the-embedder-identity-is-what-ollama-reports.md";

    /**
     * ADR-092 — the seed side of the mismatch comparison is measured by seed extraction, under the
     * measurement run: a seed carries an {@code extraction_metric} row of its own, that row is never
     * read as a verdict, and the compared population is the seeds that would actually be scored.
     */
    public static final String THE_SEED_SIDE_IS_MEASURED_BY_SEED_EXTRACTION = FILE
            + "0092-the-seed-side-of-the-mismatch-comparison-is-measured-by-seed-extraction-under-the-measurement-run.md";

    /**
     * ADR-093 — logging is explicit and process-scoped: console plus a rolling file, every step and
     * every occurrence at INFO, and stage progress on a percentage/count cadence where a denominator
     * exists.
     */
    public static final String LOGGING_IS_EXPLICIT_AND_PROCESS_SCOPED = FILE
            + "0093-logging-is-explicit-and-process-scoped-console-plus-rolling-file-per-item-and-per-step-at-info.md";

    /**
     * ADR-094 — stage 1 decides what a file is from its bytes: one prefix read and signature tests in
     * a fixed order, with the filename admitted only to narrow within a class the bytes already
     * fixed, never to decide one and never to reach the {@code broken} verdict.
     */
    public static final String FORMAT_IS_DECIDED_FROM_THE_BYTES =
            FILE + "0094-stage-1-decides-what-a-file-is-from-its-bytes-the-extension-may-only-narrow-within-that-class.md";

    /**
     * ADR-095 — the detected format and its optional subtype are a stage-1 output keyed by occurrence
     * and run, and content matching no known format earns no verdict until the format mix has been
     * measured.
     */
    public static final String DETECTED_FORMAT_IS_A_STAGE_1_OUTPUT = FILE
            + "0095-the-detected-format-is-a-stage-1-output-and-unrecognised-content-earns-no-verdict-until-the-mix-is-measured.md";

    /** ADR-096 — k retains neighbours regardless of distance, so the retained-edge similarities are reported. */
    public static final String K_RETAINS_NEIGHBOURS_REGARDLESS_OF_DISTANCE = FILE
            + "0096-k-retains-neighbours-regardless-of-distance-so-the-retained-edge-similarities-are-reported.md";

    /** ADR-097 — a relevance label is keyed by the document's path and the seed set, not by the occurrence. */
    public static final String A_LABEL_IS_KEYED_BY_PATH_AND_SEED_SET = FILE
            + "0097-a-relevance-label-is-keyed-by-the-documents-path-and-the-seed-set-not-by-the-occurrence.md";

    /**
     * ADR-098 — getting from a folder to a curated archive is four invocations, and the operator is
     * told the next value rather than the stage they are at.
     */
    public static final String FOUR_INVOCATIONS_AND_THE_NEXT_VALUE = FILE
            + "0098-getting-from-a-folder-to-a-curated-archive-is-four-invocations-and-the-operator-is-told-the-next-value-not-the-stage.md";

    /**
     * ADR-099 — a stage's upstream run is looked up by stage and walk, not recomputed, and two
     * candidates stop the run.
     */
    public static final String AN_UPSTREAM_IS_LOOKED_UP_AND_TWO_CANDIDATES_STOP_THE_RUN = FILE
            + "0099-a-stages-upstream-run-is-looked-up-by-stage-and-walk-not-recomputed-and-two-candidates-stop-the-run.md";

    /**
     * ADR-100 — Docling reads the bytes too, so stage 2 sends a canonical extension derived from the
     * detected format and nothing else.
     */
    public static final String DOCLING_READS_THE_BYTES_TOO = FILE
            + "0100-docling-reads-the-bytes-too-so-stage-2-sends-a-canonical-extension-derived-from-the-detected-format-and-nothing-else.md";

    /**
     * ADR-101 — the run ends at the generated documents; there is no publication stage and no
     * publication target.
     */
    public static final String THE_RUN_ENDS_AT_THE_GENERATED_DOCUMENTS = FILE
            + "0101-the-run-ends-at-the-generated-documents-there-is-no-publication-stage-and-no-publication-target.md";

    /** ADR-103 — the deliverable is a Markdown tree in the working directory, one tree per run id. */
    public static final String THE_DELIVERABLE_IS_A_MARKDOWN_TREE_PER_RUN = FILE
            + "0103-the-deliverable-is-a-markdown-tree-in-the-working-directory-one-tree-per-run-id.md";

    /** ADR-104 — the surviving originals stay where they are and the deliverable references them. */
    public static final String THE_ORIGINALS_STAY_WHERE_THEY_ARE_AND_ARE_REFERENCED =
            FILE + "0104-the-surviving-originals-stay-where-they-are-and-the-deliverable-references-them.md";

    /** ADR-105 — stage 6a names the arrangement stage 5 already built, and {@code unattributed} is struck. */
    public static final String STAGE_6A_NAMES_THE_ARRANGEMENT_STAGE_5_BUILT = FILE
            + "0105-stage-6a-names-the-arrangement-stage-5-already-built-and-unattributed-is-struck.md";

    /** ADR-106 — a cluster gets a derived label from 6a and a generated title from 6b. */
    public static final String A_CLUSTER_GETS_A_DERIVED_LABEL_AND_A_GENERATED_TITLE =
            FILE + "0106-a-cluster-gets-a-derived-label-from-6a-and-a-generated-title-from-6b.md";

    /**
     * ADR-107 — the arrangement gate approves a named 6a run, and the operator's path becomes five
     * invocations.
     */
    public static final String THE_ARRANGEMENT_GATE_APPROVES_A_NAMED_RUN = FILE
            + "0107-the-arrangement-gate-approves-a-named-6a-run-and-the-path-becomes-five-invocations.md";

    /**
     * ADR-108 — 6b sends one exemplar-first call per cluster, each document contributing its leading
     * chunk, and verifies every response.
     */
    public static final String SIX_B_SENDS_ONE_EXEMPLAR_FIRST_CALL_PER_CLUSTER =
            FILE + "0108-6b-sends-one-exemplar-first-call-per-cluster-and-verifies-every-response.md";

    /**
     * ADR-109 — a citation is an exemplar ordinal minted for one call, and the check is that it is in
     * range.
     */
    public static final String A_CITATION_IS_AN_ORDINAL_MINTED_FOR_ONE_CALL = FILE
            + "0109-a-citation-is-an-exemplar-ordinal-minted-for-one-call-and-the-check-is-that-it-is-in-range.md";

    /** ADR-110 — pipeline hands synthesis its inputs, so the module rule gains no second exception. */
    public static final String PIPELINE_HANDS_SYNTHESIS_ITS_INPUTS = FILE
            + "0110-pipeline-hands-synthesis-its-inputs-so-the-module-rule-gains-no-second-exception.md";

    /**
     * ADR-111 — a cluster fault is a row in synthesis, and a re-run under the same id repairs rather
     * than regenerates.
     */
    public static final String A_CLUSTER_FAULT_IS_A_ROW_IN_SYNTHESIS = FILE
            + "0111-a-cluster-fault-is-a-row-in-synthesis-and-a-re-run-under-the-same-id-repairs-rather-than-regenerates.md";

    /**
     * ADR-112 — the arrangement is ordered by partition size and cluster mean score, and the path
     * carries the order.
     */
    public static final String THE_ARRANGEMENT_IS_ORDERED_BY_SIZE_AND_MEAN_SCORE = FILE
            + "0112-the-arrangement-is-ordered-by-partition-size-and-cluster-mean-score-and-the-path-carries-the-order.md";

    /**
     * ADR-114 — the generation model is named in application configuration with a code default,
     * overridable in the profile, and is not a gate.
     */
    public static final String THE_GENERATION_MODEL_IS_CONFIGURATION_WITH_A_DEFAULT = FILE
            + "0114-the-generation-model-is-named-in-application-configuration-with-a-code-default-and-is-not-a-gate.md";

    /**
     * ADR-115 — a re-walk that observed nothing new is discarded, and a run is continued under its
     * own id.
     */
    public static final String A_REPEATED_OBSERVATION_IS_DISCARDED_AND_A_RUN_IS_CONTINUED = FILE
            + "0115-a-re-walk-that-observed-nothing-new-is-discarded-and-a-run-is-continued-under-its-own-id.md";

    /**
     * ADR-116 — a run's completion is recorded per step, because several steps share one run.
     */
    public static final String A_RUNS_COMPLETION_IS_RECORDED_PER_STEP = FILE
            + "0116-a-runs-completion-is-recorded-per-step-because-several-steps-share-one-run.md";

    /**
     * ADR-117 — the relevance floor joins the scoring run's identity, so a changed threshold is a
     * different run.
     */
    public static final String THE_RELEVANCE_FLOOR_JOINS_THE_SCORING_RUNS_IDENTITY = FILE
            + "0117-the-relevance-floor-joins-the-scoring-runs-identity-so-a-changed-threshold-is-a-different-run.md";

    /**
     * ADR-118 — the answers a person gave never join a run's identity, so the two steps that read
     * them record no completion.
     */
    public static final String THE_ANSWERS_NEVER_JOIN_A_RUNS_IDENTITY = FILE
            + "0118-the-answers-a-person-gave-never-join-a-runs-identity-so-the-two-steps-that-read-them-record-no-completion.md";

    /**
     * ADR-119 — {@code Profile}'s constructor overloads are deleted, and the convenience they bought
     * moves to a test fixture.
     */
    public static final String PROFILE_HAS_ONE_CONSTRUCTOR = FILE
            + "0119-profiles-constructor-overloads-are-deleted-and-the-convenience-they-bought-moves-to-a-test-fixture.md";

    /**
     * ADR-120 — a profile value's type is its key's, and an unreadable value is a third state beside
     * unset.
     */
    public static final String A_PROFILE_VALUE_IS_TYPED_AND_UNREADABLE_IS_A_THIRD_STATE = FILE
            + "0120-a-profile-values-type-is-its-keys-and-an-unreadable-value-is-a-third-state-beside-unset.md";

    /**
     * ADR-121 — a window with no room for documents is refused, and no call is ever made with none.
     */
    public static final String A_WINDOW_WITH_NO_ROOM_IS_REFUSED = FILE
            + "0121-a-window-with-no-room-for-documents-is-refused-and-no-call-is-ever-made-with-none.md";

    /**
     * ADR-122 — the vocabulary binds every name this project gives itself, and leaves the prose
     * rendered for a reader outside it alone.
     */
    public static final String THE_VOCABULARY_BINDS_OUR_NAMES_NOT_RENDERED_PROSE = FILE
            + "0122-the-vocabulary-binds-our-names-not-the-prose-rendered-for-an-outside-reader.md";

    /**
     * ADR-123 — an answer carrying nothing is a schema violation, and only guaranteed response fields
     * are dereferenced.
     */
    public static final String AN_ANSWER_CARRYING_NOTHING_IS_A_SCHEMA_VIOLATION = FILE
            + "0123-an-answer-carrying-nothing-is-a-schema-violation-and-only-guaranteed-response-fields-are-dereferenced.md";

    /**
     * ADR-124 — both fields of a parsed answer are required, and missing writing is a schema violation
     * rather than an uncited one.
     */
    public static final String BOTH_FIELDS_OF_A_PARSED_ANSWER_ARE_REQUIRED = FILE
            + "0124-both-fields-of-a-parsed-answer-are-required-and-missing-writing-is-a-schema-violation-rather-than-an-uncited-one.md";

    /**
     * ADR-125 — an absent title and a blank one are told apart by what each left on disk, and
     * ADR-124's owed guarantee is spent.
     */
    public static final String AN_ABSENT_TITLE_AND_A_BLANK_ONE_ARE_TOLD_APART = FILE
            + "0125-an-absent-title-and-a-blank-one-are-told-apart-by-what-each-left-on-disk.md";

    /**
     * ADR-126 — the generator identity's wiring is pinned at the invocation, and the serving engine's
     * double can refuse.
     */
    public static final String THE_GENERATOR_IDENTITYS_WIRING_IS_PINNED_AT_THE_INVOCATION = FILE
            + "0126-the-generator-identitys-wiring-is-pinned-at-the-invocation-and-the-serving-engines-double-can-refuse.md";

    /**
     * ADR-127 - a wait on a contended database lock is SQLite's busy timeout in the URL, not
     * Hikari's connection timeout, which waits for a connection from the pool instead.
     */
    public static final String A_DATABASE_LOCK_WAIT_IS_SQLITES_BUSY_TIMEOUT = FILE
            + "0127-a-database-lock-is-waited-out-by-sqlites-busy-timeout-not-by-hikaris-connection-timeout.md";

    /**
     * ADR-128 - okio is pinned to the version okhttp declares, and a dependency scan belongs in CI.
     * The pin answers CVE-2023-3635, which the okio 2.10.0 that Maven's nearest-wins was selecting
     * carried; the scan decision says a finding is surfaced in CI as an advisory rather than a gate.
     */
    public static final String OKIO_IS_PINNED_AND_A_DEPENDENCY_SCAN_BELONGS_IN_CI = FILE
            + "0128-okio-is-pinned-to-the-version-okhttp-declares-and-a-dependency-scan-belongs-in-ci.md";

    /**
     * ADR-133 — the exemplars one call sent are recorded, and a cluster file numbers its membership
     * from that record rather than deriving relevance-score order a second time.
     */
    public static final String THE_EXEMPLARS_ONE_CALL_SENT_ARE_RECORDED = FILE
            + "0133-the-exemplars-one-call-sent-are-recorded-and-a-cluster-file-numbers-its-membership-from-that-record.md";

    /**
     * ADR-134 — a line break in a value written into the deliverable is folded to a space rather than
     * escaped or emitted as {@code <br>}, and three escaping rules stand in {@code Deliverable}
     * because there are three surroundings, which is not the duplication ADR-130 consolidated. Also
     * records the ASCII-only whitespace class as a decision, and keeps the backslash in the cell rule
     * on the ground that a rule inserting its own escape character must escape that character first.
     */
    public static final String A_BREAK_IS_FOLDED_AND_THREE_ESCAPING_RULES_STAND = FILE
            + "0134-a-line-break-in-a-value-is-folded-and-three-escaping-rules-stand-because-there-are-three-surroundings.md";

    /**
     * ADR-135 — a membership entry links by a path relative to its own cluster file, or carries no
     * link at all where no relative path exists, and never an absolute {@code file:} target; ADR-103's
     * test binds through the renderer; the {@code <a id>} citation anchor stands because its failure
     * has no replacement and the link's does.
     */
    public static final String A_MEMBERSHIP_ENTRY_LINKS_RELATIVELY_OR_NOT_AT_ALL = FILE
            + "0135-a-membership-entry-links-relatively-or-does-not-link-at-all-and-the-citation-anchor-stands.md";

    /**
     * ADR-136 -- the angle bracket and the ampersand are backslash-escaped rather than written as HTML
     * entities, in the cell rule, the membership rule and a new heading rule; the heading becomes a
     * fourth surrounding under ADR-134's own rule, and the CSV manifest is left alone because it
     * answers to a parser rather than to a reader.
     */
    public static final String THE_ANGLE_BRACKET_AND_THE_AMPERSAND_ARE_ESCAPED = FILE
            + "0136-the-angle-bracket-and-the-ampersand-are-backslash-escaped-and-the-heading-becomes-a-fourth-surrounding.md";

    /**
     * ADR-137 -- a membership entry's destination percent-encodes the ampersand as {@code %26}, joining
     * the {@code %28} and {@code %29} already written there, because a renderer decodes an entity
     * reference in a link destination as much as anywhere else; and the destination is counted as a
     * fifth surrounding, its rule escaping by percent-encoding because it answers to a resolver where
     * the three Markdown positions answer to a reader and the CSV to a parser.
     */
    public static final String A_DESTINATIONS_AMPERSAND_IS_PERCENT_ENCODED = FILE
            + "0137-a-destinations-ampersand-is-percent-encoded-and-the-destination-is-a-fifth-surrounding.md";

    /**
     * ADR-138 -- the two brackets are backslash-escaped in the heading rule and the cell rule as well,
     * unconditionally rather than only where what follows would close a link, because a link and an
     * image both form in an ATX heading and in a table cell; and the link-text rule stops escaping them
     * a second time, becoming a call to the cell rule, since a rule that escapes what another has just
     * inserted destroys the link it was written to keep whole. Amends the two false sentences ADR-136
     * carries about the heading's brackets and about {@code onOneLine}'s callers.
     */
    public static final String A_BRACKET_IS_ESCAPED_IN_EVERY_SURROUNDING_A_VALUE_IS_READ_IN = FILE
            + "0138-a-bracket-is-escaped-in-every-surrounding-a-value-is-read-in-and-the-link-text-stops-being-a-rule-of-its-own.md";

    /**
     * ADR-139 -- a conversion the converter refused leaves a row of its own, written from memory at the
     * end of the step rather than inside the chunk transaction a skip rolls back; and a step that went
     * on to complete resolves every such row into {@code extraction-failed}, because the sidecar having
     * answered for the neighbouring occurrences is the evidence that the refusal was about this file.
     * The failure stays a Spring Batch skip, so ADR-071's streak counts what it always counted.
     */
    public static final String A_REFUSED_CONVERSION_LEAVES_A_FAULT_ROW = FILE
            + "0139-a-refused-conversion-leaves-a-fault-row-and-a-step-that-completed-resolves-it-into-a-verdict.md";

    /**
     * ADR-140 -- stage 2 converts eight file occurrences at a time, and "consecutive" means consecutive on the
     * drain. Also states deliberately that ADR-071's synchronous call shape stands under concurrency, on
     * a reason its own record predates.
     */
    public static final String STAGE_2_CONVERTS_EIGHT_AT_A_TIME = FILE
            + "0140-stage-2-converts-eight-file-occurrences-at-a-time-and-consecutive-means-consecutive-on-the-drain.md";

    /**
     * ADR-141 -- the CLI exits with the command's exit code, and the scheduler no feature uses is
     * removed at its source.
     */
    public static final String THE_CLI_EXITS_WITH_THE_COMMANDS_EXIT_CODE = FILE
            + "0141-the-cli-exits-with-the-commands-exit-code-and-the-scheduler-no-feature-uses-is-removed-at-its-source.md";

    /**
     * ADR-143 -- a conversion Docling failed and gave no category for is a verdict against the file,
     * like any other failure it reports about the file, and never counts toward the streak that stops
     * the step.
     */
    public static final String AN_UNCATEGORISED_FAILURE_IS_A_VERDICT = FILE
            + "0143-an-uncategorised-conversion-failure-is-a-verdict-against-the-file.md";

    /**
     * ADR-144 -- a chunk the runtime refuses as too long is split until every piece fits, by characters
     * once no whitespace is left, and only that refusal is split.
     */
    public static final String A_REFUSED_CHUNK_SPLITS_UNTIL_IT_FITS = FILE
            + "0144-a-chunk-the-runtime-refuses-as-too-long-is-split-until-every-piece-fits.md";

    /**
     * ADR-145 -- a table's cells are extracted text: every reader of a Docling response reads its text
     * items and its tables' rows, once each, in Docling's own reading order.
     */
    public static final String TABLE_CELLS_ARE_EXTRACTED_TEXT = FILE
            + "0145-a-tables-cells-are-extracted-text-read-once-in-docling-reading-order.md";

    /**
     * ADR-146 -- spreadsheets are out of scope: stage 1 recognises one from its bytes and removes it
     * with a ninth verdict, out-of-scope, before anything converts it.
     */
    public static final String SPREADSHEETS_ARE_OUT_OF_SCOPE = FILE
            + "0146-spreadsheets-are-out-of-scope-and-stage-1-removes-them-with-a-verdict-of-their-own.md";

    /**
     * ADR-147 -- the Docling sidecar is a derived image with LibreOffice Writer and Impress, and the
     * image joins the extractor identity, because two images reporting the same versions were measured
     * to convert the same PDF differently.
     */
    public static final String THE_DOCLING_SIDECAR_IS_A_DERIVED_IMAGE = FILE
            + "0147-the-docling-sidecar-is-a-derived-image-with-libreoffice-writer-and-impress-and-the-image-joins-the-extractor-identity.md";

    /**
     * ADR-148 -- a backtick is backslash-escaped in the heading rule, the cell rule and the link-text
     * rule, unconditionally, because two of them in one value form a code span in every renderer
     * configuration measured and switch the other rules' escapes off; and a rendering hazard present
     * only in one renderer that diverges from the specification is recorded and moves no rule.
     */
    public static final String A_BACKTICK_IS_ESCAPED_IN_EVERY_SURROUNDING_A_VALUE_IS_READ_IN = FILE
            + "0148-a-backtick-is-escaped-in-every-surrounding-a-value-is-read-in-and-one-renderers-divergence-moves-no-rule.md";

    /**
     * ADR-149 -- a survivor's pictures are read from the extraction cache and written into the tree
     * beside its cluster file, under its membership entry, named from their own bytes; a picture whose
     * bytes recur among the documents the tree lists, or that Docling placed in its furniture layer, is
     * left out, and a document shows at most ten.
     */
    public static final String A_SURVIVORS_PICTURES_REACH_ITS_CLUSTER_FILE = FILE
            + "0149-a-survivors-pictures-reach-its-cluster-file-from-the-extraction-cache-and-a-picture-that-recurs-is-furniture.md";

    /**
     * ADR-150 -- every conversion asks Docling for each picture's pixels embedded in the answer, so a
     * PDF's pictures reach the cache; the extractor identity changes with it; a picture cropped from a
     * page recurs at the same place or as a near-copy rather than byte for byte, and either is furniture;
     * a standalone image file still shows nothing but its entry.
     */
    public static final String A_PDFS_PICTURES_ARE_ASKED_FOR_AS_EMBEDDED_PIXELS = FILE
            + "0150-a-pdfs-pictures-are-asked-for-as-embedded-pixels-and-a-picture-repeated-at-one-place-or-as-a-near-copy-is-furniture.md";

    /**
     * ADR-151 -- the manifest's content hash is every survivor's SHA-256, taken at 6b through
     * extraction's own hash, because stage 1 hashes only within size-matched groups and left 47 of
     * 65 measured rows blank.
     */
    public static final String THE_MANIFESTS_CONTENT_HASH_IS_EVERY_SURVIVORS_SHA_256 = FILE
            + "0151-the-manifests-content-hash-is-every-survivors-sha-256-taken-at-6b-through-extractions-own-hash.md";

    /**
     * ADR-152 -- a sampled survivor whose file will not open when stage 5's labelling page is written
     * is still asked about, with a stated fallback in place of its opening and a warning naming the
     * file; the page reads the extraction cache and never converts; and a step that records its
     * completion stops the run on such a file instead, because tolerating it would seal the gap under
     * a finished run.
     */
    public static final String A_SURVIVOR_WHOSE_FILE_WILL_NOT_OPEN_IS_STILL_ASKED_ABOUT = FILE
            + "0152-a-survivor-whose-file-will-not-open-is-still-asked-about-without-its-opening-and-a-step-that-records-completion-stops-instead.md";

    /**
     * ADR-153 -- the whole-job tests share one slice annotation carrying the import list they all
     * named, so a stage's configuration class stops being the seam they import (amends ADR-131); and
     * what each kind of run records it was derived from is pinned as literal text.
     */
    public static final String THE_WHOLE_JOB_TESTS_SHARE_ONE_SLICE = FILE
            + "0153-the-whole-job-tests-share-one-slice-and-a-stages-configuration-class-stops-being-their-seam.md";

    /**
     * ADR-154 -- a stage names as its upstream the run of the stage before it that this invocation
     * minted or continued, not whichever the walk holds (amends ADR-099); an arrangement approval opens
     * generation only on the arrangement this invocation made or continued (amends ADR-107); and what a
     * new build costs an operator part-way through an archive (amends ADR-058).
     */
    public static final String A_STAGE_READS_THE_UPSTREAM_RUN_THIS_INVOCATION_ARRIVED_AT = FILE
            + "0154-a-stage-reads-the-upstream-run-this-invocation-arrived-at-and-an-approval-opens-only-this-invocations-arrangement.md";

    /**
     * ADR-155 -- a seed file that will not open when seed extraction reads it is recorded as an
     * unusable seed under a reason of its own, and while any is, the step records no completion and
     * stage 5 goes no further in that invocation; the next invocation reads it again. A seed file that
     * stops opening after the step finished costs only a warning.
     */
    public static final String A_SEED_FILE_THAT_WILL_NOT_OPEN_IS_RECORDED_UNDER_A_REASON_OF_ITS_OWN = FILE
            + "0155-a-seed-file-that-will-not-open-is-recorded-under-a-reason-of-its-own-and-seed-extraction-records-no-completion-until-it-opens.md";

    /**
     * ADR-156 -- a run's survivors are the occurrences with no blocking verdict under that run or any
     * run upstream of it, so a verdict under a run the invocation did not arrive at stays recorded and
     * removes nothing, and a loosened floor brings documents back over a reused walk (amends ADR-060,
     * ADR-089, ADR-014, ADR-154).
     */
    public static final String A_RUNS_SURVIVORS_ARE_READ_THROUGH_ITS_UPSTREAM_RUNS = FILE
            + "0156-a-runs-survivors-are-read-through-its-upstream-runs-and-a-verdict-under-any-other-run-stays-recorded-and-removes-nothing.md";

    /**
     * ADR-157 -- a stage asks for its run after its own gate, through one invocation-scoped holder, and
     * that explicit call is what keeps a gated stage from leaving a run row (amends ADR-080); one helper
     * mints every run; one completion listener; every step is named once (amends ADR-131).
     */
    public static final String A_STAGE_ASKS_FOR_ITS_RUN_AFTER_ITS_OWN_GATE = FILE
            + "0157-a-stage-asks-for-its-run-after-its-own-gate-one-helper-mints-every-run-and-every-step-is-named-once.md";

    /**
     * ADR-158 -- the operator starts the sidecars from {@code compose.yaml}, and the packaged jar
     * starts none (amends ADR-011).
     */
    public static final String THE_PACKAGED_JAR_STARTS_NO_SIDECAR = FILE
            + "0158-the-operator-starts-the-sidecars-from-compose-yaml-and-the-packaged-jar-starts-none.md";

    /**
     * ADR-159 -- a generation call asks the model not to think before it answers, and the prompt
     * names the square brackets a citation is written in, with an example; a citation in any other
     * form is still no citation.
     */
    public static final String GENERATION_ASKS_FOR_NO_THINKING_AND_NAMES_THE_SQUARE_BRACKETS = FILE
            + "0159-generation-asks-for-no-thinking-and-the-prompt-names-the-square-brackets-a-citation-is-written-in.md";

    /**
     * ADR-160 -- the relevance report asks whether any seed produced text and whether a seed file would
     * not open before it reaches the scoring run, so it mints nothing behind either gate (amends
     * ADR-132, ADR-155).
     */
    public static final String THE_RELEVANCE_REPORT_ASKS_BOTH_SEED_USABILITY_QUESTIONS = FILE
            + "0160-the-relevance-report-asks-both-seed-usability-questions-before-it-reaches-the-scoring-run.md";

    /**
     * ADR-161 -- a generation call gives its instruction after the documents rather than before them,
     * and names a length in words the reply allowance holds; the allowance itself is not raised, and
     * an answer that runs out of room is not asked for again within the invocation (amends ADR-159 §2).
     */
    public static final String THE_INSTRUCTION_FOLLOWS_THE_DOCUMENTS_AND_NAMES_A_LENGTH = FILE
            + "0161-the-instruction-follows-the-documents-and-names-a-length-the-reply-allowance-holds.md";

    /**
     * ADR-162 -- writing whose last non-blank character is a closing brace belonging to no opening one
     * is the answer's own JSON frame, and is turned down as a schema violation rather than stripped or
     * believed (extends ADR-108).
     */
    public static final String WRITING_ENDING_WITH_THE_ANSWERS_CLOSING_BRACE_IS_TURNED_DOWN = FILE
            + "0162-writing-that-ends-with-the-answers-closing-brace-is-turned-down-as-malformed.md";

    /**
     * ADR-163 -- the Docling sidecar's image replaces the PDF parser its base ships with docling-parse
     * 7.17.0, pinned exactly, whose base fonts are published to other threads only once they are whole;
     * the image's tag names the base and the parser, and changes in step everywhere it is named
     * (amends ADR-147).
     */
    public static final String THE_DOCLING_SIDECAR_PINS_DOCLING_PARSE = FILE
            + "0163-the-docling-sidecar-pins-docling-parse-7-17-0-and-its-image-is-tagged-for-the-pin.md";

    /**
     * ADR-164 -- every service compose.yaml runs carries restart: unless-stopped, so a sidecar that
     * dies is started again by Docker and one the operator stopped stays stopped, across a restart of
     * the machine too; a step the sidecar died under still fails (extends ADR-158).
     */
    public static final String EVERY_SIDECAR_RESTARTS_UNLESS_THE_OPERATOR_STOPPED_IT = FILE
            + "0164-every-sidecar-restarts-unless-the-operator-stopped-it.md";

    /**
     * ADR-165 -- compose.gpu.yaml, named with a second -f, gives Ollama every NVIDIA GPU Docker can
     * reach; compose.yaml alone asks for no device, because a request no GPU can satisfy stops up; and
     * neither the embedder nor the generator identity gains a part for the device (extends ADR-158).
     */
    public static final String OLLAMA_IS_GIVEN_A_GPU_BY_AN_OVERRIDE_FILE = FILE
            + "0165-ollama-is-given-an-nvidia-gpu-by-an-override-file-and-compose-yaml-alone-asks-for-none.md";

    /**
     * ADR-166 -- a counting call, the same request asking for one token, precedes every answering call,
     * and what is sent is the longest leading run of the proposed documents the serving engine counts
     * inside the window less the reply allowance; every call sends num_keep -1, so a cut question is
     * counted at the window less one, which is where the ceiling now sits (amends ADR-108, ADR-111,
     * ADR-121, extends ADR-091).
     */
    public static final String THE_SERVING_ENGINE_COUNTS_A_QUESTION_BEFORE_IT_IS_SENT = FILE
            + "0166-the-serving-engine-counts-a-question-before-it-is-sent-and-an-overflow-is-cut-where-the-count-can-see-it.md";

    /**
     * ADR-167 -- a BMP image is out of scope: stage 1 recognises one from its bytes, BM followed by the
     * length of a header a BMP carries, as its own detected format, and removes it with the out-of-scope
     * verdict; it is sent to Docling under the neutral name an image is sent under (extends ADR-146).
     */
    public static final String BMP_IMAGES_ARE_OUT_OF_SCOPE = FILE
            + "0167-bmp-images-are-out-of-scope-and-stage-1-recognises-one-by-its-file-header-and-the-header-after-it.md";

    /**
     * ADR-168 -- a video is out of scope, whatever its container: stage 1 recognises one from its bytes,
     * by a container signature in the detection prefix, as its own detected format, and removes it with
     * the out-of-scope verdict; it is sent to Docling under the neutral name an unrecognised file is sent
     * under (extends ADR-146).
     */
    public static final String VIDEOS_ARE_OUT_OF_SCOPE = FILE
            + "0168-videos-are-out-of-scope-and-stage-1-recognises-one-by-its-container-signature.md";

    /**
     * ADR-169 -- the label file shows, beside each document it asks about, the answer already recorded
     * for it against the seed set; label compares each answered entry with the recorded one, a changed
     * answer replaces it and is named with both values on the line label prints, and a blank entry
     * retracts nothing (amends ADR-088).
     */
    public static final String THE_LABEL_FILE_SHOWS_THE_ANSWERS_ALREADY_RECORDED = FILE
            + "0169-the-label-file-shows-the-answers-already-recorded-and-a-changed-answer-replaces-the-old-one-and-is-reported.md";

    /**
     * ADR-170 -- the Docling sidecar's Containerfile takes its base as a build argument defaulting to the
     * CPU base, and compose.gpu.yaml builds it on docling-serve's CUDA 12.8 base of the same release,
     * gives it every NVIDIA GPU, and tags it apart, because its conversions differ and the sidecar cannot
     * say which image it is; the operator names the GPU tag in vespera.docling.image (amends ADR-165,
     * ADR-147).
     */
    public static final String DOCLING_RUNS_ON_THE_GPU_WITH_AN_IMAGE_TAG_OF_ITS_OWN = FILE
            + "0170-docling-runs-on-the-gpu-under-compose-gpu-yaml-with-an-image-tag-of-its-own.md";

    /**
     * ADR-171 -- stage 1 leaves out of scope a text file over 16,000,000 bytes, the most Docling
     * converts inside the call timeout, and, once the profile's logTimestampShareFloor is set, a log:
     * a text file of ten lines or more whose lines, read from its first and last 64 KB, begin with a
     * timestamp at least that often. Both are read from the bytes and the size, never from the name
     * (extends ADR-146).
     */
    public static final String LOGS_AND_TEXT_TOO_LARGE_FOR_DOCLING_ARE_OUT_OF_SCOPE = FILE
            + "0171-a-log-is-out-of-scope-told-from-its-timestamps-and-so-is-text-too-large-for-docling-to-convert-in-time.md";

    /**
     * ADR-172 -- docling-serve's max sync wait is pushed above Vespera's own call timeout, so a slow
     * file occurrence is decided by stage 2 as a timeout (ADR-071) rather than failing stage 2 over a 504.
     */
    public static final String DOCLING_SERVES_SYNCHRONOUS_WAIT_OUTLASTS_VESPERAS_CALL_TIMEOUT = FILE
            + "0172-docling-serves-synchronous-wait-outlasts-vesperas-call-timeout.md";

    /**
     * ADR-173 -- every column that references file_occurrence, walk or run is the first column of an
     * index on its own table, named table_by_column and added in the same change as the column, because
     * under foreign_keys=on SQLite reads the whole child table for each parent row deleted where none
     * is (rests on ADR-008, ADR-009, ADR-115).
     */
    public static final String EVERY_COLUMN_REFERENCING_AN_OCCURRENCE_A_WALK_OR_A_RUN_IS_INDEXED = FILE
            + "0173-every-column-that-references-a-file-occurrence-a-walk-or-a-run-carries-an-index.md";

    /**
     * ADR-174 -- the page of a group nothing was written over says why, in one fixed sentence per case,
     * in words for a reader of the tree (amends ADR-161).
     */
    public static final String A_PAGE_NOTHING_WAS_WRITTEN_OVER_SAYS_WHY = FILE
            + "0174-a-page-nothing-was-written-over-says-why-in-words-for-a-reader.md";

    /**
     * ADR-175 -- a file whose call fails is marked extraction-failed and skipped, and only a sidecar that
     * stays gone stops the step: an HTTP error status is a rejection of that file, a dropped connection
     * waits for the health check and retries the file once, a sidecar not back within the bound or one
     * that drops the connection twice on five files in a row fails the step, and stage 2 writes the
     * review list of files it could not read (amends ADR-071, ADR-139, ADR-140; rests on ADR-155,
     * ADR-164, ADR-172, ADR-181, ADR-183).
     */
    public static final String A_FILE_THAT_FAILS_IS_MARKED_AND_SKIPPED = FILE
            + "0175-a-file-that-fails-is-marked-and-skipped-and-only-a-sidecar-that-stays-gone-stops-stage-2.md";

    /**
     * ADR-176 -- stage 2's reader keeps a window of its own, sixteen occurrences beyond the one it hands
     * over, read and dispatched across chunk boundaries, so the converter is fed while a chunk drains and
     * commits; the order occurrences are handed over in is unchanged (amends ADR-140, ADR-181's Consequences;
     * rests on ADR-181).
     */
    public static final String STAGE_2_READS_AHEAD_ACROSS_CHUNKS = FILE
            + "0176-stage-2-reads-ahead-across-chunks-so-the-converter-is-never-left-idle-between-them.md";

    /**
     * ADR-177 -- an invocation holds an operating-system lock on vespera.lock in the working
     * directory until its process ends, so a second one is refused before it opens the database file;
     * a database file SQLite reports locked is named, and said to be held by another process (extends
     * ADR-050, ADR-054; rests on ADR-127, ADR-180).
     */
    public static final String ONE_INVOCATION_PER_WORKING_DIRECTORY = FILE
            + "0177-one-invocation-per-working-directory-and-a-locked-database-file-is-named.md";

    /**
     * ADR-178 -- a text file over the Docling ceiling with no subtype or a Markdown one, up to
     * 64,000,000 bytes, is cut into parts of at most 8,000,000 bytes after a blank line outside a fence,
     * or else at a line end, each part converted in turn on one worker and the answers merged into one
     * DoclingDocument; one failing part fails the file and is named; the rule joins the extractor
     * identity; HTML, CSV, AsciiDoc, UTF-16 and UTF-32 text over the ceiling and any text over the bound
     * stay out of scope (amends ADR-171, ADR-090's options).
     */
    public static final String TEXT_OVER_THE_CEILING_IS_CONVERTED_IN_PARTS = FILE
            + "0178-text-over-the-docling-ceiling-is-converted-in-parts-and-merged-into-one-answer.md";

    /**
     * ADR-179 -- no entry point starts or stops a sidecar, because both compose artifacts leave the pom;
     * the Docling image reports the name it was built as in /version, as vespera-image, and a step
     * composing the extractor identity stops when that differs from vespera.docling.image; both Docling
     * tags move to -r2; and Ollama's models live in a named volume (amends ADR-158, ADR-011, ADR-170,
     * ADR-147, ADR-165; extends ADR-163).
     */
    public static final String NO_ENTRY_POINT_STARTS_THE_SIDECARS = FILE
            + "0179-no-entry-point-starts-the-sidecars-the-docling-sidecar-reports-the-image-it-runs-and-ollamas-models-live-in-a-volume.md";

    /**
     * ADR-180 -- the shipped datasource opens vespera.db in SQLite's write-ahead-log mode with
     * synchronous=NORMAL, left to SQLite's automatic WAL checkpoint with the emptied write-ahead log cut
     * back to 512 MiB, and the working directory stays on a local disk; measured, the journal is not what
     * makes stage 2 slow (amends ADR-127, extends ADR-054, rests on ADR-008, ADR-009).
     */
    public static final String THE_DATABASE_USES_SQLITES_WRITE_AHEAD_LOG = FILE
            + "0180-the-database-file-uses-sqlites-write-ahead-log-synced-at-wal-checkpoints.md";

    /**
     * ADR-181 -- a stopped stage 2 keeps what its committed chunks recorded under its own run id and
     * reads only the occurrences none of them recorded; the place is found in the ledger, never in a
     * saved reader position (amends ADR-115, ADR-116 for stage 2, ADR-139 section 2, ADR-180 section 2;
     * rests on ADR-036, ADR-140).
     */
    public static final String A_STOPPED_STAGE_2_RESUMES_FROM_WHAT_ITS_COMMITTED_CHUNKS_RECORDED = FILE
            + "0181-a-stopped-stage-2-resumes-from-what-its-committed-chunks-recorded-and-redoes-only-the-rest.md";

    /**
     * ADR-182 -- stage 2 drops shingle_by_hash before it writes, stage 4b builds it before containment
     * retrieval reads it, and schema.sql indexes shingle on run_id alone instead (amends ADR-081,
     * ADR-180 section 6; rests on ADR-173, ADR-181).
     */
    public static final String STAGE_4B_BUILDS_THE_BY_HASH_INDEX_STAGE_2_WRITES_WITHOUT = FILE
            + "0182-stage-2-writes-shingles-without-the-by-hash-index-and-stage-4b-builds-it-before-containment-retrieval-reads-it.md";

    /**
     * ADR-183 -- the extraction cache keeps a conversion or a document-scope failure and never an
     * answer the converter blamed on itself or a Docling-reported timeout; a row an earlier build wrote
     * is passed over on read and replaced, and the change ships with ADR-181 and ADR-182 so stage 2
     * replays once (amends ADR-140 section 5, ADR-139 section 3, ADR-181).
     */
    public static final String THE_EXTRACTION_CACHE_KEEPS_ONLY_ANSWERS_ABOUT_THE_DOCUMENT = FILE
            + "0183-the-extraction-cache-keeps-only-answers-about-the-document-and-a-refusal-the-converter-blamed-on-itself-is-asked-again.md";

    /**
     * ADR-184 -- five service-scope failures, or five occurrences that each drop the connection twice,
     * in a row on the drain stop stage 2 only when the converter, with nothing else in flight, then fails
     * to convert the shipped control PDF; only an answer about a file given in this invocation ends a
     * row (amends ADR-071, ADR-175 section 3a, ADR-181 section 4, ADR-140 section 2; settles #385, #393).
     */
    public static final String FIVE_FAILURES_IN_A_ROW_STOP_STAGE_2_ONLY_AFTER_A_FAILED_CONTROL_CONVERSION = FILE
            + "0184-five-failures-in-a-row-stop-stage-2-only-when-the-converter-then-fails-a-control-conversion.md";

    /**
     * ADR-185 -- the profile key extractionAttempt joins stage 2's run identity when it is a number other
     * than 1, so raising it mints a new stage-2 run that asks the converter again about what the extraction
     * cache does not keep, and every later stage runs again under a run of its own; nothing is discarded,
     * and putting the value back arrives at the first attempt's runs (amends ADR-140 section 5, ADR-183
     * section 6, ADR-139, ADR-143, ADR-145; rests on ADR-117, ADR-156, ADR-181, ADR-183).
     */
    public static final String RAISING_THE_EXTRACTION_ATTEMPT_ASKS_THE_CONVERTER_AGAIN = FILE
            + "0185-stage-2-asks-the-converter-again-under-a-run-of-its-own-when-extractionattempt-is-raised-and-nothing-is-discarded.md";

    /**
     * ADR-186 -- the deliverable's index states every key the profile record declares, as the operator
     * wrote it and in the record's order, read off the record's components rather than listed by hand;
     * every test claim about every key reads the same components (answers ADR-103; rests on ADR-061,
     * ADR-110, ADR-120, ADR-185).
     */
    public static final String THE_INDEX_STATES_EVERY_PROFILE_KEY_READ_OFF_THE_RECORD = FILE
            + "0186-the-deliverables-index-states-every-profile-key-read-off-the-profile-record.md";

    /**
     * ADR-187 -- a database statement that can take minutes is announced before it starts and when it
     * ends: stage 2 says so around its drop of shingle_by_hash, which it goes on making, and start-up
     * says so around each index schema.sql builds on a table that already holds rows, which stays in
     * schema.sql (amends ADR-182 sections 2.2 and 4 and its Consequences, ADR-173 Consequences; extends
     * ADR-093; rests on ADR-177; settles #401, #402).
     */
    public static final String A_DATABASE_STATEMENT_THAT_CAN_TAKE_MINUTES_IS_ANNOUNCED = FILE
            + "0187-a-database-statement-that-can-take-minutes-says-so-before-it-starts-and-when-it-ends.md";

    /**
     * ADR-188 -- stage 1's broken and out-of-scope rules and its content-identity pass live in
     * {@code corpus}, handed extraction's text limits and reporting progress through callbacks, so
     * {@code corpus} still knows no stage (amends ADR-040, ADR-146, ADR-167, ADR-168, ADR-171; answers
     * ADR-167; rests on ADR-058, ADR-067, ADR-068, ADR-069, ADR-093, ADR-095, ADR-100, ADR-110, ADR-171,
     * ADR-178).
     */
    public static final String STAGE_1_RULES_LIVE_IN_CORPUS = FILE
            + "0188-stage-1s-verdict-rules-and-content-identity-live-in-corpus-which-still-knows-no-stage.md";

    /**
     * ADR-189 -- every rule that decides a stage-2 verdict, an extraction fault or a stop lives in
     * {@code extraction}: the reading of each answer, the three counts of failures in a row and what
     * follows from each, the reading of the control conversion, the end-of-step resolution of extraction
     * faults and the extractor identity's composition; {@code pipeline} keeps the Batch shells, the
     * sending of the control conversion, the exceptions and the image check (amends ADR-139 section 3,
     * ADR-140 section 3, ADR-143, ADR-154 section 3, ADR-178 section 4, ADR-179 section 3, ADR-181, ADR-184
     * section 3; rests on ADR-012, ADR-040, ADR-058, ADR-070, ADR-071, ADR-090, ADR-100, ADR-110, ADR-140,
     * ADR-143, ADR-147, ADR-175, ADR-183, ADR-184).
     */
    public static final String STAGE_2_RULES_LIVE_IN_EXTRACTION = FILE
            + "0189-stage-2s-judging-rules-and-the-extractor-identitys-composition-live-in-extraction-which-still-knows-no-stage.md";

    /**
     * ADR-190 -- stage 6b's walk over the clusters, with its stop at five answers turned down in a row,
     * its completion rule, the repair pass's deletion of a fault row and ADR-166 section 4a's exemption,
     * lives in {@code synthesis}'s {@code ClusterGeneration}, handed each cluster's documents through a
     * callback; stage 6a's lead-document rule lives in {@code synthesis}'s {@code LeadDocument}, asked
     * once per cluster; {@code pipeline} keeps the step, its lines, the deliverable and the record of
     * completion (amends ADR-110, ADR-121, ADR-166 section 4a and Consequences, ADR-149 section 9,
     * ADR-153, ADR-139 section 2; records that ADR-186 settled #320's scope 6; rests on ADR-040, ADR-041,
     * ADR-058, ADR-093, ADR-106, ADR-108, ADR-110, ADR-111, ADR-112, ADR-115, ADR-116, ADR-121, ADR-133,
     * ADR-149, ADR-154, ADR-157, ADR-166, ADR-174, ADR-186, ADR-188; settles #408).
     */
    public static final String STAGE_6_RULES_LIVE_IN_SYNTHESIS = FILE
            + "0190-stage-6bs-loop-and-6as-lead-document-rule-live-in-synthesis-which-still-knows-no-stage.md";

    /**
     * ADR-191 -- stage 3 says how many shingle rows it is about to read, at most, before its one read of
     * stage 2's run, and its measured line states how long the measurement took; the bound is the span of
     * the run's own rowids, answered by similarity, the lines are written by pipeline, and nothing shortens
     * the read (extends ADR-187 section 1 and ADR-093; rests on ADR-182 section 2.1 and ADR-188; keeps
     * ADR-041; settles #410).
     */
    public static final String STAGE_3_SAYS_HOW_MANY_SHINGLE_ROWS_IT_IS_ABOUT_TO_READ = FILE
            + "0191-stage-3-says-how-many-shingle-rows-it-is-about-to-read-and-how-long-measuring-them-took.md";

    /**
     * ADR-192 -- every loop in every stage that reads or writes the database or a file, or calls the
     * embedding model, the generation model or the converter, has a progress counter of its own on the one line ADR-093 fixed, an inner loop
     * having one only where the outer item's time goes; a loop with no total is a running count; no
     * counter over a known total writes more than 100 lines; capability modules hand their counts over
     * through callbacks they own and write no line; the census writes its running count at the same running
     * cadence, wherever the entries are (amends ADR-093's cadence, ADR-190 sections 2 and 4; extends
     * ADR-188 section 2 and ADR-189 section 2; settles #412).
     */
    public static final String EVERY_LOOP_REPORTS_ITS_PROGRESS = FILE
            + "0192-every-loop-in-every-stage-reports-its-progress-and-no-counter-floods-the-log.md";

    /**
     * ADR-193 -- a statement SQLite calls back during and whose total is cheap reports "about X% of N rows"
     * through SQLite's progress callback, every 100,000 steps on the connection that runs it, turned into
     * rows by a steps-per-row ratio pinned against the bundled SQLite; a build says when its rows are gone
     * through and its silent end begins; every other statement in scope says when it starts and how long
     * it took; the drop keeps ADR-187's two lines (amends ADR-187 section 1, ADR-182 section 2.4's line,
     * ADR-191 sections 1 and 3; extends ADR-093; settles #411).
     */
    public static final String STATEMENTS_REPORT_THEIR_PROGRESS = FILE
            + "0193-a-statement-sqlite-counts-reports-how-far-it-has-gone-and-one-it-cannot-count-says-how-long-it-took.md";

    /**
     * ADR-197 — a local model answers the relevance questions and the floor is a rule over the labels,
     * so no document reaches a hosted model (settles #423).
     */
    public static final String A_LOCAL_MODEL_LABELS_AND_THE_FLOOR_IS_A_RULE = FILE
            + "0197-a-local-model-answers-the-relevance-questions-and-the-floor-is-a-rule-over-the-labels-so-no-document-reaches-a-hosted-model.md";

    /**
     * ADR-198: every invocation writes an account built from an allow-list that names no document: a file
     * in a folder outside every working directory, composed from typed values and never from a message, a path or a title; an exception
     * is kept as its type and never its message; the operator's own lines do not change (extends ADR-093;
     * rests on ADR-192 and ADR-076; settles #424).
     */
    public static final String EVERY_INVOCATION_WRITES_AN_ACCOUNT_THAT_NAMES_NO_DOCUMENT = FILE
            + "0198-every-invocation-writes-an-account-built-from-an-allow-list-that-names-no-document.md";

    /**
     * ADR-199: the statements ADR-193 left unnamed take its rule: the survivor count that sizes a stage's
     * counter is timed, stage 1's second one from outside {@code corpus}, and the reads of a stopped run's
     * faults and of the occurrences it measured are counted (extends ADR-193; rests on ADR-200; settles #429).
     */
    public static final String THE_STATEMENTS_ADR_193_LEFT_UNNAMED_TAKE_ITS_RULE = FILE
            + "0199-the-statements-adr-193-left-unnamed-take-its-rule.md";

    /**
     * ADR-200 — stage 1 reads a run's survivors in ascending size, twice, and never holds more than one
     * size of them: the read that sizes holds no survivor, only how many share the size in hand, and the
     * read that hashes holds one size at a time; the first pass holds none; one index on the walk and the size is added,
     * so no schema version moves; the rows of different sizes are now written in size order, where they
     * were written in the order each size was first met, and no test pins that order; stage 1 has no
     * drain left, so it has no timed statement (amends ADR-188 sections 1 and 2 in what they say of
     * the drain, ADR-192 sections 4 and 7 in two phrases, and ADR-193 sections 6, 7 and 9 and its Tests
     * for stage 1; rests on ADR-060 and ADR-156; settles #405).
     */
    public static final String STAGE_1_HOLDS_ONE_SIZE_AT_A_TIME = FILE
            + "0200-stage-1-reads-survivors-by-size-and-holds-one-size-at-a-time.md";

    /**
     * ADR-202 — generation and embedding refuse an Ollama model that is not served on this machine,
     * through one check the labeller shares, before anything is sent (extends ADR-197 section 6 and
     * ADR-114; settles #431).
     */
    public static final String GENERATION_AND_EMBEDDING_REFUSE_A_MODEL_NOT_SERVED_HERE = FILE
            + "0202-generation-and-embedding-refuse-an-ollama-model-not-served-on-this-machine-before-anything-is-sent.md";

    /**
     * ADR-203 — the invocation account's folder is judged by every reading of its name (as text, where it
     * leads, as the file system walks it, and where this machine's own calls lead), a name that is there
     * and cannot be followed is refused with a line of its own, and the account is written only where it
     * was judged (amends ADR-198 sections 1, 6 and 7; rests on ADR-201 and ADR-196; settles #436).
     */
    public static final String THE_ACCOUNT_FOLDER_IS_JUDGED_BY_EVERY_READING_OF_ITS_NAME = FILE
            + "0203-the-invocation-accounts-folder-is-judged-by-every-reading-of-its-name-and-a-name-that-cannot-be-followed-is-refused.md";

    /**
     * ADR-204 -- part (b) of ADR-193, written out as it is built: every line with its stage's own name,
     * ADR-193 section 6 read again against the code, the four enums with their constants, the report's
     * read of the answers a model gave timed and the reads under {@code vespera label} given no line, and
     * the tests part (b) owed (extends ADR-193 sections 4, 6 and 7 and corrects one sentence of its Tests;
     * takes up one statement ADR-199 section 3 listed; rests on ADR-199, ADR-200 and ADR-197; #411).
     */
    public static final String PART_B_OF_THE_STATEMENTS_WRITTEN_OUT = FILE
            + "0204-every-line-of-adr-193s-part-b-is-written-out-and-its-table-is-read-again-against-the-code.md";

    /**
     * ADR-205 -- the relevance report's loop over the labels a local model set gets a counter of its own, {@code
     * Stage 5 (relevance report, model labels matched)} since ADR-424 ({@code model answers matched} before it): one
     * item a label looked up in this walk, matched or not, its total the labels a model set for the seed set, opened
     * after the timed read of those labels has ended, and writing nothing over none (extends ADR-192 section 4; rests
     * on ADR-197 section 3 and ADR-204 sections 2 and 7; settles #444).
     */
    public static final String THE_REPORT_COUNTS_THE_ANSWERS_A_MODEL_GAVE = FILE
            + "0205-the-relevance-report-counts-the-answers-a-model-gave-as-it-looks-each-up.md";

    /**
     * ADR-206 -- stage 2 records, for every file occurrence it writes a metric row for, the key it looked
     * the extraction cache up under, in {@code extraction_cache_key}, and seed extraction does the same
     * under the measurement run; every step after reads that key, so none opens an archive file, and a
     * file changed or gone since stage 2 is not noticed; {@code extraction}'s schema version moves to 6
     * (amends ADR-151, ADR-152, ADR-149, ADR-192 section 4 and the reason in ADR-197 section 6; restores
     * two sentences of ADR-104; settles #349).
     */
    public static final String STAGE_2_RECORDS_ITS_EXTRACTION_CACHE_KEY = FILE
            + "0206-stage-2-records-the-key-it-looked-the-extraction-cache-up-under-and-no-step-after-it-opens-an-archive-file.md";

    /**
     * ADR-207 -- both SHA-256 methods, {@code corpus}'s and {@code extraction}'s, read a file through one
     * buffer of 64 KiB, so a file's size sets no limit on hashing it and every hash is the value it was;
     * the two methods stay two; an {@code Error} thrown while hashing is caught by nothing and stops the
     * step; and a file the file system will not hand over still stops stage 1 and stage 2, which this
     * record measures and leaves to a ticket of its own (amends one sentence of ADR-200's Context and
     * one word of ADR-151's, "the same streamed SHA-256"; settles what ADR-206 section 8 found; settles
     * the first half of #449).
     */
    public static final String A_FILE_IS_HASHED_THROUGH_A_FIXED_BUFFER = FILE
            + "0207-a-file-is-hashed-through-a-fixed-buffer-so-its-size-sets-no-limit.md";

    /**
     * ADR-208 -- {@code vespera label --auto} needs no corpus root, since it opens nothing under one,
     * and {@code --root} is no longer an option of {@code label}, with {@code --auto} or without, so a
     * command line that passes it is refused as a usage error; {@code vespera.corpus-root} is read by
     * {@code vespera run} alone, whose rule stands (amends ADR-197 section 6 and ADR-206 sections 4 and
     * 7; keeps ADR-066; settles #451 by the operator's choice of its option (b)).
     */
    public static final String LABEL_AUTO_NEEDS_NO_CORPUS_ROOT = FILE
            + "0208-vespera-label-auto-needs-no-corpus-root-and-root-is-no-longer-an-option-of-label.md";

    /**
     * ADR-209 -- {@code Ledger} holds four records, {@code Walks}, {@code Occurrences}, {@code Runs} and
     * {@code Verdicts}, and no method of its own; the survivors and a walk's occurrences are an {@code
     * Iterable} read a page of 1,000 at a time, so no module but {@code pipeline} names a Spring Batch
     * type; a table is named in SQL only by the module {@code schema.sql} says owns it, which moves five
     * statements and leaves ADR-198's counting exception standing; the schema stays one file and the six
     * schema-version classes stay; and every run id from stage 1 to 6b moves once (amends ADR-060's
     * consumer contract, ADR-059's "schema.sql per module", ADR-041's enforcement gap and ADR-049 as
     * the architecture document read it, ADR-193 section 7 in where three statements are written, and
     * ADR-200 section 1 in the reader's type; settles #350).
     */
    public static final String THE_LEDGER_IS_FOUR_RECORDS_AND_A_TABLES_SQL_IS_ITS_OWNERS = FILE
            + "0209-the-ledger-is-four-records-behind-one-type-no-capability-module-names-spring-batch-and-a-tables-sql-is-its-owners.md";

    /**
     * ADR-210 -- a file the file system will not hand over when stage 1 hashes it is left unhashed and
     * goes on, and one stage 2 cannot hash, send, or read whole to convert in parts earns
     * {@code extraction-failed} under a reason that
     * begins {@code could not be read: }, with no metric, key or cache row, no retry and no part in either
     * row of five; every such failure first asks whether the corpus root can still be listed, and one
     * that cannot stops the step naming the root and removes nothing; stage 1's broken check is unchanged
     * but for that check (amends ADR-206 section 7, the prefix sentence of ADR-175 section 7 and ADR-207
     * section 4; extends ADR-184 section 4 and ADR-206 section 2 by one row each; settles #452).
     */
    public static final String A_FILE_THAT_CANNOT_BE_READ_IS_MARKED_AND_THE_STEP_GOES_ON = FILE
            + "0210-a-file-that-cannot-be-read-is-marked-and-the-step-goes-on-and-a-corpus-root-that-can-no-longer-be-listed-stops-it.md";

    /**
     * ADR-211 -- no class holds a set of every survivor of a run: stage 3's confidence distribution and the
     * seed/corpus comparison read their own table's rows a page of survivors at a time, by key; stage 3's
     * document frequency is counted in the database, in one grouping statement that reports its progress from
     * SQLite's callbacks in lines that say {@code at least}, what ruled-out occurrences contributed taken off a
     * page of the walk's occurrences at a time; the comparison's quartiles are exact over at most four reads; 5f
     * asks the ledger which members of one partition at a time survive; 5c and 5d go through the survivors as
     * they are read; each page of the survivors and of a walk's occurrences is planned by the primary key and
     * sorts nothing; SQLite's temporary files go to the working directory, set once at start-up by a listener
     * {@code main} registers, and the grouping's temporary files, which grow with the run, are the one exception
     * made to ADR-060's bound; and the run ids of stages 2 to 6b move once (amends ADR-209 section 2 and one
     * Consequence, ADR-193 sections 1, 3, 6 and 7, ADR-204 sections 3 and 4, ADR-192 sections 4 and 5, one
     * Consequence of ADR-200, and ADR-191 in what its read is and in the words of its first line; adds to ADR-177
     * one thing done as the process starts; keeps ADR-060 otherwise; settles #456).
     */
    public static final String NO_CLASS_HOLDS_EVERY_SURVIVOR_OF_A_RUN = FILE
            + "0211-no-class-holds-every-survivor-of-a-run-another-tables-rows-are-read-a-page-of-survivors-at-a-time.md";

    /**
     * ADR-212 (accepted, and built on 2026-10-09) -- an agent may read what one script beside the private-paths guard prints about
     * a working directory, and nothing else in it: counts and sums out of {@code vespera.db} by fixed
     * statements, keyed by walk ids, run ids and the code's closed vocabularies, and how many files the
     * working directory holds and their size; the guard admits only the exact command that starts that
     * script, whose hash it pins; {@code vespera.log} stays refused (amends ADR-196 sections 1 and 2;
     * keeps ADR-201 and ADR-198). Its tests are Node tests under {@code src/test/hooks}.
     */
    public static final String AGGREGATE_COUNTS_THROUGH_ONE_PINNED_SCRIPT = FILE
            + "0212-an-agent-may-read-a-working-directorys-aggregate-counts-through-one-pinned-script-and-nothing-else-in-it.md";

    /**
     * ADR-213 -- each rule the deliverable is written by has one package-private class in {@code
     * synthesis}: {@code MarkdownSurroundings} (one constant per Markdown text surrounding),
     * {@code ArchiveLink}, {@code ManifestCsv}, {@code ClusterPage}, {@code IndexPage} and {@code
     * EntryPictures}, with {@code Deliverable} orchestrating; the one cluster key is {@code ClusterSlot},
     * the citation pattern is {@code Citation.AS_WRITTEN} and the filename stem {@code FilenameStem.of};
     * ADR-134, ADR-137 section 4 and ADR-138 section 5 stand as written, and ADR-134's reopen trigger
     * gains a test (settles #351).
     */
    public static final String EACH_RULE_THE_DELIVERABLE_IS_WRITTEN_BY_HAS_ONE_CLASS = FILE
            + "0213-each-rule-the-deliverable-is-written-by-has-one-class-and-the-cluster-key-the-citation-pattern-and-the-filename-stem-are-each-written-once.md";

    /**
     * ADR-214 -- Chroma is removed with everything that existed for it: the starter and the test
     * container in the pom, the configuration class that deferred the store, its property, its compose
     * service and its test container; the requirement that a vector database be kept for a later reader is
     * withdrawn with it, so a reader that wants one is a decision of its own; vectors live in SQLite alone,
     * where scoring and clustering already read them (supersedes ADR-142; amends ADR-001's vector
     * database, ADR-039, ADR-032 and ADR-085's decision to keep Chroma; settles #352's Chroma point).
     */
    public static final String CHROMA_IS_REMOVED_AND_VECTORS_LIVE_IN_SQLITE_ALONE = FILE
            + "0214-chroma-is-removed-and-vectors-live-in-sqlite-alone.md";

    /**
     * ADR-215 -- no agent writes into a {@code .claude} folder: the allow list names four places under
     * the home folder's and no longer the folder whole, two of them for reading only; every folder named
     * {@code .claude} is closed to Edit, Write, NotebookEdit and a shell command but beneath {@code
     * projects}, {@code plans} and {@code worktrees}, whatever a list says; and a shell command is refused
     * for any token whose text spells a closed path, whether or not the token is read as a path. ADR-212's
     * one command stays admitted, recognised before any path or text of it is read (amends ADR-196
     * sections 2, 4 and 5, and ADR-212 sections 4 and 5; keeps ADR-201; settles #459). Its tests are Node
     * tests under {@code src/test/hooks}.
     */
    public static final String NO_AGENT_WRITES_INTO_A_CLAUDE_FOLDER = FILE
            + "0215-no-agent-writes-into-a-claude-folder-and-the-private-paths-guard-closes-each-one-but-for-what-it-names.md";

    /**
     * ADR-216 -- the rest of #352: the actuator starter and its test starter, the batch test starter, Lombok
     * and the compiler configuration that only named annotation processors leave the pom; three methods
     * nothing shipped calls leave the code, and the embedding module's model-name pattern is written once;
     * the LLM chunking seam, the windowed fallback and a second Docling reference resolver are decided gone
     * and leave with the next change to extraction, and a test-only content-identity read with the next
     * change to corpus, both of which ADR-220's change was (#469); a javadoc states its own contract and
     * cites its ADR; AGENTS.md carries no history (amends ADR-029 and ADR-046; read with ADR-209 section 1).
     */
    public static final String NOTHING_SHIPS_THAT_NO_DECISION_REQUIRES_AND_NOTHING_CALLS = FILE
            + "0216-nothing-ships-that-no-decision-requires-and-nothing-calls-a-javadoc-states-its-own-contract-and-agents-md-carries-no-history.md";

    /**
     * ADR-217 -- on Windows the private-paths guard reads every path once more as Windows opens its
     * names, each without the stream name after a colon and then without the dots and spaces that end
     * it, so {@code wd.\report.html} is {@code wd\report.html}; that reading is judged as every other is,
     * the allow list and its {@code read} lines, the closed {@code .claude} folders, links and the working
     * directories included, and a name made only of dots, spaces or a stream name is refused there
     * (amends ADR-196 sections 3, 4 and 5, ADR-201 section 1 and ADR-215 section 8; settles #465). Its
     * tests are Node tests under {@code src/test/hooks}.
     */
    public static final String THE_GUARD_READS_EVERY_PATH_AS_WINDOWS_OPENS_ITS_NAMES = FILE
            + "0217-on-windows-the-private-paths-guard-reads-every-path-as-windows-opens-its-names-without-the-dots-spaces-and-stream-name-that-end-each.md";

    /**
     * ADR-218 -- every statement of {@code src/main} whose temporary files grow with the corpus is an
     * exception to the bound read into the survivors record, by the operator's choice, each with its
     * measured bytes a row, or, for three reads and ten index builds whose rows were too few, or none, to
     * leave memory in the probe, those of a measured statement of the same plan: stage 4b's build of
     * {@code shingle_by_hash}, 91.6 of temporary files for each
     * row the {@code shingle} table keeps and 183 at the peak with the write-ahead log; the builds start-up
     * makes of an index a database lacks, as a class; and the reads that sort a row for each survivor,
     * verdict, vector or cluster, as a class, to be looked at again after #458. The working directory's
     * drive needs 183 bytes free for each row of {@code shingle}. No run id moves (settles #466; leaves
     * the rows of earlier runs to #468).
     */
    public static final String EVERY_STATEMENT_WHOSE_TEMPORARY_FILES_GROW_IS_AN_EXCEPTION_WITH_ITS_SIZE = FILE
            + "0218-every-statement-whose-temporary-files-grow-with-the-corpus-is-an-exception-to-adr-060-with-its-size.md";

    /**
     * ADR-219 -- stage 3's grouping of the shingle rows runs with {@code shingle_by_hash} present after a
     * stop of stage 3 over one corpus root while another reaches stage 4b (and, until ADR-222, after a
     * build that moved {@code pipeline} alone); SQLite then answers it through that index, writing no
     * temporary file and taking 4.8 to 6.2 times as long on synthetic ledgers on a warm solid-state disk,
     * where it does not name its index. The statement names it, {@code INDEXED BY shingle_by_run_id}, by the operator's
     * choice, and is then planned through the index on the run in both states. The clause was to ship with
     * the next change that moves {@code similarity}, and shipped with ADR-220's, in pull request #478; the
     * run ids of stages 2 to 6b move with that change (amends ADR-182, ADR-211 and ADR-218; decides #473).
     */
    public static final String STAGE_3S_GROUPING_IS_PINNED_TO_THE_INDEX_ON_THE_RUN = FILE
            + "0219-stage-3s-grouping-names-the-index-on-the-run-and-the-clause-ships-with-the-next-change-to-similarity.md";

    /**
     * ADR-220 -- no class holds every occurrence of a run: a resumed stage 2 asks a page of survivors at a time
     * which it already recorded, and reads a stopped run's faults a page at a time; the census compares two walks a
     * page of each at a time; stage 4b finds its candidate pairs a page of signed occurrences at a time, an
     * occurrence's rarest shingles with its own rows, and asks by key which candidates are signed and which phase 1
     * removed; 5e counts the scores below the floor and writes a page at a time; the relevance report reads a page
     * of scores at a time and each band gives its twelve of least key; a stage-2 fault is written where its
     * set-aside is heard and resolved a page at a time; the review list is written as its rows come; a count reads
     * no row. 5f's cluster sizes, 6a and 6b are held for a ticket of their own (amends ADR-181 section 1, ADR-199
     * sections 1 and 2, ADR-193 sections 6 and 7, ADR-192 sections 2, 4 and 5, ADR-088's draw, ADR-139 section 2's
     * mechanism; #458). Its section 15 reads it against ADR-218: two of that record's sorting reads are gone, and
     * of the two sorting statements stage 4b gains, an occurrence's rarest shingles is bounded by one occurrence,
     * and a page's candidate pairs grows with the signed occurrences that share a bucket, is not measured, and is
     * excepted as it stands by the operator's choice, its size and its bounded form being #476's, as are one
     * occurrence's containment candidates, held on the heap. The reads of ADR-218 section 3 that are left and
     * that #472 does not take are #477's. Being the next change to {@code similarity}, it ships ADR-219's
     * clause in stage 3's grouping, which is ADR-219's decision and moves no run id this record did not.
     * Re-minting {@code extraction} and {@code corpus}, it also carries out the removals ADR-216 section 5
     * deferred to the next change to each (#469), which move no run id this record did not either.
     */
    public static final String NO_CLASS_HOLDS_EVERY_OCCURRENCE_OF_A_RUN = FILE
            + "0220-no-class-holds-every-occurrence-of-a-run-stage-2s-resume-the-census-stage-4b-and-stage-5e-read-a-page-at-a-time-or-ask-by-key-and-what-is-still-held-says-why.md";

    /**
     * ADR-221 -- {@code shingle_by_hash} is an index on {@code (shingle_parameter_identity, shingle_hash)} over
     * the rows of one stage-2 run, the run stage 4b reads, where ADR-182 built it over every run's rows. Stage
     * 4b builds it where it is absent or is not that run's, dropping first what it finds, and tells whose it is
     * by the statement {@code sqlite_master} keeps. The run id is written into the statement, so the build
     * refuses an id that is not 64 lowercase hexadecimal characters. Containment retrieval keeps the run as a
     * bound value, which SQLite matches to the index's own when it plans the statement with its values. The
     * build wrote 46.1 to 50.5 bytes for each row of the run at its peak on synthetic ledgers, where the
     * whole-table build wrote 182.8 to 185.6 for each row the table keeps. An earlier run's rows stay, at 277.5
     * bytes a shingle row in the file, and their removal is #481's (amends ADR-060, ADR-182, ADR-193,
     * ADR-204, ADR-211, ADR-218, ADR-219, ADR-222 and ADR-224; decides #468). The choices are the coordinating session's, to which the operator handed them.
     */
    public static final String THE_HASH_INDEX_IS_OVER_THE_ROWS_OF_THE_RUN_IN_HAND = FILE
            + "0221-shingle-by-hash-is-an-index-on-the-rows-of-the-run-in-hand-and-an-earlier-runs-rows-stay.md";

    /**
     * ADR-222 -- a stage's version names {@code pipeline} only while a class of {@code pipeline} holds a
     * rule that shapes that stage's output: a verdict, a cache key, a cluster or text of the deliverable.
     * Every class of {@code pipeline} was read; eight rules were found, one of seed measurement, two of
     * embedding scoring and five of generation, and they are the listed allowance. Content census, content
     * redundancy and arrangement stop naming {@code pipeline}; the other three keep it. Run ids move once,
     * from content census to generation (amends ADR-058, ADR-157 and ADR-219; decides #353).
     */
    public static final String A_STAGE_NAMES_PIPELINE_ONLY_WHILE_PIPELINE_HOLDS_A_RULE_OF_IT = FILE
            + "0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md";

    /**
     * ADR-223 -- 5f's size report, 6a and 6b go through one seed partition at a time: 5f keeps five numbers a
     * partition; 6a orders the partitions from one row a seed, arranges and records one partition's clusters
     * at a time, and writes its page as the partitions come; 6b reads the clusters a partition at a time, asks
     * by key whether a cluster is written, and writes the tree a partition at a time, a synthesis doc and a
     * fault asked by key; the manifest is a read of its own, a page of the run's members at a time in occurrence
     * order; the arrangement's page, the index and the manifest are written beside the target and moved into
     * place. The furniture rule stays over every picture of the tree and keeps a digest and a hash for each
     * distinct picture, and the clusters nothing could be sent for stay held, each with its reason. Four of
     * ADR-218's sorting reads go. The pages and the manifest are byte for byte the same. Built, on the tree
     * ADR-222 left: the run ids of stages 5, 6a and 6b move, and stages 1 to 4 do not. Its section 13 reads
     * what the build did beyond the record against the code, and sends back the two reads of every survivor,
     * each to be asked for by name, and the labels of 6a's two per-partition counters (amends ADR-220
     * section 9, ADR-218 section 3, ADR-193 sections 6 and 7, ADR-204 sections 3 and 4, ADR-192 sections 4 and
     * 5, ADR-190, ADR-150 section 5 and ADR-149 section 9; #472).
     */
    public static final String THE_LAST_THREE_STAGES_GO_THROUGH_ONE_SEED_PARTITION_AT_A_TIME = FILE
            + "0223-5fs-size-report-6a-and-6b-go-through-one-seed-partition-at-a-time-and-what-is-still-held-says-why.md";

    /**
     * ADR-224 -- of the seven rows of ADR-218's table of sorting reads that no other ticket held, three
     * rows, five statements, sort nothing and four rows stay excepted from the bound read into the
     * survivors record, by the operator's choice, each with its measured bytes a row. The two reads of
     * the embedder identities ask for the least, and for the least and the greatest under one name; the invocation account's three counts by
     * kind or category are each one statement that selects counts and no column, naming every constant of
     * its enumeration, {@code other} being the total less those. No index is added. The containment
     * candidates, the review list's read by path, the winning seeds and the members of one partition stay
     * as they stand, and the containment candidates' bounded form goes to #476, after #468. Its two
     * edits, to {@code pipeline} and to {@code embedding}, move the run ids of seed measurement, embedding
     * scoring, arrangement and generation, and add none to content census or content redundancy. ADR-222
     * moves all six in the same build, so the edits add no replay to it, on the condition the record's
     * section 5 states: that no build with ADR-222 and without them is run over the working directory
     * first (amends ADR-218, ADR-220, ADR-198 and ADR-060's list of exceptions; decides #477).
     */
    public static final String THE_ACCOUNTS_COUNTS_AND_THE_EMBEDDER_IDENTITY_READS_SORT_NOTHING = FILE
            + "0224-the-invocation-accounts-counts-by-kind-and-the-two-reads-of-the-embedder-identities-sort-nothing-and-four-of-adr-218s-reads-stay-excepted.md";

    /**
     * ADR-225 -- stage 4b sorts and holds nothing that grows with the signed occurrences sharing a band value
     * or with the occurrences sharing one occurrence's rarest hashes: a page's candidate pairs are found from
     * the page's band rows that share a value and each such value's rows read a thousand at a time, a pair
     * already in one component not scored again; an occurrence's containment candidates are merged from one
     * ordered read for each of its rarest hashes, a thousand rows at a time, and gone through a thousand at a
     * time. {@code shingle_by_hash} gains the occurrence as its third column, and every read of one
     * occurrence's shingles names the index on the occurrence, which that column would otherwise draw it
     * from. The verdicts are the same. An occurrence's rarest shingles still sort, bounded by one occurrence
     * (amends ADR-221, ADR-220, ADR-218 and ADR-224; decides #476).
     */
    public static final String STAGE_4B_READS_ITS_CANDIDATES_A_THOUSAND_AT_A_TIME = FILE
            + "0225-stage-4b-reads-its-candidate-pairs-and-containment-candidates-a-thousand-at-a-time-and-shingle-by-hash-ends-in-the-occurrence.md";

    /**
     * ADR-226 -- the eight rules ADR-222 found in {@code pipeline} move, all in one change, and no stage's
     * version names {@code pipeline}: what a seed the floor stopped is sent as, and which detected formats
     * list their pictures, to {@code extraction}; what the relevance floor lets stage 5e do, as the two
     * actions and the reason, to {@code embedding}; how a cluster's exemplars are gathered, behind a callback,
     * why a cluster is unwritten, and a survivor with no score listed with 0.0, to {@code synthesis}; every
     * profile key as written, to {@code profile}, which generation's version now names. Persisted names,
     * cache keys and operator text are unchanged; every stage from extraction to generation is minted once
     * (amends ADR-222, ADR-058, ADR-157, ADR-190, ADR-186, ADR-100, ADR-150, ADR-133 and ADR-152; decides #479).
     */
    public static final String NO_STAGE_NAMES_PIPELINE_AND_ITS_RULES_LIVE_IN_THE_CAPABILITY_MODULES = FILE
            + "0226-the-eight-rules-in-pipeline-live-in-extraction-embedding-synthesis-and-profile-and-no-stages-version-names-pipeline.md";

    /**
     * ADR-227 -- the relevance floor's step withdraws the below-threshold removals its scoring run has
     * standing in every case, the one where the vectors carry no single embedder identity included, so
     * {@code FloorReach} no longer answers whether to. Withdrawing publishes more, the direction ADR-042
     * warns of, and is taken on ADR-118 and ADR-088. The step's lines are unchanged; the run ids of seed
     * measurement, embedding scoring, arrangement and generation move (amends ADR-226; decides #486).
     */
    public static final String THE_FLOORS_STEP_WITHDRAWS_ITS_REMOVALS_IN_EVERY_CASE = FILE
            + "0227-the-relevance-floors-step-withdraws-its-standing-removals-where-the-vectors-carry-no-single-embedder-identity.md";

    /**
     * ADR-228 -- a scoring run names the embedding model's artefact as Ollama reports it when the run is
     * minted, its manifest digest and weight dtype, so a pull that changes either is a different scoring
     * run; and scoring, clustering, the relevance floor and the label file each read the one embedder
     * identity the vectors carry under that artefact, never every identity under the model's name. No DDL;
     * seed measurement, embedding scoring, arrangement and generation are minted again (amends ADR-227,
     * ADR-224 and, in four places, ADR-230; applies ADR-117 and ADR-084; decides #488).
     */
    public static final String A_SCORING_RUN_NAMES_THE_EMBEDDING_MODELS_ARTEFACT_AND_READS_ONE_IDENTITY = FILE
            + "0228-a-scoring-run-names-the-embedding-models-artefact-and-reads-the-vectors-of-one-embedder-identity.md";

    /**
     * ADR-229 -- every run's rows are kept in the twenty-six tables keyed by a run, the database file is not
     * made smaller, and no command removes anything: the growth is stated table by table. A run over a walk
     * that is no longer its corpus root's latest finished walk is never arrived at again by {@code vespera
     * run}, and {@code vespera label} still reads the one the label file names. Nothing under {@code
     * src/main} changes, so no run id moves (amends ADR-221 section 7, its Consequences and what it left
     * undecided; decides #481).
     */
    public static final String EVERY_RUNS_ROWS_ARE_KEPT_AND_THE_FILE_IS_NOT_MADE_SMALLER = FILE
            + "0229-every-runs-rows-are-kept-and-the-database-file-is-not-made-smaller-a-run-over-an-earlier-walk-is-never-arrived-at-again-and-is-still-read.md";

    /**
     * ADR-230 -- the clusters standing under a scoring run are of its survivors as they are now. The floor's
     * step decides again on every invocation, so the clustering step honours its completion record only where
     * no surviving member of a seed partition lacks a cluster row and no cluster row is of an occurrence that
     * does not survive, and forms the clusters again under the same run otherwise; and the arrangement's identity names the removals standing under the scoring
     * run, left out at zero, so the two sets of survivors are two arrangements with an approval each. The
     * build touches {@code pipeline} and {@code ledger} alone (amends one sentence each of ADR-118, ADR-116,
     * ADR-087 and ADR-157 and two of ADR-229; decides #489).
     */
    public static final String THE_CLUSTERS_UNDER_A_SCORING_RUN_ARE_OF_ITS_SURVIVORS_AS_THEY_STAND = FILE
            + "0230-the-clusters-under-a-scoring-run-are-of-its-survivors-as-they-stand-and-the-arrangements-identity-names-the-removals-standing.md";

    /**
     * ADR-231 -- the embedding step asks Ollama for the embedding model's artefact once more when its last
     * chunk is embedded, and where that is not the artefact its scoring run names it stops the invocation
     * and records no completion, so the run is embedded in full if it is ever arrived at again; and scoring
     * refuses a usable seed with no vector under the run's embedder identity as it refuses a survivor, where
     * it left the seed out without a word; a usable seed with no chunk, its only text being page headers and
     * footers, is left out with a line. No DDL and no new delete; seed measurement, embedding scoring,
     * arrangement and generation are minted again (amends ADR-228, ADR-225 and ADR-192 in the sentences it
     * names; decides #496).
     */
    public static final String A_PULL_WHILE_THE_EMBEDDING_STEP_RUNS_STOPS_IT_AND_SCORING_REFUSES_A_SEED_WHOSE_CHUNKS_HAVE_NO_VECTOR =
            FILE
                    + "0231-the-embedding-step-stops-unrecorded-where-the-embedding-model-was-pulled-while-it-ran-and-scoring-refuses-a-seed-whose-chunks-have-no-vector.md";

    /**
     * ADR-232 -- stage 2's tier 1 and the seed's usability bar, one rule, count the text the chunker cuts
     * chunks from: a corpus file whose only text is in page headers and footers earns {@code
     * degenerate-output} under a reason of its own, where it survived, had no chunk and stopped relevance
     * scoring on every invocation; and a seed of that kind is recorded as an unusable seed, where ADR-231
     * section 2a left it out with a warning. No verdict kind, no DDL and no delete; every stage from
     * extraction to generation is minted again (amends ADR-070, ADR-083, ADR-145 and ADR-231 in the
     * sentences it names; decides #499).
     */
    public static final String A_FILE_WHOSE_ONLY_TEXT_IS_IN_PAGE_HEADERS_AND_FOOTERS_IS_DEGENERATE_OUTPUT_AND_SUCH_A_SEED_IS_UNUSABLE =
            FILE
                    + "0232-a-file-whose-only-text-is-in-page-headers-and-footers-is-degenerate-output-at-stage-2-and-a-seed-of-that-kind-is-an-unusable-seed.md";

    /**
     * ADR-233 -- the private-paths guard reads what stands beside the name {@code .claude} in a token's
     * text: a special parameter of the shell and the start of a variable with a word may stand before it,
     * an expansion that may be empty is taken off after it, and a token headed by {@code /} is an option
     * as one headed by {@code -} is; a leading {@code ~} in a file tool's field is the home folder, as it
     * is at the head of a token; a place a link in the guard's own {@code .claude} folder leads to is
     * closed as that folder is; and on Windows a name of dots with a stream name after it is a name made
     * only of dots, and a stream name runs to the end of its name. The unused {@code within} is removed
     * (amends ADR-215 sections 3(c), 5, 7 and 8 and ADR-217 sections 1 and 2; keeps ADR-196, ADR-201 and
     * ADR-212; nothing under {@code src/main} changes). Its tests are Node tests under {@code
     * src/test/hooks}.
     */
    public static final String THE_GUARD_READS_WHAT_STANDS_BESIDE_THE_NAME_CLAUDE_AND_A_LINK_OUT_OF_ITS_FOLDER = FILE
            + "0233-the-private-paths-guard-reads-what-stands-beside-the-name-claude-a-leading-tilde-in-a-field-and-a-link-out-of-its-own-folder.md";

    /**
     * ADR-234 -- stage 4b's containment removes no document a row of its run already names as kept and
     * names no removed document as a container, so no redundancy pointer names a document the same pass
     * removed; a candidate cut of the relevance report keeps the documents whose band is at or above the
     * band it opens; and a verdict reason is formatted in one locale (amends ADR-079 and ADR-088's cuts).
     */
    public static final String NO_REDUNDANCY_POINTER_NAMES_A_REMOVED_DOCUMENT = FILE
            + "0234-no-redundancy-pointer-names-a-removed-document-a-cut-is-read-from-the-band-and-a-verdict-reason-is-written-in-one-locale.md";

    /**
     * ADR-235 -- a path in {@code documents.csv} that begins with {@code =}, {@code +}, {@code -} or {@code @}
     * is written behind a single quote, so that a spreadsheet opening the listing shows it as text and runs no
     * formula (settles review register finding R32, on the operator's answer; amends ADR-104 and ADR-136 §5 in
     * that one respect).
     */
    public static final String A_MANIFEST_CELL_A_SPREADSHEET_WOULD_RUN_IS_WRITTEN_BEHIND_A_QUOTE = FILE
            + "0235-a-path-in-the-manifest-a-spreadsheet-would-run-as-a-formula-is-written-behind-a-single-quote.md";

    /**
     * ADR-236 -- {@code document_cluster} gains an index on the winning seed, the run and the cluster ordinal,
     * so that the three reads of one seed partition go to that seed's rows under one scoring run and the
     * sizes of its clusters are counted in order, sorting nothing; the build start-up makes of it joins
     * ADR-218's class of index builds with its measured size, and ADR-218's row 12 is gone (settles review
     * register finding R21).
     */
    public static final String A_PARTITIONS_READS_SEEK_ONLY_ITS_RUNS_ROWS = FILE
            + "0236-a-seed-partitions-reads-seek-its-rows-under-one-scoring-run-by-an-index-on-the-seed-the-run-and-the-cluster.md";

    /**
     * ADR-237 -- stage 4b's read of one hash's occurrences carries the stage-2 run written into its text, as
     * the index built for that run does, and is prepared once for the containment pass where the pass runs in
     * one transaction, so that binding a hash never has SQLite compile it again (amends ADR-221 section 2 and
     * ADR-225 section 2; settles review register finding R20).
     */
    public static final String THE_READ_OF_ONE_HASHS_OCCURRENCES_IS_PREPARED_ONCE_A_PASS = FILE
            + "0237-the-read-of-one-hashs-occurrences-names-its-run-in-its-text-and-is-prepared-once-for-the-containment-pass.md";

    /**
     * ADR-238 -- stage 4b's pair loop passes over a row of a bucket that is already in the one component of
     * every lesser member the page has in that bucket, asking once where it asked once for each of them; the
     * components, the verdicts and the scores are the same. ADR-225's offer of a pair once for each band it
     * shares, its scoring of a pair below the cut once for each, and its reading of a bucket again for each
     * page stand (settles review register finding R23).
     */
    public static final String A_ROW_ALREADY_IN_THE_COMPONENT_OF_A_BUCKETS_LESSER_MEMBERS_IS_PASSED_OVER = FILE
            + "0238-a-bucket-row-already-in-the-component-of-the-pages-lesser-members-in-that-bucket-is-passed-over-with-one-question.md";

    /**
     * ADR-239 -- a page's read of one bucket hands back only the rows whose occurrence is greater than the least
     * occurrence of the page in that bucket, the only rows that can make a pair with the page there, so a page
     * whose occurrence is the greatest of a bucket is handed none of it; the pairs offered, the components, the
     * verdicts and the scores are the same. ADR-225's first statement, its offer of a pair once for each band it
     * shares and its reading of a bucket for each page stand, as ADR-238 leaves them (amends ADR-225 section 1's
     * second statement; settles the part of review register finding R23 that ADR-238 left).
     */
    public static final String A_PAGE_READS_OF_A_BAND_VALUE_ONLY_THE_ROWS_THAT_CAN_PAIR_WITH_IT = FILE
            + "0239-a-pages-read-of-a-bucket-hands-back-only-the-rows-above-its-least-occurrence-in-it.md";

    /**
     * ADR-240 -- 6b's tree asks what it lists of each survivor, its path, its content key and its score, a page
     * of survivors at a time, where it asked one survivor at a time in each of its three passes; the manifest's
     * cluster place, the doc read twice and the exemplar's score by key stand as ADR-223 records them (amends
     * ADR-223's "a lookup by key for each survivor"; settles review register finding R24).
     */
    public static final String THE_TREE_ASKS_ABOUT_A_PAGE_OF_SURVIVORS_AT_A_TIME = FILE
            + "0240-the-tree-asks-what-it-lists-of-each-survivor-a-page-of-survivors-at-a-time.md";

    /**
     * ADR-241 -- the manifest asks for the places of a page's clusters at once, a cluster's synthesis doc is read
     * once, for its file and its row of the index, and a survivor's pictures are looked up by the content hash its
     * listing read, with no lookup of their own. The bytes of every page stand (amends ADR-240 section 1, ADR-223
     * sections 6, 7 and 13 and ADR-149 section 9; settles what ADR-240 left of review register finding R24).
     */
    public static final String THE_MANIFEST_ASKS_A_PAGES_PLACES_AND_A_SYNTHESIS_DOC_IS_READ_ONCE = FILE
            + "0241-the-manifest-asks-a-pages-places-together-a-clusters-synthesis-doc-is-read-once-and-a-survivors-pictures-are-looked-up-by-its-listed-key.md";

    /**
     * ADR-242 -- every page moved over its place, the arrangement page, the review list, the index and the
     * manifest, is moved by {@code ledger.ReplacingMove}, attempted again up to five times in all, the waits
     * doubling from a tenth of a second, where Windows refuses the move as access denied while another program
     * holds the file; any other failure is thrown at once (amends ADR-223 sections 3 and 6; settles review
     * register finding R18).
     */
    public static final String A_MOVE_REFUSED_AS_ACCESS_DENIED_IS_ATTEMPTED_AGAIN = FILE
            + "0242-a-page-moved-over-its-place-is-moved-again-a-few-times-where-the-move-is-refused-as-access-denied.md";

    /**
     * ADR-243 -- the reads that ask a page of occurrences by key, the content keys of {@code extraction} and the
     * scores of {@code embedding}, take the ledger's one page size, {@code KeysetPages.ROWS_IN_A_PAGE}, and keep
     * none of their own; the scores are cut into pages once, where they are asked of the table. Rides the re-mint
     * ADR-237 to ADR-242 already make, on the operator's word that no run was made since (applies ADR-216 section
     * 1; settles architect follow-up A11).
     */
    public static final String THE_READS_BY_KEY_TAKE_THE_LEDGERS_PAGE = FILE
            + "0243-the-reads-that-ask-a-page-of-occurrences-by-key-take-the-ledgers-page-and-cut-it-once.md";

    /**
     * ADR-244 -- the answers the relevance floor is read against are those given under the scoring run's embedder
     * identity, a page's move refused as Windows refuses a file another program holds open is attempted again
     * whatever error Java names it by short of a more specific type, a document already kept in another's place
     * is not checked for a container, the embedding step mints its run under the model its gate read, a keyset
     * read refuses a statement it cannot tell the end of, and scoring asks a page of survivors' chunk counts
     * together (amends ADR-242 section 3 and ADR-234 section 1; applies ADR-228 sections 2 and 5).
     */
    public static final String THE_FLOORS_ANSWERS_ARE_UNDER_THE_RUNS_IDENTITY_AND_A_SHARING_VIOLATION_IS_TRIED_AGAIN = FILE
            + "0244-the-floors-answers-are-those-under-the-runs-embedder-identity-a-move-refused-as-a-sharing-violation-is-attempted-again-and-a-document-kept-for-another-is-checked-for-no-container.md";

    /**
     * ADR-245 -- stage 4b asks a page of its documents at once whether a row already keeps them, a move refused by
     * an error Java has no more specific type for is attempted again only on Windows, where a sharing violation
     * comes that way, the keyset pager writes its statement's bound itself, the counts of chunks and the seeds'
     * keys are asked a page at a time, and 5d scores the ledger's own pages of survivors. Rides the re-mint of
     * stages 2 to 6b that ADR-237 to ADR-244 already make (applies ADR-216 section 1; amends ADR-244).
     */
    public static final String A_PAGE_IS_ASKED_WHETHER_IT_IS_KEPT_AND_A_SHARING_VIOLATION_IS_TRIED_AGAIN_ONLY_ON_WINDOWS = FILE
            + "0245-stage-4b-asks-a-page-whether-its-documents-are-kept-a-move-is-attempted-again-for-a-sharing-violation-only-on-windows-and-the-pager-writes-its-own-bound.md";

    /**
     * ADR-246 -- a move refused by an error Java has no more specific type for is attempted again where the page's
     * place is on a drive Windows serves, read from Linux under WSL or over a share, as on Windows; the confidence
     * distribution goes through the ledger's own pages of survivors; stage 4b asks which documents are kept by its
     * one read by key; and the seeds' read counter moves a page at a time. Rides the re-mint of stages 2 to 6b that
     * ADR-237 to ADR-245 already make (applies ADR-216 section 1; amends ADR-245).
     */
    public static final String A_MOVE_ON_A_DRIVE_WINDOWS_SERVES_IS_TRIED_AGAIN_AND_THE_SURVIVORS_PAGES_ARE_THE_LEDGERS = FILE
            + "0246-a-move-on-a-drive-windows-serves-is-attempted-again-and-the-survivors-pages-are-the-ledgers.md";

    /**
     * ADR-247 -- stage 4b asks whether a page of documents is kept of the index on the kept document, the run
     * compared as a value so that the planner does not read the whole run's rows for each page; a drive Windows
     * serves is told by fewer names, virtiofs among them and no disk Linux mounts itself, and asked once a move,
     * and a lookup that fails leaves the move's own failure standing (amends ADR-245 and ADR-246).
     */
    public static final String STAGE_4B_ASKS_WHETHER_A_PAGE_IS_KEPT_OF_ITS_OWN_INDEX = FILE
            + "0247-stage-4b-asks-whether-a-page-is-kept-of-its-own-index-and-a-drive-windows-serves-is-told-once.md";

    /**
     * ADR-248 -- stage 4b's reads of which documents are signed and which removed compare the run as a column, so
     * that the primary key, which holds the occurrence and the run, finds each row of the run by both; only the
     * question whether a page is kept compares it as a value (amends ADR-247 section 1).
     */
    public static final String ONLY_THE_KEPT_QUESTION_COMPARES_THE_RUN_AS_A_VALUE = FILE
            + "0248-only-stage-4bs-question-whether-a-page-is-kept-compares-the-run-as-a-value.md";

    /**
     * ADR-249 -- a decision record holds its decision, the context it answers and its reasons; whether a run has
     * been made, and the history of the record's making, stay out of it.
     */
    public static final String A_RECORD_HOLDS_ITS_DECISION_AND_NO_HISTORY = FILE
            + "0249-a-decision-record-holds-its-decision-and-no-history.md";

    /**
     * ADR-250 -- stage 2 writes a second page at its end, the survivor list: every survivor of its run that
     * carries a metrics row under it, by path, with its page and word counts, read a page at a time through a
     * read of the ledger that sorts nothing, and touching no module a stage's version names (extends ADR-175
     * section 7).
     */
    public static final String STAGE_2_WRITES_THE_SURVIVOR_LIST_BESIDE_THE_REVIEW_LIST = FILE
            + "0250-stage-2-writes-the-survivor-list-of-the-files-it-converted-and-did-not-remove.md";

    /**
     * ADR-251 -- the one statement of the ledger whose rows can be as many as a walk's is the read of stage 2's
     * failures by path, the two reads that ask by key being as long as what they are given; whether the survivor
     * list gains a further column is undecided, not refused; and the scope of the two listeners that write a page
     * at the end of stage 2 is stated in the code, the record cited for it stating none and its case being held
     * by a guard in each listener (amends three sentences of the record before it).
     */
    public static final String ONE_STATEMENT_OF_THE_LEDGER_IS_AS_LONG_AS_A_WALK = FILE
            + "0251-one-statement-of-the-ledger-is-as-long-as-a-walk-the-survivor-lists-further-columns-are-undecided-and-its-listeners-scope-is-stated-in-the-code.md";

    /**
     * ADR-252 -- compiled code, fonts, certificates and detached signatures, and databases are out of scope,
     * each recognised by its signature as a detected format of its own once the bytes read are not text; an
     * email is out of scope too, an OLE compound file named .msg or text named .eml, as a subtype of each
     * (extends ADR-146, amends ADR-094's sentence on .msg). A file with no signature earns no verdict.
     */
    public static final String COMPILED_CODE_FONTS_CERTIFICATES_AND_DATABASES_ARE_OUT_OF_SCOPE = FILE
            + "0252-compiled-code-fonts-certificates-databases-and-emails-are-out-of-scope.md";

    /**
     * ADR-253 -- every decision record, from ADR-001 on, holds its decision and no history of its making; a
     * reconstituted record keeps its verbatim summary (extends ADR-249 section 4).
     */
    public static final String EVERY_RECORD_HOLDS_ITS_DECISION_AND_NO_HISTORY = FILE
            + "0253-every-decision-record-holds-its-decision-and-no-history.md";

    /**
     * ADR-254 -- signed data with no content is recognised in the three encodings of its length that DER and BER
     * give a sequence, the short one-byte form among them; a font is also an sfnt that opens with Apple's
     * {@code true} or {@code typ1}; and the two listeners that write a page at the end of stage 2 say a failure
     * of any kind in one line, throwing none (amends ADR-252 and applies ADR-175 section 7).
     */
    public static final String A_FAILURE_AT_THE_END_OF_STAGE_2_IS_SAID_WHATEVER_IT_WAS = FILE
            + "0254-a-signature-of-short-length-and-an-apple-font-are-out-of-scope-and-a-failure-at-the-end-of-stage-2-is-said-whatever-it-was.md";

    /**
     * ADR-255 -- a policy refusal at stage 2, "File format not allowed", means the converter named no format for
     * the bytes it was sent, and no pipeline ran; such a file comes back SKIPPED, not FAILURE (amends one
     * sentence of ADR-100's Context).
     */
    public static final String A_POLICY_REFUSAL_MEANS_THE_CONVERTER_NAMED_NO_FORMAT = FILE
            + "0255-a-policy-refusal-at-stage-2-means-the-converter-named-no-format-for-the-bytes-it-was-sent.md";

    /**
     * ADR-256 -- a file whose bytes matched no signature, detected as of no known kind or as text, and whose
     * name ends with one of the endings the profile's outOfScopeNameEndings lists, is out of scope; the list is
     * folded, de-duplicated and sorted, and stage 1's configuration consumed records it (extends ADR-252 §5
     * and ADR-146, keeps ADR-094 and ADR-095).
     */
    public static final String NAME_ENDINGS_THE_PROFILE_LISTS_ARE_OUT_OF_SCOPE = FILE
            + "0256-a-file-whose-name-ends-with-an-ending-the-profile-lists-is-out-of-scope-where-its-bytes-matched-no-signature.md";

    /**
     * ADR-257 -- every read that asks a list of keys with {@code IN} has the list cut into pages by one place,
     * {@code ledger}'s {@code ListedPages}, and not by a loop of its own; the walk anomalies' comparison pages by
     * {@code KeysetPages} like the other reads (applies ADR-243 to ADR-246, ADR-216 section 1).
     */
    public static final String ONE_CUT_OF_A_LIST_OF_KEYS_INTO_PAGES = FILE
            + "0257-one-cut-of-a-list-of-keys-into-pages-and-the-walk-anomalies-are-paged-like-the-other-reads.md";

    /**
     * ADR-258 -- the rules of ADR-249 and ADR-253 are checked in the claims job too, from one list of words the
     * test reads as well, and a link from one record to another opens a record (applies ADR-249 and ADR-253).
     */
    public static final String THE_RECORDS_RULES_ARE_CHECKED_IN_THE_CLAIMS_JOB_TOO = FILE
            + "0258-the-records-rules-are-checked-in-the-claims-job-too-from-one-list-of-words-and-every-link-between-records-resolves.md";

    /**
     * ADR-260 -- a shingle is boilerplate where its document count is at least ceil(floor x N), the product
     * taken in exact decimal arithmetic on the floor's decimal value (amends ADR-080).
     */
    public static final String A_SHINGLE_REACHES_THE_BOILERPLATE_FLOOR_BY_EXACT_DECIMAL_ARITHMETIC = FILE
            + "0260-a-shingle-reaches-the-boilerplate-floor-by-exact-decimal-arithmetic.md";

    /**
     * ADR-262 -- stage 3 writes {@code document-frequency.html}, one row per share of the documents rounded down
     * to the hundredth, computed by {@code similarity} and rendered by {@code pipeline}; the profile, the last
     * line and stage 4's gate line point the boilerplate floor at it (amends ADR-075, fulfils ADR-074).
     */
    public static final String STAGE_3_WRITES_THE_PAGE_THE_BOILERPLATE_FLOOR_IS_READ_OFF = FILE
            + "0262-stage-3-writes-the-page-the-boilerplate-floor-is-read-off.md";

    /**
     * ADR-265 -- {@code vespera run} rewrites {@code progress.html} in the working directory while it runs, from
     * what the job holds in memory, off the step threads, naming no path and no document, and ends on a write
     * that says how the invocation ended and stops the reload; a write that fails fails nothing.
     */
    public static final String THE_RUN_REWRITES_A_PROGRESS_PAGE_WHILE_IT_RUNS = FILE
            + "0265-vespera-run-rewrites-a-progress-page-in-the-working-directory-while-it-runs.md";

    /**
     * ADR-266 -- {@code vespera run} and {@code vespera label} name the progress page on their first line and open
     * it once, after its first write, through a {@code PageOpener}, with no setting, unless {@code CI} is set or no
     * display is there; {@code vespera label} writes the page too, with the answers it counted (amends ADR-265).
     */
    public static final String EVERY_INVOCATION_NAMES_AND_OPENS_ITS_PROGRESS_PAGE = FILE
            + "0266-every-invocation-names-its-progress-page-first-and-opens-it-and-vespera-label-writes-it-too.md";

    /**
     * ADR-267 -- the progress page draws tiles, a bar of the running step's count, a timeline of the steps and
     * charts over time from at most 256 samples held in memory, in SVG written in Java; its table of steps and a
     * table of the samples are {@code progress-steps.html} and {@code progress-samples.html}, linked both ways; one
     * fixed script marks a page no longer rewritten (amends ADR-265).
     */
    public static final String THE_PROGRESS_PAGE_DRAWS_CHARTS_AND_ITS_TABLES_ARE_PAGES_OF_THEIR_OWN = FILE
            + "0267-the-progress-page-draws-tiles-a-timeline-of-the-steps-and-charts-over-time-and-its-tables-are-pages-of-their-own.md";

    /**
     * ADR-268 -- the progress page shows the survivors and the verdicts by kind of the step removing occurrences,
     * with rates over the last ten minutes, from counts held in memory; sizes in the largest unit at least 1; every
     * chart has a heading, a caption, titled axes, a size axis over its own range, and the data-viz method's palette
     * (amends ADR-265 and ADR-267).
     */
    public static final String THE_PROGRESS_PAGE_SHOWS_WHAT_IS_REMOVED_AND_DRAWS_TO_THE_DATA_VIZ_METHOD = FILE
            + "0268-the-progress-page-shows-what-the-stage-that-removes-occurrences-has-removed-and-draws-to-the-data-viz-method.md";

    /**
     * ADR-269 -- the progress page is four tabs, {@code progress.html}, {@code progress-steps.html}, {@code
     * progress-samples.html} and {@code progress-runs.html}, each with one bar of tabs, the status line naming when
     * the invocation started and ended, and one fixed script at every write that also draws a hover from each
     * chart point's attributes; the tab of runs lists every run of the working directory, read before the first
     * step and after the last (amends ADR-265, ADR-266, ADR-267 and ADR-268).
     */
    public static final String THE_PROGRESS_PAGE_IS_FOUR_TABS_AND_LISTS_THE_RUNS_THE_WORKING_DIRECTORY_HOLDS = FILE
            + "0269-the-progress-page-is-four-tabs-draws-a-hover-over-each-chart-and-lists-the-runs-the-working-directory-holds.md";

    /**
     * ADR-270 -- every log Vespera writes is in the working directory's {@code logs} folder: {@code vespera.log},
     * the files it rolls into, and the invocation account, written there by every invocation that starts the job
     * with no setting; {@code vespera.account-dir} is no longer read, and set it costs one warning naming the folder
     * (amends ADR-093, ADR-198, ADR-203, ADR-212, ADR-264 and ADR-265).
     */
    public static final String EVERY_LOG_IS_IN_THE_WORKING_DIRECTORYS_LOGS_FOLDER = FILE
            + "0270-every-log-vespera-writes-is-in-the-working-directorys-logs-folder-the-invocation-account-among-them.md";

    /**
     * ADR-271 -- a survivor whose content another survivor carries in another language, found by a path that
     * differs from the other's in one lowercase language folder or by mutual nearest mean vectors at or above
     * {@code translationSimilarityFloor}, is {@code translation-of} the copy in the language {@code
     * preferredLanguages} names first; a new step between embedding scoring and relevance scoring, and a page
     * the floor is read off (amends ADR-057 and ADR-157).
     */
    public static final String ONE_COPY_OF_A_TRANSLATION_SET_SURVIVES = FILE
            + "0271-one-copy-of-a-translation-set-survives-in-the-language-the-profile-prefers-first.md";

    /**
     * ADR-272 -- the build asks git for each module's last commit and its parents, and writes {@code unknown}, with
     * its existing warning, for a module answered by a commit with no parent in a shallow clone, so the module is
     * refused at mint time; a module answered inside the window keeps its SHA (amends ADR-058).
     */
    public static final String A_SHALLOW_CLONES_BOUNDARY_IS_WRITTEN_AS_UNKNOWN = FILE
            + "0272-a-module-whose-answer-is-the-boundary-of-a-shallow-clone-is-written-as-unknown.md";

    /**
     * ADR-273 -- the translation step reads a candidate's language without its vector and each mean vector only as
     * the comparison reads its block, takes a vector's width from one read of the vector cache, and reads {@code
     * relevanceScoreFloor}, {@code translationSimilarityFloor} and {@code preferredLanguages} from one load of the
     * profile when the scoring run is minted, the page stating the two keys as they read there (amends ADR-271).
     */
    public static final String THE_TRANSLATION_STEP_READS_A_MEAN_VECTOR_ONLY_TO_COMPARE_IT_AND_THE_PROFILE_ONCE = FILE
            + "0273-the-translation-step-reads-each-mean-vector-only-to-compare-it-and-the-profile-only-when-its-run-is-minted.md";

    /**
     * ADR-274 -- the deliverable is HTML, {@code index.html} and one page a cluster, with every value escaped and
     * the writing's Markdown rendered from a subset by a renderer of Vespera's own; every survivor it lists is copied from the archive, read only, into {@code
     * documents/} and kept only where its SHA-256 equals the key stage 2 recorded; a module of its own, {@code
     * deliverable}, writes it and no stage names it, so the tree is drawn again with no question put; the closing
     * line names the index, which is opened once (amends ADR-103, ADR-104, ADR-135, ADR-206, ADR-222 and others).
     */
    public static final String THE_DELIVERABLE_IS_HTML_WITH_A_VERIFIED_COPY_OF_EVERY_SURVIVOR = FILE
            + "0274-the-deliverable-is-html-with-a-verified-copy-of-every-survivor-it-lists-and-its-rendering-keys-no-run.md";

    /**
     * ADR-275 -- every {@code <div>} of every page Vespera writes carries a {@code title}, fixed words saying what it
     * shows and holding no value of the invocation, escaped for its attribute; each of the sixteen steps has one
     * description in {@code StepNames}, which its step of the timeline opens with as a {@code <title>} (amends
     * ADR-268, ADR-269, ADR-274 and ADR-075).
     */
    public static final String EVERY_DIV_SAYS_ON_HOVER_WHAT_IT_SHOWS_AND_EVERY_STEP_WHAT_IT_DOES = FILE
            + "0275-every-div-of-every-page-vespera-writes-says-on-hover-what-it-shows-and-every-step-of-the-timeline-what-it-does.md";

    /**
     * ADR-276 -- {@code vespera.deliverable-root} names the folder a generation run's tree is drawn in, its index at
     * the top, or the tree is drawn at {@code <working directory>/deliverable/<generation run>} as before; {@code
     * vespera run} refuses, before the job, a root equal to, inside or above the corpus root or the seed folder,
     * compared by real path and on Windows without case, and a named root that is not empty and holds no tree of this
     * working directory; every tree carries {@code vespera-deliverable.txt} naming its working directory and generation
     * run, and a root holding another run's tree is not drawn over; the copies' gibibyte is read on the tree's drive
     * (amends ADR-274 and ADR-103).
     */
    public static final String THE_DELIVERABLE_IS_DRAWN_AT_A_ROOT_THE_OPERATOR_MAY_NAME = FILE
            + "0276-the-deliverable-is-drawn-at-a-root-the-operator-may-name-outside-the-corpus-root-and-the-seed-folder.md";

    /**
     * ADR-277 -- code is a text file, or a file of no known kind whose bytes read as text in its first and last
     * 64 KB, whose name ends with an ending the profile's codeNameEndings lists, or a reference page carrying the
     * mark of a documentation generator built into corpus; stage 1 verdicts it code in its first pass, after what
     * is out of scope and before the log rule, so it is never hashed and no later stage reads it (extends ADR-057,
     * ADR-146, ADR-256 and ADR-268, answers ADR-252, keeps ADR-094 and ADR-095).
     */
    public static final String CODE_IS_RECOGNISED_BY_A_NAME_ENDING_OR_A_GENERATORS_MARK = FILE
            + "0277-code-is-recognised-by-a-name-ending-the-profile-lists-or-by-a-documentation-generators-mark-and-stage-1-takes-it-out-of-the-survivors.md";

    /**
     * ADR-278 -- the control panel starts the jar as its one child, changing nothing in it, with {@code CI=1} and the
     * two UTF-8 encoding flags, reads its merged output to the end on one thread and opens no connection to {@code
     * vespera.db}, finds an invocation it did not start by its holder line, and stops only its own child, descendants
     * first.
     */
    public static final String THE_CONTROL_PANEL_STARTS_THE_JAR_AS_ITS_CHILD_AND_STOPS_ONLY_ITS_OWN = FILE
            + "0278-the-control-panel-starts-the-jar-as-its-child-reads-its-output-to-the-end-and-stops-only-its-own-child.md";

    /**
     * ADR-279 -- {@code vespera run} holds its corpus root by an operating-system lock on a file named for the
     * root's real path, in a folder of the user's outside the archive and every working directory, and a second
     * {@code vespera run} on that root is refused in one line before it writes a progress page.
     */
    public static final String ONE_VESPERA_RUN_PER_CORPUS_ROOT = FILE
            + "0279-one-vespera-run-per-corpus-root-by-a-lock-on-a-file-named-for-its-real-path-outside-every-working-directory.md";

    /**
     * ADR-280 -- {@code <partition>/<cluster>/} holds the cluster's page, {@code index.html}, its pictures and a copy
     * of each of its survivors, and {@code documents/} is no longer written; a copy keeps its original's file name,
     * made safe for every operating system and cut to 100 code units and to 255 UTF-8 bytes with {@code .part}, the
     * device and empty rules applying again after the cut, and only where two names collide without regard to case,
     * or one meets the page's, a picture's or another copy's part, takes its occurrence id after a tilde before its
     * extension; the names are worked out from the cluster's members before its first copy, so a copy that
     * stands is still trusted unread; the survey counts the copies past 259 characters, and the closing line names a
     * {@code documents/} an earlier drawing left and counts its other folders (amends ADR-274, ADR-276, ADR-112,
     * ADR-149 and ADR-150).
     */
    public static final String A_CLUSTERS_FOLDER_HOLDS_ITS_PAGE_AND_ITS_SURVIVORS_COPIES = FILE
            + "0280-a-clusters-folder-holds-its-page-and-a-copy-of-each-of-its-survivors-under-the-originals-own-name-suffixed-only-on-a-collision.md";

    /**
     * ADR-281 -- {@code com.zaxxer.hikari} and Spring Batch's {@code TaskExecutorJobLauncher} write to the console
     * only at WARN and to {@code logs/vespera.log} at INFO, so the last line of output that is not blank is the
     * invocation's closing line.
     */
    public static final String THE_CLOSING_LINE_IS_THE_LAST_LINE = FILE
            + "0281-the-closing-line-is-the-last-line-of-output-and-two-library-loggers-write-to-the-console-only-at-warn.md";

    /**
     * ADR-282 -- a converted occurrence whose stored {@code word_count} is below the profile's {@code
     * degenerateOutputWordFloor} is {@code degenerate-output}, a third tier after tier 1 and tier 2, one value for
     * every detected format; the key ships unset, is no gate, and joins stage 2's identity where set; stage 3 writes
     * {@code word-count-distribution.html}, the survivors' words by detected format and what each candidate floor
     * would remove (amends ADR-070).
     */
    public static final String FEWER_WORDS_THAN_THE_WORD_FLOOR_IS_DEGENERATE_OUTPUT = FILE
            + "0282-an-occurrence-with-fewer-words-than-the-word-floor-is-degenerate-output-whatever-its-detected-format-and-stage-3-writes-the-page-the-floor-is-read-off.md";

    /**
     * ADR-283 -- a folder that directly holds {@code vespera-deliverable.txt} is the top of a deliverable tree, and
     * the private-paths guard refuses every path at or beneath it as a path outside the allow list; no agent reads or
     * writes a file in a tree, wherever it lies.
     */
    public static final String THE_GUARD_READS_A_DELIVERABLE_TREE_AS_OUTSIDE_THE_ALLOW_LIST = FILE
            + "0283-the-private-paths-guard-reads-a-deliverable-tree-as-outside-the-allow-list-wherever-it-lies-by-its-marker.md";

    /**
     * ADR-284 -- code is kept in code sets: each below the nearest folder under the corpus root holding a build file
     * of a list built into corpus, told by its name alone, else below the first folder under the root, the root's own
     * files forming the root's set; a set pass of stage 1, before the hashing, keeps a set's build files and the
     * pictures and companion files of a generated tree as code; two corpus tables record the sets and members; a set's
     * default name is its folder's, and code-set-names.yaml renames it where names are rendered, moving no run (amends
     * ADR-277).
     */
    public static final String CODE_IS_KEPT_IN_CODE_SETS_NAMED_FOR_THEIR_FOLDER = FILE
            + "0284-code-is-kept-in-code-sets-each-below-the-nearest-folder-under-the-corpus-root-holding-a-build-file.md";

    /**
     * ADR-285 -- the control panel's code lives in this build under {@code io.algernon.vespera.ui}, outside the
     * nine modules, and is packaged as a second jar, classifier {@code control-panel}, that the Spring Boot jar does
     * not carry; it names only its own package, {@code java.base} and {@code jdk.httpserver}, so no class of the jar,
     * and no class of the jar names it.
     */
    public static final String THE_CONTROL_PANEL_IS_A_SECOND_JAR_LINKING_NO_CLASS_OF_THE_JAR = FILE
            + "0285-the-control-panel-is-a-second-jar-of-this-build-under-a-package-of-its-own-outside-the-nine-modules-linking-no-class-of-the-jar.md";

    /**
     * ADR-286 -- a cluster's page is one file: a picture, and an image survivor's copy that is a PNG or a JPEG, are
     * shown by a base64 {@code data:} URI on an {@code <img>}'s {@code src}, the one scheme a page names, and no
     * picture file is written; the page is written as UTF-8 to a stream an entry at a time, the bytes counted at each
     * entry's end, to {@code index.html.part} and moved into place, a copy yielding to that part; the files an earlier
     * drawing left in a cluster folder are counted on the closing line; every {@code src} and {@code href} stays on its
     * page or in the tree (amends ADR-274, ADR-280, ADR-276, ADR-149, ADR-150, ADR-242, ADR-223, ADR-220, ADR-103 and
     * ADR-135).
     */
    public static final String A_CLUSTERS_PAGE_IS_ONE_FILE_ITS_PICTURES_INLINED = FILE
            + "0286-a-clusters-page-is-one-file-written-an-entry-at-a-time-through-its-part-with-its-pictures-and-a-png-or-jpeg-image-inlined.md";

    /**
     * ADR-287 -- a log is told by a timestamp in each counted line's first 64 characters, continuation lines left
     * out, and is read in a file of no known kind whose bytes read as text too; a configuration file is told by its
     * first XML element or by its share of setting lines under the profile's configurationSettingShareFloor, an
     * interface definition never being one, and a third pass of stage 1 keeps it with its code set as code or leaves
     * it out of scope outside every set.
     */
    public static final String LOGS_AND_CONFIGURATION_FILES_ARE_TOLD_BY_THEIR_BYTES = FILE
            + "0287-a-log-and-a-configuration-file-are-told-by-their-bytes-whatever-their-detected-format-and-a-configuration-file-is-kept-with-its-code-set-or-is-out-of-scope.md";

    /**
     * ADR-288 -- the operator starts the control panel with {@code java -jar} on its jar, whose manifest names
     * {@code io.algernon.vespera.ui.ControlPanel} as {@code Main-Class} and the Spring Boot jar's file name as
     * {@code Vespera-Jar}; the control panel starts that jar, found beside its own, with the {@code java} of the runtime
     * running it, and refuses with one line where none is there (amends ADR-285 and ADR-278).
     */
    public static final String THE_CONTROL_PANEL_STARTS_THE_JAR_BESIDE_ITS_OWN_WITH_THE_JAVA_RUNNING_IT = FILE
            + "0288-the-operator-starts-the-control-panel-with-java-jar-and-it-starts-the-jar-beside-its-own-with-the-java-running-it.md";

    /**
     * ADR-289 -- a plain tasklet step that fails with an exception logs one closing line naming the step and that
     * it is not recorded as finished, last in the output.
     */
    public static final String A_FAILING_STEP_ENDS_ON_ITS_OWN_CLOSING_LINE = FILE
            + "0289-a-plain-tasklet-step-that-fails-with-an-exception-ends-the-output-on-one-closing-line-of-its-own.md";

    /**
     * ADR-290 -- a fixture repository is run without any {@code GIT_*} variable, so a test's git commits into its own
     * folder and never into a repository the environment names.
     */
    public static final String A_FIXTURE_REPOSITORY_IS_RUN_WITHOUT_GITS_LOCATION_VARIABLES = FILE
            + "0290-a-fixture-repository-is-run-without-gits-location-variables.md";

    /**
     * ADR-291 -- the control panel's server listens on {@code 127.0.0.1} alone at a port the system picks, and answers
     * only a request addressed to it by that address, holding the cookie its start's token is exchanged for, a
     * {@code POST} only from its own origin, with four headers on every response and no file served.
     */
    public static final String THE_CONTROL_PANEL_ANSWERS_ONLY_A_BROWSER_HOLDING_ITS_STARTS_TOKEN_ON_ITS_OWN_ADDRESS = FILE
            + "0291-the-control-panel-listens-on-127-0-0-1-alone-at-a-port-the-system-picks-and-answers-only-a-browser-holding-its-starts-token-on-its-own-address.md";

    /**
     * ADR-292 -- the control panel remembers seven launch values, keyed by the jar's own properties, and the last seed
     * folder in one UTF-8 properties file in a folder of the user's own under the temp directory; the corpus root and
     * the working directory reach the child on its command line, the other five in its environment, an empty one not
     * at all; Run is refused without the first two, Label without the working directory (amends ADR-278 and ADR-288).
     */
    public static final String THE_CONTROL_PANEL_REMEMBERS_ITS_LAUNCH_VALUES = FILE
            + "0292-the-control-panel-remembers-its-launch-values-in-a-file-of-the-users-own-under-the-temp-directory-and-passes-five-through-the-childs-environment.md";

    /**
     * ADR-293 -- an operational record that is neither a log nor a configuration file is left to relevance, with no
     * rule of stage 1's of its own; a JSON or YAML export keyed line by line is read as settings by ADR-287's rule and
     * is left as that rule leaves it; a flow file or a lookup-table export is left out by the ending of its name where
     * the operator lists it in outOfScopeNameEndings.
     */
    public static final String AN_OPERATIONAL_RECORD_THAT_IS_NOT_A_LOG_OR_A_CONFIGURATION_FILE_IS_LEFT_TO_RELEVANCE = FILE
            + "0293-an-operational-record-that-is-not-a-log-or-a-configuration-file-is-left-to-relevance-and-its-name-ending-is-the-operators-to-list.md";

    /**
     * ADR-294 -- every invocation ending on the closing line writes {@code next-invocation.properties} in the working
     * directory from the same branch of {@code NextAction}: the next invocation, the profile keys it wants in the
     * line's order, whether labels are to be answered and the arrangement to approve, and no path; an invocation
     * holding the working-directory lock deletes it as it starts, and the control panel reads it after exit 0
     * (amends ADR-285 §3).
     */
    public static final String THE_CONTROL_PANEL_LEARNS_WHAT_THE_NEXT_INVOCATION_WANTS_FROM_A_FILE = FILE
            + "0294-the-control-panel-learns-what-the-next-invocation-wants-from-a-file-the-jar-writes-with-the-closing-line.md";

    /**
     * ADR-295 -- the control panel writes profile.yaml one key at a time, the answers of relevance-labels.yaml and
     * code-set-names.yaml, each whole by a move, only from the form the jar or it writes, holding the working-directory
     * lock while no invocation it started runs; each value checked as the jar reads it, and the cost said before
     * saving (amends ADR-177).
     */
    public static final String THE_CONTROL_PANEL_WRITES_HOLDING_THE_WORKING_DIRECTORY_LOCK = FILE
            + "0295-the-control-panel-writes-profile-values-label-answers-and-code-set-names-holding-the-working-directory-lock-one-operator-action-at-a-time.md";

    /**
     * ADR-296 -- every member of every code set is copied to {@code code/<set>/<kept path>}, checked against the size
     * and last-modified time the walk recorded, before and after the stream, and {@code changed} where either differs;
     * a set's folder is its typed or default name made safe and cut, then told apart by the copies' two keys; a
     * member's path below its set's folder is kept, each element made safe; the index gains a section of the sets and
     * {@code code.csv} a row a member; the closing line counts the files of code not copied and the dormant names
     * (amends ADR-274, ADR-280, ADR-284 and ADR-220).
     */
    public static final String EACH_CODE_SET_IS_COPIED_WHOLE_UNDER_CODE = FILE
            + "0296-each-code-set-is-copied-whole-under-code-its-paths-kept-and-each-file-checked-against-the-size-and-time-the-walk-recorded.md";

    /**
     * ADR-297 -- the control panel's screens were tested failing-first through the pages it served, read as a browser
     * reads them, by the JDK's HTTP client and jsoup at test scope, every such test a unit test on both CI jobs.
     * Superseded by ADR-342, whose window is tested on JavaFX's Headless platform; the pages and their tests are gone.
     */
    public static final String THE_CONTROL_PANELS_SCREENS_ARE_TESTED_THROUGH_THE_PAGES_IT_SERVES = FILE
            + "0297-the-control-panels-screens-are-tested-failing-first-through-the-pages-it-serves-read-as-a-browser-reads-them.md";

    /**
     * ADR-298 -- the embedding model ships with a default, {@code bge-m3:latest}, under {@code
     * spring.ai.ollama.embedding.options.model}; the profile's {@code embeddingModel} overrides it; stage 5 is gated
     * only where neither names a model; and the scoring run is identified by the name resolved, not by its source.
     */
    public static final String THE_EMBEDDING_MODEL_SHIPS_WITH_A_DEFAULT = FILE
            + "0298-the-embedding-model-ships-with-a-default-in-application-configuration-which-the-profile-overrides-and-stage-5-is-gated-only-where-neither-names-one.md";

    /**
     * ADR-301 -- stage 6b draws a Confluence storage-format rendering of the tree beside the HTML tree, as files for
     * the operator to load, and beyond drawing it nothing in this project renders, uploads or transmits the
     * deliverable; the two renderings carry the same entries and citations (amends ADR-101, ADR-102 and ADR-274, and
     * partly reopens ADR-002 and ADR-023).
     */
    public static final String A_CONFLUENCE_RENDERING_IS_DRAWN_BESIDE_THE_HTML_TREE = FILE
            + "0301-stage-6b-draws-a-confluence-storage-format-rendering-beside-the-html-tree-and-beyond-drawing-it-nothing-in-this-project-renders-uploads-or-transmits-the-deliverable.md";

    /**
     * ADR-302 -- the control panel's screens: a launch page and an invocation page of server-written forms, each
     * report of the working directory re-served read-only at {@code /report/<file name>} under {@code sandbox
     * allow-scripts}, and the next invocation's values, the label answers, the code-set names and the profile on pages
     * of their own; a form is submitted by pressing one of its buttons by name.
     */
    public static final String THE_CONTROL_PANELS_SCREENS_ARE_SERVER_WRITTEN_FORMS = FILE
            + "0302-the-control-panel-is-a-launch-page-and-an-invocation-page-of-server-written-forms-each-report-re-served-read-only-in-a-sandbox-and-the-next-invocations-values-on-pages-of-their-own.md";

    /**
     * ADR-303 -- {@code clusterPageByteCeiling}, a whole number of bytes from 1, shipped unset, splits a cluster's page
     * whose one-page size is greater into {@code index.html} and {@code index-<k>.html} at entries' ends, filled
     * greedily, each page within it but one of a single entry, linked first, previous, next and last, the citations
     * naming the page their entry is on; unset, the page is as before; every drawing writes {@code
     * cluster-page-sizes.html}, numbers only; no run id moves.
     */
    public static final String A_CLUSTERS_PAGE_PAST_THE_CEILING_IS_SPLIT_INTO_PAGES = FILE
            + "0303-a-clusters-page-past-the-profiles-byte-ceiling-is-split-at-an-entrys-end-into-pages-and-every-drawing-writes-the-pages-sizes.md";

    /**
     * ADR-304 -- Vespera never sends the deliverable tree to Confluence itself: neither the jar nor the control
     * panel uploads the HTML tree or its Confluence rendering, holds a credential for Confluence or opens a
     * connection to it, and no command, option, dependency or module is added for a load; the operator loads with
     * the loader, a program of their own.
     */
    public static final String VESPERA_NEVER_SENDS_THE_TREE_TO_CONFLUENCE = FILE
            + "0304-vespera-never-sends-the-deliverable-tree-to-confluence-itself-and-holds-no-uploader-no-credential-and-no-connection-for-it.md";

    /**
     * ADR-305 -- the Confluence rendering is drawn in storage format, one rendering for Cloud and Data Center alike;
     * loading it into a Cloud site is the operator's act, accepted explicitly, and the Archive's rule, ADR-195 §2
     * and ADR-197 bind Vespera itself; nothing that differs per edition is a value the operator sets, so no run id
     * moves.
     */
    public static final String THE_CONFLUENCE_RENDERING_IS_DRAWN_FOR_BOTH_EDITIONS = FILE
            + "0305-the-confluence-rendering-is-drawn-in-storage-format-for-cloud-and-data-center-alike-and-loading-it-into-cloud-is-the-operators-act-outside-what-binds-vespera.md";

    /**
     * ADR-306 -- on the control panel's pages and in its start checks a holder line of {@code vespera.lock} naming
     * the control panel's own process is held by nobody, the corpus-root lock read as before; {@code
     * cluster-page-sizes.html} is served as the sixteenth report, linked for {@code clusterPageByteCeiling}, and each
     * key's form on {@code /profile} holds its {@code report-<key>} links (amends ADR-302).
     */
    public static final String THE_CONTROL_PANELS_OWN_HOLDER_LINE_IS_HELD_BY_NOBODY = FILE
            + "0306-the-control-panel-reads-a-holder-line-of-its-own-process-as-held-by-nobody-and-serves-the-cluster-page-sizes-as-a-sixteenth-report.md";

    /**
     * ADR-307 -- the control panel registers a shutdown hook as it starts, which kills the child it started, its
     * descendants first, as its JVM ends in an orderly way, and waits up to 2 seconds to see them end; a forced end of
     * its process runs no hook and leaves the child running (amends ADR-302 §11 and ADR-278 §7).
     */
    public static final String THE_CHILD_ENDS_WITH_THE_CONTROL_PANEL = FILE
            + "0307-the-child-the-control-panel-started-ends-with-it-wherever-its-end-runs-the-jvms-shutdown-hooks.md";

    /**
     * ADR-308 -- Vespera publishes the Confluence rendering to the operator's Cloud site itself, on an explicit {@code
     * vespera publish}, with a token read from the environment alone; one {@code https} host, a tenth module {@code
     * confluence}, republished in place by key and local hash (supersedes ADR-304).
     */
    public static final String VESPERA_PUBLISHES_THE_CONFLUENCE_RENDERING_TO_THE_OPERATORS_SITE = FILE
            + "0308-vespera-publishes-the-confluence-rendering-to-the-operators-cloud-site-itself-on-an-explicit-publish-with-a-token-read-from-the-environment-alone.md";

    /**
     * ADR-309 -- on a cluster's page in the Confluence rendering each entry opens with an anchor macro named {@code
     * document-n}, and each citation is an {@code ac:link} to it naming the page its entry is on and no space; no
     * anchor is derived from a heading, and the named fallback is the number as plain text.
     */
    public static final String A_CITATION_ON_A_CONFLUENCE_PAGE_IS_AN_ANCHOR_LINK = FILE
            + "0309-a-citation-on-a-confluence-page-is-an-anchor-link-naming-the-page-its-entry-is-on-and-where-it-cannot-link-it-is-its-number-as-plain-text.md";

    /**
     * ADR-310 -- a page of the Confluence rendering is titled by its text, then its place in the arrangement and its
     * generation run's marker, the first 12 hexadecimal characters of the run's id; at most 255 characters, the text
     * cut and the suffix kept whole.
     */
    public static final String A_CONFLUENCE_PAGES_TITLE_ENDS_WITH_ITS_PLACE_AND_ITS_RUNS_MARKER = FILE
            + "0310-a-confluence-pages-title-is-its-text-followed-by-its-place-and-its-generation-runs-marker-cut-to-255-characters-with-the-marker-kept-whole.md";

    /**
     * ADR-312 -- the Confluence rendering lies under {@code confluence/} at the tree's root, drawn by every drawing; a
     * folder inside it an earlier drawing left is counted as left behind and kept.
     */
    public static final String THE_CONFLUENCE_RENDERING_LIES_UNDER_CONFLUENCE = FILE
            + "0312-the-confluence-rendering-lies-under-confluence-at-the-trees-root-drawn-by-every-drawing-and-what-an-earlier-drawing-left-in-it-is-counted-and-kept.md";

    /** ADR-313 -- a cluster's Confluence page carries its copies as files, each entry linking its copy by name. */
    public static final String A_CLUSTERS_CONFLUENCE_PAGE_CARRIES_ITS_COPIES_AS_FILES = FILE
            + "0313-a-clusters-confluence-page-carries-its-copies-as-files-and-a-copy-the-site-refuses-is-counted-and-listed-by-the-publish.md";

    /** ADR-314 -- each picture a cluster's HTML page shows is a file of its own in the Confluence rendering. */
    public static final String EACH_PICTURE_IS_A_FILE_OF_ITS_OWN_IN_THE_CONFLUENCE_RENDERING = FILE
            + "0314-the-confluence-rendering-writes-each-picture-its-cluster-page-shows-as-a-file-of-its-own-from-the-same-bytes-the-html-page-inlines.md";

    /** ADR-315 -- the root page carries the index's groups and documents.csv, and no corpus root or profile value. */
    public static final String THE_ROOT_PAGE_CARRIES_NEITHER_THE_CORPUS_ROOT_NOR_THE_PROFILE = FILE
            + "0315-the-root-page-carries-the-indexs-groups-and-counts-and-documents-csv-as-a-file-and-neither-the-corpus-root-nor-the-profiles-values.md";

    /** ADR-316 -- the page list is {@code confluence/pages.json}, each page keyed by its run and place. */
    public static final String THE_PAGE_LIST_IS_PAGES_JSON = FILE
            + "0316-the-page-list-is-pages-json-in-confluence-each-page-keyed-by-its-run-and-place-with-its-parent-title-body-files-sizes-and-digests.md";

    /** ADR-317 -- {@code arrangementApproved} may hold {@code auto}, which opens the gate on every arrangement. */
    public static final String AN_APPROVAL_OF_AUTO_OPENS_THE_GATE_ON_EVERY_ARRANGEMENT = FILE
            + "0317-arrangementapproved-may-hold-auto-a-standing-approval-the-operator-writes-that-opens-the-gate-on-every-arrangement-this-invocation-arrives-at.md";

    /**
     * ADR-318 -- the publish reads the account's email from {@code VESPERA_CONFLUENCE_EMAIL} and the parent from {@code
     * VESPERA_CONFLUENCE_FOLDER_ID} or {@code VESPERA_CONFLUENCE_FOLDER_TITLE}, and the names ADR-308 gave them from
     * nowhere (supersedes ADR-308 §3 in those names alone).
     */
    public static final String THE_PUBLISH_READS_THE_EMAIL_AND_THE_FOLDER_BY_THEIR_NEW_NAMES = FILE
            + "0318-the-publish-reads-the-email-from-vespera-confluence-email-and-the-parent-from-vespera-confluence-folder-id-or-folder-title-and-no-earlier-name.md";

    /**
     * ADR-319 -- a cluster whose answer is turned down the last two times it is asked, by a check on what the answer
     * wrote, carries a repeated fault; once every fault standing is one and nothing is unsendable, the generation step
     * records completion and the cluster stands without writing (amends ADR-116, ADR-111 and ADR-190 §1.5; corrects
     * ADR-162's Consequences).
     */
    public static final String A_CLUSTER_TURNED_DOWN_THE_LAST_TWO_TIMES_STANDS_WITHOUT_WRITING = FILE
            + "0319-a-cluster-whose-answer-is-turned-down-the-last-two-times-it-is-asked-stands-without-writing-and-the-generation-step-finishes-with-it.md";

    /**
     * ADR-320 -- a publish sends each page whole, its files before its body, before it creates the next, and says how
     * far it has got: totals first, a line as each page starts and for each file, and the page it stopped at
     * (supersedes ADR-308 §8's and ADR-316 §4's order).
     */
    public static final String A_PUBLISH_SENDS_EACH_PAGE_WHOLE_AND_SAYS_HOW_FAR_IT_HAS_GOT = FILE
            + "0320-a-publish-sends-each-page-whole-its-files-before-its-body-before-it-creates-the-next-and-says-how-far-it-has-got.md";

    /**
     * ADR-321 -- the deliverable is written and drawn in the language the profile's {@code deliverableLanguage} names,
     * English unless it names Italian, and the question names the answer's two fields and where its writing ends
     * (amends ADR-161 §1, ADR-174 §2, ADR-274 §1.4, ADR-310 §2, ADR-315 §2 and ADR-319 §5.1).
     */
    public static final String THE_DELIVERABLE_IS_IN_THE_LANGUAGE_THE_PROFILE_NAMES = FILE
            + "0321-the-deliverable-is-written-and-drawn-in-the-language-the-profile-names-and-the-question-names-the-answers-two-fields-and-where-its-writing-ends.md";

    /**
     * ADR-322 -- the progress page's three line charts stand after the timeline in one row that wraps, three, two or
     * one across, each drawn 600 units wide and never under 500 px, where its text is 10 px high, with one end label
     * a series; the timeline keeps 1,100 units and 917 px (amends ADR-268 §7 and ADR-269 §7).
     */
    public static final String THE_THREE_LINE_CHARTS_STAND_IN_ONE_ROW_THAT_WRAPS = FILE
            + "0322-the-progress-pages-three-line-charts-stand-in-one-row-that-wraps-each-drawn-600-units-wide-and-legible-down-to-500-px.md";

    /**
     * ADR-323 -- {@code vespera run} and {@code vespera label --auto} start the Docker engine and the sidecars when they
     * are not answering, with the README's {@code up} and {@code --no-recreate}, the files chosen by
     * {@code vespera.docling.image}, and recreate and stop none; stage 2's start check waits for a converter that gives
     * no answer yet (amends ADR-179, ADR-158, ADR-071, ADR-175, ADR-164, ADR-165 and ADR-170).
     */
    public static final String VESPERA_STARTS_DOCKER_AND_THE_SIDECARS_AND_STAGE_2_WAITS_FOR_A_STARTING_CONVERTER = FILE
            + "0323-vespera-starts-the-docker-engine-and-the-sidecars-when-they-are-not-answering-recreates-and-stops-none-and-stage-2-waits-for-a-converter-still-starting.md";

    /**
     * ADR-324 -- the timeline of the steps folds into four legs, deduplication, translation, clustering and generation,
     * each one bar from its first start to its last end with a state read off its steps, the leg the job is in open,
     * and a fold kept in the page's address across the reload, which the script makes where scripts run (amends ADR-265
     * §1, ADR-267 §1 and §4, ADR-268 §8 and ADR-269 §3).
     */
    public static final String THE_TIMELINE_FOLDS_INTO_FOUR_LEGS = FILE
            + "0324-the-timeline-of-the-steps-folds-into-four-legs-each-one-bar-open-where-the-job-is-and-a-fold-outlives-the-reload-in-the-pages-address.md";

    /**
     * ADR-325 -- the control panel opens the browser itself and listens at 24291 or the port {@code
     * VESPERA_CONTROL_PANEL_PORT} names; it holds no token and sets no cookie, letting a request in past {@code Host},
     * {@code Sec-Fetch-Site} and a {@code POST}'s {@code Origin}; and a tab of its last start, polling {@code /alive}
     * for the start's mark, reloads onto the next start in place of a new one (amends ADR-291 §1 to §6 and §8, ADR-297
     * §2 and §7 and ADR-302 §1, §3, §9, §11 and §12).
     */
    public static final String THE_CONTROL_PANEL_OPENS_THE_BROWSER_AND_A_TAB_OF_ITS_LAST_START_COMES_BACK = FILE
            + "0325-the-control-panel-opens-the-browser-itself-at-a-fixed-port-and-a-tab-of-its-last-start-comes-back-to-the-next-in-place-of-a-new-one.md";

    /**
     * ADR-326 -- a temporary file a command's output goes to that cannot be created or read refuses the start with a
     * line of its own, whatever the program; only a program that cannot be started is Docker not installed, or exit
     * 127 (amends ADR-323 §5 and §8).
     */
    public static final String A_COMMANDS_OUTPUT_FILE_THAT_FAILS_REFUSES_THE_START_IN_A_LINE_OF_ITS_OWN = FILE
            + "0326-a-command-whose-output-file-cannot-be-written-or-read-refuses-the-start-in-a-line-of-its-own-and-only-a-program-that-cannot-be-started-is-docker-not-installed.md";

    /**
     * ADR-327 -- every last write of the progress page reloads at the interval as the writes before it, says after the
     * end that it is reloaded and shows the next invocation, and its mark carries the interval and no time written;
     * {@code vespera.open-browser}, true unless set, opens neither the progress page nor the deliverable's index where
     * it is false (amends ADR-265 §1 and §2, ADR-266 §2, §3 and §5, ADR-267 §3 to §5, ADR-269 §1 to §3, ADR-274 §7
     * and ADR-324 §5).
     */
    public static final String AN_ENDED_PROGRESS_PAGE_KEEPS_RELOADING_AND_A_SETTING_OPENS_NO_BROWSER = FILE
            + "0327-an-ended-progress-page-keeps-reloading-so-a-tab-left-open-shows-the-next-invocation-and-vespera-open-browser-set-false-opens-nothing.md";

    /**
     * ADR-328 -- the Confluence rendering is one tree, updated in place by each publish: its pages titled and keyed by
     * their place with no run id, a page the rendering no longer has moved to the trash after every page is sent, and a
     * tree an earlier publish made with its marker taken and retitled in place (supersedes ADR-310 §1, ADR-316 §3 and
     * ADR-308 §8's nothing deleted; amends ADR-310 §2 to §4, ADR-315 §2, ADR-316 §2 and ADR-320 §3 to §5).
     */
    public static final String THE_CONFLUENCE_RENDERING_IS_ONE_TREE_UPDATED_IN_PLACE_WITH_NO_RUN_ID = FILE
            + "0328-the-confluence-rendering-is-one-tree-updated-in-place-by-each-publish-its-pages-keyed-and-titled-by-their-place-with-no-run-id-and-a-page-it-no-longer-has-moved-to-the-trash.md";

    /**
     * ADR-329 -- stage 5's scoring step and the generation step pull into Ollama, through {@code /api/pull}, a model
     * Ollama does not serve, once their gates are open and before their run is resolved, and never one it serves:
     * ADR-202's check asked first and again after the pull, progress as a counter line, a bound on a pull that has
     * stopped moving, four one-line reasons quoting Ollama, and {@code vespera.models.pull} its own opt-out (amends
     * ADR-323's What this does not decide, ADR-202 §2 and §3 and ADR-298 §6).
     */
    public static final String A_MODEL_OLLAMA_DOES_NOT_SERVE_IS_PULLED_AT_THE_STEP_THAT_NEEDS_IT = FILE
            + "0329-vespera-pulls-into-ollama-at-the-step-that-needs-it-a-model-ollama-does-not-serve-and-never-pulls-one-it-serves.md";

    /**
     * ADR-330 -- the control panel edits every value of {@code profile.yaml}, showing the value in use and where it
     * came from, from a file the jar writes; each value's form holds what the file states, and a save of it writes
     * nothing where it is unchanged, what a form held is let go where a save finds it no change, the file stating it already; a file not in the jar's form is shown and repaired with a copy kept; a missing
     * working directory is made by a save of the profile, owner-only, on NTFS by a DACL of this user alone; and ten
     * technical choices ship as presets, clustering's two numbers, the OCR preset, the timeouts in a row, the shingle
     * window, MinHash's numbers, stage 4's cuts, the number of similarities a relevance score is the mean of and the
     * sample, each entering the run it shapes only where it differs from what it was, and refused at the start of
     * {@code vespera run} where no run can be made under it (amends ADR-285 §3, ADR-294 §2, ADR-295 §1 to §5, ADR-302
     * §5, §8 and §9 and ADR-331 §5, §6, §7 and §8; extends ADR-298; amends ADR-087's table and its sentence on resolution,
     * ADR-020, ADR-071, ADR-073, ADR-082, ADR-088 and ADR-090).
     */
    public static final String THE_CONTROL_PANEL_EDITS_THE_WHOLE_PROFILE_AND_TEN_TECHNICAL_CHOICES_SHIP_AS_PRESETS = FILE
            + "0330-the-control-panel-edits-every-value-of-profile-yaml-showing-the-value-in-use-and-where-it-came-from-and-ten-technical-choices-ship-as-presets-in-application-yaml.md";

    /**
     * ADR-331 -- the control panel opens a window of its own where a Chromium browser is found, its pages stand as a
     * cockpit of a sidebar, a top row, tiles and cards, and its fields carry a folder page or a native control where one
     * can be written, an example and a hint (amends ADR-288 §3 and its tests, ADR-291 §6 and its known limits, ADR-295 §3
     * and §7, ADR-302 §1, §2, §4, §5, §6, §8, §9, §11 and what it does not decide, and ADR-325 §3, §7, §8 and its
     * consequences).
     */
    public static final String THE_CONTROL_PANEL_OPENS_A_WINDOW_OF_ITS_OWN_AND_ITS_PAGES_ARE_A_COCKPIT = FILE
            + "0331-the-control-panel-opens-a-window-of-its-own-and-its-pages-are-a-cockpit-with-a-picker-an-example-and-a-hint-on-its-fields.md";

    /**
     * ADR-332 -- {@code vespera label --auto} is refused in one line where the extractor identity it composes is not the
     * one its label file's run was converted under; a placeholder nothing resolves in {@code vespera.docling.ocr-preset}
     * stops {@code vespera run} in the one line of ADR-330 §9 and neither {@code vespera label} nor {@code vespera
     * publish}, the client reading it from the environment; {@code Presets} checks each bound first and the module again
     * (amends ADR-330 §9 and its Known limits).
     */
    public static final String THE_LOCAL_MODEL_LABELS_ONLY_UNDER_THE_EXTRACTOR_ITS_RUN_WAS_CONVERTED_UNDER = FILE
            + "0332-vespera-label-auto-is-refused-under-another-extractor-identity-than-its-run-was-converted-under-and-a-placeholder-in-the-ocr-preset-stops-only-a-run.md";

    /**
     * ADR-333 -- a plugin inside the jar draws one rendering and delivers it to one destination, a publish names its
     * destinations, and the website is refreshed in one folder and served on loopback: the seam in {@code deliverable},
     * the Confluence drawing moved into {@code confluence}, and a plugin's failed drawing stopping that plugin alone
     * (amends ADR-308 §1, §4 to §7, ADR-101, ADR-102, ADR-301, ADR-312, ADR-274, ADR-276, ADR-286, ADR-047, ADR-040,
     * ADR-177, ADR-278, ADR-280 and ADR-321).
     */
    public static final String A_PLUGIN_DRAWS_ONE_RENDERING_AND_DELIVERS_IT_TO_ONE_DESTINATION = FILE
            + "0333-a-plugin-inside-the-jar-draws-one-rendering-and-delivers-it-to-one-destination-a-publish-names-its-destinations-and-the-website-is-refreshed-in-one-folder-and-served-on-loopback.md";

    /**
     * ADR-334 -- the working directory's {@code deliverable} folder named is read as no deliverable root named; an empty
     * launch field shows the value in use; the next page says why it suggests nothing; a code set's folder may lie
     * outside the corpus root, named in the profile's {@code codeSetFolders}, walked with the corpus and spelt absolute;
     * the relevance questions are answered by a list of folders not relevant; and {@code /profile} is one form with Save
     * and Reset (amends ADR-276 §1 and §3, ADR-051, ADR-054, ADR-284 §2, §7, §8 and §9, ADR-295 §2, §5, §6 and §7, ADR-302
     * §8, ADR-330 §1 and §5 and ADR-331 §5, §7 and §8).
     */
    public static final String THE_DELIVERABLE_FOLDER_NAMED_IS_NONE_AND_A_CODE_SET_FOLDER_MAY_LIE_OUTSIDE_THE_CORPUS_ROOT =
            FILE + "0334-the-default-output-folder-named-is-none-an-empty-field-shows-the-value-in-use-relevance-is-answered-by-folders-not-relevant-the-profile-is-one-form-and-a-code-set-folder-may-lie-outside-the-corpus-root.md";

    /**
     * ADR-335 -- the control panel shows the progress page on {@code /progress}, the third page of its sidebar, in a
     * frame of {@code /report/progress.html} that reloads itself, the four tabs answered with {@code frame-ancestors
     * 'self'}; the invocation page links it in the same window; and every page is drawn to one compact scale of
     * spaces, type sizes, corners, a control height and a sidebar width (amends ADR-291 §7, ADR-302 §2, §3 and an
     * alternative it refused, and ADR-331 §3).
     */
    public static final String THE_CONTROL_PANEL_SHOWS_THE_PROGRESS_PAGE_AND_ITS_PAGES_ARE_DRAWN_TO_ONE_COMPACT_SCALE =
            FILE + "0335-the-control-panel-shows-the-progress-page-on-a-page-of-its-own-and-its-pages-are-drawn-to-one-compact-scale.md";

    /**
     * ADR-336 -- the launch page's form {@code launch} gains {@code label-auto}, Have the local model answer, which
     * starts {@code label --auto} by Label's checks and is disabled where Label is, {@code /next}'s form staying; and
     * {@code ChildCommand.ARGUMENTS} accounts for every option and positional argument of picocli's model of {@code
     * vespera}, each set by a control of the launch form or never passed, with a reason (amends ADR-302 §2, §8 and §9
     * and ADR-331 §3 and §6).
     */
    public static final String THE_LAUNCH_PAGE_STARTS_LABEL_AUTO_AND_EVERY_ARGUMENT_OF_THE_JAR_IS_ACCOUNTED_FOR =
            FILE + "0336-the-launch-page-starts-label-auto-beside-label-and-every-argument-of-the-commands-the-control-panel-starts-is-set-by-a-control-of-the-launch-page-or-listed-as-never-passed-with-why.md";

    /**
     * ADR-337 -- every claim can fail, a decision is held once, the full-run classes share their setup, and a record's
     * Tests name tests that exist.
     */
    public static final String EVERY_CLAIM_CAN_FAIL_AND_A_DECISION_IS_HELD_ONCE = FILE
            + "0337-every-claim-can-fail-a-decision-is-held-once-and-a-records-tests-name-tests-that-exist.md";

    /**
     * ADR-339 -- an entry of {@code ChildCommand.ARGUMENTS} names the form its control stands on, {@code launch} or
     * {@code publish}, so {@code publish --to}'s {@code to} stands on the invocation page's Publish and never on the
     * launch form; six members of {@code ClusterPage} are public for the website rendering; and the website's two lists,
     * the words of a stopped delivery, the source check, the pages' ceiling, the Publish form's offer and three fixed
     * words are as built (amends ADR-336 §2 and its Tests, and ADR-338 §1).
     */
    public static final String AN_ARGUMENT_NAMES_THE_FORM_ITS_CONTROL_STANDS_ON_AND_THE_WEBSITE_IS_BUILT_AS_RECORDED =
            FILE + "0339-an-argument-of-the-control-panels-table-names-the-form-its-control-stands-on-six-members-of-cluster-page-are-public-for-the-website-and-its-lists-stops-and-pages-are-as-recorded.md";

    /**
     * ADR-340 -- the control panel is one home page under a top bar holding Run, Label, Check and a box Autolabel on
     * every page, the reports, the progress page, the preflight and the next step on it, and every value it edits in
     * one drawer of foldable sections, the folders not relevant among them; an empty field shows the value in use, an
     * empty work folder being the jar's default, which Run passes; every field is named in plain words; and a folder
     * the profile's {@code foldersNotWalked} names, unticked in a tree of the corpus's folders, is counted by the walk
     * and never entered (amends ADR-302 §2, §4, §8 and §9, ADR-292 §5, ADR-331 §3, §5, §6 and §8, ADR-334 §1 to §3,
     * §5.2, §5.5, §6 and §7, ADR-335 §1, §4 and §5, ADR-330 §2, §4 and §12, ADR-336 §1, ADR-050, ADR-054, ADR-055, ADR-056
     * and ADR-115).
     */
    public static final String THE_CONTROL_PANEL_IS_A_HOME_PAGE_WITH_ITS_VALUES_IN_A_DRAWER_AND_A_FOLDER_NOT_WALKED =
            FILE + "0340-the-control-panel-is-a-home-page-under-a-top-bar-with-every-value-in-one-drawer-and-a-folder-the-profile-names-is-not-walked.md";

    /**
     * ADR-341 -- {@code vespera serve} tells a page, an asset or the listing from a copy by {@code vespera-website.json}
     * and the file's name together; {@code serve}'s {@code --db-dir} is a fourth argument the control panel never
     * passes; and its refusal of a port that is no port, its exit 2, its blank values, its environment names, its 301,
     * 403, 405 and 500 and its rereading of the list are as built (amends ADR-333 §8, ADR-336 §2 and ADR-339 §1).
     */
    public static final String SERVE_TELLS_A_PAGE_FROM_A_COPY_BY_THE_LIST_AND_THE_NAME = FILE
            + "0341-vespera-serve-tells-a-page-from-a-copy-by-the-websites-list-and-the-files-name-serves-working-directory-is-never-passed-and-its-refusals-answers-and-readings-are-as-built.md";

    /**
     * ADR-342 -- the control panel is a JavaFX window inside the Vespera jar, OpenJFX 26.0.2's {@code javafx-controls}
     * and {@code javafx-web} of the building platform's classifier, opened by the jar started with no argument through {@code
     * io.algernon.vespera.EntryPoint}, its child the jar it runs from; its loopback server, pages and second jar go, and a
     * window is tested on JavaFX's Headless platform (supersedes ADR-291, ADR-297, ADR-302 but for §5 to §7, ADR-325,
     * ADR-331 but for §6 and §8, and ADR-335; amends ADR-285 §2 to §4, ADR-288 §1 and §4, and ADR-278 §2).
     */
    public static final String THE_CONTROL_PANEL_IS_A_JAVAFX_WINDOW_INSIDE_THE_JAR = FILE
            + "0342-the-control-panel-is-a-javafx-window-inside-the-vespera-jar-opened-by-the-jar-started-with-no-argument-and-its-loopback-server-and-pages-are-gone.md";

    /**
     * ADR-343 -- the note saved with a profile value is filled in, the provenance the file states or {@code set in the
     * control panel}, and a value changed under the note as shown is saved with the filled-in one; the refusal of a
     * value changed under its old provenance goes (amends ADR-295 §3 and §4, ADR-330 §5 and ADR-334 §7).
     */
    public static final String THE_NOTE_SAVED_WITH_A_PROFILE_VALUE_IS_FILLED_IN = FILE
            + "0343-the-note-saved-with-a-profile-value-is-filled-in-for-the-operator-set-in-the-control-panel-or-the-provenance-already-saved-and-a-value-changed-under-its-old-note-is-saved-with-the-filled-in-one.md";

    /**
     * ADR-344 -- the control panel's window is one cockpit: Run and Stop side by side, the sixteen steps as bars beside
     * the output, the progress page's three charts from {@code progress.json}, the Profile and Inclusions tabs and seven
     * sections of a sidebar; its starting values from the launch values, the environment, {@code .env} and {@code
     * application.yaml}; and five options and the label file set in it, with the command lines they make shown
     * (amends ADR-278 §1, ADR-330 §1, ADR-336 §1 to §3 and ADR-302 §7).
     */
    public static final String THE_CONTROL_PANELS_WINDOW_IS_ONE_COCKPIT = FILE
            + "0344-the-control-panels-window-is-one-cockpit-run-and-stop-the-steps-as-bars-beside-the-output-the-progress-pages-three-charts-the-profile-and-the-folders-to-include-starting-from-the-real-configuration.md";

    /**
     * ADR-345 -- the cockpit is the control panel's one face, in place of ADR-340's home page, top bar and drawer; ADR-340
     * §6's working directory left empty and child's environment and its folders not walked stand; the Inclusions tab's
     * tree writes {@code foldersNotWalked}, and beneath it ADR-334 §6's list of folders not relevant is added to and taken
     * from; the census, the relevance floor and the relevance report show stages 0, 5e and 5; and Publish offers a box
     * for each destination drawn, {@code publish to} set by {@code publish-to} and {@code serve db-dir} never passed
     * (supersedes ADR-340 §1 to §5 and §7; amends ADR-344 §1, §3 and §4, ADR-339 §1, ADR-341 §2 and ADR-334 §6).
     */
    public static final String THE_COCKPIT_REPLACES_THE_BROWSER_CONTROL_PANEL_AND_ITS_TREE_WRITES_THE_FOLDERS_NOT_WALKED =
            FILE + "0345-the-cockpit-replaces-the-browser-control-panel-its-tree-writes-the-folders-not-walked-and-publish-offers-each-destination.md";

    /**
     * ADR-349 -- the two Docling images are built once, by {@code .github/workflows/docling-image.yml}, pushed to
     * {@code ghcr.io/algernon28/} as public packages under tags for base, parser and revision, never over a tag the
     * registry already holds, and pulled by digest (amends ADR-147, ADR-163 §2, ADR-170 §2, ADR-179 §2 and §4, and
     * ADR-323 §2, §4 and §8). Superseded whole by ADR-354: the workflow and the test that held its shape are gone.
     */
    public static final String THE_DOCLING_IMAGES_ARE_BUILT_ONCE_AND_PULLED_BY_DIGEST =
            FILE + "0349-the-docling-images-are-built-once-pushed-to-ghcr-as-public-packages-never-over-a-tag-already-there-and-pulled-by-digest.md";

    /**
     * ADR-350 -- the claim of the current wayfinder map is NOT CHECKED on a pull request's CI and read on main's push
     * and a daily schedule; and a record from ADR-350 on whose slug is past 120 characters fails the claims job (keeps
     * ADR-346 §1 and §3).
     */
    public static final String THE_CLAIMS_JOB_READS_THE_TRACKER_OFF_A_PULL_REQUESTS_CI = FILE
            + "0350-the-claims-job-reads-the-tracker-off-a-pull-requests-ci-and-a-new-records-slug-keeps-to-120-characters.md";

    /**
     * ADR-351 -- in a Bash command the private-paths guard reads as no path the argument of git's {@code -m} and
     * {@code --message}, gh's {@code --jq}, {@code -q} and {@code --body} and grep's {@code -e} and {@code --regexp}; the
     * single-quoted first operand of grep, awk and jq where no option gives the pattern or program; and the lines of a
     * here-document whose delimiter is quoted and which cat writes into the temp folder, which ADR-215 §3(c) no longer
     * reads either (amends ADR-196 §4 and ADR-215 §3(c)).
     */
    public static final String THE_GUARD_READS_A_MESSAGE_A_PATTERN_AND_A_HERE_DOCUMENT_INTO_THE_TEMP_FOLDER_AS_NO_PATH =
            FILE + "0351-the-private-paths-guard-reads-a-message-a-pattern-a-program-and-a-here-document-into-the-temp-folder-as-no-path.md";

    /**
     * ADR-352 -- a unit test's timing bound holds on a machine busy with other work: a bound on a cost is taken on the
     * processor time of the thread that pays it, a fixture's state changes on an event the code under test makes and
     * not after a time on the clock, and a limit a command must outlast to print is doubled until it does (decides
     * ADR-238's "whether a wall-clock bound is the right guard").
     */
    public static final String A_TIMING_BOUND_IN_A_UNIT_TEST_IS_ONE_A_BUSY_MACHINE_DOES_NOT_MOVE =
            FILE + "0352-a-timing-bound-in-a-unit-test-is-one-a-busy-machine-does-not-move.md";

    /**
     * ADR-353 -- the embedding model's shipped default is Qwen3-Embedding-8B, named as its file on Hugging Face,
     * {@code hf.co/Qwen/Qwen3-Embedding-8B-GGUF:Q4_K_M}, in place of {@code bge-m3:latest}; Ollama's library tag of the
     * same model layer is another name and manifest, so another scoring run; only a profile naming no model mints its
     * embedding-scoring, arrangement and generation runs again; and no test names a model as expected or relies on how
     * the shipped file is configured, each setting the values it needs itself (amends ADR-298 §1 and §7, ADR-329's
     * Consequences, ADR-331 §8 and ADR-342's Tests row).
     */
    public static final String THE_EMBEDDING_MODELS_DEFAULT_IS_QWEN3_EMBEDDING_8B_BY_ITS_FILE_ON_HUGGING_FACE = FILE
            + "0353-the-embedding-models-shipped-default-is-qwen3-embedding-8b-and-only-a-profile-naming-no-model-moves-its-scoring-run.md";

    /**
     * ADR-354 -- the two Docling images are built where they run, by {@code compose.yaml}, {@code compose.gpu.yaml}
     * and {@code TestcontainersConfiguration} from the one {@code Containerfile}, under the {@code -r2} tags; no
     * workflow pushes them to a registry, and the drift of a rebuild from CentOS's live repositories is accepted
     * (supersedes ADR-349; keeps ADR-147, ADR-163 §2, ADR-170, ADR-179 §2 to §4 and ADR-323 §2, §4 and §8).
     */
    public static final String THE_DOCLING_IMAGES_ARE_BUILT_WHERE_THEY_RUN_AND_NO_WORKFLOW_PUSHES_THEM =
            FILE + "0354-the-docling-images-are-built-where-they-run-from-the-one-containerfile-and-no-workflow-pushes-them-to-a-registry.md";

    /**
     * ADR-355 -- the architect's gate gains a ninth item: the changed code is probed against each sentence of the
     * record it implements in four states no test may set up, stale or concurrent input, a failure partway through a
     * write of more than one step, a default a form posts back, and one name in another case or spelling on Windows;
     * the report names the sentence each probe tested. Drafted in {@code docs/agents/agent-draft} for the operator to
     * install (keeps ADR-215 §7).
     */
    public static final String THE_ARCHITECT_PROBES_HOW_THE_CHANGE_BEHAVES_AGAINST_EACH_SENTENCE_OF_ITS_RECORD =
            FILE + "0355-the-architect-probes-how-a-change-behaves-against-each-sentence-of-the-record-it-implements.md";

    /**
     * ADR-356 -- the private-paths guard's reading of a Bash command, its programs, the arguments Bash gives each and
     * the spans it takes out as text, is held against Bash itself, each trusted program replaced by a function that
     * records its arguments; the guard exports {@code bashReading} and, imported with {@code ?reading}, decides no
     * call. Amends ADR-351 §1 and §2: a word the guard does not read whole that may become an option ends the walk of
     * a program's options.
     */
    public static final String THE_GUARDS_READING_OF_A_BASH_COMMAND_IS_HELD_AGAINST_THE_ARGUMENTS_BASH_GIVES =
            FILE + "0356-the-private-paths-guards-reading-of-a-bash-command-is-held-against-the-arguments-bash-gives.md";

    /**
     * ADR-357 -- surefire starts the tests' Java with
     * {@code -Djdk.internal.httpclient.tcp.selector.useVirtualThreads=never}, so that every JDK HTTP client of the unit
     * run waits in its selector on a platform thread and holds no virtual-thread carrier, which on Windows it held,
     * until every carrier was held and no pull was sent; failsafe and the shipped jar keep the JDK's default (keeps
     * ADR-329 and ADR-352).
     */
    public static final String THE_UNIT_RUNS_HTTP_CLIENT_SELECTOR_MANAGERS_RUN_ON_PLATFORM_THREADS =
            FILE + "0357-the-unit-runs-http-client-selector-managers-run-on-platform-threads.md";

    /**
     * ADR-358 -- a bound the code under test keeps in real time is held on the clock on the wall, no sooner than the
     * bound from the test's start and within the bound and a margin from the event the code races, the stub's read of
     * the request; {@code ModelPullTest}'s refusal bound is ten seconds, its late status five and its margin five,
     * after one pull before the first test, and the command that leaves a child is given sixty seconds (settles
     * ADR-352's two open questions and amends its Consequences).
     */
    public static final String A_BOUND_THE_CODE_KEEPS_IN_REAL_TIME_IS_HELD_ON_THE_WALL_CLOCK =
            FILE + "0358-a-bound-the-code-under-test-keeps-in-real-time-is-held-on-the-wall-clock-from-the-event-it-races.md";

    /**
     * ADR-359 -- the publish reads the site, the space, the parent and the account's email from five text keys of the
     * profile where the shell sets none, a value the shell sets coming first on the command line, and the token from the
     * environment alone; a publish the control panel starts inherits no {@code VESPERA_CONFLUENCE_*} variable, is given
     * the token typed in a masked field, writes no template and names the Profile tab's keys when one is missing; the
     * deliverable's index lists none of the five (supersedes part of ADR-308 §3; amends ADR-308 §6, ADR-318 §1,
     * ADR-345 §1, §4 and ADR-186 §1).
     */
    public static final String THE_PUBLISH_READS_ITS_CONFLUENCE_VALUES_FROM_THE_PROFILE_AND_THE_CONTROL_PANEL_PASSES_THE_TOKEN =
            FILE + "0359-the-publish-reads-its-confluence-values-from-the-profile-and-the-control-panel-passes-the-token-to-its-child-alone.md";

    /**
     * ADR-360 -- before {@code Application.launch}, the control panel's start installs {@code ClassPathLine}, a {@code
     * java.util.logging} filter on the logger {@code javafx}, which drops the record whose message begins {@code
     * Unsupported JavaFX configuration} and passes every other, at any level, the logger held in a static field;
     * {@code ClassPathLine} alone of the control panel names {@code java.logging}; JavaFX stays on the class path
     * (amends ADR-342 §2 and §3; keeps ADR-158).
     */
    public static final String THE_CONTROL_PANEL_DROPS_JAVAFXS_CLASS_PATH_LINE =
            FILE + "0360-the-control-panel-drops-javafxs-class-path-line-from-the-javafx-logger-and-every-other-record-of-it-still-prints.md";

    /**
     * ADR-361 -- the cockpit's steps fold into the progress page's four legs, each a leg of its rows that folds, with one
     * summary bar and its state, open where the job runs, failed or first stopped at a gate, a fold the operator makes lasting
     * while the window is open; the control panel's copy of the legs' table, {@code Legs.ALL}, and its rules are held to
     * what the progress page draws by a test (partly reopens ADR-324 §6, amends ADR-344 §1).
     */
    public static final String THE_COCKPITS_STEPS_FOLD_INTO_THE_PROGRESS_PAGES_FOUR_LEGS =
            FILE + "0361-the-cockpits-steps-fold-into-the-progress-pages-four-legs-and-its-copy-of-their-table-is-held-to-the-pages-by-a-test.md";

    /** ADR-362 -- an invocation's report is one JSON file, drawn as static HTML, and no command opens anything. */
    public static final String AN_INVOCATIONS_REPORT_IS_ONE_JSON_FILE = FILE
            + "0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md";

    /**
     * ADR-364 -- the output panel is copyable text of the whole output, from a file of its own, and every text of the
     * window is copyable; the banner is logged and every line the jar writes goes through logback (amends ADR-093,
     * ADR-344 §1, ADR-362, ADR-278, ADR-281, ADR-270, ADR-333 §8, ADR-342 §2, ADR-320, ADR-289 and ADR-285 §3).
     */
    public static final String THE_OUTPUT_PANEL_IS_COPYABLE_TEXT_AND_EVERY_LINE_GOES_THROUGH_LOGBACK =
            FILE + "0364-the-output-panel-is-copyable-text-of-the-whole-output-from-a-file-of-its-own-and-every-text-of-the-window-is-copyable.md";

    /**
     * ADR-365 -- the cockpit's charts carry JavaFX's legend above the plot where they draw two lines or more and none for
     * one, each line's swatch its colour by one style class; each sample is a hit area holding a tooltip of its value
     * alone, the latest marked; a step running with a counter of a total, and a running leg, read {@code running <N>%},
     * rounded down and 99 at most while running (amends ADR-344 §1 and ADR-361 §3, §4).
     */
    public static final String THE_COCKPITS_CHARTS_CARRY_A_LEGEND_AND_A_RUNNING_STEP_SAYS_ITS_PERCENT =
            FILE + "0365-the-cockpits-charts-carry-a-legend-and-a-value-on-each-sample-and-a-running-step-or-leg-says-its-whole-percent.md";

    /**
     * ADR-367 -- the jar's packages lie under {@code engine}, {@code publish} and {@code ui}, and the eleven modules keep
     * their names (amends ADR-040's package statement, ADR-058's path, ADR-285 §1 and §3 and ADR-342 §2 and §3 for the
     * package names).
     */
    public static final String THE_JARS_PACKAGES_LIE_UNDER_ENGINE_PUBLISH_AND_UI =
            FILE + "0367-the-jars-packages-lie-under-engine-publish-and-ui-and-the-eleven-modules-keep-their-names.md";

    /**
     * ADR-370 -- every bar of the cockpit's steps, each row's and each leg's summary's, carries its whole percent drawn
     * centred on it, {@code step-percent-<name>} and {@code leg-percent-<leg>}, the percent of the bar it is drawn on, in
     * the theme's ink with a halo of its surface; the state's words and every other part of the window are unchanged
     * (amends ADR-344 §1, ADR-361 §3, §4 and §7 and two of ADR-365's refused alternatives).
     */
    public static final String EVERY_BAR_OF_THE_COCKPITS_STEPS_CARRIES_ITS_PERCENT =
            FILE + "0370-every-bar-of-the-cockpits-steps-carries-its-whole-percent-drawn-on-it-and-nothing-else-of-the-window-changes.md";

    /**
     * ADR-371 -- a size of memory is written in {@code B}, {@code KB}, {@code MB}, {@code GB} and {@code TB}, each 1,024
     * of the one before, and a count stays in powers of 1,000; the cockpit shortens a value tick to {@code K}, {@code M},
     * {@code B} and {@code T} except on an axis titled with a size's unit, and writes a tick of time in {@code s},
     * {@code min} or {@code h}, the unit chosen from the ticks' spacing (amends ADR-268 §6).
     */
    public static final String A_SIZE_OF_MEMORY_IS_WRITTEN_IN_POWERS_OF_1024 =
            FILE + "0371-a-size-of-memory-is-written-in-powers-of-1024-and-only-a-count-axis-of-the-cockpit-is-shortened-to-k-m-b-and-t.md";

    /**
     * ADR-372 -- a publish the control panel started refuses a parent named both by id and by title, and an address
     * that is not a Cloud site's, naming the profile's keys and the Profile tab and no {@code VESPERA_CONFLUENCE_*}
     * variable; on the command line both lines are unchanged (amends ADR-359 §4 and ADR-318 §3).
     */
    public static final String THE_CONTROL_PANELS_PUBLISH_NAMES_THE_PROFILE_KEYS_FOR_A_PARENT_NAMED_TWICE_OR_A_WRONG_ADDRESS =
            FILE + "0372-a-publish-the-control-panel-started-refuses-a-parent-named-twice-or-a-wrong-address-naming-the-profile-keys.md";

    /**
     * ADR-373 -- a folder the listing of what an earlier drawing left finds is one this drawing wrote where its path
     * equals one written, or meets one written in the same folder by {@link
     * io.algernon.vespera.engine.deliverable.CopyNames#keysOf} and the file system takes the two for one folder; any
     * other is counted as left behind (keeps ADR-280 §4 and ADR-296 §6.3).
     */
    public static final String A_FOLDER_DIFFERING_IN_CASE_ALONE_IS_LEFT_BEHIND_ONLY_WHERE_HELD_APART =
            FILE + "0373-a-folder-differing-in-case-alone-from-one-the-drawing-wrote-is-left-behind-only-where-the-file-system-tells-them-apart.md";

    /**
     * ADR-374 -- every text of the control panel's window stands at 4.5 : 1 against what lies behind it, and every line,
     * swatch, marker and bar of its charts and of each analysis report's native view at 3 : 1, in the light theme and the
     * dark; the stylesheet names the charts' colours of each theme, and a native view names no colour of its own; the
     * jar's HTML stays light and the system's setting is not read (amends ADR-342 §3, ADR-362 §10 and ADR-365).
     */
    public static final String EVERY_TEXT_LINE_AND_MARKER_OF_THE_WINDOW_STANDS_AT_AA_IN_BOTH_THEMES =
            FILE + "0374-every-text-line-and-marker-of-the-window-its-charts-and-each-analysis-reports-native-view-stands-at-aa-in-both-themes.md";

    /**
     * ADR-375 -- a model whose check Ollama cannot complete is taken as local at stage 5's scoring step and the
     * generation step, and {@code vespera run} refuses at its start, before anything is walked, every model it names
     * whose tag ends in {@code cloud} or that Ollama reports as remote (amends ADR-202 §2 and §3 and ADR-329 §3).
     */
    public static final String AN_UNANSWERED_CHECK_TAKES_A_MODEL_AS_LOCAL_AND_A_CLOUD_MODEL_IS_REFUSED_AT_THE_START =
            FILE + "0375-a-model-whose-check-cannot-be-completed-is-taken-as-local-and-a-cloud-model-is-refused-at-the-start-of-vespera-run.md";

    /**
     * ADR-377 -- a profile row is one line, a toggle, its title over its key in brackets, and its control, the toggle
     * opening its short description, the value in use, its cost line and warnings and its reports by title; the texts are
     * profile-texts.json's; a value's provenance is in its title's tooltip alone, and a value changed in the window is
     * saved with set in the control panel; a cut line shows an ellipsis; a list value is removable tags; a code set is
     * named by its folder alone, code-set-names.yaml read by nothing; and the window offers no label file.
     */
    public static final String A_PROFILE_ROW_IS_ONE_LINE_ITS_PROVENANCE_IN_A_TOOLTIP =
            FILE + "0377-a-profile-row-is-one-line-its-provenance-in-a-tooltip-a-list-is-tags-a-code-set-named-by-its-folder-and-no-label-file.md";

    /**
     * ADR-378 -- each deliverable language is published to the site as a tree of its own under the one parent: its root
     * page {@code Vespera_<code>}, every other title's suffix ending {@code · <code>)}, each page keyed {@code
     * <code>:<place>} and labelled {@code vespera-<code>}, the page list of format 3; a publish touches its own
     * language's tree alone, and an earlier tree is taken only by the language its root page's heading names (amends
     * ADR-328 §1, §3, §4, §6 and §7, ADR-310 §2 to §4, ADR-321 §5, ADR-316 §2 to §4 and ADR-320 §4).
     */
    public static final String EACH_DELIVERABLE_LANGUAGE_IS_PUBLISHED_AS_A_TREE_OF_ITS_OWN = FILE
            + "0378-each-deliverable-language-is-a-tree-of-its-own-its-titles-carrying-its-code-and-an-earlier-tree-taken-by-its-heading.md";

    /**
     * ADR-379 -- the control panel's window has a light and a dark theme, switched by {@code theme-toggle} at the
     * header's right between the words Light and Dark, light by default and the system's setting not read; the choice is
     * kept in a {@code theme} file beside the launch values, only where that folder exists and is the user's own; the
     * stylesheet defines its colour tokens once and redefines them for the dark theme, each text token at WCAG AA, and a
     * dialog takes the window's stylesheet and, over a dark window, the dark tokens (amends ADR-292 §3, ADR-342
     * §3, ADR-344 §1 and its What this does not decide).
     */
    public static final String THE_CONTROL_PANELS_WINDOW_HAS_A_LIGHT_AND_A_DARK_THEME =
            FILE + "0379-the-control-panels-window-has-a-light-and-a-dark-theme-switched-in-its-header-and-kept-beside-the-launch-values.md";

    /**
     * ADR-380 -- every HTML page Vespera writes is drawn dark, whatever the system's setting and the control panel's
     * theme: the analysis reports, the HTML tree's pages, {@code report.html} and the website rendering, each stylesheet
     * with one {@code :root} declaring {@code color-scheme: dark} and every colour as a property, no rule of the
     * reader's colour scheme, every text at WCAG AA against every background and every chart mark at 3 : 1 (amends
     * ADR-379 §5, ADR-130, ADR-274 §1.1, ADR-267 §4, ADR-268 §9, ADR-362 §6 and ADR-333 §3).
     */
    public static final String EVERY_HTML_PAGE_VESPERA_WRITES_IS_DRAWN_DARK =
            FILE + "0380-every-html-page-vespera-writes-is-drawn-dark-whatever-the-systems-setting-and-the-control-panels-theme.md";

    /**
     * ADR-381 -- every view inside the control panel's window follows its Light and Dark switch at once, its popups
     * included: every colour a token of the stylesheet's two theme rules, eight series tokens set as the chart
     * colours, text at WCAG AA and a chart's marks and a bar's fill at 3 : 1 in both themes, a bar's track the colour of
     * its percent's halo (amends ADR-365 §2, ADR-370 §4, ADR-374 §2 and ADR-379 §3 and §5).
     */
    public static final String EVERY_VIEW_OF_THE_CONTROL_PANELS_WINDOW_FOLLOWS_ITS_THEME =
            FILE + "0381-every-view-inside-the-control-panels-window-follows-its-light-and-dark-switch-at-once-its-popups-included.md";

    /**
     * ADR-382 -- each stage has a chart of its own, in two rows, frozen once it finishes and kept under its run beside
     * the report: eight charts, stages 0 to 3 above 4 to 6b, each its counts and the verdicts by kind of a stage that
     * judges; the database's size a line of the header; each stage's chart kept by the job in a file of its own beside
     * {@code report.json}, keyed by its run, frozen and dimmed once its stage has finished, continued by its run and
     * started afresh by a new one; the rows scrolling sideways below their least width (amends ADR-344 §1 and §2,
     * ADR-362 §8, ADR-365 §2 and §3, ADR-374 §1 and ADR-381 §1).
     */
    public static final String EACH_STAGE_HAS_A_CHART_OF_ITS_OWN =
            FILE + "0382-each-stage-has-a-chart-of-its-own-in-two-rows-frozen-once-it-finishes-and-kept-under-its-run-beside-the-report.md";

    /**
     * ADR-383 -- a publish the control panel started, whose parent's title names no page or folder of the space or
     * several, stops naming confluenceFolderTitle, confluenceFolderId and the Profile tab and exits 3 or 4; the window
     * then warns, asking for a different title, saves the one entered as confluenceFolderTitle and starts the publish
     * again, the token asked for again; Cancel saves and starts nothing (amends ADR-318 §3, ADR-333 §6 and ADR-372).
     */
    public static final String A_PARENT_TITLE_NAMING_NO_PAGE_OR_SEVERAL_ASKS_FOR_ANOTHER_IN_A_WARNING =
            FILE + "0383-a-parents-title-naming-no-page-or-several-stops-a-control-panel-publish-with-its-own-code-and-a-warning-asks-for-another.md";

    /**
     * ADR-384 -- whether the models run locally or in the cloud is the profile's {@code modelsRunOn} to say, local where
     * unset, for every model; Vespera reads no model's tag and nothing of where Ollama says a model runs; {@code cloud},
     * or any value but {@code local}, is refused at the start of {@code vespera run} and of {@code vespera label --auto};
     * a step asks Ollama only whether it serves the model; {@code profile.yaml} holds the key commented out while it is
     * unset; and the Profile tab shows it greyed out (amends ADR-375, ADR-202 §1, §3 and §4, ADR-329 §3, ADR-197 §6,
     * ADR-062, ADR-295 §3 and ADR-330 §1 and §6).
     */
    public static final String WHETHER_THE_MODELS_RUN_LOCALLY_OR_IN_THE_CLOUD_IS_THE_PROFILES_TO_SAY = FILE
            + "0384-whether-the-models-run-locally-or-in-the-cloud-is-the-profiles-to-say-local-by-default-and-cloud-refused-at-the-start.md";

    /** ADR-385: work a test posts to the toolkit's thread is bounded on that thread's processor time, not on the wall. */
    public static final String WORK_ON_THE_TOOLKITS_THREAD_IS_BOUNDED_ON_ITS_PROCESSOR_TIME =
            FILE + "0385-work-a-test-posts-to-the-toolkits-thread-is-bounded-on-that-threads-processor-time-and-not-on-the-wall.md";

    /**
     * ADR-386 -- surefire and failsafe start the tests' Java with {@code -Duser.language=en -Duser.country=US}, so every
     * test runs in one locale on every machine, and a text JavaFX or the JDK localizes reads as a test expects whatever
     * the machine's own locale; the shipped jar keeps the machine's (keeps ADR-357).
     */
    public static final String THE_TESTS_RUN_IN_ONE_LOCALE_ON_EVERY_MACHINE =
            FILE + "0386-the-tests-java-runs-in-english-as-used-in-the-united-states-on-every-machine.md";

    /**
     * ADR-387 -- a step still running in the report of a child that has ended is drawn stopped or failed: once the
     * window's own child has ended and its last report did not, each step that report says is {@code running} reads
     * {@code stopped} after Stop and {@code failed} otherwise, its bar no longer moving and its own Stop gone, and a leg
     * it would leave running says the same word (amends ADR-365 §4 and §5 and ADR-370 §2).
     */
    public static final String A_STEP_STILL_RUNNING_IN_THE_REPORT_OF_A_CHILD_THAT_ENDED_IS_DRAWN_STOPPED_OR_FAILED =
            FILE + "0387-a-step-still-running-in-the-report-of-a-child-that-ended-is-drawn-stopped-or-failed.md";

    /**
     * ADR-388 -- {@code modelsRunOn}'s row is titled <i>Where the AI models work</i>, its short description and tooltip
     * worded under ADR-377 §4's rules, saying no <i>run</i>; a change of it redoes no work and takes effect the next time
     * Vespera is started, a cost line of its own; the writing model's tooltip says nothing checks where a model works;
     * and {@code confluenceBaseUrl}'s tooltip shows {@code https://wiki.example.com} where ADR-377 §4 gives a Cloud
     * site's domain, which ADR-308 keeps out of shipped files (amends ADR-384 §7 and ADR-377 §4).
     */
    public static final String WHERE_THE_MODELS_RUN_IS_WORDED_UNDER_A_PROFILE_ROWS_RULES = FILE
            + "0388-where-the-models-run-is-worded-under-a-profile-rows-rules-and-a-change-of-it-takes-effect-the-next-time-vespera-starts.md";

    /**
     * ADR-389 -- the profile is edited in a window of its own: Profile is the sidebar's first section, of eight, holding
     * Open profile, which opens the one Profile window, with no owner and no modality, or brings it to the front; its
     * size and place kept by the cockpit and written nowhere; closing it, or the cockpit, with an edit unsaved asks Save,
     * Discard or Cancel; the badge on the section and the window's title; the refusals naming the Profile window, a
     * button beside the outcome opening it; the tabs pane the Report tab and Inclusions (amends ADR-344 §1, ADR-359 §4,
     * ADR-372 §1 and ADR-383 §1, §3 and §5).
     */
    public static final String THE_PROFILE_IS_EDITED_IN_A_WINDOW_OF_ITS_OWN = FILE
            + "0389-the-profile-is-edited-in-a-window-of-its-own-opened-from-the-first-section-of-the-sidebar.md";

    /**
     * ADR-390 -- Vespera uses Docker Engine alone: one start command per system, inside a WSL 2 distribution on Windows
     * and Colima on macOS, and no Docker Desktop; the control panel calls {@code DockerEngine}, the one class of the
     * jar it names, to start the engine as its window opens, stop the sidecars as it closes, and, on its <i>Shut down
     * Docker</i> button beside Stop, warn, stop a running child, then run {@code docker compose -p vespera stop} and the
     * engine's stop, never {@code down}; {@code vespera.sidecars.start} is removed (amends ADR-323 §4, §5, §8 and §9,
     * ADR-285 §3 as ADR-342 leaves it, ADR-302 §5, ADR-344 §4, ADR-362 §2, ADR-158, ADR-164 and ADR-179; restores
     * ADR-011's stop half).
     */
    public static final String VESPERA_USES_DOCKER_ENGINE_ALONE_AND_A_BUTTON_SHUTS_IT_DOWN = FILE
            + "0390-vespera-uses-docker-engine-alone-the-control-panel-starts-it-as-it-opens-and-a-button-stops-the-sidecars-then-the-engine.md";

    /**
     * ADR-392 -- Vespera finds no translation sets: {@code TRANSLATION_OF}, the {@code translation} step, {@code
     * translation_of}, {@code translations.html} and its JSON go, and every copy in another language survives; the job
     * is fifteen steps and its second leg {@code relevance}; {@code translationSimilarityFloor} and {@code
     * preferredLanguages} are retired keys, loaded, told of in one line where one holds a value, and left out of the
     * next save; {@code report.json} is of format 2 (supersedes ADR-271 and ADR-273).
     */
    public static final String VESPERA_FINDS_NO_TRANSLATION_SETS = FILE
            + "0392-vespera-finds-no-translation-sets-the-translation-step-its-verdict-its-report-and-its-two-profile-keys-go.md";

    /**
     * ADR-393 -- a working directory's readable name is its folder's name, which the control panel proposes once as
     * {@code <corpus root's folder name>_<yyyyMMdd>}, the local date, {@code -2} and on the same day; Run warns where
     * the folder is named for another corpus root; the window chooses the working directory from a list kept beside the
     * launch values, each row read from that folder's reports; and a publish delivers the generation run the last
     * {@code vespera run} arrived at (amends ADR-054, ADR-292 §3, ADR-333 §6, ADR-340 §6, ADR-344 §1 and §3, ADR-345 §1).
     */
    public static final String A_WORKING_DIRECTORY_IS_NAMED_FOR_ITS_CORPUS_ROOT_AND_DAY_AND_PUBLISH_TAKES_WHAT_THE_LAST_RUN_REACHED =
            FILE + "0393-a-working-directory-is-named-for-its-corpus-root-and-day-chosen-from-a-list-and-publish-takes-what-the-last-run-reached.md";

    /**
     * ADR-394 -- the four legs are deduplication; relevance, from {@code seed-extraction} through {@code
     * relevance-floor}; clustering, {@code clustering} and {@code relevance-report}, which the job runs after the
     * clustering, so that each leg stays consecutive in job order; and generation; {@code report.json} stays of format 2
     * (amends ADR-324 section 1, ADR-361 section 1, ADR-362 section 3 and ADR-392 section 3).
     */
    public static final String THE_RELEVANCE_LEG_RUNS_THROUGH_THE_RELEVANCE_FLOOR = FILE
            + "0394-the-relevance-leg-runs-through-the-relevance-floor-and-the-clustering-leg-is-the-clustering-and-the-relevance-report.md";

    /**
     * ADR-395 -- one Vespera runs on a machine at a time: the jar's entry point takes the machine lock, {@code
     * machine.lock} in the folder of the corpus-root locks, for the control panel, {@code vespera run}, {@code vespera
     * label} and {@code vespera publish}, refusing a second in one line before anything is opened; the control panel's
     * own child, whose parent process holds it as the control panel, is let through and holds {@code
     * machine-child.lock}; {@code vespera serve} takes none; once the sidecars are stopped, a shut-down whose engine stop
     * cannot write its output file says so (amends ADR-390 §5 and §6, ADR-342 §2, ADR-279 §3, ADR-278 §4 and §7, and
     * ADR-307 §2).
     */
    public static final String ONE_VESPERA_RUNS_ON_A_MACHINE_AT_A_TIME = FILE
            + "0395-one-vespera-runs-on-a-machine-at-a-time-and-the-control-panels-own-child-is-let-through.md";

    /**
     * ADR-396 -- the top level of the arrangement is topics found across the seed set's passages, no longer one seed
     * partition per seed; relevance stays ADR-020's, the winning seed its provenance, and a step apart from the score
     * places each survivor under its winning topic; clustering runs within a topic; topics sort by survivors placed,
     * ties on a stable topic key; the local model names them, and the level between a topic and its clusters, before the
     * 6a gate, which shows both read-only; each topic has an overview at 6b, read off its clusters' synthesis docs; {@code CONTEXT.md} gains Topic and Winning topic and retires Seed partition (amends
     * ADR-020, ADR-022, ADR-027, ADR-045, ADR-106 and ADR-112, partly reopens ADR-113).
     */
    public static final String TOPICS_REPLACE_SEED_PARTITIONS = FILE
            + "0396-topics-inferred-from-the-seed-sets-passages-replace-seed-partitions-and-a-survivor-is-placed-apart-from-its-score.md";

    /**
     * ADR-397 -- the YAML configuration lies in the folder beside the jar: {@code application.yaml}, the operator's
     * optional {@code application-local.yaml}, {@code compose.yaml}, {@code compose.gpu.yaml} and the {@code docker/}
     * build context; the jar carries nothing Spring reads, only a shipped copy of each under {@code beside-the-jar/}, which
     * it writes where a file is missing and as {@code <name>.new} beside one that differs, saying which keys differ in
     * its log and the control panel and never writing over the operator's file; {@code --spring.config.location} still
     * moves where Spring reads; a value of {@code application.yaml} is {@code shipped} only at the shipped copy's value
     * (amends ADR-323 §2 and §4, ADR-330 §1, ADR-334 §11 and ADR-344 §3).
     */
    public static final String THE_YAML_CONFIGURATION_LIES_BESIDE_THE_JAR = FILE
            + "0397-the-yaml-configuration-lies-beside-the-jar-and-the-jar-writes-its-shipped-copy-where-a-file-is-missing.md";

    /**
     * ADR-398 -- the profile's {@code confluenceRootTitle}, read on the command line from {@code
     * VESPERA_CONFLUENCE_ROOT_TITLE} alone, the shell's first, gives the title a publish sends the root page under:
     * folded, blank being {@code Vespera_{language}}, {@code {language}} replaced by the language's code and, where it is
     * absent, an underscore and the code appended; past 255 characters it is refused before any request, never cut; the
     * page list is unchanged; a changed title retitles the tree found by its label and key in place, no page created; the
     * Profile window's row follows the email's (amends ADR-378 sections 1 and 7, ADR-359 sections 1, 2, 5 and 7).
     */
    public static final String THE_CONFLUENCE_ROOT_PAGES_TITLE_IS_A_PROFILE_VALUE = FILE
            + "0398-the-confluence-root-pages-title-is-a-profile-value-vespera-and-its-code-by-default-and-a-change-retitles-it-in-place.md";

    /**
     * ADR-399 -- the topics are ADR-087's modularity communities over a k-nearest-neighbour graph of the seed passages,
     * a passage being a stored seed chunk, a seed of an earlier seed's content feeding none, at ten neighbours and a
     * resolution of 1.0, two presets entering the embedding-scoring run where they are not those; the passages are
     * visited by seed path compared by code point, then by chunk index; a topic is keyed by its first passage; the
     * topics are found at the head of the relevance-scoring step (amends ADR-330 §8 and §9 and ADR-396 §8).
     */
    public static final String TOPICS_ARE_COMMUNITIES_OF_THE_SEED_PASSAGES = FILE
            + "0399-topics-are-modularity-communities-over-a-ten-neighbour-graph-of-the-seed-passages-keyed-by-their-first-passage.md";

    /**
     * ADR-400 -- a survivor's winning topic is the topic whose centroid its chunks are nearest to on average, read off
     * the cosines the relevance score takes and divided by one length per topic, ties to the first key, every scored
     * document placed; it fits each other topic at least 15% of its chunks are nearest to, the preset
     * {@code vespera.topics.see-also-share}, with no cap; placement is read in the relevance-scoring pass and the share
     * enters the embedding-scoring run where it is not 0.15 (amends ADR-330 §8 and §9).
     */
    public static final String THE_WINNING_TOPIC_IS_THE_CENTROID_ITS_CHUNKS_ARE_NEAREST_ON_AVERAGE = FILE
            + "0400-a-survivor-goes-to-the-topic-its-chunks-are-nearest-on-average-and-is-linked-from-one-15-per-cent-of-them-are-nearest.md";

    /**
     * ADR-401 -- a topic stands where its share of every passage feeding the topics, a copy of an earlier seed adding
     * none, is at least the breadth floor, a share alone shipped at 0.005 as the preset {@code
     * vespera.topics.breadth-floor} with no profile key; a topic under it is dropped and its passages feed no topic; a
     * seed none of whose passages lies in a topic that stands is listed in seed-path order, with any later seed of its
     * content; the floor enters the embedding-scoring run where it is not 0.005 (amends ADR-330 §8 and §9).
     */
    public static final String A_TOPIC_UNDER_THE_BREADTH_FLOOR_IS_DROPPED = FILE
            + "0401-a-topic-holding-under-half-of-one-percent-of-the-seed-passages-is-dropped-and-a-seed-feeding-none-is-listed.md";

    /**
     * ADR-402 -- a topic's overview is one call over the writing of its written clusters, each under its number among
     * the topic's clusters, their own citations taken out; every sentence cites, and every citation is a number sent;
     * a sentence ends before a capital, not after initials or a title; at most 150 words, temperature 0 and seed 1, one
     * field; a citation fault is asked once more with one fixed paragraph, other faults not; a placeholder sentence per
     * case in English and Italian; asked once its clusters are settled, never by a repair pass (amends ADR-109, ADR-111,
     * ADR-319 section 2 and ADR-321 section 4).
     */
    public static final String A_TOPICS_OVERVIEW_CITES_ITS_WRITTEN_CLUSTERS = FILE
            + "0402-a-topics-overview-cites-its-written-clusters-by-number-in-every-sentence-and-a-citation-fault-is-asked-once-more.md";

    /**
     * ADR-404 -- the control panel's rows of what the next invocation wants are the working directory shown's own, drawn
     * from one reading of its {@code next-invocation.properties}: as the window opens, as another working directory is
     * chosen, as the window's own child ends however it ended, and as another process's hold of the directory shown
     * ends; no file, or one that cannot be read, draws no row; the arrangement offered is that file's; no line names the
     * invocation the rows came from (amends ADR-294 section 4 and ADR-377 section 1).
     */
    public static final String THE_VALUES_WANTED_ARE_READ_FROM_THE_WORKING_DIRECTORY_SHOWN = FILE
            + "0404-the-values-wanted-are-read-from-the-working-directory-shown-as-the-window-opens-another-is-chosen-or-an-invocation-ends.md";

    /**
     * ADR-405 -- in a Bash command the private-paths guard reads as no path the argument of gh's {@code -b}, the
     * letter of {@code --body}, and of the {@code -c} and {@code --comment} of {@code issue close}, {@code issue
     * reopen}, {@code pr close} and {@code pr reopen}, each where the command's table has it take an argument; it
     * keeps ADR-196's drive of one letter ({@code m:m.group}, {@code A:} in prose elsewhere), ADR-217's name made
     * only of spaces, and the reading of a {@code sed} program and of a script's source (amends ADR-351 §1).
     */
    public static final String THE_GUARD_READS_A_GH_COMMENT_AS_NO_PATH = FILE
            + "0405-the-private-paths-guard-reads-a-gh-comment-as-no-path-and-keeps-the-drive-of-one-letter-and-the-name-of-spaces.md";

    /**
     * ADR-406 -- a topic of at least {@code vespera.clustering.subtopic-floor} survivors, 300 as shipped, whose
     * survivors form two communities or more, has subtopics: the communities clustering finds over the whole topic, its
     * clusters then found within each subtopic over a graph of its own; subtopics go by their survivors, most first, and
     * the word is subtopic (amends ADR-396 section 3 and ADR-330 sections 8 and 9).
     */
    public static final String A_CROWDED_TOPIC_IS_DIVIDED_INTO_SUBTOPICS = FILE
            + "0406-a-topic-of-300-survivors-or-more-is-divided-into-subtopics-its-own-communities-and-its-clusters-are-found-within-each.md";

    /**
     * ADR-407 -- the topics, and the level between a topic and its clusters, are named at the head of the arrangement
     * step by a naming model of their own, at temperature 0 and a fixed seed, from their strongest passages under a
     * word budget, in the deliverable language, which with the call's identity enters the arrangement run; a name the
     * checks turn down falls back to the strongest contributing seed's title, and a name an earlier topic took is asked
     * for once more (amends ADR-321 §1 and ADR-329).
     */
    public static final String TOPICS_ARE_NAMED_AT_THE_HEAD_OF_THE_ARRANGEMENT = FILE
            + "0407-topics-are-named-at-the-head-of-the-arrangement-step-by-a-naming-model-of-their-own-from-their-strongest-passages.md";

    /**
     * ADR-408 -- the naming model is one of the models {@code modelsRunOn} speaks for, beside the embedding, generation
     * and label models, and the start of {@code vespera run} refuses for it as for the others, still reading no model's
     * name; the arrangement step refuses it only where Ollama does not serve it (amends ADR-375 §2 and ADR-384 §1).
     */
    public static final String THE_NAMING_MODEL_IS_ONE_OF_THE_MODELS_MODELS_RUN_ON_SPEAKS_FOR = FILE
            + "0408-the-naming-model-is-one-of-the-models-modelsrunon-speaks-for-and-the-start-of-vespera-run-refuses-for-it-too.md";

    /**
     * ADR-409 -- the topics, each document's winning topic and the topics it fits, the clusters within topics and
     * subtopics, the topics' and subtopics' names and the topics' overviews are kept in fifteen new tables keyed by a
     * topic's first passage, the five tables keyed by a winning seed no longer created; no schema version moves; the
     * clustering step divides each topic and {@code subtopicFloor} enters the scoring run where it is not 300; a name is
     * kept under its run and shown at the gate read-only, a fallback marked by its turn-down (amends ADR-105, ADR-218,
     * ADR-220, ADR-223, ADR-229, ADR-236, ADR-400, ADR-406 and ADR-407).
     */
    public static final String TOPICS_AND_ALL_ARRANGED_UNDER_THEM_ARE_KEPT_IN_TABLES_KEYED_BY_THE_TOPIC = FILE
            + "0409-topics-placement-names-overviews-and-clusters-within-topics-are-kept-in-new-tables-keyed-by-a-topics-first-passage.md";

    /**
     * ADR-410 -- once the Docker engine answers, and before {@code up}, under {@code sidecars.lock}, {@code docker
     * compose version} and {@code docker buildx version} are run, inside the WSL distribution on Windows, each killed
     * after 30 s; one not exiting 0 refuses the start of the sidecars and the control panel's start of the engine in
     * one line naming what is missing, where, and the command that installs it on that system (amends ADR-323 §3 and
     * §8 and ADR-390 §2, §4 and §6).
     */
    public static final String A_MISSING_DOCKER_COMPOSE_OR_BUILDX_IS_NAMED_BEFORE_UP = FILE
            + "0410-a-missing-docker-compose-or-buildx-is-named-with-the-command-that-installs-it-before-up.md";

    /**
     * ADR-411 -- the code that builds ADR-399, ADR-400 and ADR-401 touches {@code embedding}, so it moves seed
     * measurement as well as embedding scoring, the arrangement and generation; ADR-406's code touches {@code
     * embedding} in {@code TopicDivision} alone; the control panel does not show the topics' presets or the subtopic
     * floor, the showing of every preset with no profile key that ADR-330 section 12 and ADR-344 section 4 promise
     * being left to #855; and four "table of the members a run's configuration gains gains" read "table of the
     * members of a run's configuration gains".
     */
    public static final String THE_TOPICS_CODE_MOVES_SEED_MEASUREMENT = FILE
            + "0411-adr-399-to-401-move-seed-measurement-and-adr-406s-floor-is-not-shown-in-the-control-panel.md";

    /**
     * ADR-412 -- stage 0's chart is kept under the walk the census hands the job, and a new key empties no other
     * stage's chart: before the hand-over the census's samples are those of the walk its lines name, written only over
     * a file that names that walk, not frozen, and held otherwise; at the hand-over a file frozen under the walk handed
     * is left as it is, one not frozen continued, and any other started afresh holding the walk walked's points, the
     * samples held added one at a time and thinned past 256 as a chart's are; the census's count done is
     * what its lines said of the walk walked; a stage's new key writes no other stage's file (amends ADR-382 §5, §7,
     * Consequences and Known limits).
     */
    public static final String STAGE_0S_CHART_IS_KEPT_UNDER_THE_WALK_THE_CENSUS_KEEPS = FILE
            + "0412-stage-0s-chart-is-kept-under-the-walk-the-census-keeps-and-a-new-key-empties-no-other-stages-chart.md";

    /**
     * ADR-413 -- the two label commands leave the action card for a Labels section of the sidebar, after Seed folder,
     * named Save my labels and Auto Label, each with its caption, and starting {@code vespera label} and {@code vespera
     * label --auto} as before; every text of the control panel's windows that called a relevance label an answer says
     * label (amends ADR-344 §1 and §5, ADR-377 §4 and §10, ADR-389 §1 and ADR-393 §5).
     */
    public static final String THE_LABEL_COMMANDS_ARE_A_LABELS_SECTION_OF_THE_SIDEBAR = FILE
            + "0413-save-my-labels-and-auto-label-are-a-labels-section-of-the-sidebar-and-the-window-calls-no-label-an-answer.md";

    /**
     * ADR-414 -- the analysis reports open in one Reports window of their own, a tab each, with no owner and no
     * modality, opened by the first report opened, a report open selected and the window brought back; closing its last
     * tab closes it, another working directory and the cockpit's closing close it, and its size and place are kept
     * until the control panel exits; the cockpit keeps the sidebar's Reports list, the Report tab and Inclusions (amends
     * ADR-344 §6, ADR-362 §10 and ADR-389 §1 and §2).
     */
    public static final String THE_ANALYSIS_REPORTS_OPEN_IN_A_REPORTS_WINDOW_OF_THEIR_OWN = FILE
            + "0414-the-analysis-reports-open-in-a-reports-window-of-their-own-a-tab-each-and-the-cockpit-keeps-its-list-and-two-tabs.md";

    /**
     * ADR-415 -- each rendering draws a topic as a page carrying its overview, its citations linking its clusters'
     * pages, its placeholder or disclosure, its table of clusters by number or of subtopics, and a see-also list linking
     * the clusters of survivors placed under other topics that fit it; a crowded topic's subtopics are a folder and a
     * page each, its clusters a level down numbered over the topic; every slug folds accents; documents.csv names topic,
     * subtopic and their orders; Confluence keys a subtopic's page P.S and its clusters P.S.C (amends ADR-112, ADR-274,
     * ADR-276, ADR-321, ADR-328, ADR-333, ADR-396 and ADR-409).
     */
    public static final String A_TOPIC_IS_A_PAGE_CARRYING_ITS_OVERVIEW_AND_ITS_SUBTOPICS_ARE_PAGES_BENEATH_IT = FILE
            + "0415-a-topic-is-a-page-carrying-its-overview-its-subtopics-are-pages-beneath-it-and-a-see-also-link-lands-on-a-groups-page.md";

    /**
     * ADR-416 -- a twelfth analysis report, topics, written at 6a once the topics are named: one row of counts a topic,
     * the topics no survivor is placed under with each seed feeding them and its passages, and the seeds feeding no
     * topic; cluster-sizes gains a row a subtopic under a divided topic, with its own numbers and spread, and a share of
     * the documents grouped on every row, at format 3; ADR-045's 60% alarm is retired; 6b's closing line counts the
     * overviews written and turned down (amends ADR-223 §2 and §9, ADR-362 §8 and §9, ADR-377 §5, ADR-392 §5 and
     * ADR-409 §8).
     */
    public static final String THE_TOPICS_ANALYSIS_REPORT_LISTS_WHAT_FEEDS_EACH_TOPIC = FILE
            + "0416-a-topics-report-lists-the-topics-with-no-document-and-the-seeds-feeding-none-and-cluster-sizes-gain-a-row-a-subtopic.md";

    /**
     * ADR-417 -- an ending panel beneath the output panel, in its column and behind a divider of its own, says how the
     * last invocation of the working directory chosen ended and why: every ending, from the invocation report and the
     * exit code, an earlier one dated, nothing while an invocation runs; the sidebar's width and the steps' and output's
     * height are dragged by grips; its Open report selects the Report tab, which draws that ending's report (amends
     * ADR-344 §1 and ADR-362 §8).
     */
    public static final String THE_ENDING_PANEL_SAYS_HOW_THE_LAST_INVOCATION_ENDED_AND_WHY = FILE
            + "0417-an-ending-panel-beneath-the-output-says-how-the-last-invocation-of-the-working-directory-ended-and-why.md";

    /**
     * ADR-418 -- every stage's chart is written empty, no key, no time it finished and no line, at the first reading of
     * the job of {@code vespera run}, and the job reads no chart's file; within its invocation a chart is started once,
     * its seconds from its first sample there, its key added to as the invocation reaches it, and frozen once; a stage
     * going through finished freezes with one sample; the census's samples are written as it walks and kept under the
     * walk it hands the job, its file written empty where it hands none; the window draws the last job's charts
     * (amends ADR-382 §4 to §7 and ADR-412 §1, §3 and §4).
     */
    public static final String EVERY_STAGES_CHART_IS_WRITTEN_EMPTY_AS_THE_JOB_BEGINS = FILE
            + "0418-every-stages-chart-is-written-empty-as-the-job-of-vespera-run-begins-and-frozen-only-within-its-invocation.md";

    /**
     * ADR-421 -- on Windows, each start of the sidecars that looks for them on this machine, and the control panel's
     * start as its window opens, write {@code .wslconfig} in the profile folder ({@code user.home}) as {@code [general]}
     * and {@code instanceIdleTimeout=-1} where no file of that name is there, and read one that is there without ever
     * changing it; each outcome but a file that sets it is one line at WARN, none refuses a start, and nothing runs
     * {@code wsl --shutdown} (amends ADR-390 §1, §4 and §5 and ADR-323 §3).
     */
    public static final String ON_WINDOWS_VESPERA_WRITES_WSLCONFIG_WHERE_THERE_IS_NONE = FILE
            + "0421-on-windows-vespera-writes-wslconfig-with-no-idle-timeout-where-there-is-none-and-changes-no-file-that-is-there.md";

    /**
     * ADR-422 -- a line of a stage's chart whose file holds one sample draws it as a marker in the line's colour, the
     * latest sample's marker, holding its value, on a frozen chart too and there dimmed as its lines are; a frozen line
     * of two samples or more still marks none, and the legend is kept (amends ADR-382 §6 and ADR-365 §3).
     */
    public static final String A_LINE_OF_ONE_SAMPLE_IS_DRAWN_AS_A_MARKER = FILE
            + "0422-a-line-of-one-sample-is-drawn-as-a-marker-in-its-colour-on-a-frozen-chart-too.md";

    /**
     * ADR-423 -- a question of the control panel is a plain dialog under a title its caller names, with no header and
     * no icon; the answer that ends something is drawn in a muted red and the one that keeps it in a muted green, in
     * both themes, a choice's first answer keeping and its second ending; every button, a question's answers among
     * them, is drawn at once in a lighter fill and 1.04 times its size under the pointer, and a disabled one is not
     * (amends ADR-344 §7, ADR-379 §3 and §4, ADR-389 §4 and ADR-390 §5).
     */
    public static final String A_QUESTIONS_ANSWERS_ARE_COLOURED_AND_A_BUTTON_GROWS_UNDER_THE_POINTER = FILE
            + "0423-a-question-has-no-header-or-icon-its-answers-are-coloured-by-what-they-do-and-a-button-grows-under-the-pointer.md";

    /**
     * ADR-424 -- no text written for the operator calls a relevance label an answer or an entry of the label file a
     * question: {@code vespera label}'s usage, the jar's lines, refusals and closing lines, stage 5's relevance floor's
     * and relevance report's reads, counters and finishing line, {@code report.html}, {@code relevance-labelling.html}
     * and its JSON's titles, the window's texts that said question, the README and {@code
     * docs/running-stage-by-stage.md} say label; the prefix {@code vespera label recorded nothing:}, the local model's
     * own answers, every text of {@code embedding}, every stored key and id and every name of ours stay; {@code
     * CONTEXT.md}'s Relevance label is defined with no answer (amends ADR-169 §3 and §4, ADR-192 §4, ADR-193 §6, ADR-197
     * §6, ADR-204 §2, §3 and §7, ADR-205, ADR-220 §13, ADR-266 §3, ADR-295 §6, ADR-334 §6 and ADR-413).
     */
    public static final String NO_TEXT_FOR_THE_OPERATOR_CALLS_A_LABEL_AN_ANSWER = FILE
            + "0424-command-line-the-jars-reports-and-the-operators-documents-call-no-label-an-answer-and-no-document-to-label-a-question.md";

    /**
     * ADR-425 -- at each reading a stage's chart sets its time axis from the seconds of the samples it holds and its
     * value axis from their values, nothing of an earlier drawing moving either; an axis of two numbers or more is ranged
     * as before, one of one number n spans n - d to n + d ticked every d, d the largest power of ten not above |n| or 1,
     * one of none spans -1 to 1, and no tick below 0 carries a label (amends ADR-382 §5 and ADR-371 §3 and §4).
     */
    public static final String EACH_AXIS_IS_SET_FROM_THE_SAMPLES_ITS_CHART_HOLDS = FILE
            + "0425-a-stages-chart-sets-each-axis-from-the-samples-it-holds-at-each-reading-and-centres-one-of-one-number-or-none.md";

    /**
     * ADR-426 -- no identifier of the jar's code or the tests, and no text the jar prints, says partition for the seed
     * partition ADR-396 retired, but a record's constant and a name of the retirement; five test classes and their
     * names are renamed, and the records naming them corrected in place as ADR-337 §5 has it; a comment saying it is
     * reworded now in a module no stage's version names, and in `embedding` and `synthesis` only with a change that
     * re-mints the module for its own reasons (ADR-216 §1); `CONTEXT.md`'s Seed partition entry goes to the topic's
     * Avoid line (amends ADR-396 §10).
     */
    public static final String THE_SEED_PARTITIONS_NAMES_ARE_RETIRED_FROM_THE_CODE_AND_THE_TESTS = FILE
            + "0426-the-seed-partitions-names-leave-the-code-and-the-tests-and-a-comment-in-a-stages-module-waits-for-a-re-mint.md";

    /**
     * ADR-428 -- the Command options section ends with a read-only block of the twenty presets with no profile key, a
     * list for each run they enter, each row its key and the value {@code effective-values.properties} names, or the
     * window's sentence where the jar has not said, its tooltip the value's source and the record behind the preset,
     * read again as another working directory is chosen and as the window's own child ends (amends ADR-330 §12,
     * ADR-399 §7, ADR-400 §6, ADR-401 §6, ADR-406 §7 and ADR-411 §3).
     */
    public static final String THE_PRESETS_WITH_NO_PROFILE_KEY_ARE_SHOWN_READ_ONLY_IN_COMMAND_OPTIONS = FILE
            + "0428-the-presets-with-no-profile-key-are-shown-read-only-in-command-options-a-list-for-each-run-they-enter.md";

    /**
     * ADR-429 -- every tree holds at its top its tree ledger, {@code vespera-run.db}: one SQLite file, in the rollback
     * journal, holding the ledger's rows of the walk and the runs the tree was drawn from and the rows of its topics,
     * clusters and writing, read as rows through the application's connection and written whole at each drawing, after
     * the marker, and read back by nothing; the working directory's database stays the store (amends ADR-209 §3 and
     * ADR-276 §1 and §3).
     */
    public static final String EVERY_TREE_HOLDS_THE_LEDGER_OF_THE_RUNS_IT_WAS_DRAWN_FROM = FILE
            + "0429-every-tree-holds-the-ledger-of-the-runs-it-was-drawn-from-in-one-sqlite-file-written-at-each-drawing.md";

    /**
     * ADR-430 -- the control panel starts nothing as its window opens: it checks the Docker daemon, the Docling and
     * Ollama containers and the two models in a list of its header, every 5 s and at once after a start, a shut-down, a
     * download and an invocation ending, asking no command into a stopped WSL distribution; Start Docker starts them as
     * {@code vespera run} does and downloads a missing model where pulling is on; Run waits for the containers, a download
     * panel shows a model's download, explanations are captions on mouse over; and a container is on this machine where
     * its host resolves to one of this machine's addresses (amends ADR-390 §3, §4, §5 and §7, ADR-421 §1 and §6, ADR-329
     * §1, ADR-323 §3 and §4, ADR-302 §5, ADR-413 §1 and ADR-331 §8).
     */
    public static final String THE_CONTROL_PANEL_CHECKS_DOCKER_AND_STARTS_NOTHING_UNTIL_START_DOCKER = FILE
            + "0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md";

    /**
     * ADR-431 -- Vespera's release version is SemVer from a pushed {@code vMAJOR.MINOR.PATCH} tag, the pom's version
     * {@code ${revision}} at a default of {@code 0-SNAPSHOT}; it enters no run id, configuration consumed,
     * implementation version or cache key; {@code ledger.ReleaseVersion} reads the jar's manifest, {@code unknown}
     * where none names one; it shows in {@code --version}, the control panel's title, {@code report.json}, the
     * marker's third line and the foot of each tree's top page; a workflow on the tag builds from a full clone and
     * publishes a GitHub release, refusing another shape of tag, a SNAPSHOT, a commit not on {@code main} and an
     * {@code unknown} implementation version (amends ADR-362 §3 and ADR-276 §3).
     */
    public static final String THE_RELEASE_VERSION_IS_THE_TAGS_AND_ENTERS_NO_RUN_ID = FILE
            + "0431-the-release-version-is-the-v-tags-semver-0-snapshot-in-any-other-build-and-enters-no-run-id.md";


    /**
     * ADR-432 -- the output spans the main column above the four legs, in a split up and down the operator sizes, the
     * legs scrolling on their own; each leg holds a chart for each of its steps beneath its rows, at least 320 × 240 px,
     * three to a row at the opening size, each plotting its step's own {@code done} and the kinds of verdict it records,
     * from {@code chart-step-<step>.json}, which the jar writes in place of the stage files; a chart not started is
     * wordless, a step finished in an earlier invocation says so and a step with no count says so; and the window holds
     * no tabs, the status line standing in the header, the rest of the report in the ending panel and the inclusions tree
     * in the Folders section (amends ADR-382 §1, §2, §4, §5, §6 and §8, ADR-418, ADR-422 §1, ADR-425, ADR-361 §3, ADR-362
     * §8, ADR-345 §2, ADR-417 §1, §3 and §4, ADR-344 §1 and ADR-414 §1 and §3).
     */
    public static final String EACH_STEP_HAS_A_CHART_BENEATH_ITS_LEG_AND_THE_COCKPIT_HOLDS_NO_TABS = FILE
            + "0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md";

    /**
     * ADR-433 -- a Docling or an Ollama Vespera runs on this machine is a container, and what the operator reads of one
     * on another machine names it; no name of ours says the earlier word, but the earlier settings' names, which are
     * still read where the new ones are not set and said in one line each, and the earlier lock file, which, held by
     * another, refuses a start (amends ADR-430 §8 and §9, ADR-323 §6 and §7, and ADR-390 §1).
     */
    public static final String DOCLING_AND_OLLAMA_ARE_CONTAINERS_WHERE_VESPERA_RUNS_THEM = FILE
            + "0433-docling-and-ollama-are-containers-where-vespera-runs-them-and-never-sidecars-and-the-earlier-names-are-still-honoured.md";

    /**
     * ADR-434 -- the profile's {@code outputs} names what stage 6b draws, {@code tree} for the HTML tree and each
     * plugin by its name, {@code tree, confluence, website} where unset, in no run's identity, {@code vespera run}
     * stopping at its start on a name that is no output or a plugin drawing from the tree named without it; beside
     * {@code Drawing} a plugin may read retrieval records, a synthesis doc, a topic overview or a member passage with
     * its vector under the scoring run's embedder identity and its place, keyed by the SHA-256 of its content key; and
     * the {@code retrieval} plugin draws them into {@code retrieval/records.jsonl} and sends nothing (amends ADR-333
     * §1, §2, §4 and §5, ADR-312 §2, ADR-301 §1 and §2, ADR-214 §2 and ADR-435 §9).
     */
    public static final String THE_PROFILES_OUTPUTS_CHOOSE_WHAT_IS_DRAWN_AND_RETRIEVAL_RECORDS_ARE_ONE_JSONL_FILE = FILE
            + "0434-the-profiles-outputs-choose-what-stage-6b-draws-and-a-retrieval-plugin-draws-records-and-vectors-into-a-jsonl-file.md";

    /**
     * ADR-435 -- {@code profile.yaml}'s {@code topics} lists the topics by name, one a line; unset, they are inferred as
     * before; a name's identity is the name made plain, a blank or duplicate entry refusing {@code vespera run} at its
     * start; each name is embedded alone and a survivor placed by ADR-400's rule with the name's vector as the
     * centroid; every listed topic stands, in the list's order, under its name as listed; a sidebar section Topics
     * edits the list; the list enters the embedding-scoring run's identity (amends ADR-344, ADR-396, ADR-399, ADR-400,
     * ADR-401, ADR-402, ADR-407, ADR-409, ADR-413, ADR-415 and ADR-416).
     */
    public static final String THE_PROFILE_MAY_LIST_THE_TOPICS_BY_NAME = FILE
            + "0435-the-profile-may-list-the-topics-by-name-a-survivor-going-to-the-name-its-chunks-are-nearest-and-none-listed-infers-them.md";

    /**
     * ADR-436 -- nothing uses a working directory nothing names: the shipped {@code application.yaml} reads
     * {@code ${db-dir:}}, a start of the command line naming none is refused in one line before the log is set up and
     * {@code vespera serve} in its own, {@code --help} and {@code --version} being handed over before Spring; the window
     * reads the working directory as the jar does, the files beside the jar among its sources, and gives each child the
     * row chosen as a system property too; its first row is the sources' folder only where one names a folder, a list of
     * no row points to Browse, the ending panel says no working directory is chosen with Choose a folder…, the starts are
     * refused while none is, Browse writes the list file at once, and a {@code .vespera} holding a ledger is listed once
     * (amends ADR-340 §6, ADR-393 §4, ADR-345 §1, ADR-331 §6, ADR-417 §2 to §4, ADR-054, ADR-333 §8, ADR-341 §4, ADR-292
     * §1 and ADR-397 §10).
     */
    public static final String NOTHING_USES_A_WORKING_DIRECTORY_NOTHING_NAMES = FILE
            + "0436-the-jar-and-the-control-panel-use-no-working-directory-nothing-names-and-browse-chooses-one.md";

    /**
     * ADR-437 -- while Start Docker or a Shut down Docker answered to go on runs, the output panel, emptied at the
     * press, shows each line the start or the shut-down logs, its words alone, {@code up}'s console output among them,
     * and its own line last, until the next child is watched or the next press; the starter logs the engine's start and
     * the two stops, and each one's output once it has exited; the lines reach the window as a {@code Consumer<String>}
     * through {@code DockerControl} and {@code DockerEngine} (amends ADR-430 §5 and §12, ADR-364 §1 and §7, and ADR-390
     * §4 and §5).
     */
    public static final String START_DOCKERS_AND_SHUT_DOWN_DOCKERS_LINES_ARE_SHOWN_IN_THE_OUTPUT_PANEL = FILE
            + "0437-start-dockers-and-shut-down-dockers-lines-are-shown-in-the-output-panel-as-each-is-logged.md";

    /**
     * ADR-438 -- as the chart of a step that records its completion under a run freezes having run, the job writes it
     * also to {@code charts/<run id>/chart-step-<step>.json}, which nothing writes empty or deletes; an invocation finding
     * the step finished under the run it reached for it freezes its chart with that kept chart's key, finishing time and
     * lines, still marked finished in an earlier invocation, and the window draws it frozen with no words, saying the
     * words only where no chart is kept; the chart kept is that of the invocation in which the step finished; a frozen
     * chart's title names the day where the step finished on another (amends ADR-432 §4 to §6 and ADR-418 §1).
     */
    public static final String A_STEPS_CHART_IS_KEPT_UNDER_ITS_RUN_AS_IT_FREEZES = FILE
            + "0438-a-steps-chart-is-kept-under-its-run-as-it-freezes-and-an-invocation-finding-the-step-finished-earlier-draws-it.md";

    /**
     * ADR-439 -- {@code vespera publish --invocation <id>} delivers the rendering of the generation run that
     * invocation's report names, its tree looked for at the output folder the report names, refused in a line of its
     * own where the report is not kept, the invocation was no run or did not reach the deliverable, or the tree is gone
     * or drawn again for another; the Working directory section lists the earlier deliverables still standing, one
     * chosen giving Publish its invocation and its boxes, and the window asks before an earlier one than the latest
     * replaces what Confluence or the website holds (amends ADR-393 §7, ADR-436 §6, ADR-333 §6, ADR-345 §4 and
     * ADR-047).
     */
    public static final String A_PUBLISH_MAY_NAME_AN_EARLIER_RUN_BY_ITS_INVOCATION = FILE
            + "0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md";

    /**
     * ADR-440 -- the Preflight section is a grid of rows, each a name, a mark and words: the corpus root, the working
     * directory, each one's holder said in words, {@code vespera run (pid <pid>) since <HH:mm>}, its line whole the
     * caption, one row where one process holds both, and Docling's image where the header's check found it running
     * another than the one Run would use; free space in each folder's words alone; no Check and no line of Docling's or
     * Ollama's answers; the window's check keeps Docling's image and the names Ollama lists, which the Profile window
     * offers (amends ADR-344 §1, ADR-430 §3, §8 and §12, ADR-334 §2 and ADR-331 §7).
     */
    public static final String THE_PREFLIGHT_IS_THE_FOLDERS_AND_THEIR_HOLDERS_A_HOLDER_SAID_ONCE_IN_WORDS = FILE
            + "0440-the-preflight-section-is-the-folders-and-their-holders-a-row-each-of-a-name-a-mark-and-words-a-holder-said-once.md";

    /**
     * ADR-441 -- the Docker integration tests start the engine where it does not answer, and stop it after them only
     * where they started it: the engine is theirs where it did not answer when first asked and answers afterwards; the
     * WSL distribution, the wait and the lock folder are read as the jar reads them; this JVM's test containers are
     * removed before the stop; and an invocation on an engine the tests started is stopped with it (amends ADR-323 §1
     * and ADR-390 §7).
     */
    public static final String THE_INTEGRATION_TESTS_STOP_ONLY_THE_ENGINE_THEY_STARTED = FILE
            + "0441-the-docker-integration-tests-start-the-engine-where-it-does-not-answer-and-stop-it-after-them-only-where-they-started-it.md";

    /**
     * ADR-442 -- the sidebar's twelfth and last section opens the Architecture window, a window of its own with no owner
     * and no modality, which draws the reference picture of the architecture and lights the part at work from what the
     * cockpit reads: a stage folds its steps as a leg does, the CLI follows the cockpit's child, and the ledger, the
     * inputs, the outputs, the containers and the GPU are lit by the running step through one table a step; a state is a
     * colour, an outline and a word; only a running part and a wire carrying data move, behind a switch that follows the
     * system's reduced motion; the drawing fits the window or stands at its own size.
     */
    public static final String THE_ARCHITECTURE_WINDOW_LIGHTS_WHAT_RUNS = FILE
            + "0442-the-architecture-window-draws-the-reference-picture-and-lights-what-runs-from-what-the-cockpit-reads.md";

    /**
     * ADR-443 -- picocli's refusals and usage carry no colour, whatever the environment: the command line
     * {@code VesperaCommand.commandLine()} builds, and each of its subcommands, draws with
     * {@code Help.defaultColorScheme(Ansi.OFF)}, so that the lines ADR-364 §4 logs on the operator logger are their
     * words alone whatever {@code TERM}, {@code OSTYPE}, {@code CLICOLOR_FORCE} or {@code picocli.ansi} say; the control
     * panel's child keeps its environment, and {@code HelpAndVersion} and {@code ServeCommand} keep picocli's
     * {@code AUTO} (keeps ADR-364 §4).
     */
    public static final String PICOCLIS_OWN_LINES_CARRY_NO_COLOUR = FILE
            + "0443-picoclis-refusals-and-usage-carry-no-colour-whatever-the-environment.md";

    /**
     * ADR-444 -- the release version is computed from git and the records merged since the previous tag, and every
     * push to {@code main} is released: each record from ADR-444 on names its bump on a {@code Release} line;
     * {@code node docs/release.mjs next} raises the previous tag by the greatest bump merged since it, a patch where
     * none; the workflow tags, builds and pushes the tag last; a Maven core extension names every build from git, a
     * tagged commit by its tag and any other {@code <tag>-<distance>-g<commit>-SNAPSHOT} (amends ADR-431 §2 and §6
     * and ADR-046).
     */
    public static final String THE_RELEASE_VERSION_IS_COMPUTED_FROM_GIT_AND_THE_RECORDS = FILE
            + "0444-the-release-version-is-computed-from-git-and-the-records-merged-since-the-last-tag-and-every-push-to-main-is-released.md";

    /**
     * ADR-445 -- for the GPU image, the start asks the Docker engine for its nvidia runtime before {@code up} and refuses
     * where it is not listed, naming NVIDIA's toolkit and the CPU image, or saying that an AMD or Intel card runs on the
     * CPU image; a driver or a card too old only warns; Start Docker asks the operator to use the CPU image or to install
     * the NVIDIA Container Toolkit, as root through {@code wsl -u root} on Windows and {@code sudo -k -S} on Linux with a
     * password typed in a secret field and kept nowhere, the install's lines shown as the press's; the Preflight section
     * gains a row of the runtime (amends ADR-410, ADR-390 §1 to §3, ADR-421's Consequences, ADR-323 §3 and §8, ADR-430
     * §5 and §12, ADR-437 §1, §4 and §7, ADR-440 §1 and §8 and ADR-344's words of the converter's image).
     */
    public static final String THE_GPU_IMAGE_STARTS_ONLY_WHERE_DOCKER_HAS_THE_NVIDIA_RUNTIME = FILE
            + "0445-the-gpu-image-starts-only-where-docker-has-the-nvidia-runtime-and-the-control-panel-offers-the-toolkit-or-the-cpu-image.md";

    /**
     * ADR-446 -- the {@code done} of a step's chart is the count of that step's main counter alone, one counter named
     * for each of the thirteen steps that say one: a line of another counter of the step, or of a statement, moves it
     * nowhere; a sample taken before the main counter has said a count in the invocation holds none, and once it has,
     * its latest count; the census's chart, the seed-corpus comparison's, which says no counter, and the report's own
     * counts of a step are unchanged (amends ADR-432 §3).
     */
    public static final String A_STEPS_CHART_DRAWS_ITS_DONE_FROM_ITS_MAIN_COUNTER_ALONE = FILE
            + "0446-a-steps-chart-draws-its-done-from-the-steps-main-counter-alone.md";

    /**
     * ADR-447 -- the Architecture window's parts hold their texts 8 px inside their sides and 6 px inside their top and
     * bottom, clear of the thickest outline a state draws, and none is cut in any state, the drawing made wider and
     * taller for them; Docling, Ollama, the SQLite ledger, the GPU, Confluence and the Docker group carry their official
     * logos in their brands' colours, each on a white tile in either theme (amends ADR-442 §4).
     */
    public static final String THE_ARCHITECTURE_WINDOWS_TEXTS_FIT_AND_THE_PRODUCTS_CARRY_THEIR_LOGOS = FILE
            + "0447-the-architecture-windows-texts-stand-clear-of-their-outlines-and-the-products-parts-carry-their-official-logos.md";

    /**
     * ADR-448 -- a step's chart freezes at the first reading at which its step stands finished and its file holding it
     * frozen is written; the reading whose freezing write fails leaves the chart not frozen, its sample and its end
     * dropped, or not marked finished in an earlier invocation, is warned of once in the invocation and keeps no chart
     * under the run, and the next reading freezes it afresh, for a step that finishes and for one found finished in an
     * earlier invocation alike (amends ADR-432 §5 and §6 and ADR-438 §2 and §5).
     */
    public static final String A_STEPS_CHART_IS_FROZEN_ONLY_ONCE_ITS_FROZEN_FILE_IS_WRITTEN = FILE
            + "0448-a-steps-chart-is-frozen-only-once-its-frozen-file-is-written.md";

    /**
     * ADR-449 -- a census whose step ends with no walk handed has its file written empty at the first reading at which
     * its step stands ended and that write succeeds; the reading whose emptying write fails leaves the file as the
     * reading before wrote it, is warned of once in the invocation, and the next such reading, the job's last among
     * them, writes it empty afresh (amends ADR-418 §4).
     */
    public static final String THE_CENSUSS_CHART_IS_HELD_EMPTIED_ONLY_ONCE_ITS_EMPTY_FILE_IS_WRITTEN = FILE
            + "0449-the-censuss-chart-is-held-emptied-only-once-its-empty-file-is-written.md";

    /**
     * ADR-450 -- a step's {@code done} and {@code total} in the report are its main counter's latest line once it has
     * said one, the last line before; a chart not started says so, and a chart holding no point shows no axis and no
     * grid, its words alone (amends ADR-446 section 3, ADR-432 section 5 and ADR-438 section 4).
     */
    public static final String A_STEPS_BAR_FOLLOWS_ITS_MAIN_COUNTER_AND_A_CHART_WITH_NO_POINT_SHOWS_ITS_WORDS_ALONE = FILE
            + "0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md";

    /**
     * ADR-451: a part of the Architecture window lit at a gate pulses on the timeline a running part's does, half as
     * deep (amends ADR-442 section 6).
     */
    public static final String A_PART_STOPPED_AT_A_GATE_PULSES = FILE
            + "0451-a-part-stopped-at-a-gate-pulses-as-it-waits-for-the-operator.md";

    /**
     * ADR-452 -- Shut down Docker is disabled while its own shut-down runs and while the last check found the Docker
     * daemon KO (amends ADR-390 section 5 and ADR-430 section 5).
     */
    public static final String SHUT_DOWN_DOCKER_IS_OFF_WHILE_THE_CHECK_FINDS_THE_DOCKER_DAEMON_DOWN = FILE
            + "0452-shut-down-docker-is-off-while-the-check-finds-the-docker-daemon-down.md";

    /**
     * ADR-453: a retired key's {@code value} that is a sequence or a mapping holds a value where it has an entry, an
     * empty one being unset, and no shape of one retired key's value keeps the other from being named (amends ADR-392
     * section 4).
     */
    public static final String A_RETIRED_KEYS_SEQUENCE_OR_MAPPING_HOLDS_A_VALUE_WHERE_IT_HAS_AN_ENTRY = FILE
            + "0453-a-retired-keys-sequence-or-mapping-holds-a-value-where-it-has-an-entry.md";

    /**
     * ADR-454 -- the output and the ending panel are two tabs of one pane, the ending's selected whenever it shows an
     * ending anew (amends ADR-417 section 1 and ADR-432 sections 1 and 8).
     */
    public static final String THE_OUTPUT_AND_THE_ENDING_PANEL_ARE_TWO_TABS_OF_ONE_PANE = FILE
            + "0454-the-output-and-the-ending-panel-are-two-tabs-of-one-pane.md";

    /**
     * ADR-455 -- a chart says "no count yet" or "no count reported" only where none of its lines holds a point (amends
     * ADR-450 section 2).
     */
    public static final String NO_COUNT_YET_IS_SAID_ONLY_BY_A_CHART_HOLDING_NO_POINT = FILE
            + "0455-no-count-yet-is-said-only-by-a-chart-holding-no-point.md";

    /**
     * ADR-456 -- the output panel holds at most the last {@code Child.HELD_LINES} lines of its source under one line
     * saying how many are not shown, an output file's first load reading its last lines alone; the Output tab's
     * Open the output file hands the file shown to the system; the window's look at its child waits for nothing, and a
     * Stop waits outside the state's monitor (amends ADR-364 sections 1 and 7, ADR-437 section 4, ADR-454 section 1 and
     * ADR-307 section 3).
     */
    public static final String THE_OUTPUT_PANEL_HOLDS_ITS_LAST_LINES_AND_THE_WINDOW_NEVER_WAITS_ON_ITS_CHILD = FILE
            + "0456-the-output-panel-holds-its-last-ten-thousand-lines-opens-its-output-file-and-the-window-never-waits-on-its-child.md";

    /**
     * ADR-457 -- the ending panel's Copy details goes, and Open the logs folder, shown only where the working directory
     * chosen holds a logs folder, hands that folder to the system (amends ADR-417 sections 1, 4 and 7, ADR-432 section 8
     * and ADR-436 section 4).
     */
    public static final String THE_ENDING_PANEL_OPENS_THE_LOGS_FOLDER = FILE
            + "0457-the-ending-panel-opens-the-logs-folder-in-place-of-copying-its-texts.md";

    /**
     * ADR-458 -- a profile row's caption is its short description and where its value came from, on its title, its key
     * and its control's wrapper; the full explanation lies behind the row's toggle; the sections' titles carry the same
     * caption; and every tooltip wraps at {@code Captions.WIDTH}, set in code (reopens ADR-377 sections 1 and 4).
     */
    public static final String A_PROFILE_ROWS_CAPTION_IS_ITS_SHORT_DESCRIPTION = FILE
            + "0458-a-profile-rows-caption-is-its-short-description-and-its-full-explanation-is-behind-its-toggle.md";

    /**
     * ADR-459 -- a step's chart's {@code done} and its {@code done} and {@code total} in the report are its main counter's
     * count at each reading, once it has counted one item, and not only at its lines; a resumed extraction counts from 0
     * over what it has left to read (amends ADR-446 section 2 and ADR-450 section 1).
     */
    public static final String A_STEPS_DONE_IS_ITS_MAIN_COUNTERS_COUNT_AT_EVERY_READING = FILE
            + "0459-a-steps-done-is-its-main-counters-count-at-every-reading-and-not-only-at-its-lines.md";

    /**
     * ADR-460 -- while an invocation runs, the ending panel keeps the ending it showed before, under the heading
     * Previous invocation, its tab so titled and the output's selected (amends ADR-417 section 2, ADR-454 section 2 and
     * ADR-432 section 8).
     */
    public static final String THE_ENDING_PANEL_KEEPS_THE_PREVIOUS_ENDING_WHILE_AN_INVOCATION_RUNS = FILE
            + "0460-the-ending-panel-keeps-the-previous-ending-under-a-heading-while-an-invocation-runs.md";

    /**
     * ADR-461 -- a run given none of the boilerplate floor, the relevance labels, the relevance floor and the
     * arrangement's approval computes each, the floor at the largest drop between the rows of stage 3's measurement held
     * between 0.2 and 0.8, the labels and the floor by the local model and ADR-197's rule, the approval {@code auto},
     * writing each into the profile marked as computed and only over an unset value or its own; it stops only where a
     * value cannot be computed, saying so in plain words, and the control panel outlines the row wanted; a step waiting
     * for a value reads waiting for you wherever it is drawn, the report keeping its value (amends ADR-080, ADR-088,
     * ADR-098, ADR-107, ADR-197 sections 4 to 6, ADR-317 section 2, ADR-294 section 2, ADR-442 sections 2, 3 and 5,
     * ADR-361 sections 3 and 4, ADR-393 section 5, ADR-432 section 8, ADR-362 section 5 and ADR-324 section 3).
     */
    public static final String AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN = FILE
            + "0461-an-invocation-computes-each-value-it-is-not-given-and-stops-only-where-one-cannot-be-computed.md";

    /**
     * ADR-462 -- a caption the cockpit installs on a node holding controls is also set, the same tooltip, on every
     * control under it that carries none of its own, the tree's on each folder's tick box as its row draws it, so that
     * it opens over an enabled control as over a disabled one; {@code Captions.onEveryControlUnder} is the one walk,
     * {@code ProfileRow}'s among its users (amends ADR-430 section 8 and its section 12's wrapper, ADR-456 section 5's
     * button and ADR-435 section 9's refused row; read with ADR-458 section 2).
     */
    public static final String A_CAPTION_OPENS_OVER_THE_CONTROL_IT_EXPLAINS = FILE
            + "0462-a-caption-opens-over-the-control-it-explains-enabled-or-disabled.md";

    /**
     * ADR-463 -- a compiler warning in src/main or src/test fails the build: maven-compiler-plugin shows warnings,
     * fails on any, and compiles with every lint on but serial, classfile, try and dangling-doc-comments, processing
     * among those on, the last held off until the next change that already re-mints embedding removes
     * RelevanceScoring's orphaned doc comment; a warning is answered at its site, and a single site is marked only
     * where a recorded decision permits what it warns of (rests on ADR-046; read with ADR-216 sections 1, 2 and 7).
     */
    public static final String A_COMPILER_WARNING_FAILS_THE_BUILD = FILE
            + "0463-a-compiler-warning-fails-the-build-and-every-lint-is-on-but-four.md";

    /**
     * ADR-464 -- a retired key written flat, a scalar, a sequence or a mapping naming none of {@code value}, {@code
     * provenance} and {@code measurement} directly under its name, is judged as though it were its {@code value}, by
     * ADR-453 section 1's table, and named in ADR-392 section 4's line where it holds a value (amends ADR-392 section 4
     * and ADR-453 section 1).
     */
    public static final String A_RETIRED_KEY_WRITTEN_WITH_NO_VALUE_BENEATH_IT_IS_JUDGED_AS_ITS_VALUE = FILE
            + "0464-a-retired-key-written-with-no-value-beneath-it-is-judged-as-its-value.md";

    /**
     * ADR-465 -- a test of a caption that claims it opens rests the pointer on the control, through RestingPointer, and
     * does not only read the installed text; a build check holds it, with an allow list of the classes whose claim is the
     * caption's words alone (rests on ADR-462; read with ADR-458 section 2).
     */
    public static final String A_TEST_OF_A_CAPTION_RESTS_THE_POINTER_AND_DOES_NOT_ONLY_READ_ITS_TEXT = FILE
            + "0465-a-test-of-a-caption-rests-the-pointer-and-does-not-only-read-its-text.md";

    /**
     * ADR-466 -- while PendingConversions.take waits on an unanswered call, the step thread reads and dispatches,
     * topping the workers up to the width and no further, up to 512 occurrences dispatched and not taken, and not while
     * an answer that lost its connection waits to be taken (amends ADR-176 sections 2 and 3, ADR-184 section 7).
     */
    public static final String STAGE_2_KEEPS_ITS_WORKERS_FED_WHILE_IT_WAITS_ON_A_SLOW_CONVERSION = FILE
            + "0466-stage-2-keeps-its-workers-fed-while-it-waits-on-a-slow-conversion.md";

    /**
     * ADR-467 -- embedding scoring's chart {@code done}, and its {@code done} and {@code total} in the report, are the
     * letters and digits it has embedded and embeds in all, moving with each chunk of the occurrence being embedded;
     * its chart's file names them with {@code doneUnit}, the value axis says characters, and a step run again counts
     * from 0 (amends ADR-446 section 1's row of embedding scoring, ADR-459 section 2 and ADR-432 sections 2 and 4).
     */
    public static final String EMBEDDING_SCORINGS_DONE_IS_THE_CHARACTERS_IT_HAS_EMBEDDED = FILE
            + "0467-embedding-scorings-done-is-the-characters-it-has-embedded-moving-with-each-chunk.md";

    /**
     * ADR-468 -- an amendment of the architect's resting on which outcome a library or the platform produces at run
     * time, where neither its documented contract nor a test of this repository fixes it, is marked unmeasured and
     * addressed to analyst as a test to write first, the fix following what the test measures; a claim tracing this
     * repository's code through each outcome a call's contract allows stays a probe, and one that finds its sentence
     * false stops a merge by itself, while an unmeasured prediction stops it only once a test measures it true, the
     * change merging until then with the test named as owed (rests on ADR-355 section 1; read with ADR-458 section 2).
     */
    public static final String AN_AMENDMENT_PREDICTING_RUNTIME_BEHAVIOUR_IS_UNMEASURED = FILE
            + "0468-an-amendment-predicting-runtime-behaviour-is-unmeasured-until-a-test-measures-it.md";

    /**
     * ADR-469 -- one thread of the window's own takes one look a second and builds an immutable Snapshot, handed to the
     * toolkit's thread with never more than one post pending, a snapshot passed over giving its output's lines to the
     * next; a snapshot read before the operator's latest act is not drawn; the toolkit's thread only draws (amends ADR-456
     * section 2; keeps ADR-278 section 5 as one look per snapshot, ADR-362 section 8 and ADR-417 section 2).
     */
    public static final String THE_WINDOW_READS_ON_A_THREAD_OF_ITS_OWN_AND_ITS_TOOLKITS_THREAD_ONLY_DRAWS = FILE
            + "0469-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md";

    /**
     * ADR-470 -- going on once more is a second job of the one invocation; where the first job's execution did not end
     * unsuccessful and carries the once-more mark, its last reading is handed to the report as a running write, so the
     * report says running between the two jobs and only the last job's last write or runEnds ends the invocation; an
     * ended invocation is never taken up again; a second job that cannot be started ends it failed, exit code 1; and
     * everything JobSampler holds is the job's, a step the first job finished drawn by the second from the chart kept
     * under its run (settles ADR-461's open question; amends ADR-265 section 2 and the invocation-scoped wording of
     * ADR-268, ADR-269, ADR-382, ADR-418, ADR-432 and ADR-438).
     */
    public static final String AN_INVOCATION_THAT_GOES_ON_ONCE_MORE_RUNS_A_SECOND_JOB = FILE
            + "0470-an-invocation-going-on-once-more-runs-a-second-job-its-report-running-between-the-two-the-sampler-holding-each-jobs-own.md";

    /**
     * ADR-471 -- each look reads the row of every folder the list of working directories holds whose row its last
     * snapshot does not, the drawing drawing a row not yet read by its folder's name alone; a folder opened in the
     * Folders section's tree that the listing does not hold is listed by the reader and filled in place; the parent's
     * title and the light or dark choice stay read on the toolkit's thread (amends ADR-469's Known limits and section 3).
     */
    public static final String A_ROW_ADDED_AND_A_FOLDER_OPENED_ARE_READ_BY_THE_READER = FILE
            + "0471-a-row-added-and-a-folder-opened-are-read-by-the-reader-the-parents-title-and-the-theme-stay-on-the-toolkits-thread.md";

    /**
     * ADR-472 -- Cockpit.closed() is close(), Cockpit implementing AutoCloseable, and ControlPanelWindow.drawn(state)
     * returns the Cockpit drawn on no stage, the window's root being its root(), what draws one closing it (amends
     * ADR-342 section 2, ADR-344 section 1, ADR-414 section 7 and ADR-469 section 13, each with a note at its head).
     */
    public static final String THE_COCKPIT_IS_CLOSED_WITH_CLOSE_AND_THE_WINDOW_IS_DRAWN_AS_A_COCKPIT = FILE
            + "0472-the-cockpit-is-closed-with-close-and-the-window-is-drawn-as-a-cockpit.md";

    /**
     * ADR-473 -- every asking of the working directory's files again that draws the Profile window's form anew disables
     * its rows, Save and Reset from the act until a snapshot of that act is drawn; a form Cancel or a refused Save keeps
     * stays enabled and is not drawn; a form waiting holds no edit unsaved (amends ADR-389 section 4 and ADR-469 section
     * 8, each with a note at its head).
     */
    public static final String A_LOAD_DISABLES_THE_PROFILE_FORM_UNTIL_ITS_SNAPSHOT_IS_DRAWN = FILE
            + "0473-a-load-disables-the-profile-form-until-its-snapshot-is-drawn-a-form-kept-staying-enabled.md";

    /**
     * ADR-476 -- in the Preflight section a held line whose pid is that of the child the snapshot's look at the child
     * finds running draws no row, whatever its command, each line judged alone before ADR-440 section 4 compares two;
     * the look at the child is taken before the holder lines, so neither the child's start nor its end draws it KO; a
     * line of the pid of a child seen ended, and a line of another control panel's child, are another invocation's and
     * KO (amends ADR-440 sections 1 and 4 and ADR-469 section 4; keeps ADR-440 sections 2 and 3, ADR-306 section 1 and
     * ADR-278 section 4 as ADR-285 section 5 amends it).
     */
    public static final String THE_WINDOWS_OWN_CHILD_DRAWS_NO_HOLDER_ROW_IN_THE_PREFLIGHT_SECTION = FILE
            + "0476-the-windows-own-child-holding-the-folders-draws-no-holder-row-in-the-preflight-section.md";

    /**
     * ADR-477 -- a step ADR-446 section 1 names no main counter, the census excepted, today the seed-corpus comparison
     * alone, draws no chart and no words, held as text in ProgressCharts and to JobSampler's table by a test; its leg's
     * other charts fill the grid in step order and no slot stands in its place; the jar still writes its chart file, which
     * the window draws nothing of; no count reported stays for every step that draws a chart (amends ADR-432 sections 2,
     * 5 and 10 and ADR-438 sections 2 and 4; keeps ADR-446, ADR-450 and ADR-455).
     */
    public static final String A_STEP_THAT_COUNTS_NOTHING_BY_DESIGN_DRAWS_NO_CHART = FILE
            + "0477-a-step-that-counts-nothing-by-design-draws-no-chart-and-its-legs-other-charts-close-up.md";

    /**
     * ADR-478 -- ChunkEmbedder.embed returns the tokens the runtime reported for a chunk, its prompt_eval_count, a split
     * chunk's pieces summed; embedding scoring's chart done is their sum in the invocation, held from the first token
     * reported, its file's doneUnit tokens and its axis Done (tokens); the report's done and total stay the characters
     * while the step runs and are its tokens once it has finished, progress naming them with doneUnit; a frozen chart in
     * tokens and report.html's progress cell give the total; a runtime reporting none leaves the chart with no point and
     * the report in characters (amends ADR-467 sections 3, 4, 6 and 7, ADR-432 sections 2 and 6 and ADR-362 sections 3
     * and 5).
     */
    public static final String EMBEDDING_SCORINGS_CHART_COUNTS_THE_TOKENS_THE_RUNTIME_REPORTED = FILE
            + "0478-embedding-scorings-chart-counts-the-tokens-the-runtime-reported-and-their-total-is-shown-once-the-step-finishes.md";

    /**
     * ADR-479 -- where generation's first walk leaves a cluster turned down on a first fault, with nothing unsendable
     * and no question longer than the room standing, the step walks once more in the same execution over those clusters
     * alone, so a second turn-down is a repeated fault and the step records completion; the closing line says why each
     * group is left unwritten, in words, and whether the deliverable is finished; publish's refusals say a deliverable is
     * not finished where it is not; the window lists a deliverable only where its copy's runs reading says generation's
     * work under its run is finished (amends ADR-319 sections 2, 3 and 5.4, ADR-111, ADR-109, ADR-393 section 7, ADR-333
     * section 6 and ADR-439 sections 2, 6 and 7).
     */
    public static final String A_CLUSTER_TURNED_DOWN_ONCE_IS_ASKED_ONCE_MORE_IN_THE_SAME_INVOCATION = FILE
            + "0479-a-cluster-turned-down-once-is-asked-once-more-in-the-same-invocation-and-the-window-offers-only-what-publish-delivers.md";

    /**
     * ADR-480 -- a tree an earlier publish made is taken only where its root page holds, character for character, the
     * title the publish gives its tree, stands directly under the parent and its heading names the rendering's
     * language; the operator asks by retitling it so, with no option and no question of the window's; one so titled of
     * the other language, under another parent or of no language stops the publish before any write; every other is
     * left, its heading unread, said in a line, and a new tree made beside it; a taken tree is named before the first
     * page and in the closing line; the trash step keeps to the tree being published (amends ADR-328 section 6, ADR-378
     * sections 5 and 7, ADR-398 section 5 and ADR-320 section 4; keeps ADR-398 section 6).
     */
    public static final String A_PUBLISH_TAKES_AN_EARLIER_TREE_ONLY_WHERE_ITS_ROOT_PAGE_IS_TITLED_AS_THE_TREE = FILE
            + "0480-a-publish-takes-an-earlier-tree-only-where-its-root-page-is-titled-as-the-tree-and-leaves-any-other-as-it-stands.md";

    /**
     * ADR-481 -- generation's main counter is Stage 6b (generation, clusters), the clusters its first walk goes through,
     * the survivors copied another of its counters; ADR-479's second walk counts on Stage 6b (generation, clusters asked
     * once more), leaving done and the bar at the first walk's count; a step's done and total in the report are its main
     * counter's alone, none being given before it has counted, so no running step shows a share beside no count yet;
     * every other step's main counter checked and kept; no run id moves (amends ADR-446 section 1, ADR-459 sections 2
     * and 4, ADR-450 section 1, ADR-479 section 2, ADR-192 section 4 and ADR-477 section 4).
     */
    public static final String GENERATIONS_CHART_AND_BAR_COUNT_THE_CLUSTERS_IT_GOES_THROUGH = FILE
            + "0481-generations-chart-and-bar-count-the-clusters-it-goes-through-and-no-bar-shows-a-share-before-its-main-counter-counts.md";

    /**
     * ADR-482 -- a chart's seconds are counted to the millisecond, so that a step run within one second draws a line
     * (amends ADR-450 section 4).
     */
    public static final String A_CHARTS_SECONDS_ARE_COUNTED_TO_THE_MILLISECOND_SO_THAT_A_STEP_RUN_WITHIN_ONE_SECOND_DRAWS_A_LINE = FILE
            + "0482-a-charts-seconds-are-counted-to-the-millisecond-so-that-a-step-run-within-one-second-draws-a-line.md";

    /**
     * ADR-483 -- the cockpit's header spans the window above the sidebar and the main column, one row of five columns,
     * the corpus root, the working directory, the invocation and the database's size; Preflight's rows of the folders and
     * their holders; the services with Preflight's image and card rows; the models; and the theme switch; as high as its
     * tallest column, cutting only the paths, a holder's words and a warning where the window is too narrow, nothing at
     * the opening size; and the sidebar holds no Preflight section, eleven in all (amends ADR-432 §1 and §8, ADR-440 §1
     * and §2, ADR-445 §5, ADR-430 §2, ADR-442 §1 and ADR-344 §1).
     */
    public static final String THE_HEADER_SPANS_THE_WINDOW_AND_HOLDS_PREFLIGHT_AND_THE_SIDEBAR_HOLDS_NO_PREFLIGHT_SECTION = FILE
            + "0483-the-cockpits-header-spans-the-window-above-the-sidebar-and-holds-preflights-rows-and-the-sidebar-none.md";

    /**
     * ADR-484 -- vespera publish --deliverable names a deliverable folder, by its path or by its generation run's id
     * looked for in the working directory's deliverable folder and then at the deliverable root named, and delivers
     * its rendering as it stands, for the generation run its marker names, whether or not a kept report names it; the
     * rendering's own files decide, the ledger not asked whether to deliver, so a deliverable whose generation step is
     * not recorded finished is sent with one line saying so; refused beside --invocation, and where the folder is not
     * there, holds no marker naming its run or holds no rendering of a destination; the window is unchanged (amends
     * ADR-393 section 7, ADR-439 sections 1 and 5 and its refused --run, ADR-479 sections 5 and 7 and its refused
     * publish whatever generation's completion, and ADR-333 section 6).
     */
    public static final String A_PUBLISH_MAY_NAME_A_DELIVERABLE_FOLDER = FILE
            + "0484-a-publish-may-name-a-deliverable-folder-and-sends-its-rendering-as-it-stands-judged-by-its-own-files.md";

    /**
     * ADR-485: a language's tree whose root page was retitled on the site is freed, its pages retitled, and left beside
     * a new tree; a title changed in the profile still retitles it in place.
     */
    public static final String A_LANGUAGE_TREE_RETITLED_ON_THE_SITE_IS_LEFT_BESIDE_A_NEW_TREE = FILE
            + "0485-a-language-tree-retitled-on-the-site-is-left-beside-a-new-tree-and-a-profile-title-change-still-retitles-it-in-place.md";

    /**
     * ADR-486 -- Earlier deliverables also lists, after the rows read from the kept copies and in the order of their
     * paths, each folder under the working directory's deliverable folder, and the deliverable root in use, whose
     * marker can be read and names a generation run no kept run's copy reached, holding a destination's list: no
     * invocation, no date, never the latest, its writing unknown to the window; a run a kept copy says is not finished
     * still has no row; chosen, it offers its own boxes and Publish starts publish --deliverable with the folder,
     * absolute, after the confirmation naming it (amends ADR-439 sections 6 and 7, ADR-479 section 6, ADR-484 section
     * 7, and ADR-345 section 4).
     */
    public static final String EARLIER_DELIVERABLES_LISTS_A_DELIVERABLE_FOLDER_NO_KEPT_REPORT_NAMES = FILE
            + "0486-earlier-deliverables-lists-a-deliverable-folder-no-kept-report-names-and-publish-names-it-by-its-folder.md";

    /**
     * ADR-487 -- Publish checks the profile's Confluence values before the API token, by a copy of ConfluenceSite's rule
     * the window holds: a missing confluenceEmail is asked beside the token in one dialog and saved in the profile before
     * the publish starts; a missing site, space or parent, or a parent named twice, disables and unticks Confluence's
     * box, a line beside it naming the keys, and so does a choice of another working directory until its first
     * snapshot is drawn; the website and the retrieval records unaffected; no run id moves (amends ADR-359 section 3,
     * ADR-345 section 4, ADR-439 section 7 and ADR-469 section 8).
     */
    public static final String PUBLISH_CHECKS_THE_CONFLUENCE_VALUES_BEFORE_THE_TOKEN = FILE
            + "0487-publish-checks-the-confluence-values-before-the-token-asks-a-missing-email-with-it-and-disables-the-box-for-the-rest.md";

    /**
     * ADR-488: the unit run's fork has a 2 GB heap on every machine, and Spring's test support caches at most eight
     * contexts, which the run measured as passing in 1 GB.
     */
    public static final String THE_UNIT_RUNS_HEAP_IS_STATED_AND_ITS_CONTEXT_CACHE_BOUNDED = FILE
            + "0488-the-unit-runs-heap-is-two-gigabytes-and-its-test-context-cache-holds-eight.md";

    /**
     * ADR-489 -- a class measuring how the operator's own Confluence site answers is a third kind of test, neither a
     * unit test nor an integration test: named with neither a Test nor an IT suffix and matching none of the names
     * surefire or failsafe take by default (Test*, *Test, *Tests, *TestCase, IT*, *IT, *ITCase), tagged confluence, run
     * by neither the unit run nor verify but only where named by -Dtest, not counted among ADR-368's integration tests
     * nor toward its reference, asserting nothing of the site's answers but that its pages are moved to the trash
     * (amends ADR-368 section 3).
     */
    public static final String A_CLASS_MEASURING_THE_OPERATORS_SITE_IS_A_THIRD_KIND_OF_TEST = FILE
            + "0489-a-class-measuring-the-operators-confluence-site-is-a-third-kind-of-test-run-only-where-it-is-named.md";

    private Adr() {
    }
}
