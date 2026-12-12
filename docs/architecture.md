# Vespera — Architecture & Tech Stack

**Project:** Document Curation Pipeline → Knowledge Base
**Source:** compiled 2026-08-21 from the ADRs and `CONTEXT.md`. Demoted from a hand-off note to this repo's standing architecture document on 2026-08-22, when the lost ADR text was reconstituted from the condensed ledger into [`docs/adr/`](./adr/README.md).
**Reading order:** §1 and §2 describe the system and are the fuller record — most ADR files carry only a one-line summary and point back here. The condensed ledger now lives in [`docs/decision-ledger.md`](./decision-ledger.md), kept as the provenance witness for those files rather than as the place to read a decision.
**Status:** the cascade is built end to end — stages 0 to 4 judge, stage 5 measures without judging, stage 6a names and orders what stage 5 grouped, and 6b writes the deliverable the run ends at. `AGENTS.md` is where that state is kept current; this document describes the system as decided, not as built. Open questions are not tracked here — they live on the issue tracker, and `AGENTS.md` says which of them is takeable. The control panel, code sets and per-cluster deliverable slice's map, #551, closed on 2026-10-21 once its builds landed; the stage 6a/6b slice's closed on 2026-09-20.

---

## 1. Architecture

### 1.1 What it does

Vespera curates an unknown, multi-format local document archive (hundreds of GB of `.txt`, `.docx`, `.pdf`, images) into a publication-ready knowledge base. It **measures the corpus before judging it** (ADR-006), removes what is mechanically broken, redundant, or topically irrelevant (ADR-007/ADR-004), and synthesises connective material over what survives (ADR-021). The engine is **domain-agnostic**: it carries no built-in knowledge of the corpus's subject matter, and the operator supplies domain knowledge only through a seed folder of known-relevant documents (ADR-003, ADR-004), against which relevance is scored and from whose passages the topics at the top of the arrangement are inferred (ADR-396).

### 1.2 The cascade (ADR-017)

Eight stages, each defined by the verdicts it writes. Stages never call each other — every stage reads and writes only through the ledger (ADR-036, ADR-042):

| #  | Stage                        | Writes                                    | Notes                                                                                                 |
|----|------------------------------|-------------------------------------------|-------------------------------------------------------------------------------------------------------|
| 0  | Census                       | *(no verdicts)*                           | Filesystem walk → file occurrence rows. Pure measurement (ADR-006). The walk of the corpus root then reads each code set folder outside it that the profile's `codeSetFolders` names, under the same walk id, the folders recorded with the walk and an occurrence below one spelt by that folder's real path, absolute (ADR-334). A folder below the corpus root that the profile's `foldersNotWalked` names is counted as an entry and never entered, so nothing below it is recorded; the list is recorded with the walk, each such folder met is a row of its own, and the reconciliation of every entry counts those rows beside the occurrences and the anomalies (ADR-340). |
| 1  | Byte-level reduction         | `broken`, `duplicate-of`, `superseded-by`, `out-of-scope`, `code` | Cheapest discriminating filter, runs first. Keeps code apart under `code`, by a name ending the profile's `codeNameEndings` lists or a documentation generator's mark, and gathers it into code sets with their build files, generated trees and configuration files (ADR-277, ADR-284, ADR-287), a code set folder outside the corpus root anchoring a set as the first folder under the corpus root does, its files read at their absolute paths (ADR-334). Leaves spreadsheets (ADR-146), BMP images (ADR-167) and videos (ADR-168) out of scope, and compiled code, fonts, certificates and detached signatures, databases and emails (ADR-252), files of no known kind and text files whose names end with an ending the profile's `outOfScopeNameEndings` lists (ADR-256), and logs, of text or of no known kind that reads as text (ADR-171, ADR-287), and, once the profile's `configurationSettingShareFloor` is set, configuration files outside every code set, those inside one being kept with it as code (ADR-287), and text too large to send whole that is not converted in parts: HTML, CSV, AsciiDoc and UTF-16 or UTF-32 text over Docling's 16,000,000-byte ceiling, and any text over 64,000,000 bytes (ADR-171, ADR-178). |
| 2  | Extraction                   | `extraction-failed`, `degenerate-output`  | Docling, out-of-process, cached; silent about text fidelity, never about failure (ADR-010, ADR-070). A converted occurrence with no recognisable text is `degenerate-output` on a three-tier floor, whatever its detected format: no letter or digit outside page headers and footers, then a mean confidence score below `degenerateOutputConfidenceFloor`, then fewer words than `degenerateOutputWordFloor`, the last two shipped unset (ADR-232, ADR-078, ADR-282). |
| 3  | Content census               | *(no verdicts)*                           | The corpus-wide pass over what stage 2 stored — document frequency for boilerplate (ADR-038), report distributions, among them the survivors' word counts by detected format the word floor is read off (ADR-282). Per-document metrics and shingles are written in stage 2's own pass, under stage 2's run (ADR-019, ADR-073). |
| 4  | Content redundancy (lexical) | `redundant-with`                          | MinHash + LSH banding over shingles (ADR-018), boilerplate-stripped (ADR-038).                        |
| 5  | Relevance (embeddings)       | `below-threshold`                         | Scoring against the seed set (ADR-020). Topics found across the seed set's passages, a topic holding under the breadth floor's share of them dropped, and each scored document placed under its winning topic, apart from its score, with a see-also link from each other topic it fits (ADR-396, ADR-399, ADR-400, ADR-401); where the profile's `topics` lists them, each listed topic is a name embedded alone and a document is placed by its name, under the one its passages are nearest to on average, no topic dropped and the seeds scoring relevance alone (ADR-435). Clustering within each topic, a topic of 300 survivors or more first divided into subtopics and its clusters found within each (ADR-027, ADR-045, ADR-406); `cluster-sizes.html` has a row a topic and a row a subtopic, each with its share of the documents grouped, and no threshold on it (ADR-416). Every copy of a content held in several languages is kept and scored as any other survivor, nothing being removed for its language; `foldersNotWalked` leaves one language's tree out where the operator names it (ADR-392). |
| 6a | Arrangement                  | *(no verdicts)*                           | Topics at the top level, ordered by the documents placed under them, each topic and subtopic named first by a naming model of its own, then the clusters within each topic or subtopic (ADR-022, ADR-396, ADR-407, ADR-409); a listed topic, its documents placed by its name, is in the list's order under its name as listed, never named by a model, and stands with no document placed under it (ADR-435), each cluster given a row of its own carrying a derived label, a count and a place in the order (ADR-105, ADR-106, ADR-112). Writes `topics.html`, what feeds each topic, the topics no document is placed under and the seeds feeding none (ADR-416), then `arrangement.html`, the human gate before 6b, which shows topic › subtopic › clusters, the topics, subtopics and names read-only (ADR-107, ADR-409). |
| 6b | Generation                   | *(no verdicts; a fault, not a verdict)*   | One exemplar-first call per cluster, every answer verified before it is believed and a turned-down one recorded as a cluster fault (ADR-108, ADR-111); a cluster turned down for the first time is asked once more by the same invocation, by a second walk over such clusters alone, where nothing unsendable and no question longer than the room stands, and turned down twice in a row it stands without writing and lets the step finish (ADR-319, ADR-479). Citations are exemplar ordinals checked for being in range (ADR-109). Then one call per topic over its written clusters' synthesis docs, its overview, every sentence citing a cluster by its number in the topic, asked once more where its citations fail and replaced by a sentence and a fault where it is turned down again (ADR-402). Writes the deliverable: a tree of HTML pages, one per run id, in which each topic's folder holds its page, its overview above its table of clusters, or of subtopics where it is crowded, then its see-also list, a crowded topic's subtopics each a folder and a page beneath it holding its clusters' folders (ADR-415), and each cluster's folder holds its page and a verified copy of each of its survivors under the original's own file name, its occurrence id added before the extension only on a collision, the page one file written an entry at a time and moved into place, its pictures and any PNG or JPEG image inlined as base64, split at entries' ends into `index.html` and `index-2.html` on where the profile's `clusterPageByteCeiling` is set and the page written whole is larger, and in which `code/` holds each code set copied whole in its own layout, each file checked against the size and last-modified time the walk recorded and listed in `code.csv`, drawn by `deliverable` at its deliverable root and drawn again by every invocation that reaches it, which writes `cluster-page-sizes.html` beside the reports, numbers only (ADR-103, ADR-112, ADR-274, ADR-276, ADR-280, ADR-286, ADR-296, ADR-303). |

Ordering principle: the cheapest filter runs first, so every occurrence removed early is extraction or embedding never paid for (ADR-017).

**The cascade.** Every stage reads and writes only through the ledger; none of them calls another. The chain ends at 6b: what it produces is the deliverable — a tree of HTML pages with a verified copy of every survivor it lists, in that survivor's cluster folder, one tree per run id, in the working directory or at the deliverable root `vespera.deliverable-root` names, which lies outside the corpus root and the seed folder (ADR-103, ADR-274, ADR-276, ADR-280) — and nothing in this project carries it to a destination of any kind (ADR-101).

```mermaid
flowchart TD
    S0["<b>0 · Census</b><br/>filesystem walk<br/><i>writes no verdicts</i>"]
    S1["<b>1 · Byte-level reduction</b><br/>broken · duplicate-of · superseded-by · out-of-scope"]
    S2["<b>2 · Extraction</b><br/>extraction-failed · degenerate-output"]
    S3["<b>3 · Content census</b><br/>corpus-wide pass over stage 2's columns<br/><i>writes no verdicts</i>"]
    S4["<b>4 · Content redundancy</b><br/>redundant-with"]
    S5["<b>5 · Relevance</b><br/>below-threshold"]
    S6A["<b>6a · Arrangement</b><br/>topic names · cluster rows: label · count · order<br/><i>writes no verdicts</i>"]
    S6B["<b>6b · Generation</b><br/>a cited synthesis doc per cluster · a cited overview per topic<br/><i>a turned-down answer faults its cluster or topic</i>"]
    LEDGER[("<b>Ledger</b><br/>occurrences · verdicts · runs")]
    ART["The generated documents<br/><i>the run ends here</i>"]

    S0 --> S1 --> S2 --> S3 --> S4 --> S5 --> S6A --> S6B --> ART

    S0 <-.-> LEDGER
    S1 <-.-> LEDGER
    S2 <-.-> LEDGER
    S3 <-.-> LEDGER
    S4 <-.-> LEDGER
    S5 <-.-> LEDGER
    S6A <-.-> LEDGER
    S6B <-.-> LEDGER

    classDef measure fill:#eef4ff,stroke:#4a6fa5,color:#12243d
    classDef judge fill:#fff4e6,stroke:#b5762a,color:#3d2a12
    classDef out fill:#eafaf1,stroke:#2f8f5b,color:#0f2e1e
    classDef store fill:#f3eaff,stroke:#7a4fb5,color:#241238
    class S0,S3 measure
    class S1,S2,S4,S5 judge
    class S6A,S6B,ART out
    class LEDGER store
```


### 1.3 Core architectural model

- **Verdict-ledger, not a moving pipeline** (ADR-014). Documents never move between stages. One table is populated once by census; every stage *appends* verdict rows. "Survivors" is a query (`survivors(runId)`, ADR-042) over occurrences carrying no blocking verdict under that run or any run upstream of it (ADR-156) — not a physical location. Retuning a threshold mints a new run of that stage beside the old one (ADR-117, ADR-154) and deletes nothing: the old run's verdicts stay recorded and remove nothing from a run that does not name it upstream, so putting the old value back continues that run at no cost (ADR-156). Retuning leaves extraction untouched, and "why wasn't this kept" is a single query.
- **Identity is two-layered** (ADR-015, ADR-048): a **file occurrence** (surrogate key, path/size/mtime, hash nullable) is a filesystem observation; **content identity** is a discovered relation between occurrences, never a collapse of them.
- **Two independent lifetimes** (ADR-048): a **walk** (owns occurrence rows, carries corpus root + completion status) is walk-scoped because occurrences are filesystem observations; a **run** (owns verdict rows, one execution of one stage under one configuration) is run-scoped because verdicts are derived under a configuration. `run_id = hash(stage's implementation version, config consumed, walk id, upstream run ids)` — chained, so an upstream implementation change forces downstream re-runs even with identical config.
- **The pipeline never blocks** (ADR-047). It terminates when a required input (a gate) is missing, and resumes from the ledger on re-invocation. A gate is an *input the pipeline requires*, not a pause it takes (ADR-031). Iteration happens *between* runs, not inside them. Human-attended work is the *campaign* (a corpus's first several runs, with a human editing the profile in between); every individual run is unattended.
- **Every stage writes a row per occurrence, including a pass** (ADR-049) — a non-blocking `passed` verdict — so the resume predicate ("occurrences lacking a verdict for stage S in run R") can distinguish "examined, fine" from "not yet examined." Verdicts use a surrogate primary key so multiple verdicts can accumulate per occurrence/stage/run.
- **Observe before enforce.** No threshold is applied before it is measured (ADR-006). Thresholds ship `null` until a census/measurement pass informs them, and are then set by human calibration against a sampled, information-selected set (ADR-028) or explicitly marked `auto`-derived (ADR-047) if unattended.
- **The profile** (ADR-043) is the per-corpus record of every judgement the engine cannot make itself. Authored as a file (mutable, per-corpus); every run snapshots what it actually consumed into the ledger with provenance (human-calibrated / carried-over / auto-derived). File is input, ledger is history — history never overrides input. The file is written by census as a draft and by humans thereafter; nothing downstream of census writes it.
- **Relevance is one-class, exemplar-based** (ADR-004, ADR-007, ADR-020). No supplied negatives (they'd be "easy negatives" far from the boundary); hard negatives are mined from the corpus after scoring. Score = max over seed documents of (mean of the top chunk similarities against that seed, the top three as shipped, a preset since ADR-330), storing the winning seed. Needs no vector database at scoring time — a few dozen seeds fit in memory while corpus chunks stream past.
- **The seed set does double duty** (ADR-004, ADR-020, ADR-396): it defines relevance, every survivor scored against each seed, and its passages are what the topics at the top level of the arrangement are inferred from. It names no topic itself: one seed may feed several topics, several seeds one, and a seed may feed none. A poorly chosen seed set produces a poorly shaped arrangement, not merely a poorly tuned filter — visible in `topics.html`, which lists what feeds each topic, the topics no document is placed under and the seeds feeding none, and in `cluster-sizes.html` (ADR-416).
- **The arrangement's top level is topics, not seeds** (ADR-396; map #822). Seeds score and topics place: a survivor's relevance is still the maximum over seeds, its winning seed the score's provenance (ADR-020), and where it is arranged is a step of its own. The topics are modularity communities over a ten-neighbour graph of the seed passages, visited in the order of each seed's path and then of each chunk's index, so the same seed set, models and configuration give the same topics every run; a topic holding under half of one percent of the seed passages is dropped, and a seed whose passages all fall in dropped topics feeds none and is listed (ADR-399, ADR-401). A topic is keyed by its first passage, the seed's path and the chunk's index, never by its name. Each scored document's winning topic is the one whose centroid its chunks are nearest on average, and every other topic at least 15% of its chunks are nearest carries a see-also link to it; it is copied once, under its winning topic (ADR-400, ADR-280). Every survivor is placed (ADR-105), and a topic no survivor is placed under has no folder and is listed in `topics.html` (ADR-416). The neighbours, the resolution, the breadth floor and the see-also share are presets, with no profile key (ADR-330).
- **Clustering runs within each topic**, never corpus-wide (ADR-027, ADR-045, ADR-396). A topic of 300 survivors or more whose survivors form two communities or more is divided into subtopics, those communities, and its clusters are found within each subtopic, so the tree is at most topic, subtopic, cluster (ADR-406). No alarm is set on how much one topic holds: ADR-085 measured that a dominant one costs minutes and no wall, and `cluster-sizes.html` shows each topic's and subtopic's share of the documents grouped, with no threshold (ADR-416).
- **Topics and subtopics are named before the 6a gate** (ADR-396, ADR-407, ADR-408). At the head of the arrangement step a naming model of its own (`vespera.naming.model`, `qwen3:8b` as shipped), which `modelsRunOn` covers, names each topic and subtopic from its strongest passages in the deliverable language, sent temperature 0 and a seed; a name turned down falls back to the Docling title, then the filename stem, of the topic's strongest contributing seed, or of the subtopic's strongest survivor, then to its place. A name is stored under the arrangement run and never asked for again under it (ADR-409), and the gate shows topic › subtopic › clusters, every name read-only, a fallback saying why the model's name was not used. The operator approves the arrangement of the clusters; the topics are neither approved nor edited. The top level is ordered by the documents placed under each topic, most first, ties broken on its key, never on its name (ADR-396 §4).
- **The ledger keeps the topics in tables keyed by a topic's first passage** (ADR-409): the topics that stand, their passages, the seeds feeding none, and each scored document's winning topic and the topics it fits, under the embedding-scoring run; each survivor's subtopic and cluster within its topic, under the same run; the topics' and subtopics' names and the arranged clusters, under the arrangement run; and each topic's overview, the numbers it was written over, or its fault, under the generation run. 5f, 6a and 6b each go through one topic at a time (ADR-409 §13).
- **Synthesis, not summarisation** (ADR-021). Stage 5 leaves a heap of survivors; stage 6 makes it organic. 6a names each cluster after its own highest-scoring document and puts the arrangement in an order, judging nothing and removing nothing; 6b writes a synthesis doc per cluster, gated on a human reading 6a first, and then an overview per topic over its written clusters' synthesis docs, every sentence citing a cluster by its number in the topic (ADR-402). That is synthesis over synthesis, accepted for a topic alone: nothing of the kind sits above the topics (ADR-113, ADR-396 §7).
- **Each rendering draws at most three levels** (ADR-415). In the HTML tree a topic's folder is its order and its recorded name as a slug, and holds the topic's page: its name, its overview, each citation linking to its cluster's first page, or the sentence ADR-402 gives where none was written, its table of clusters, or of subtopics where it is crowded, and its see-also list, each line linking to the first page of the cluster the document lies in, the document not copied again. A crowded topic's subtopic is a folder and a page beneath it, holding its clusters' folders. A cluster's number is its place in its topic's one sequence, in its folder's name, on the pages and in the overview's citations alike. The Confluence rendering's pages follow the tree, keyed and titled by their place, `P`, `P.S`, `P.C` or `P.S.C`, a page being its place, and the website rendering follows the tree's shape, its search holding each cluster's topic and subtopic. `documents.csv` names `topic`, `subtopic` and their orders.
- **The run ends at 6b** (ADR-101, amending ADR-025). The pipeline runs fully unattended and stops at the generated documents, which are the deliverable. The documents themselves are written and are the terminus. Beside the HTML tree 6b draws every plugin's rendering the profile's `outputs` names, the Confluence rendering in storage format under `confluence/` (ADR-301, ADR-312), the website rendering under `website/` (ADR-333 §3) and the retrieval records with their vectors in `retrieval/records.jsonl` (ADR-434 §8); `outputs`, unset, names the tree, Confluence and the website, and where it does not name `tree` no page, copy or `documents.csv` is drawn (ADR-434 §2, §9); no stage sends any anywhere, and the one act that does is `vespera publish`, which sends the Confluence rendering alone to the operator's own Confluence Cloud site, and copies the website rendering into `<working directory>/website/`, each on the operator's asking (ADR-308, ADR-333 §6, §7), the last `vespera run`'s or an earlier one's it names by `--invocation` (ADR-439), or the one in a deliverable folder it names by `--deliverable`, as that folder stands (ADR-484). Where 6b's tree lands was settled by ADR-103 — the working directory, one tree per run id — and what becomes of the surviving originals, which ADR-023 used to answer for a Confluence space, by ADR-104; ADR-274 makes the tree HTML and has it hold a copy of each survivor it lists, checked against the key stage 2 recorded, so that every link lands inside the tree and the archive is only ever read. Once the tree is drawn, 6b writes its tree ledger at its top, `vespera-run.db`: one SQLite file in the rollback journal holding the ledger's rows of the walk and of the generation run and every run upstream of it, verdicts included, and the rows its topics, clusters and writing were drawn from, read as rows through the application's connection and written again whole at each drawing of the same run's tree (ADR-429). It is a record and not a store: the working directory's database stays the one store, nothing reads the file back, and no publish carries it.
- **Generated content is verified two ways** (ADR-026): mechanical citation checking (every cited occurrence id must exist, survive, and be reachable in the tree) plus human review at the consolidation gate. Model-checking model output was explicitly rejected.

**Identity and the ledger.** Two independent lifetimes: a walk owns occurrence rows because they are filesystem observations, a run owns verdict rows because they are derived under a configuration. Content identity is a discovered relation over occurrences, never a collapse of them.

```mermaid
classDiagram
    class Walk {
        +id
        +corpusRoot
        +finished
    }
    class FileOccurrence {
        +id : surrogate key
        +path
        +size
        +mtime
        +hash : nullable
    }
    class ContentIdentity {
        +hash
        +representativeOccurrence
    }
    class Run {
        +id
        +stage
    }
    class Verdict {
        +id : surrogate key
        +occurrenceId
        +stage
        +kind : from a fixed closed vocabulary
        +blocking
        +reason
    }
    class Profile {
        +thresholds : unset until measured
        +provenance : human / carried-over / auto-derived
    }
    class CapabilityCache {
        +extraction : keyed by extractor identity
        +chunks : keyed by content hash, chunker, tokenizer
        +vectors : keyed by chunk hash, model identity
    }

    Walk "1" --> "*" FileOccurrence : owns
    Run "1" --> "*" Verdict : owns
    FileOccurrence "1" --> "*" Verdict : judged by
    FileOccurrence "*" --> "0..1" ContentIdentity : discovered to share
    Run "*" --> "1" Walk : reads occurrences from
    Run "*" --> "1" Profile : snapshots what it consumed
    FileOccurrence "1" --> "*" CapabilityCache : keyed by occurrence or content hash

    note for Walk "One observation of a filesystem. Owns occurrence rows because they are filesystem observations."
    note for Run "id = hash(implementation version, config consumed, walk id, upstream run ids), chained to upstream runs."
    note for ContentIdentity "A relation discovered over occurrences, never a collapse of them."
```

**The pipeline never blocks.** A gate is a required input, not a pause: the run ends there having recorded everything it learned, and iteration happens between runs rather than inside them.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Invoked : one call of the command
    Invoked --> StageRunning : resume predicate finds unjudged occurrences
    StageRunning --> StageRunning : next stage, new run id
    StageRunning --> Terminated : a required input is missing
    StageRunning --> ArtifactReady : 6b complete
    Terminated --> [*]
    ArtifactReady --> [*]
    note right of Terminated
        Nothing is lost: verdicts written
        so far stay in the ledger.
        A person supplies the value,
        then re-invokes.
    end note
    note right of ArtifactReady
        The run ends here: what
        the operator does with the
        documents is their own.
    end note
```


### 1.4 Module boundaries (ADR-040, ADR-041, ADR-042)

Modules are **capability-shaped, not stage-shaped** — stage assignment has already moved twice in this design (shingling, clustering) while the underlying capability didn't, so encoding stages in package structure was rejected.

**Where the packages lie** (ADR-367). The twelve modules are packages one level below two folders of `io.algernon.vespera`: `engine` holds the nine of the cascade (`ledger`, `corpus`, `extraction`, `similarity`, `embedding`, `synthesis`, `deliverable`, `profile`, `pipeline`) and `publish` the three plugins' (`confluence`, `website`, `retrieval`; ADR-434 §8). Beside them lie `ui`, the control panel, no module, and, in the root package, `VesperaApplication` and `EntryPoint`. A module is named by its short name, set by `@ApplicationModule(id = ...)`, because Spring Modulith, run with its `explicitly-annotated` detection strategy in the tests, finds a module as a package carrying the annotation, and the build's `implementation-versions.properties` writes one line for each, keyed by that name. `publish` names `engine`, whose `deliverable` is the seam a plugin implements; `engine` names `publish` only in `pipeline`.

| Module | Owns |
|---|---|
| `ledger` | Occurrence identity, verdict vocabulary + rows, run identity, the `survivors(runId)` query |
| `corpus` | Walking, byte-level facts |
| `extraction` | Docling client, extraction cache, derived metrics, chunking (chunker gets tokenizer identity from `pipeline`) |
| `similarity` | Shingles, MinHash/LSH — shingles are computed during stage 2's pass, but the code and the table are `similarity`'s and the call is composed in `pipeline` (ADR-073), since a capability module may not depend on another except where a decision records it |
| `embedding` | SQLite vector cache, scoring, the topics and each document's place, clustering within a topic and its subtopics |
| `synthesis` | Arrangement (6a) and the topics' and subtopics' names, generation (6b) and the topics' overviews |
| `deliverable` | The tree 6b writes: its pages, its manifest and its copies (ADR-274, ADR-280), the report of its pages' sizes (ADR-303), and the plugin seam, `Plugin`, `Drawing` and `Entries`, through which it calls every plugin it is handed at each place it writes the tree, stopping one whose drawing fails alone and writing each plugin's `drawing.txt` (ADR-333 §1, §2, §11); it names no plugin, and no stage's version names it |
| `confluence` | The Confluence plugin, `ConfluencePlugin`: the drawing of the Confluence rendering with its page list (ADR-301, ADR-316), moved from `deliverable` (ADR-333 §1), and the publish, which reads the page list and sends the rendering to the operator's Cloud site (ADR-308); the one module that opens a connection to Confluence; it names `deliverable`, whose seam it implements, and `synthesis`; no stage's version names it |
| `website` | The website plugin, `WebsitePlugin`: the drawing of the website rendering under `website/`, its pages, `documents.csv`, `search-index.js`, the script and theme shipped in the module and `files.json` (ADR-333 §3, §9, §10), and the publish to the website, which refreshes `<working directory>/website/` by digest through `vespera-website.json` and removes only what its own publishes wrote (ADR-333 §7, ADR-339 §3); it sends nothing off the machine; it names `deliverable`, whose seam it implements, and `synthesis`; no stage's version names it |
| `retrieval` | The retrieval plugin, `RetrievalPlugin`: draws the retrieval records a drawing hands it, each cluster's synthesis doc, each topic's overview and each member's passages, with their vectors under the scoring run's embedder identity, into `retrieval/records.jsonl`, one JSON line a record, for a store of the operator's to import; it draws from no tree and its publish sends nothing (ADR-434 §8); it names `deliverable`, whose seam it implements, and `synthesis`; no stage's version names it |
| `profile` | Thresholds, provenance, gate inputs |
| `pipeline` | Batch job definitions; the only module that knows the phrase "stage 4" |

**Rule:** a capability module may depend on `ledger` and nothing else horizontal, with three recorded exceptions — `extraction` names `corpus`'s two detection enumerations, because Docling's pipeline choice is derived from them (ADR-100), what a seed the floor stopped is sent as and which detected formats list their pictures are decided there by the same two (ADR-226), and stage 3's word counts are split by the first (ADR-282); `deliverable` names `synthesis`, whose records it renders (ADR-274 §4); and `confluence`, `website` and `retrieval`, each a plugin's module, name `deliverable`, whose seam they implement, and `synthesis`, whose records the seam hands them (ADR-333 §1, ADR-434 §8); `pipeline` depends on all of them (it's the composition root). Enforced by a Spring Modulith `ApplicationModules.verify()` boundary test — with a known, recorded gap: the test checks Java type references via ArchUnit on bytecode, so a raw SQL string crossing a table-ownership boundary is invisible to it. Table ownership (`ledger` owns identity/verdicts; every other capability owns its own tables keyed by `occurrence_id`) is held by a second test since ADR-209: `schema.sql` names the module that owns each table in a line above it, and `EachTableIsNamedOnlyByItsOwnerTest` fails when a shipped class's SQL names a table of another module, the six counts ADR-198 lets the invocation's counts take excepted. The same record takes Spring Batch out of every module but `pipeline`: `survivors(runId)` hands out an `Iterable` read a page at a time, where ADR-060 had it hand out a Batch reader, and `Ledger` itself is four records, `Walks`, `Occurrences`, `Runs` and `Verdicts`, behind one type.

**Module boundaries.** Capability-shaped, not stage-shaped: stage assignment moved twice during design while the underlying capability did not. A capability module may depend on `ledger` and nothing else horizontal — the three exceptions are `extraction`, which also names `corpus`'s two detection enumerations (ADR-100), `deliverable`, which also names `synthesis` (ADR-274), and `confluence`, `website` and `retrieval`, which name `deliverable` and `synthesis` (ADR-333 §1, ADR-434 §8), each declared in its `@ApplicationModule` and pinned by name in `ModuleBoundariesTest`; `pipeline` is the composition root and depends on all of them.

**The control panel is no module** (ADR-285, ADR-342). Its code is under `io.algernon.vespera.ui`, beside `engine` and `publish` and carrying no `@ApplicationModule`, so `ApplicationModules` does not see it and the twelve stay twelve (ADR-367). It is a JavaFX window inside the Spring Boot jar, OpenJFX 26.0.2's `javafx-controls` of the building platform's classifier, which brings `javafx-graphics` and `javafx-base`, no `javafx-web` (ADR-362 §10), and names only its own package, `java.base`, JavaFX's `javafx.` packages and, to read the jar's `application.yaml`, `tools.jackson`, so no class of the jar, and no class of the jar names it or JavaFX; `TheControlPanelLinksNoClassOfTheJarTest` holds both directions, and `PackagedJarIT` what the jar holds. The jar's `Start-Class`, `io.algernon.vespera.EntryPoint`, in the root package beside `VesperaApplication`, outside both, opens the window when the jar is started with no argument, through `ControlPanel.open()`, runs the command line with any other, and with `--headless` first runs the command line with the rest; where no window can open it says so in one line and prints the commands' usage (ADR-342). It starts the jar it runs from, the one file `java.class.path` names, with the `java` of the runtime running it, and refuses with one line where the class path names no jar (ADR-288, ADR-342). Its fields start from the launch values it keeps in `launch-values.properties` in a folder of the user's own under the temp directory, then the environment, `.env` in the current directory, the GPU image for the converter, and the jar's `application.yaml`; a value is kept only where it came from that file or the operator changed it, and passed where it is kept or the child would read another without it, the corpus root and the working directory always on the command line (ADR-292, ADR-344). It listens on no port and serves nothing, and a folder is chosen in the system's own dialog (ADR-342). A report opens in a closable tab, `analysis-report-<name>`, of the Reports window, a window of its own beside the cockpit with no owner and no modality, one at a time, opened by the first report opened, closed with its last tab, and kept in size and place until the control panel exits (ADR-414); the tab is drawn by JavaFX's controls from its JSON, never by a `WebView`, with a Reload that reads the JSON again; a report already open has its tab selected and the window shown again, and the Reports window closes when the working-directory field changes. In a report's tables an `analysisReport` cell opens that report's tab, or selects it, and a `path` cell is handed to the operating system through `Dialogs.handToTheSystem`, the one use of `HostServices`; a report not written opens nothing and is said on the outcome line (ADR-362 §10). It writes three files of a working directory, `profile.yaml`, the answers of `relevance-labels.yaml` and the folders not relevant in `not-relevant-folders.yaml`, and no other, `code-set-names.yaml` being written and read by nothing since ADR-377, each only while no invocation it started runs and holding `vespera.lock` as the jar takes it, each value checked as the jar reads it, and each file written whole from the form the jar or it writes, or refused (ADR-295, ADR-334); a value changed in the window is saved with the provenance `set in the control panel`, and a value left alone is not written (ADR-343, ADR-377 §2); before it repairs a `profile.yaml` not in that form it copies it beside itself, and a save of `profile.yaml` makes a working directory that is not there, one only this user can write in (ADR-330). What applies where the profile names nothing it reads from `effective-values.properties`, which `vespera run` and `vespera label` write once they hold the working-directory lock (ADR-330); what the run shows, its steps, from `report.json`, which the jar writes with each write of the report (ADR-344, ADR-362), folded into four legs beneath the output, in a split up and down the operator sizes, the legs scrolling on their own, each open leg holding a chart for each of its steps but the seed-corpus comparison, which counts nothing by design and draws none (ADR-477), from the `chart-step-<step>.json` file the job of `vespera run` writes beside the report, its own `done`, the latest count of the step's main counter, one named for each step that says a counter, embedding scoring's the tokens Ollama reported for the chunks it has embedded, its value axis *Done (tokens)* and its title giving their total once the step has finished, while its bar keeps the share of the letters and digits embedded (ADR-467, ADR-478), generation's the clusters its first walk has gone through, the clusters its second walk asks once more and the survivors it copies counted apart (ADR-481), each step's bar given the same count and none before its main counter has counted, so that a step whose chart says *no count yet* draws a bar moving without a fraction (ADR-459, ADR-481), and the kinds of verdict it records, saying so in words where it reported no count; the job also keeps a step's chart, as it freezes, under its run in `charts/<run id>/chart-step-<step>.json`, for the twelve steps that record their completion under a run, never written empty, and a later invocation finding the step finished under that run draws that chart frozen, with the day it finished where it is not today, saying *finished in an earlier invocation* only where none was kept (ADR-382, ADR-418, ADR-432, ADR-438, ADR-446, ADR-477). Its window is tested on JavaFX's own Headless platform in the test JVM, its controls found by their ids, with no display and no test dependency (ADR-342). The profile is edited in the Profile window, a window of its own opened from Profile, the first section of the sidebar, apart from the cockpit, whose one tabs pane holds the output and the ending panel (ADR-454): the status line of the invocation running stands in its header, and the tree of the folders not walked and the folders not relevant in the sidebar's Folders section (ADR-389, ADR-432). What the next invocation wants it reads from `next-invocation.properties`, which every invocation ending on the closing line writes in the working directory from the same branch of `NextAction` that words the line, and every invocation deletes as it takes the working-directory lock: the next command, the profile keys wanted, whether labels are to be answered and the arrangement to approve, never the line's words (ADR-294). It reads that file of the working directory shown, and of no other, as the window opens, as another working directory is chosen, as its own child ends however it ended and as another process's hold of the directory ends, each reading replacing every row (ADR-404). In a *Last invocation* tab beside the output's, selected whenever it shows an ending anew (ADR-454), the ending panel says how the last invocation of the working directory chosen ended and why, every ending alike, from the `refusals`, `faults` and `closing` of its `report.json` and its exit code, and, where the child wrote no report of its own, its last line of output; an invocation that ended before the window opened is dated; while one runs, the window's own or another process's, it keeps the ending it showed before, as drawn and read nowhere again, under the heading *Previous invocation, not the one running now*, its tab titled *Previous invocation* and the output's selected (ADR-460); it also shows the gates, the next value and the files of the ending's report, and has no Open report (ADR-432); a grip sizes the sidebar's width (ADR-417).

```mermaid
flowchart TD
    PIPELINE["<b>pipeline</b><br/>batch job definitions<br/>the only module that names a stage"]

    subgraph CAPABILITIES["capability modules — no horizontal dependencies but the three declared"]
        direction LR
        CORPUS["<b>corpus</b><br/>walking · byte-level facts"]
        EXTRACTION["<b>extraction</b><br/>Docling · cache · metrics · chunking"]
        SIMILARITY["<b>similarity</b><br/>shingles · MinHash/LSH"]
        EMBEDDING["<b>embedding</b><br/>vector cache · scoring · topics · clustering"]
        SYNTHESIS["<b>synthesis</b><br/>arrangement · names · generation · overviews"]
        PROFILE["<b>profile</b><br/>thresholds · provenance · gate inputs"]
        DELIVERABLE["<b>deliverable</b><br/>the tree's pages · manifest · copies · the plugin seam"]
        CONFLUENCE["<b>confluence</b><br/>the Confluence plugin: its rendering · the publish to the operator's Cloud site"]
        WEBSITE["<b>website</b><br/>the website plugin: its rendering · navigation · search · the publish to the working directory's website/"]
        RETRIEVAL["<b>retrieval</b><br/>the retrieval plugin: records and vectors in one JSONL file · a publish that sends nothing"]
    end

    LEDGER["<b>ledger</b><br/>occurrence identity · verdict vocabulary and rows · run identity · the survivors query"]

    PIPELINE --> CORPUS
    PIPELINE --> EXTRACTION
    PIPELINE --> SIMILARITY
    PIPELINE --> EMBEDDING
    PIPELINE --> SYNTHESIS
    PIPELINE --> PROFILE
    PIPELINE --> DELIVERABLE
    PIPELINE --> CONFLUENCE
    PIPELINE --> WEBSITE
    PIPELINE --> LEDGER

    CORPUS --> LEDGER
    EXTRACTION --> LEDGER
    SIMILARITY --> LEDGER
    EMBEDDING --> LEDGER
    SYNTHESIS --> LEDGER
    PROFILE --> LEDGER
    DELIVERABLE --> LEDGER
    CONFLUENCE --> LEDGER
    WEBSITE --> LEDGER
    RETRIEVAL --> LEDGER
    DELIVERABLE -. declared exception .-> SYNTHESIS
    CONFLUENCE -. declared exception .-> DELIVERABLE
    CONFLUENCE -. declared exception .-> SYNTHESIS
    WEBSITE -. declared exception .-> DELIVERABLE
    WEBSITE -. declared exception .-> SYNTHESIS
    RETRIEVAL -. declared exception .-> DELIVERABLE
    RETRIEVAL -. declared exception .-> SYNTHESIS
    EXTRACTION -. declared exception .-> CORPUS

    classDef root fill:#f3eaff,stroke:#7a4fb5,color:#241238
    classDef cap fill:#eef4ff,stroke:#4a6fa5,color:#12243d
    classDef core fill:#fff4e6,stroke:#b5762a,color:#3d2a12
    class PIPELINE root
    class CORPUS,EXTRACTION,SIMILARITY,EMBEDDING,SYNTHESIS,PROFILE,DELIVERABLE,CONFLUENCE,WEBSITE,RETRIEVAL cap
    class LEDGER core
```


### 1.5 Data architecture

- **One SQLite database**, not one storage technology per se (ADR-008, ADR-009 as clarified). SQLite replaces flat-file artifacts because a database does the job better — it is *not* a rule against a vector index existing alongside it.
- **Vectors live in SQLite alone** (ADR-039, sharpened by ADR-032; ADR-085, ADR-214). Vectors are written to SQLite when computed, keyed by chunk hash + model identity, and scoring and clustering read them there by an exact scan, which at this pipeline's scale is instant (ADR-085). Chroma, once a derived, disposable projection of that cache that nothing populated or read, is removed with the requirement for it (ADR-214); a vector database comes back only through a record of its own.
- **Caches, not files:** extraction output (keyed by full extractor identity, ADR-012), chunk boundaries (keyed by content hash + chunker + tokenizer identity, ADR-029/ADR-044), and vectors (keyed by chunk hash + model identity, ADR-032) are all durable, content-addressed SQLite caches — non-determinism anywhere in that chain would silently invalidate a calibrated threshold.
- **Schema versioning without a migration tool** (ADR-049): one `schema.sql` of `CREATE TABLE IF NOT EXISTS` statements, each table marked with the module that owns it (ADR-209), plus an explicit `schema_version` table with one row per module (ADR-059), checked at startup; refuses to open on mismatch. Flyway/Liquibase deferred until the database first holds irreplaceable data (cached VLM extraction, vectors, human labels).

### 1.6 Orchestration & invocation

- **Spring Batch with `ResourcelessJobRepository`** drives the stage cascade (ADR-036) — used for its processing model (retry/backoff, skip policies, bounded parallelism, progress) on long-running extraction, explicitly *not* for restartability, which the ledger already provides via the resume predicate. No batch metadata tables exist.
- **A verdict judges an occurrence; a failed step judges the tool** (ADR-070). Where a stage's tool reports its failures with a scope of their own — Docling's `FailureCategory` separates task/service scope (`capacity`, `target_unavailable`, `internal`) from document/page scope (`backend_failure`, `inference_failure`) — only the document-scoped side earns a blocking verdict. A file Docling fails without naming a category, `unknown` or nothing at all, is a verdict against that file too (ADR-143). A service-scoped failure skips the occurrence and leaves an extraction fault, which becomes `extraction-failed` only if the step completes (ADR-139), and five in a row stop the step (ADR-071) only if the converter then fails a control conversion (ADR-184); a shared-scope category such as `timeout` is resolved per occurrence versus consecutive.
- **No Camel** — there's no integration topology to mediate, only one HTTP call to docling-serve.
- **No Spring Modulith event publication registry** — no application events exist in this design (stages never call each other); `spring-modulith-api` — the `@ApplicationModule` annotation the boundary test reads — is retained, and Modulith's runtime is not (ADR-141).
- **CLI surface** (ADR-047, narrowed by ADR-101, widened by ADR-308 and ADR-333) — four commands. `vespera run` takes the pipeline through 6b, `vespera label` runs the operator's labelling pass, `vespera publish` delivers a plugin's rendering to each destination `--to` names, on the operator's asking: the Confluence rendering to the operator's Confluence Cloud site, a bare publish's one destination, and the website rendering to `<working directory>/website/` (ADR-333 §6), each the rendering of the generation run the last `vespera run` reached, once its writing is finished (ADR-393 §7, ADR-479), or, given `--invocation <id>`, of the one that earlier `vespera run` reached, from the tree at the output folder its report names, refused before any destination where its report is not kept, it was no `vespera run`, reached no deliverable or reached one not finished, or that tree is gone or drawn again for another (ADR-439, ADR-479), or, given `--deliverable <folder or generation run>`, refused beside `--invocation`, of the tree in that folder, a run's id looked for in `<working directory>/deliverable` and then at the deliverable root in use, for the generation run its marker names, whether or not a kept report names it, the rendering's own files and not the ledger deciding whether it is sent, so that one whose writing is not finished is sent with a line saying so (ADR-484); and `vespera serve` serves that folder on `127.0.0.1` alone until its process ends, started by `EntryPoint.main` through `pipeline.ServeCommand` before any Spring context, so it takes no lock and opens no database (ADR-333 §8, amending ADR-047 and ADR-276 §1). ADR-101 removed the first `publish` subcommand, which was a stage of the run; ADR-308's is no stage, and `serve` is no part of the pipeline, which the control panel never starts. No other command, because there's no interactive pause left to expose.

**One invocation, end to end.** What a person starting the command actually sets in motion, as the code is wired today. The root is the argument, and `vespera.corpus-root` in `application.yaml` answers only an invocation that names none (ADR-066) — unset by default, and an invocation with neither refuses rather than guessing a tree to census. The working directory is prepared before Spring can open anything inside it (ADR-054), the schema is checked before any stage runs (ADR-049), and the job is a single Spring Batch job whose steps are the cascade — fifteen of them today, census through generation, each later stage having been another step appended to the same job. Stage 6b is the last: it opens over the arrangement the operator approved, mints the run everything it writes is recorded under, calls once per cluster, and writes the deliverable. The run ends at stage 6b, and nothing follows it (ADR-101).

```mermaid
flowchart TD
    OP(["a person types<br/><b>vespera run</b>, naming a root<br/>or leaving it to configuration"])
    PREP["<b>working directory prepared</b><br/>vespera.working-dir created<br/><i>before the datasource is opened</i>"]
    BOOT["<b>application starts</b><br/>SQLite opened · schema applied<br/>schema_version checked, refuses on mismatch"]
    JOB["<b>job 'vespera' started</b><br/>one job parameter: the root<br/><i>never started by the app coming up</i>"]
    S0["<b>step: census</b><br/>stage 0 — walk, record, merge the profile"]
    LATER["<b>steps: stages 1 to 6a</b><br/>thirteen more on the same job<br/><i>through the arrangement and its gate</i>"]
    S6BSTEP["<b>step: stage 6b</b><br/>one answer per cluster, then the tree<br/><i>gate · run · generation</i>"]
    EXIT(["exit code<br/>0, or non-zero if the job failed"])


    STORE[("<b>working directory</b><br/>the database · the profile")]

    OP --> PREP --> BOOT --> JOB --> S0 --> LATER --> S6BSTEP --> EXIT

    PREP -.-> STORE
    BOOT <-.-> STORE
    S0 <-.-> STORE
    LATER <-.-> STORE

    classDef human fill:#fff4e6,stroke:#b5762a,color:#3d2a12
    classDef step fill:#eef4ff,stroke:#4a6fa5,color:#12243d
    classDef store fill:#f3eaff,stroke:#7a4fb5,color:#241238
    classDef out fill:#eafaf1,stroke:#2f8f5b,color:#0f2e1e
    class OP human
    class PREP,BOOT,JOB,S0,LATER,S6BSTEP step
    class STORE store
    class EXIT out
```

**Census in detail.** Stage 0 is a tasklet rather than a chunk-oriented step, because it is the one stage that reads no survivors — it produces the occurrences every later stage reads, so there is no input to chunk. Its two walks are independent (ADR-064): the same instrument walks the corpus root and, if the profile names one, the seed folder, and neither costs the other its chance to run. The chunking that matters is the walk's own commit cadence: everything between two checkpoints is buffered and written in the same transaction as the checkpoint, which is what makes a killed session resumable rather than merely fast (ADR-055).

```mermaid
flowchart TD
    START(["census step begins<br/>with the root it was given"])
    LOAD["<b>load the profile</b><br/>keys the file lacks arrive unset (ADR-062)"]

    subgraph WALK["walking a root — the same instrument for either one"]
        direction TB
        CANON["canonicalise the root"]
        RESUME{"an unfinished walk<br/>over this root?"}
        MINT["<b>mint a walk id</b>"]
        CONT["<b>resume that walk id</b><br/>skip past the checkpointed subtree<br/>fail loudly if the tree no longer agrees"]
        VISIT["<b>visit an entry</b><br/>file occurrence · anomaly · descend<br/><i>links are recorded, never followed</i>"]
        BUF["buffer occurrences and anomalies"]
        CP{"a thousand entries since<br/>the last checkpoint?"}
        COMMIT["<b>one transaction</b><br/>buffered rows + checkpoint + counts"]
        NEXT{"another entry,<br/>and the session still alive?"}
        DONE{"was the whole tree walked?"}
        STOPPED["<b>leave it unfinished</b><br/>rows past the last checkpoint are dropped<br/><i>ineligible as run input until finished</i>"]
        FIN["<b>finish the walk</b><br/>final rows + cumulative counts"]
        RECON["<b>the excludes-nothing check</b> (ADR-056)<br/>entries seen against occurrences,<br/>anomalies and directories written<br/><i>throws if it does not balance</i>"]

        CANON --> RESUME
        RESUME -- no --> MINT --> VISIT
        RESUME -- yes --> CONT --> VISIT
        VISIT --> BUF --> CP
        CP -- not yet --> NEXT
        CP -- yes --> COMMIT --> NEXT
        NEXT -- yes --> VISIT
        NEXT -- no --> DONE
        DONE -- no --> STOPPED
        DONE -- yes --> FIN --> RECON
    end

    CORPUS["<b>walk the corpus root</b><br/><i>a failure is held, not raised</i>"]
    SEED{"does the profile<br/>name a seed folder?"}
    SEEDWALK["<b>walk the seed folder</b><br/>its own walk id, no purpose tag"]
    UNSET["record that no seed folder is set<br/><i>a gap, not a failure</i>"]
    MEAS["<b>measure the seed folder</b><br/>the walk id, or why it could not be walked"]
    SAVE["<b>save the profile</b><br/>census drafts it, humans write it thereafter"]
    RAISE{"did the corpus<br/>walk fail?"}
    FAILED(["the step fails<br/>the held failure is raised"])
    OK(["the step finishes<br/>no verdicts, so no run is minted (ADR-048)"])

    START --> LOAD --> CORPUS --> WALK
    WALK --> SEED
    SEED -- yes --> SEEDWALK --> MEAS
    SEED -- no --> UNSET --> MEAS
    MEAS --> SAVE --> RAISE
    RAISE -- yes --> FAILED
    RAISE -- no --> OK

    classDef measure fill:#eef4ff,stroke:#4a6fa5,color:#12243d
    classDef gate fill:#fff4e6,stroke:#b5762a,color:#3d2a12
    classDef write fill:#f3eaff,stroke:#7a4fb5,color:#241238
    classDef out fill:#eafaf1,stroke:#2f8f5b,color:#0f2e1e
    classDef bad fill:#fdecea,stroke:#b53a2a,color:#3d1512
    class CANON,VISIT,BUF,CORPUS,SEEDWALK,UNSET,MINT,CONT measure
    class RESUME,CP,NEXT,DONE,SEED,RAISE gate
    class COMMIT,FIN,LOAD,SAVE,MEAS write
    class RECON,STOPPED,START,OK out
    class FAILED bad
```

### 1.7 Open items

Tracked on the issue tracker rather than in this file. The stage 6a/6b map, [Stage 6a/6b slice: the way to a hand-off spec](https://github.com/algernon28/vespera/issues/151), has walked its route: every decision ticket is closed, the hand-off spec [#175](https://github.com/algernon28/vespera/issues/175) delivered the build tickets, and 6a and 6b have shipped. The map that made the top level topics inferred from the seed set's passages, [#822](https://github.com/algernon28/vespera/issues/822), has walked its route too. With no slice being walked, the live list is whatever open issues the tracker holds, and `AGENTS.md` says which map, if any, is open.

Two items parked on measurement data have outlived the map that parked them. **Shingle granularity** (word vs. character n-grams) waits on an OCR error rate, which ADR-073 established Docling does not report — stage 2 stores the counters one could be computed from instead. **Target hardware** waits on the scanned-page count from a census over a real archive. Both were carried in the census map's **Out of scope**, [#1](https://github.com/algernon28/vespera/issues/1), which closed on 2026-08-29; no map since has picked them up, so that closed issue is the only place either is written down.

The standing design question, [Is the seed set profiled with the corpus instrument](https://github.com/algernon28/vespera/issues/16), closed with the census slice: the walk instrument generalizes to any root, and a seed folder is walked the same way as the corpus (ADR-064). ADR-073 then placed the three signals the fuller mismatch question was blocked on — chunk count is a query against the chunk cache and comparable only within one tokenizer identity, language is a stage-2 column, and no OCR-error rate exists as a Docling signal, so stage 2 stores the counters a definition of one can be computed from — and recorded the precondition stage 5 inherited: the comparison needs the seed set extracted with the same instrument. Stage 5 built it, and ADR-086 settled what it does with the answer — measured before the model gate, reported and never enforced, which is what `seed-corpus-comparison.html` carries.

_This section previously duplicated `docs/frontier.md`, which no longer exists. The map replaced both: a second open-items register drifts from the first, and the tracker is the one with a claim to being canonical._
---

## 2. Tech stack

Fixed as an input constraint (ADR-001, which no longer fixes a vector database since ADR-214), refined through the ledger below.

| Layer                                  | Choice                                                                                                                                                                                    | Decided by                |
|----------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------|
| Language / framework                   | Java, Spring Boot                                                                                                                                                                         | ADR-001                   |
| AI integration                         | Spring AI (model + embedding access)                                                                                                                                                      | ADR-001                   |
| Orchestration                          | Spring Batch, `ResourcelessJobRepository` (no JDBC job repo)                                                                                                                              | ADR-036                   |
| Modularity / boundaries                | Spring Modulith (`api` only — the boundary annotation; no event registry, no scheduler)                                                                                                                    | ADR-037, ADR-040, ADR-141 |
| Relational store                       | SQLite — single database, one per corpus                                                                                                                                                  | ADR-008, ADR-009          |
| Vector index                           | None: an exact scan over the vectors SQLite holds (ADR-085); Chroma removed                                                                                                               | ADR-085, ADR-214          |
| Vector storage (authoritative)         | SQLite, keyed by chunk hash + model identity                                                                                                                                              | ADR-032, ADR-039          |
| Document extraction                    | Docling, out-of-process service, configurable serving engine                                                                                                                              | ADR-010, ADR-012          |
| Extraction serving engine (default)    | Ollama, self-hosted                                                                                                                                                                       | ADR-013                   |
| Extraction serving engine (reference model) | One larger local model, configured for a separate run — a confirmation reference, never an in-pipeline fallback. There is no extraction-engine bake-off                                 | ADR-012, ADR-013, ADR-072, ADR-195 |
| Chunking                               | Docling `HybridChunker` (structure-first), tokenizer aligned to embedding model; a structureless document yields no chunks (ADR-029, ADR-216) | ADR-029, ADR-044, ADR-216 |
| Embedding model                        | Qwen3-Embedding-8B, `hf.co/Qwen/Qwen3-Embedding-8B-GGUF:Q4_K_M`, ships in `application.yaml` and the profile's `embeddingModel` overrides it; it is the operator's choice, not a bake-off winner, and a bake-off still decides (ADR-034); stage 5 is gated only where neither the profile nor configuration names a model | ADR-033, ADR-034, ADR-195, ADR-298, ADR-353 |
| Near-duplicate detection               | MinHash with LSH banding (not SimHash)                                                                                                                                                    | ADR-018                   |
| Containers                             | Declared and pinned in `compose.yaml`; started from `compose.yaml` / `compose.gpu.yaml` in the folder beside the jar, written there from the shipped copy where missing; `vespera run` and `vespera label --auto` start the Docker engine and them where they are not answering, with `--no-recreate`, as the control panel's *Start Docker* does, the window itself starting nothing as it opens and checking the daemon, Docling, Ollama and the models in its header; each container is started only where its host resolves to this machine, and each on its own; the control panel's closing stops the containers, and its *Shut down Docker* the containers and then the engine; on Windows each of those starts first writes `%UserProfile%\.wslconfig` with `instanceIdleTimeout=-1` where there is none, and reads one that is there without changing it; a start for the GPU image asks the engine for its `nvidia` runtime before `up` and refuses where there is none, and the control panel's *Start Docker* then installs NVIDIA's Container Toolkit, or takes the CPU image, once the operator confirms it | ADR-011, ADR-158, ADR-179, ADR-323, ADR-390, ADR-397, ADR-421, ADR-430, ADR-433, ADR-445 |
| CLI                                    | picocli                                                                                                                                                                                   | ADR-047                   |
| Publication target                     | The operator's Confluence Cloud site, by `vespera publish` alone, one tree for each deliverable language updated in place; the run itself ends at the documents 6b generates and sends nothing | ADR-101, ADR-308, ADR-328, ADR-378 |
| Schema management                      | Spring `schema.sql` + manual version check; no Flyway/Liquibase yet                                                                                                                       | ADR-049                   |
| Release version                        | SemVer computed at each push to `main` from the previous `v` tag and the records' `Release` lines, tagged by the workflow; git's `<tag>-<distance>-g<commit>-SNAPSHOT` otherwise; a GitHub release with the jar; provenance only, in no run id | ADR-431, ADR-444          |
| Compiler warnings                      | A warning in `src/main` or `src/test` fails the build: `-Xlint:all` but `serial`, `classfile`, `try` and, until the next change that re-mints `embedding`, `dangling-doc-comments`; a single site is marked `@SuppressWarnings` only where a recorded decision permits what it warns of | ADR-046, ADR-463          |

**Explicitly removed from the pom** (ADR-046, each citing the ADR that obviates it): `camel-spring-boot-starter`, `spring-ai-vector-store-advisor`, `spring-boot-starter-batch-jdbc`, the Spring AI jsoup/markdown/PDF document readers, `spring-cloud-starter-contract-verifier`, `spring-modulith-observability-api`/`-core`, `spring-modulith-actuator`, `spring-boot-docker-compose` and `spring-ai-spring-boot-docker-compose` (ADR-179), `spring-ai-starter-vector-store-chroma` and `testcontainers-chromadb` (ADR-214), `spring-ai-starter-model-openai` (ADR-195), and `spring-boot-starter-actuator`, `spring-boot-starter-actuator-test`, `spring-boot-starter-batch-test`, `lombok` and the compiler configuration that named only annotation processors, Lombok's and `spring-boot-configuration-processor` (ADR-216). Rule: the pom carries what a *recorded decision requires*, not what current code happens to use.

---

## 3. Decision ledger

Moved to [`docs/decision-ledger.md`](./decision-ledger.md): the condensed one-line record of all 49 decisions, retained as the provenance witness for the reconstituted ADR files.

To read a decision, go to its own file in [`docs/adr/`](./adr/README.md) — that folder is what to cite. Where a record says less than §1 or §2 does about the same decision, §1 and §2 are the fuller record.
