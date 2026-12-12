# Vespera

Vespera sifts multiformat bulk files to build a publication-ready knowledge base. It measures the corpus before judging it, removes what is broken, redundant or topically irrelevant, and synthesizes connective material over what survives.

The vocabulary below is the project's own. Decisions that established these terms are recorded in [`docs/adr/`](./docs/adr/README.md).

## Language

### Identity

**Entry**:
Anything a walk finds beneath a corpus root, before anything has been decided about it. The denominator a walk is accountable for: every entry is either recorded as a file occurrence, recorded as a walk anomaly, or — a readable directory only — descended into, or, a folder not walked, counted and not entered (ADR-340), which is what makes "excludes nothing" a claim anyone can check rather than assert.
_Avoid_: node, item, dirent

**File occurrence**:
A file found at a path during a walk. The unit everything else is recorded against.
_Avoid_: document, file

**Content identity**:
A distinct byte sequence. A relation over file occurrences, never a replacement for their identity.
_Avoid_: document, duplicate, hash

**Representative occurrence**:
The single copy left standing when several file occurrences share one content identity, the rest being recorded as duplicates of it.
_Avoid_: canonical copy, the original

### Curation

**Trash**:
The union of three separable conditions — mechanically broken, redundant, and topically irrelevant. Name the specific condition when only one is meant.
_Avoid_: junk, noise, garbage

**Ledger**:
The single record of file occurrence identity, verdicts and run identity — the vocabulary every stage records against. Not the database: each capability owns its own tables alongside it, and the ledger is only the part that says what exists and what was judged. It lives in the working directory's database, the one store; a tree's own runs' part of it is also written into that tree's **tree ledger** (ADR-429), which nothing reads back.
_Avoid_: the database, the store, the index

**Verdict**:
A recorded judgement against one file occurrence by one stage, carrying its reason, under the run that made it. Verdicts accumulate down the cascade: a run's survivors answer to its own verdicts and to those of every run upstream of it. They never replace one another, and none is deleted except by the step that wrote it, under the same run: redoing its own unfinished work (ADR-116), or, for stage 5's relevance floor, deciding again on every invocation what it removes (ADR-118). A verdict under a run the present profile and build no longer arrive at stays recorded and removes nothing, until putting a value back arrives at that run again (ADR-156). Since ADR-228 a pull of the embedding model that changes its digest or weight dtype leaves a scoring run behind in the same way, and that run is arrived at again only if Ollama reports the earlier digest and weight dtype again. One kind, `code`, takes an occurrence out of the survivors without saying it is unwanted: code is not arranged, and it is held in code sets, and stage 1 also writes it on a code set's build files and the files of a generated tree inside one (ADR-284), and on the configuration files inside one (ADR-287); the deliverable copies each code set whole (ADR-296).
_Avoid_: status, state, flag

**Out of scope**:
Of a kind of file this tool leaves out whatever it holds: a spreadsheet since ADR-146, a BMP image since ADR-167, and a video since ADR-168. Since ADR-171, also a log. Since ADR-178, a text file over the size Docling converts before the call gives up is converted in parts instead, unless it is HTML, CSV or AsciiDoc, or written in UTF-16 or UTF-32, which stay out of scope over that size; and any text file over the largest size converted in parts is out of scope too. Since ADR-252, also compiled code, a font, a certificate or a detached signature, and a database, each recognised by its signature, and an email: an Outlook message or an internet message, told by its name within what its bytes are. A file with no signature is not out of scope for having none. Since ADR-256, also a file of no known kind, or a text file, whose name ends with one of the endings the profile's `outOfScopeNameEndings` lists: the operator's list, read only where no signature named the file's kind. Since ADR-287, also a configuration file that lies in no code set, once the profile's `configurationSettingShareFloor` is set. A verdict of its own, written by stage 1, because it is a judgement about the kind of file and not about anything in it: an out-of-scope file is not broken, not empty and not irrelevant, and saying any of those would be false.
_Avoid_: excluded, filtered, unsupported (Docling supports spreadsheets; this tool chooses not to read them), skip list (for `outOfScopeNameEndings`)
_Not to be confused with_: **Code**, which stage 1 also stops in its first pass, under a verdict of its own, and which is not left out for what it is: the deliverable copies it with its code set (ADR-296). Compiled code stays out of scope (ADR-252).

**Operational record**:
What a program or a system writes or reads in its running, and not documentation: a log, a configuration file, a data export, a flow file, a lookup-table export. Stage 1 tells a log and a configuration file by their bytes once their floors are set (ADR-171, ADR-287), and no other by a rule of its own: the rest is relevance's to remove, unless the operator lists the ending of its name in `outOfScopeNameEndings` (ADR-293). A JSON or YAML export written one key to a line can read as settings, and is taken for a configuration file once `configurationSettingShareFloor` is set and its share reaches it.
_Avoid_: data file, machine record
_Not to be confused with_: a decision record in `docs/adr/`.

**Log**:
A file whose bytes read as text, detected as text or of no known kind, with at least ten lines counted, reading its first and last 64 KB, where at least the profile's `logTimestampShareFloor` of those lines carry a timestamp in their first 64 characters (ADR-171, widened by ADR-287). A line continuing the entry above it, indented or opening with `at `, `Caused by:` or `...`, is not counted, nor is a blank one. Decided from the bytes alone, never from the name: most logs here are not named `.log`, and most files named `.log` are not logs by this measure. An operational record, and out of scope once the floor is set, inside a code set or not. A log held inside a PDF, a Word document or another container is not recognised: it exists only as converted text, and no rule reads that for it yet.
_Avoid_: log file (as a name-based kind), trace, journal
_Not to be confused with_: SQLite's **write-ahead log**, the file `vespera.db-wal` beside the database (ADR-180). Always written "write-ahead log" in our names and records (ADR-122), never bare.

**Configuration file**:
A file of the corpus whose content is settings for a program, told by stage 1 from its bytes alone and never from its name (ADR-287): a text file of no subtype, or a file of no known kind whose bytes read as text, whose first XML element is one of a list built into Vespera (Maven's `project`, logback's and .NET's `configuration`, log4j 2's `Configuration`, Spring's `beans`), or which has at least ten lines counted, from its first and last 64 KB, of which at least the profile's `configurationSettingShareFloor` are setting lines: `key = value`, `key: value` or a `[section]` heading, comments not counted. A setting here is a line of such a file, never a value of the profile. An interface definition is never one. A build file is one where its content says so. Inside a code set it is kept with the set, as code; outside every set it is out of scope. Nothing is one while the floor is unset. A guide about configuration, or a document quoting a configuration excerpt, is not one. One held inside a PDF, a Word document or another container is not recognised.
_Avoid_: config, config file, settings file, conf file (as a name-based kind)
_Not to be confused with_: the **profile**, a run's configuration consumed (`config_consumed`), and Vespera's own `application*.yaml`: each configures Vespera itself, and none of them lies in a corpus.

**Interface definition**:
A file describing what a program offers, for the people who build against it: an XML Schema, a WSDL 1.1 or 2.0 description, an OpenAPI or Swagger description, or a JSON Schema, told by its first XML element or by its JSON or YAML root keys against a list built into Vespera (ADR-287). A document, kept whatever its share of setting lines, and never a configuration file. Code only where `codeNameEndings` lists the ending of its name.
_Avoid_: schema file, contract, API spec

**Code**:
Text written to be compiled or interpreted, or a page of reference a code documentation generator wrote from it: a text file, or a file of no known kind whose bytes read as text, whose name ends with an ending the profile's `codeNameEndings` lists; or such a file carrying the mark of a generator stage 1 knows, and, where that generator also renders guides, the markup of its reference pages. A guide is not code, whoever rendered it. A verdict of its own, `code`, written by stage 1, takes it out of the survivors there: it is never converted, compared, scored, translated or arranged. Each file of it lies in a code set (ADR-284), and the verdict is also written on two kinds of file that are code only by where they lie: a set's build files, and the pictures and companion files of a generated tree. The deliverable copies it with its code set, checked against the size and last-modified time the walk recorded (ADR-296). An ending `outOfScopeNameEndings` also lists leaves the file out of scope instead, and an empty file is broken before its name is read.
_Avoid_: code file, source, source code, program, script, passthrough
_Not to be confused with_: compiled code, out of scope by its signature (ADR-252); Vespera's own code.

**Code set**:
The code that lies below one folder, held together by stage 1 (ADR-284). The folder is the nearest one holding a build file, from the code's own folder up to the first folder under the corpus root, else that first folder; the corpus root itself is never one, and the files lying directly at it form the root's set. A folder the profile's `codeSetFolders` names outside the corpus root is walked with the corpus and anchors sets as a first folder under the root does, its occurrences' paths and its set's folder spelt by its real path, absolute (ADR-334). A set exists where a file is code for itself, so each module of a multi-module build is a set of its own, and a parent's build file lies in none unless code lies in its own extent. A file lies in the deepest set at or above its folder. Its members are its code, its build files, its configuration files (ADR-287), and the files of a generated tree inside it; documents inside it stay documents, and a log, a broken file or a file out of scope inside it keeps its verdict. It is named by its folder alone, no name being typed for it, and a `code-set-names.yaml` left in a working directory is read by nothing (ADR-377). The deliverable copies it whole under `code/`, its paths kept, named by its folder's name made safe (ADR-296, ADR-377); the website carries none of it, since a configuration file can hold a secret and the operator's sync would carry it (ADR-333). Unlike a redundancy set, nothing is removed for being in one.
_Avoid_: module (Vespera's capability modules), project, group (a cluster's rendering), codebase, source set, package

**Build file**:
A file a build tool reads to build the code below its folder, told by its name alone against a list built into Vespera (`pom.xml`, `CMakeLists.txt`, `*.sln`, `Makefile`, `package.json`, …), whatever its bytes (ADR-284). The nearest folder holding one, below the corpus root, is a code set's folder; a build file inside a code set whose bytes read as text is kept as code with it. One outside every code set is judged by its content alone, as any file is: out of scope where it is a configuration file, a document otherwise (ADR-287).
_Avoid_: project file, manifest (the deliverable's `documents.csv`), build script

**Generated tree**:
The folders a documentation generator wrote a reference tree into: rooted at the highest folder holding both a page carrying that generator's mark and one of the companion files it writes (`element-list`, `doxygen.css`, …), and covering every folder below (ADR-284). Inside it, its pictures and its text of no document kind that reads as text are code, kept with their code set; its HTML pages are judged by the generator's mark alone, so a guide in it stays a document. One marked page with no companion beside it is no tree.
_Avoid_: apidocs, doc tree, generated docs, javadoc (one generator's name)

**Survivor**:
A file occurrence carrying no blocking verdict under a given run or any run upstream of it. A question the ledger answers of one run, not a place documents are moved to (ADR-156). Code is no survivor: it is held apart under a verdict of its own, in code sets (ADR-277, ADR-284).
_Avoid_: shortlist, whitelist, the keep pile

**Recognisable text**:
What a converted file occurrence holds when it holds usable text, a letter or a digit outside its page headers and footers (ADR-232), and, once the profile's `degenerateOutputWordFloor` is set, at least that many words, a word being whatever stands between two spaces of its whole extracted text, page headers and footers included (ADR-282). A file occurrence with none is `degenerate-output` at stage 2, whatever its detected format, and so is one below the confidence floor. A measure of the text and never of the kind of file: a one-word note and a picture of a one-word button fall under a floor of 2 alike. A seed is held to usable text alone, never to the word floor (ADR-083), so an unusable seed is one with no usable text.
_Avoid_: unreadable (a profile value nobody can act on, under Operation), textless (ADR-105's word for no letter or digit at all, which is tier 1 alone), meaningful text, real text

**Extraction fault**:
A file occurrence stage 2 got no answer about: the converter blamed the failure on itself, or ran out of time on several files in a row, so nothing was measured and nothing was decided at the time. A file the converter answered about and could not convert is not one — that is `extraction-failed` at once (ADR-143). Recorded as a row of its own, never a verdict when it is written — and, where the step it happened in went on to complete, resolved into `extraction-failed` at the end of that step, because the converter answering for its neighbours is the evidence that the refusal was about this file (ADR-139). Distinct from an unusable seed, which is the same converter response on the side of the system where nothing is ever removed.
_Avoid_: skip, error, failed document. Also "unreadable" **for this state**: that word names a profile value nobody can act on, under Operation below.

**Control conversion**:
The one call stage 2 makes that is about no file occurrence: a one-page PDF Vespera ships, sent to the converter alone when five file occurrences in a row have failed the same way, to learn whether the converter still converts anything at all (ADR-184). If it comes back converted, the five failures are the files' own, each keeps what it earned, and the stage goes on; if not, the converter is the problem and the step stops. Never cached, never recorded, and not a file occurrence: no walk found it.
_Avoid_: probe (the counting call's rejected word, and a different call), canary, test document
_Not to be confused with_: the converter's health check, `/health`, which a converter can answer while converting nothing (ADR-175 §3a). The health check is waited for before a control conversion is sent; it never stands in for one.

**Review list**:
The list of files stage 2 could not read: the page it writes beside the database when it ends, `extraction-failures.html`, holding every file occurrence carrying `extraction-failed` under that stage-2 run, by path, with the verdict's reason (ADR-175). It is read from the ledger under the run, so a resumed stage lists what earlier invocations removed too. It exists because a file whose call fails is marked and skipped and the run goes on, so the operator needs one place to see what it went on without.
_Avoid_: error report, failure log, skipped files. The file's own name is the operator's, not a term: nothing in the code is named for it but the constant that holds it.

**Survivor list**:
The list of files stage 2 converted and did not remove: the page it writes beside the database when it ends, `extraction-survivors.html`, holding every file occurrence that is a survivor of that stage-2 run and carries a metrics row under it, by path, with its page and word counts (ADR-250). The second condition is what keeps a stage that stopped partway from listing the file occurrences it never reached, which are survivors too. It shares no file with the review list, and a file occurrence converted and then removed as `degenerate-output` is on neither, nor is code, which stage 2 never reads, a code set's build files and a generated tree's files among it.
_Avoid_: success report, converted files, passed files, the keep pile. The file's own name is the operator's, not a term.

**Redundancy set**:
File occurrences whose text says the same thing, of which exactly one survives and the rest are redundant with it. Distinct from a content identity, whose members are byte-identical; these differ, and which one survives is a judgement rather than a tie-break.
_Avoid_: duplicate group, cluster (a cluster is an arrangement of relevant documents, not a set of interchangeable ones), near-dupe set

**Containment**:
The relation where one document's text appears near-whole inside another's, and the two are therefore not interchangeable: the container carries everything the contained document does, and more. Directional, always — naming it of a pair without saying which way round says nothing.
_Avoid_: overlap, subset, inclusion

**Translation set**:
File occurrences that carried one content in different languages, of which the translation step kept one, the rest each `translation-of` it (ADR-271). Vespera finds none: every copy in another language survives, is scored, clustered and generated from, and an operator who wants a language's tree left out names its folder in `foldersNotWalked` (ADR-392). A database an earlier version wrote keeps its `translation-of` verdicts and its `translation_of` rows, read by nothing; a profile naming `preferredLanguages` or `translationSimilarityFloor` loads, says so once, and loses the key at the next save. Distinct from a redundancy set, whose members say the same thing in one language and are found by their shingles.
_Avoid_: language duplicates, localised copies, language variants, translation cluster (a cluster is an arrangement)

### Relevance

**Seed set**:
The operator-supplied folder of known-relevant documents. The sole carrier of domain knowledge in the system: it defines relevance, scored against each of its documents, and, where the profile lists no topic, its passages are what the topics at the top level of the arrangement are inferred from (ADR-396, ADR-435). It names no topic itself: one seed may feed several topics, several seeds one, and a seed may feed none.
_Avoid_: training set, examples, ground truth

**Unusable seed**:
A seed document extraction produced no text from, or none outside its page headers and footers (ADR-232). Recorded and reported, never removed and never a verdict: a seed is not a candidate at all, so nothing in the verdict vocabulary applies to it, and what it costs is a definition of relevance narrower than the operator intended. A seed whose file could not be opened is recorded the same way under a reason of its own, but it narrows nothing: while one is recorded, seed extraction records no completion and stage 5 goes no further, so nothing is scored without it (ADR-155).
_Avoid_: broken seed, failed seed, invalid seed

**Seed/corpus mismatch**:
A difference in *form* between the seed set and the survivors it will be scored against — language, length, born-digital against converted, OCR damage — large enough that the score measures format rather than subject. A measurement and never a judgement: it is reported before the corpus is embedded, and what to do about it is the operator's. It cannot see a mismatch of subject, which only the score distribution reveals.
_Avoid_: drift, skew, bias, incompatible seeds

**Hard negative**:
A document near the decision boundary — plausibly relevant, actually not. The only kind of negative that informs a threshold, and one that cannot be supplied in advance.
_Avoid_: counter-example, negative sample

**Relevance label**:
What is recorded about one document: relevant to the seed set, or not. A person's, unless its provenance row names the local model that set it (ADR-197); a person's label always wins over a model's. Not a verdict — it removes nothing and no stage writes it — and not a measurement, because no re-run can produce it a second time. It is a fact about the document rather than about the run that showed it, so it outlives the score that prompted it and the model that computed that score. The label file shows the label already recorded, for the seed set it names, beside each document it lists; a different label set later replaces the recorded one and is reported, and a blank entry takes nothing back (ADR-169). The control panel sets the labels by folder: a document of the label file lying in a folder the operator lists as not relevant is labelled not relevant, and every other relevant (ADR-334).
_Avoid_: annotation, ground truth, judgement, rating

**Winning seed**:
The one seed document that produced a file occurrence's relevance score. Stored, so that a seed's influence over the corpus is a question anyone can ask.
_Avoid_: best match, nearest seed

**Topic**:
One of the subjects the top level of the arrangement is made of: listed by the operator in the profile's `topics`, by name, or, where none is listed, found across the passages of every seed rather than taken one per seed file, so that one seed may feed several topics and several seeds one (ADR-396, ADR-435). The unit clustering runs within, or its subtopics where it is crowded (ADR-406). A listed topic is its name: its identity is the name made plain, without case, accents or the spaces around it; it is shown as listed, in the list's order, and places survivors by its name's embedding; and every listed topic stands, whatever lands under it. Inferred, how many there are comes from the passages; a topic whose share of all seed passages is under a measured floor is not one, and a seed whose passages all fall under it feeds no topic; it is named by the local model, its name a rendering stored under its run, never its identity. The same list, or the same seed set, with the same models and configuration, gives the same topics and placement every run. Not a judgement: nothing is removed for the topic it lands in, and relevance is still scored against the seeds, not the topics. A topic no survivor is placed under is reported; listed, it has a page with no cluster, and inferred, no folder.
_Avoid_: seed partition and partition (retired by ADR-396, a topic being no one seed's: no name of ours says either but a decision record's title and the names of the retirement, ADR-426), bucket, category, theme (a cluster's rejected word), class

**Winning topic**:
The one topic a survivor is placed under: where it is arranged, clustered and copied, once (ADR-280, ADR-396). Chosen by a placement step of its own, apart from the relevance score, whose provenance stays the winning seed (ADR-020): the topic the survivor's chunks are nearest on average, a listed topic being near by its name's embedding and an inferred one by its passages' (ADR-400, ADR-435). Every survivor has one, a survivor no topic fits well taking its nearest (ADR-105); each other topic it fits carries a link to it, and no second copy.
_Avoid_: best topic, assigned topic, home topic, primary topic, the winning seed's topic (a seed may feed several topics, or none)

**Topic name**:
What a topic is called. A topic the profile lists is called as listed, never by a model and never translated, and is recorded with the origin `LISTED` (ADR-435). An inferred topic's name is written by the local model that names the topics, from the topic's strongest passages, in the deliverable language, at the head of stage 6a and before its gate (ADR-407). Where the model's answer is turned down, the Docling title of the topic's strongest contributing seed, the seed feeding it the most passages, stands in, then that seed's filename stem. Stored under the arrangement run as it is given, with where it came from, read back by every invocation that arrives at that run and never asked for again under it, and shown at the 6a gate read-only, a name that fell back marked with why the model's was not used (ADR-409). Distinct from the names of the topics beside it where a second asking makes it so. A rendering, never the topic's identity, which is its key. The level between a topic and its clusters is named under the same rules.
_Avoid_: topic label (a label is derived and a cluster's, ADR-106), topic title (a title is written at 6b, over a cluster), heading

**Subtopic**:
One of the parts a crowded topic is divided into: the one level that may lie between a topic and its clusters (ADR-396, ADR-406). A topic has subtopics where at least the subtopic floor's count of survivors is placed under it and they form two communities or more; its subtopics are then those communities, found over the whole topic as its clusters would be found there, and its clusters are found within each subtopic, over that subtopic's survivors alone. Every cluster of such a topic lies in one subtopic, a subtopic of one cluster included, and a topic under the floor has none. Ordered by how many survivors each holds, most first. Named by the local model, as a topic is, its name a rendering stored under its run; shown at the 6a gate read-only, neither approved nor edited there. Not a judgement: nothing is removed for the subtopic it lands in.
_Avoid_: sub-group, group (a cluster's rendering, ADR-122), section, subcategory, theme (a cluster's rejected word), branch, tier

**Cluster**:
Documents within one topic, or within one subtopic of a crowded topic, that belong together by subject, and one of however many that topic or subtopic breaks into — the lowest level of the arrangement (ADR-396, ADR-406). An arrangement of relevant documents, never a set of interchangeable ones (that is a redundancy set), and never a judgement: nothing is removed for the cluster it lands in. What a document contributes to it is what the document *is*, not the passage that earned its score.
_Avoid_: group, theme, cluster of duplicates
_Renders as_: **group**, and only in prose written for a reader outside this project; ADR-122 enumerates the audiences. In a deliverable whose language is Italian, **gruppo**, never the borrowed *cluster* (ADR-321). Everything we name ourselves says cluster, the header of `documents.csv` included. This line is the rendering, not the rule: ADR-122 states the rule once and enumerates what is bound and what is not, and is the place to read it. The rendering exists because the everyday sense of "cluster" is the one this entry spends a sentence refusing, and that reader cannot reach the entry.

**Unwritten cluster**:
A cluster that ends an invocation with no synthesis doc: it carries a fault row of one of the four kinds, nothing of it could be sent (ADR-121), or the step stopped before reaching it (ADR-111). Its page says which, the index says only that nothing was written (ADR-174), and the invocation's closing line counts them by reason, in words (ADR-479).
_Avoid_: failed cluster, empty cluster
_Renders as_: the one sentence ADR-174 gives its case, in italics under the group's heading, with the line ADR-319 gives a repeated fault beneath it where the run's generation step is finished, and nowhere else; each in the deliverable's language, from ADR-321's table where it is Italian.

### Measurement

**Census**:
A verdict-free measurement pass. It renders no verdicts, excludes nothing but the folders not walked (ADR-340), and mutates nothing; it produces re-analyzable data and a draft profile with thresholds left unset.
_Avoid_: scan, audit, inventory

**Observe before enforce**:
The rule that no threshold is applied before it has been measured. Thresholds ship unset, each pointing at the measurement that should inform it.
_Avoid_: calibration, tuning

**Derived metric**:
A per-occurrence measurement written while the document is open, never a second traversal over it (ADR-019). Per-document values belong to extraction's own pass; anything corpus-wide is a later pass over the stored values, not another pass over the archive (ADR-073). Stored as counts rather than ratios, so a denominator is never lost.
_Avoid_: statistic, feature, attribute, score

**Shingle**:
An overlapping fragment of a document's text, hashed, stored so that redundancy and boilerplate are questions over fragments rather than over whole documents (ADR-038, ADR-018). Computed in extraction's pass but owned by `similarity`; its granularity is part of its stored identity, because a granularity change is a different measurement rather than a correction of the same one (ADR-073).
_Avoid_: n-gram, token window, fingerprint

**Boilerplate**:
Text repeated across enough of the corpus that its recurrence is a fact about document production — a template, a letterhead, a standard disclaimer — rather than about content. Measured as a shingle's document frequency, corpus-wide; identifying it is a measurement, not a verdict, so stage 3 stays as verdict-free as census (ADR-038, ADR-074).
_Avoid_: template text, chrome, junk, filler

**Bake-off**:
The embedding-model selection mechanism specifically: candidates measured over the same sample and seeds, each re-chunked to its own tokenizer, judged by the relevance-threshold gate (ADR-034, ADR-044). Every candidate is served locally (ADR-195). Not a general word for comparing two models — there is exactly one bake-off in this design, and the extraction engine does not have one (ADR-072).
_Avoid_: shoot-out, A/B test, champion/challenger, evaluation

**Reference model**:
A deliberately larger model, served on the operator's machine, that an unfavourable measurement is re-checked against before it is believed. A role, not a stage: the pipeline never invokes one, and confirmation happens between runs, compared by a person (ADR-072, ADR-195). The same model may separately be a bake-off candidate; that is the competition, this is the confirmation.
_Avoid_: fallback, oracle, champion, second opinion

### Operation

**Profile**:
The per-corpus record of every judgement the engine cannot make for itself. Authored by a person, never guessed at, but for the **computed values** Vespera writes where a value is unset (ADR-461), which a person's value always overrules; each value carries its provenance, the reason the operator wrote or, for a value set in the control panel and given none, the words the control panel fills in, `set in the control panel` (ADR-343). It also holds where a publish sends the Confluence rendering, the site, the space, the parent and the account's email, which no stage reads, a value the shell sets comes before on the command line and the deliverable's index does not state; never the API token (ADR-359).
_Avoid_: config, settings, parameters; "note" for a value's provenance

**Computed value**:
A profile value Vespera wrote, by a rule on record, from a measurement or a local model's labels: the boilerplate floor, the relevance labels and floor, and `arrangementApproved` as `auto` (ADR-461). Marked by its provenance, which begins `computed by Vespera` and says how; written only over an unset value or its own, never over a person's, and computed again by each invocation that reaches its step. Changed in the Profile window, it is the operator's.
_Avoid_: default (a preset's word), guess, auto value

**Unreadable**:
A profile value somebody answered in a way nothing can act on — a decimal comma, a stray letter, the word "null" in quotes. A third state beside unset and answered, and the distinction is the point: unset is nobody having decided yet, unreadable is a decision that did not arrive. Neither applies a threshold; only one is worth telling the operator about, and the closing line does (ADR-120).
_Avoid_: invalid, malformed, bad. Also "unset" **for this state**: a value read as unset is not the same as one nobody wrote.

**Gate**:
A value the pipeline requires and does not have, and cannot compute. Not a pause — supply the value and no gate occurs; a value that can be computed is (see **Computed value**), and the run ends only where one cannot be, having recorded everything it learned, saying in plain words what it needs (ADR-461). The report keeps such a step's state as `stopped at a gate`; what the operator reads is *waiting for you*.
_Avoid_: approval step, pause. Also "checkpoint" **for this concept**: a gate is not a point work resumes from, and the word now names one (see Checkpoint below).

**Archive**:
The operator's files as they lie on disk, whether or not any walk has observed them: what Vespera is pointed at and curates. The files, never a path. Vespera writes nothing into it: everything an invocation writes goes in a working directory (ADR-054), at the deliverable root where one is named (ADR-276), or, for `vespera run`'s corpus-root lock, in the user's folder of corpus-root locks (ADR-279), or, on Windows, `.wslconfig` in the user's profile folder where none is there (ADR-421), or, once the operator confirms it in the control panel, the NVIDIA Container Toolkit's keyring, its package source and `/etc/docker/daemon.json`, inside the WSL distribution or on the Linux machine, Docker being restarted there (ADR-445), and the deliverable holds a verified copy of each survivor it lists, read from the archive and never written there (ADR-274). An archive can hold sensitive documents, so a document is read only by the local models Vespera runs; this binds Vespera, and not where the operator carries the deliverable afterwards, a Confluence Cloud site among them (ADR-305); and no agent reads a document in an archive or writes there, though it may list the names in one (ADR-196, ADR-264).
_Avoid_: knowledge base (what Vespera makes from an archive, never the archive itself), repository (this project's git checkout), dataset, source folder

**Corpus root**:
The directory a walk starts from: the one `vespera run <root>` names, or `vespera.corpus-root` when the command names none (ADR-066). A path, and the whole of a corpus's identity (ADR-054), but for the code set folders outside it the profile names, which the same walk reads after it and records with it, the corpus root staying the path the walk is found by (ADR-334). The root is where a walk enters an archive, and the corpus is the part of the archive beneath it, less the folders not walked (ADR-340).
_Avoid_: archive root, archive (the files, where this is the path), input directory, base path

**Working directory**:
The one directory an invocation writes into, but for the deliverable root, when one is named (ADR-276), the corpus-root lock's file, in a folder of the user's (ADR-279), and, on Windows, `.wslconfig` in the user's profile folder where none is there (ADR-421), and, once the operator confirms it in the control panel, the NVIDIA Container Toolkit's keyring, its package source and `/etc/docker/daemon.json`, inside the WSL distribution or on the Linux machine (ADR-445); kept apart from the archive and never derived from the corpus root (ADR-054), but for the name the control panel proposes for a new one. Its name is its folder's name, stored nowhere else: proposed once as `<the corpus root's folder name>_<yyyyMMdd>`, `-2` and on the same day, and renamed by renaming the folder (ADR-393). It holds `vespera.db`, `vespera.lock`, the `logs` folder with `vespera.log`, the copy of the invocation report each invocation keeps and its output file, `output-<invocation>.log` (ADR-270, ADR-362, ADR-364), `report.json` and `report.html`, `profile.yaml`, the pages the stages write for the operator, the label file, the folders not relevant the control panel labels it by (ADR-334), `next-invocation.properties` (ADR-294), `effective-values.properties`, a copy of `profile.yaml` for each repair the control panel made of it (ADR-330) and, where no deliverable root is named, the deliverable, and, once published, the website (ADR-333). Named by `vespera.working-dir` or `--db-dir`, and none is used when neither names one: a start of the jar through Spring, and `vespera serve`, naming none are refused, and `.vespera` under the current directory is no longer used (ADR-436); on the control panel, chosen from the list of those this user has used, with Browse choosing a folder for it (ADR-393, ADR-436). Every start refuses one that is not there; the one thing that makes one is a save of `profile.yaml` on the control panel, each folder it makes the user's alone (ADR-330). What it holds is derived from the operator's documents and names them, so no agent opens a working directory either, but for the profile and the pages of paths, counts and reasons ADR-261 names, and one is recognised wherever it is by the `vespera.db` or `vespera.lock` in it (ADR-196).
_Avoid_: db dir (the option's spelling, not the term), output directory, data directory, workspace
_Not to be confused with_: the directory a process or a shell command is started in. That is the **current directory**, as ADR-066 writes it, in every name and record of ours, never the working directory.

**Deliverable root**:
The folder one generation run's tree is drawn in, with its index at the top. Named by the operator, or `<working directory>/deliverable/<generation run>/` when none is named, as when the folder named is `<working directory>/deliverable` itself (ADR-334). It lies outside the corpus root and the seed folder. It holds the Confluence rendering too, under `confluence/` at its top (ADR-312), and the website rendering, under `website/` (ADR-333), the retrieval records, under `retrieval/` (ADR-434), and its tree ledger, `vespera-run.db`, at its top (ADR-429). Where the profile's `outputs` does not name `tree`, it holds the marker and the renderings named, and no page, copy or `documents.csv` (ADR-434). It is never at or inside the website.
_Avoid_: output directory, output folder, destination (where a publish delivers), export folder
_Renders as_: "Output folder" on the control panel.

**Tree ledger**:
The file `vespera-run.db` at the top of every tree, at a named root or not: the ledger's rows of the walk and of the runs the tree was drawn from, its generation run and every run upstream of it, every occurrence and every verdict of them included, so the paths of the files they removed too, and the rows its topics, clusters and writing were drawn from (ADR-429). One SQLite file in the rollback journal, written once the tree is drawn, after the marker, from rows read through the application's connection, and written again whole at each drawing of the same run's tree. A record of what the tree was drawn from, and not a store: the working directory's database stays the one store, and nothing in Vespera reads the file back, so it holds no cache, vector or label, and a tree cannot be drawn again from it. No publish carries it, and no agent reads it, as no agent reads anything in a tree (ADR-283).
_Avoid_: export (the **Publication-ready artifact**'s rejected word), snapshot, backup, dump, run database, the database (the working directory's `vespera.db`), copy (a survivor's file in the tree)
_Not to be confused with_: the **Ledger** in the working directory's database, which it is written from; the marker, `vespera-deliverable.txt`, which names the working directory and the generation run and nothing else.

**Walk**:
One observation of a filesystem, producing file occurrences. Carries the root it observed and whether it finished, because a partial walk that looks complete curates a fraction of the archive and reports success.
_Avoid_: scan, crawl, import

**Checkpoint**:
A point a walk may be continued from: the last directory whose whole subtree was recorded, stored with the counts the walk had reached by then. Not a gate and not a pause — nothing waits at a checkpoint, and a walk that never reaches another one simply repeats the entries since the last. ADR-055 named this, after the Gate entry above had already claimed the word.
_Avoid_: bookmark, savepoint, offset
_Not to be confused with_: SQLite's **WAL checkpoint**, which copies its write-ahead log back into the database file (ADR-180). Always written "WAL checkpoint" in our names and records (ADR-122), never bare.

**Walk anomaly**:
An entry a walk encountered and did not record as a file occurrence, carrying the reason. Not an error — most are not failures — and not a verdict: a verdict needs an occurrence to attach to, and an anomaly is exactly the case where none exists. Kinds are observations rather than policy, which is what makes the first walk of an archive a measurement.
_Avoid_: error, skip, exclusion, warning

**Folder not walked**:
A folder below the corpus root that the profile's `foldersNotWalked` lists, by its path from the corpus root: the walk counts it as an entry and does not enter it, so nothing below it is a file occurrence, a walk anomaly or an entry of the walk (ADR-340). A profile value, since it changes what a corpus is: a walk given another list is another walk, and every run over it is new. The operator unticks it in the tree of the control panel's Folders section, which writes the list (ADR-345, ADR-432). Not a folder not relevant, which is walked and read, and whose documents in the label file the control panel labels not relevant (ADR-334). Not a walk anomaly, which is an observation of the archive, and not out of scope, which is a verdict on a file the walk recorded.
_Avoid_: excluded folder, skipped folder, ignored folder, filtered folder

**Stage**:
One step of the cascade, identified by the verdicts it writes. The two measurement stages write none. There are seven, ending at generation (6b), and nothing follows them.
_Avoid_: step, phase, pass

**Run**:
One execution of one stage under one configuration. Minted when the configuration changes, continued when work resumes. Not a pass over the pipeline -- each stage has its own.
_Avoid_: job, pass, execution

**Upstream run**:
The run a stage names as its immediate predecessor — the run of the stage before it that the same invocation minted or continued, over the same walk, whose record this stage read. Each run names one, and earlier ones are reached through it rather than listed alongside it. Where one walk holds two runs of the same stage, the one meant is the one the profile and the build name now, which is the one this invocation arrives at; putting a value back is how a person chooses the other (ADR-154).
_Avoid_: parent run, previous run, run chain, ancestry

**Invocation**:
One call of the command. It may advance several stages, and therefore span several runs. A `vespera run` starts the job once, or twice where it goes on once more from embedding scoring, the two jobs one invocation under one id (ADR-461 §3.5, ADR-470).
_Avoid_: run, session, job

**Working-directory lock**:
The operating system's lock on `vespera.lock` in the working directory, taken by an invocation before it opens the database file and held until its process ends, so a second invocation on the same working directory is refused before it reads or writes anything. The process ending releases it, however it ends; the file itself is never deleted, and its existence means nothing (ADR-177). The control panel takes it too, with a holder line of its own, for each write it makes into the working directory while no invocation it started runs (ADR-295), and reads a holder line naming its own process as held by nobody (ADR-306). `vespera serve` takes none: it reads the website and opens no database (ADR-333).
_Avoid_: mutex, pidfile

**Corpus-root lock**:
The operating system's lock `vespera run` takes on a file named for its corpus root, outside the archive and every working directory, held until its process ends, so a second invocation walking the same corpus root is refused whatever working directory it names (ADR-279). The same corpus root is the same directory once its spelling, its case and any junction on the way are resolved; a root inside another is a different one.
_Avoid_: root mutex, archive lock (nothing is written into the archive)

**Machine lock**:
The operating system's lock on `machine.lock`, in the folder the corpus-root locks lie in, taken before anything else by a control panel and by `vespera run`, `vespera label` and `vespera publish`, and held until its process ends, so that one Vespera runs on a machine at a time and none stops the containers another is using (ADR-395). The control panel's own child is let through, its parent being the holder, and holds `machine-child.lock` while it runs. `vespera serve` takes none.
_Avoid_: mutex, pidfile, single-instance lock

**Container**:
A Docling or an Ollama that Vespera runs on this machine through Docker, started from the compose files in the folder beside the jar, asked whether it answers, waited for and stopped; it is on this machine where its address resolves here (ADR-430 §10). Where Docling or Ollama runs on another machine, Vespera runs no container there, and what the operator reads names it Docling, Ollama or the services (ADR-433).
_Avoid_: sidecar, the word ADR-011 gave and ADR-433 retired from every name of ours, which settled records keep as written
_Renders as_: **container** where Vespera runs it; where Docling or Ollama runs on another machine, **Docling**, **Ollama** or **the services**, never container.
_Not to be confused with_: the containing document of a **containment**, and a file format's container, as of a video (ADR-168), which keep the word.

**Invocation account**:
The one file an invocation that started the job wrote for a hosted model to read, in the working directory's `logs` folder (ADR-270): each step and how it ended, durations, counts, progress lines, and a failed step's exception types, built from typed values and an allow-list (ADR-198). No invocation writes it: the invocation report's copy, `logs/report-<invocation>.json`, replaces it, and the class that wrote it hands the counts to the report (ADR-362 §4). A file an earlier version wrote stays where it lies, and nothing reads it.
_Avoid_: run summary, summary

**Invocation report**:
`report.json` at the top of the working directory: the one machine-readable account of how the invocation in hand, or the last to end, stands, rewritten as it goes by every `vespera run`, `vespera label` and `vespera publish` that holds the working-directory lock, and copied at each write to `logs/report-<invocation>.json` (ADR-362). It holds the invocation, whether a display is present and what was opened, each step, the gates and the value each wants, the refusals, the faults by type, the counts, the closing line, the next value, the analysis reports with their headline numbers and the files written: paths, counts, verdicts by kind and the jar's own lines, never a document's text. It carries a `format` number, raised by a change that breaks a reader, and a reader refuses one it does not know. The single source: `report.html`, the control panel's view of an invocation and the command's last line are drawn from it.
_Avoid_: run report (a run is one stage's), summary, status file, progress file, dashboard, log (the word for `vespera.log` and for a file of the corpus)
_Not to be confused with_: an **analysis report**, a page a step writes to read a value off; the **invocation account**, which its copy replaces.
_Renders as_: **report**, in prose written for the operator.

**Analysis report**:
One of the twelve pages a step writes in the working directory for the operator to read a value off, `format-mix.html` to `cluster-page-sizes.html`, eleven through `ReportPage` (ADR-130) and `cluster-page-sizes.html` through `deliverable`'s `Html`, and, beside each, `<name>.json` holding everything its page shows, its numbers and its rows, from which the control panel draws it natively in a tab of its own, in its Reports window, the page staying for opening outside Vespera (ADR-362, ADR-414). The invocation report links each and copies its headline numbers alone.
_Avoid_: stage report, review page, and report alone in a name added from ADR-362 on, `report` being the invocation report's rendering for the operator (so its identifiers read `analysisReport`, `analysisReports` and `analysis-report-<name>`). The names ADR-130 and ADR-344 gave before this term, `ReportPage`, `Reports` and the window's Reports section, stay.

**Report template**:
The Mustache template `report.html` is drawn through from the invocation report, after each write: the jar's own, or the file `vespera.report.template` names, read through a collector that reaches a map's keys and nothing else, so it reads the report and cannot run code (ADR-362). A template that cannot be used is one warning, and the jar's draws.
_Avoid_: theme (the website rendering's), skin, page template
_Not to be confused with_: the website rendering's theme, shipped inside it (ADR-333).

**Display present**:
Whether a window can open for this process, asked of the system once at start: on Windows, the process's window station is visible; on macOS, the window server answers; elsewhere, `DISPLAY` or `WAYLAND_DISPLAY` is set and not blank; and never with `--headless` first (ADR-362). It decides whether the jar started with no argument tries the control panel's window, and what the invocation report says of what was opened. A graphics card plays no part.
_Avoid_: GPU, graphics card, headed, GUI mode, desktop mode, interactive

**Progress page**:
The four HTML pages `vespera run` rewrote in the working directory while it ran, `progress.html` and its three tabs of detail, `progress-steps.html`, `progress-samples.html` and `progress-runs.html`, and the page `vespera label` wrote under the first's name, each reloaded by a script (ADR-265 to ADR-269, ADR-324, ADR-327). No invocation writes them: `report.html`, drawn from the invocation report through its template, replaces them, and the sampling of the job they were drawn from, its steps' states and counts, the samples behind the charts and the runs, is handed to the report (ADR-362 §6). A file an earlier version wrote stays where it lies, and nothing reads it.
_Avoid_: dashboard, monitor, status page

**Leg**:
One of the four runs of steps the report's timeline folds the job into, each drawn as one bar from its steps' first start to their last end with a state read off theirs, and opened on its steps (ADR-324, ADR-392, ADR-394): deduplication, the census to content redundancy; relevance, seed extraction to the relevance floor; clustering, the clustering and the relevance report, which the job runs after it; generation, the arrangement and generation. Each name is a noun of what its leg does. The control panel's cockpit folds its steps into the same four, each one bar of how far its steps have got with the same state, from a copy of the table a test holds to the report's legs (ADR-361, ADR-362), and beneath an open leg's bars a chart of each of its steps (ADR-432). A way of drawing the job and nothing else: it judges nothing, mints no run and records nothing, and its boundaries are a stage's but one, inside stage 5.
_Avoid_: phase (the Stage entry's rejected word), stage (there are seven, and a leg spans several or splits one), group (a cluster's rendering), section, fold (what the page does to a leg)
_Renders as_: its own name, and **part** in prose written for the operator.

**Legend**:
What a chart carries to say which line is which: a swatch in the colour the chart draws the line in, beside the line's name. A chart of two lines or more has one; a chart of a single line has none, its title naming the line (ADR-268 §7, ADR-365 and ADR-382 for the control panel's charts). Not a leg, which groups steps, and not a caption, which says what the chart is for.
_Avoid_: key, caption, leg (the Leg entry's), "legenda" (the Italian the operator says it in)
_Renders as_: **legend**.

**Control panel**:
The JavaFX window inside the Vespera jar, opened by starting the jar with no argument, that starts one invocation at a time as its own child, from the jar it runs from, shows how it goes and how it ended, and stops it by ending its process (ADR-278, ADR-342). It starts nothing as its window opens: it checks the Docker daemon, the Docling and Ollama containers at the addresses its Services fields show, and the two models in force, in a list in its header, every 5 s and at once after a start, a shut-down, a download or its child's end, asking no command into a stopped WSL distribution; its *Start Docker* button starts the engine and the containers on this machine as `vespera run` does, for what those fields show, on Windows first writing `.wslconfig` where none is there, and downloads a missing model where pulling is on, in a panel of its own; and Run waits until the daemon, Docling and Ollama answer (ADR-430, ADR-421). Where the GPU image cannot start because Docker has no nvidia runtime, or the card is not NVIDIA's, *Start Docker* asks whether to use the CPU image, which starts new runs from extraction on, or to install the NVIDIA Container Toolkit, listing every command it runs as root, and on Linux asks for the password `sudo` wants in a field that does not show it, hands it to `sudo` on its standard input for that install alone and keeps it nowhere; its header says, for the GPU image, whether Docker has that runtime (ADR-445, ADR-483). A container is on this machine where its host resolves to one of this machine's addresses, for every entry point (ADR-430). It stops the containers as it closes, and the containers and then the engine on its *Shut down Docker* button (ADR-390). What a control is for it says in a caption on mouse over, never as text in the window (ADR-430). A start of the jar with any argument is the command line, and `--headless` as the first argument never opens the window (ADR-342). It listens on no port and serves nothing. A report opens in a tab of its Reports window, a window of its own, never in a browser, and a link inside one to a file that is no report is handed to the operating system (ADR-344, ADR-414). It runs the command as shipped (ADR-278), judges nothing, and passes a value only where the operator set it or the child would otherwise read another; each field starts from the launch values, the environment, `.env`, the GPU image or `application.yaml` in the folder beside the jar, and says which (ADR-344, ADR-397), and the working directory it passes is the row chosen in its list, the folder a system property, a variable or the line of a file beside the jar names among them, as `--db-dir` and as the system property `vespera.working-dir`, its child inheriting no variable that names another (ADR-340, ADR-345); where none names one, none is used, and with no row chosen it starts nothing (ADR-436). A publish it starts inherits no `VESPERA_CONFLUENCE_*` variable, its four plain values being the profile's alone, and a publish to Confluence is given the API token the operator types in a masked field as it starts, in that child's environment alone and kept nowhere, which is no authentication (ADR-359). Before asking, it checks those values by the jar's rule, read from the profile as last drawn: a missing email is asked beside the token in one dialog and saved in the profile before the publish starts, and a missing site, space or parent, or a parent named twice, disables Confluence's box, unticked, a line beside it naming the key to set in the Profile window (ADR-487). The tree of its sidebar's Folders section writes the profile's folders not walked, with the folders not relevant listed beneath it, and Publish offers a box for each destination drawn in a deliverable whose writing is finished, the one the last `vespera run` reached or an earlier one chosen, or, in a working directory that keeps no report of a run, in any deliverable there, or in a deliverable folder chosen that no kept report names, its writing finished or not, which it publishes by `--deliverable` after asking once; it never starts `vespera serve` (ADR-345, ADR-432, ADR-439, ADR-479, ADR-486). It holds no tabs: the output spans its main column above the four legs, the status line of the invocation it watches stands in its header while that runs, and the rest of an ended invocation's report in its ending panel (ADR-432). What the next invocation wants it reads from `next-invocation.properties`, which the jar writes with the closing line, and never from the line's words (ADR-294); the steps from `report.json`, which the jar writes (ADR-344, ADR-362), folded into the report's four legs (ADR-361), and beneath each leg's bars a chart for each of its steps but the seed-corpus comparison, which counts nothing and draws none, the leg's other charts closing up (ADR-477), from the `chart-step-<step>.json` files the jar keeps beside it, frozen and dimmed with the time it finished once its step has, the day before it where that is not today, embedding scoring's counting the tokens the runtime reported for what it embedded and giving their total in its title once frozen (ADR-478), written empty as each job of `vespera run` begins and kept across restarts until the next one does; a step the job finds finished under the same run as it begins, in an earlier invocation or in the first job of an invocation that goes on once more (ADR-470), drawn frozen from the chart the jar kept under that run, `charts/<run id>/chart-step-<step>.json`, as it froze in the invocation in which the step finished, saying so in words where no chart of it was kept, and a step that reported no count saying so, with the database's size in its header (ADR-382, ADR-418, ADR-432, ADR-438); it draws each analysis report natively from its JSON, with no `WebView`. What applies where the profile names nothing it reads from the effective values, and shows the presets with no profile key read-only in Command options, a list for each run they enter (ADR-428); each value of the profile it edits in a form filled from what the file states, each with its provenance filled in (ADR-343), a save of `profile.yaml` making a working directory that is not there and a file not in the jar's form shown, and repaired only where a repair loses nothing (ADR-330).
_Avoid_: console (the jar's standard output, ADR-093), launcher (ADR-158; the Docling image's `launcher.py`, ADR-179), GUI, dashboard, front-end, app, UI, wrapper. Also "panel" alone, in a name of ours.

**Output panel**:
The part of the control panel's window that shows what its child writes to standard output, standard error merged in, as text the operator selects and copies; from a press of *Start Docker* or *Shut down Docker* until the next child, what that start or shut-down logs instead, a line at a time as it is logged (ADR-437), the NVIDIA Container Toolkit's install among a start's (ADR-445). It holds the last 10,000 lines of what it shows, where there are more its first line saying how many are not shown, and its *Open the output file* opens the whole output file once it shows one (ADR-456).
_Avoid_: console, console panel (the console is the jar's standard output), output tail, log view.

**Ending panel**:
The part of the control panel's window, the *Last invocation* tab beside the output's *Output* tab (ADR-454), that says how the last invocation of the working directory chosen ended and why: the window's own child's ending once it ends, else the one its `report.json` records, dated, whichever way it ended, failed or refused, a defect of the control panel, stopped by the operator, ended, or, for an earlier report that never ended and that nobody holds, ended without its last write; nothing where that working directory never had an invocation (ADR-417); and while one runs, the window's own or another process's, the ending it showed before, kept as drawn and read nowhere again, under a heading saying it is the previous invocation's, its tab titled *Previous invocation* (ADR-460). It reads the invocation report's refusals, faults and closing line and the exit code, and, where the child wrote no report of its own, its last line of output; it words no advice of its own. It also shows that report's gates with their keys, its next value and the files it names, and has no Open report (ADR-432). Where the working directory chosen holds a `logs` folder, its *Open the logs folder* hands that folder to the system's file manager; it copies nothing to the clipboard (ADR-457).
_Avoid_: error panel, status panel, why panel, banner, toast, popup, alert, notification. Also "panel" alone, in a name of ours.
_Not to be confused with_: `outcome`, the one line the last action said, and the header's `child` line, both of which stay.

**Profile window**:
The control panel's window of its own in which the operator edits `profile.yaml`, one form of every key, opened from the Profile section, the first of the sidebar, and apart from the cockpit, which it neither blocks nor is held above; there is one at a time, and closing it, or the control panel, with an edit unsaved asks whether to save it (ADR-389). Not the profile itself, which is the file, and not the Seed folder section, which edits one key of it in the cockpit.
_Avoid_: Profile tab (what ADR-344 called it, before ADR-389), profile dialog, profile popup, profile editor. Also "panel" alone, in a name of ours.
_Renders as_: **Profile window**.

**Launch value**:
A value the control panel passes when it starts an invocation, remembered per user: the corpus root, the working directory, the deliverable root, the Docling image, Docling's and Ollama's addresses and the label model, each keyed by the jar's own property (ADR-292). Not a profile value: it names where things are on one machine, and judges nothing about a corpus.
_Avoid_: parameter, setting, config

**Preset**:
The value of a technical choice that ships in `application.yaml`, in its shipped copy, in place of a constant of the code, where a machine's own configuration, the file beside the jar among it, may override it and, for one a record gives a profile key, the profile does (ADR-298, ADR-330, ADR-397). Not a measured floor: a floor read off a corpus ships unset, pointing at its measurement. One that decides what a run produces enters that run's identity, written only where it differs from what runs were minted under before it was a preset, or as an identity already named it, so that introducing it moves no recorded configuration.
_Avoid_: knob, tunable, parameter, option
_Not to be confused with_: a **launch value**, which names where things are on one machine; the **profile**, which is authored per corpus; Docling's `ocr_preset`, a name docling-serve resolves, which Vespera names on every conversion from the preset `vespera.docling.ocr-preset` and never leaves to docling-serve's `auto` (ADR-090, ADR-330).

**Effective values**:
What `effective-values.properties` says, which the jar writes for the control panel as an invocation starts: what would apply where the profile names nothing, each with where it came from, from a closed list holding no credential and no path (ADR-330). What lies beneath the profile, never what the profile names; what is in use is the profile's value where it names one, and this where it does not.
_Avoid_: current settings, resolved config, runtime config

**Folder beside the jar**:
The folder the Vespera jar lies in, which holds the configuration Spring reads, `application.yaml` and the operator's optional `application-local.yaml` over it, and the files the containers start from, `compose.yaml`, `compose.gpu.yaml` and their `docker/` build context (ADR-397). A run from compiled classes, an IDE's or a test's, takes the folder above them, where the build writes the jar. `--spring.config.location` or `SPRING_CONFIG_LOCATION` moves where Spring reads; the compose files are read here whatever it names.
_Avoid_: install folder, home folder, config folder
_Not to be confused with_: a working directory, which holds one corpus's database and `profile.yaml`; the current directory, which the folder is only for a code source that is neither a jar nor compiled classes.

**Shipped copy**:
The jar's own copy of a file of the folder beside the jar, carried under `beside-the-jar/`, where Spring's configuration loading never reads, so that the jar carries no configuration Spring reads (ADR-397). It is written beside the jar where the file is missing, and as `<name>.new` beside a file that differs from it, which is never written over; the jar says which keys differ, or for a file of the build context that its bytes do, in its log and in the control panel. `application-local.yaml` has none.
_Avoid_: template, default config, bundled config

**Release version**:
The version of Vespera itself, SemVer `MAJOR.MINOR.PATCH`, computed for each push to `main` from the previous `v` tag and the bump each decision record merged since it names, and tagged by the release workflow; a build of any other commit is named by git, `<previous tag>-<commits since>-g<commit>-SNAPSHOT`; the jar reads it from its manifest, and says `unknown` where none names one (ADR-431, ADR-444). Provenance only: `vespera --version`, the control panel's title, `report.json`, the deliverable's marker and the foot of each tree's top page show it, the ledger keeps each that minted or continued a run in `run_release`, and it enters no run id, configuration consumed, implementation version or cache key.
_Avoid_: build version, app version, product version
_Not to be confused with_: a stage's implementation version, the last commit touching its modules, which a run id is hashed from (ADR-058); a module's schema version (ADR-059); `report.json`'s `format`.
_Renders as_: **version**.

### Output

**Synthesis doc**:
A generated document that makes a set of survivors coherent by connecting them. Not a per-document summary — summarising each survivor separately reproduces the heap with an extra layer.
_Avoid_: summary, digest, abstract

**Topic overview**:
The short writing stage 6b puts at the head of a topic's page: one call for each topic over the synthesis docs of its written clusters, every sentence citing a cluster by its number among the topic's clusters, and every number one the call sent (ADR-396, ADR-402). Synthesis over synthesis, accepted for a topic alone; nothing of the kind sits above the topics (ADR-113). Turned down for its citations, it is asked once more by a question with one fixed paragraph added; turned down then, or by another check, the topic's page carries a sentence in its place and the fault is recorded against the topic, and no repair pass asks it again.
_Avoid_: summary, digest, abstract, introduction, topic synthesis doc (a synthesis doc reads documents, and an overview reads synthesis docs)

**Arrangement**:
The shape stage 6a gives the survivors: topics at the top, each survivor under its winning topic, and clusters beneath them within each topic, with subtopics between the two where a topic is crowded, and no other level (ADR-396, ADR-406). An order over survivors, never a copy of them — a document is arranged where it belongs, not moved there. Ordered in both senses: the levels are a structure, and each level is also a sequence, chosen rather than inherited from the filesystem. The sequence is part of what the operator approves at the gate, so nothing downstream re-sorts it; the topics, the subtopics, and their names are shown there read-only, as topic › subtopic › clusters, and are neither approved nor edited. Code is not arranged: it is not a survivor, and is held in code sets instead (ADR-284), which the deliverable copies whole under `code/` (ADR-296).
_Avoid_: page tree, hierarchy, taxonomy (the topics, listed in the profile or inferred from the seed set's passages, are topics whichever they are, ADR-435; the arrangement is the shape they and the clusters give the survivors)

**Cluster label**:
What stage 6a calls a cluster: derived from the cluster's own members — the title of its highest-scoring document, and how many documents it holds. Derived rather than written, so it exists before anything is generated and can be checked against a document anyone can open. Never unique and never edited by hand: a cluster is identified by its ordinal, not by what it is called.
_Avoid_: cluster name (a cluster has two, and the word chosen says which), heading

**Cluster title**:
What stage 6b calls a cluster in the deliverable: written by the model that read the whole cluster, as the head of the synthesis doc it belongs to. A cluster whose synthesis doc could not be generated shows its label instead.
_Avoid_: cluster name, cluster label (the label is derived and 6a's; this is generated and 6b's)

**Citation**:
How a synthesis doc points at a document it was written from: an ordinal into the documents that call sent, rendered in the deliverable as a link to that document's entry in the membership list on the cluster's page. Minted by Vespera for one call rather than written by the model, so a fabricated one is out of range rather than merely wrong. What it points at is never an occurrence id: the reader follows it without a database.
_Avoid_: reference, source, footnote

**Picture**:
Something visual that Docling found inside a converted document and returned among its `pictures`, with its pixels where the response carries them. It comes along with its document and is shown under that document's membership entry, never judged on its own: survival stays a fact about documents (ADR-149). In the HTML tree it is shown inline on its cluster's page, its bytes written into it, and written into no file of its own (ADR-286); in the Confluence rendering it keeps its name, and there it is written into a file of its own, the picture's file (ADR-314); in the website rendering it is inlined as in the HTML tree (ADR-333). A standalone image file is not a picture. It is a document whose format is an image, or, inside a generated tree, code (ADR-284); where its copy is a PNG or a JPEG, its entry shows that copy inline (ADR-286).
_Avoid_: image (the word for a standalone image file, and for Markdown's image syntax), figure, illustration, attachment (Confluence's word for a file on a page, appearing only in code spans such as `ri:attachment`)

**Furniture picture**:
A picture whose bytes recur among the pictures of the documents a tree lists, in two documents or twice in one, or that Docling placed in its page furniture (ADR-149). A picture whose bytes do not recur is furniture too when it is a near-copy of any other picture the documents the tree lists carry, in the same document or another, within 2 pixels in width and height and 2 bits in difference hash, or when it repeats at one place in its document, on another page with each edge of its box within 3 points and its difference hash within 8 bits (ADR-150). It is left out of the deliverable. Like boilerplate, its recurrence is a fact about how documents are produced rather than about what they say, but it is decided over the documents the tree lists rather than over the corpus, and by the pictures' bytes, pixels and places rather than by shingles.
_Avoid_: logo, decoration, chrome, boilerplate (boilerplate is text, measured corpus-wide)

**Cluster fault**:
A cluster stage 6b could not write a synthesis doc for: the call came back, and what came back did not survive checking. What came back includes the serving engine's count of the question and its refusal of it, not only an answer — so a cluster none of whose documents the engine counts inside the room — the window less what is kept for the answer — faults, having been asked about (ADR-166). Recorded against the cluster, never against its documents — nothing is wrong with them, and nothing is removed. The deliverable keeps the hole, headed by the cluster's label.
_Avoid_: error, failure, skipped cluster, verdict (a verdict is about a document, and it removes one)

**Repeated fault**:
A cluster fault recorded where a fault already stood against the cluster under its generation run when it was asked again, both answers turned down by a check on what the answer wrote: it ran out of room, did not come back in the shape asked for, or cited outside what it was given (ADR-319). A question longer than the room is never one, since the same question is the same length each time. An invocation whose walk turns a cluster down for the first time asks it once more before it ends, where nothing unsendable and no question longer than the room stands, so a cluster turned down twice in a row in one invocation is one (ADR-479). Once the walks have gone through every cluster, not stopping on five turned-down answers in a row, found nothing unsendable, and every fault standing under the run is one, the generation step is recorded finished and each such cluster stands without writing: no later invocation of that run asks it again.
_Avoid_: persistent fault (persistence is the database's word), permanent fault (a generation run of other settings asks the cluster afresh), stuck cluster
_Renders as_: the line ADR-319 gives it, beneath the sentence ADR-174 gives its kind.

**Counting call**:
The call stage 6b makes before it asks for a cluster's writing: the same question, asking for one token of answer, sent so the serving engine says how long it counts the question to be, or refuses it as too long. Its answer is never read. What the writing call then carries is the longest run of the closest documents the engine counted inside the room: the window, less what is kept for the answer (ADR-166). Not a measurement — it renders nothing and leaves no row — and not a retry: it comes before any answer exists.
_Avoid_: probe, dry run, tokenize call, measuring call (a measurement is a verdict-free pass over the corpus)

**Repair pass**:
A re-run of generation that finishes what an earlier one left behind: the clusters it never reached, and the clusters it could not write. It asks the same question again and is never shown what went wrong before, so nothing is corrected — only completed, and each pass is smaller than the one before it. A pass that goes through every cluster and leaves only repeated faults standing, and nothing unsendable, is the last under its run (ADR-319). An invocation makes one of its own: where its walk turned clusters down for the first time and nothing else keeps the step unfinished, it walks once more over those clusters alone before it ends, and never a third time (ADR-479).
_Avoid_: retry, regeneration, repairing a synthesis doc (a synthesis doc is written or it is not; nothing edits one)

**Publication-ready artifact**:
The pipeline's terminal state, and the deliverable: the arrangement, the synthesis docs written over it, and a listing of the survivors it arranges, a page for each cluster beside its copies — every source and link staying on its page or in the tree (ADR-286), handed over as files. It carries a verified copy of each surviving original it lists, checked against the key stage 2 recorded, so every link lands inside it (ADR-274). The files are written; nothing in this project carries them to a destination but a publish, which delivers a plugin's rendering to each destination it names: the Confluence rendering to the operator's Confluence Cloud site (ADR-308) and the website rendering to the website (ADR-333), a publish to `retrieval` sending nothing (ADR-434), and never the HTML tree itself. Which outputs it holds is the profile's `outputs` (ADR-434). Publication is the state they are handed over in. It also carries the code stage 1 kept apart, each code set copied whole under `code/` in its own layout and listed in `code.csv` (ADR-284, ADR-296); nothing is written over code, and no code reaches the website (ADR-333). At its top lies its **tree ledger**, the record of what it was drawn from, which no publish carries (ADR-429).
_Avoid_: the wiki, the Confluence output, the export

**Deliverable language**:
The one language a generation run's deliverable is in: the language the model is asked to write each cluster's title and synthesis doc in, and the language every fixed word of the HTML tree, the Confluence rendering and the website rendering is drawn in (ADR-321, ADR-333). The profile's `deliverableLanguage` names it, `en` or `it`; unset, it is English. It is also the language the topic names are written in before the arrangement gate, so it joins the arrangement run's identity as well as the generation run's: the same clusters in the other language are another arrangement, approved again, and another generation run with a tree of its own (ADR-407). What is written for the operator outside the tree, and every name of ours inside it, stays English whatever it is. Not the language stage 2 detects in a document.
_Avoid_: locale, output language, target language, publication language (publication is the state the deliverable is handed over in), translation (nothing is translated)

**Confluence rendering**:
The second rendering of the deliverable, which stage 6b draws beside the HTML tree in Confluence's storage format, as files a publish sends to the operator's Confluence Cloud site (ADR-301, ADR-308, [#610](https://github.com/algernon28/vespera/issues/610)). Its pages are the root page, the index's counterpart, a page for each topic, its overview above the table of its clusters, or of its subtopics where it is crowded, a page for each such subtopic (ADR-396, ADR-415), and a cluster's page for each cluster. A cluster's page carries its copies as files (ADR-313), and each picture it shows as the picture's file (ADR-314). It is drawn by stage 6b, and sent only by a publish: nothing else in this project sends it. A plugin draws and delivers it, and a drawing of it that does not finish leaves the HTML tree whole and a publish to it refused until a drawing finishes (ADR-333). It lies under `confluence/` at the tree's root (ADR-312); what each page holds is left to later tickets of map [#604](https://github.com/algernon28/vespera/issues/604).
_Avoid_: Confluence output, Confluence export, export, the wiki, wiki export, space export, upload, Confluence tree, Confluence version

**Output**:
One of the things stage 6b may draw for a generation run: the HTML tree, named `tree`, or one plugin's rendering, named by the plugin's name (ADR-434). The profile's `outputs` names those drawn, the HTML tree, the Confluence rendering and the website rendering where it is unset; it is drawing, and enters no run's identity. A plugin that draws from the HTML tree is drawn only with it, and `vespera run` stops at its start where it is named without it. Not where an output is delivered: that is a destination.
_Avoid_: target, format, artifact (the deliverable is the publication-ready artifact, which holds the outputs drawn), export

**Plugin**:
A unit inside the jar, a Spring bean of a module of its own, that draws one rendering at stage 6b and delivers it to one destination on a publish (ADR-333). There are three: the Confluence rendering's, the website rendering's, and the retrieval plugin's, which reads retrieval records and draws them into one file (ADR-434). Compiled in, never loaded at run time, and chosen by the profile's `outputs`, which names each plugin drawn (ADR-434); one whose drawing does not finish stops alone. The HTML tree is none: it is the core a plugin that draws from it refers to, and its copies' checking stays with it.
_Avoid_: output (an output is what is drawn, the HTML tree or a plugin's rendering), adapter, target
_Not to be confused with_: a capability module, which a plugin lies in; a plugin of the Maven build.

**Destination**:
A place a publish delivers a rendering to: the operator's Confluence Cloud site, the website, or a store of the operator's, to which a publish to `retrieval` sends nothing, its file of retrieval records waiting to be imported, named on `vespera publish --to` by its plugin's name (ADR-333, ADR-434). Each plugin has one. Never where stage 6b draws, which is the deliverable root.
_Avoid_: target, output, sink, endpoint

**Website rendering**:
The third rendering of the deliverable, which stage 6b draws under `website/` at the tree's root: pages with navigation, a search whose index is drawn with them and a theme, its script and theme shipped inside it with nothing fetched, so that it works offline and on a synced copy, listed in `files.json` (ADR-333). It carries the entries and citations the other two carry, in the deliverable language, and names the HTML tree's copies without writing them. It is what a publish reads, and not a thing to open: its copies are not beside its pages until a publish puts them there. It is drawn from the HTML tree, so it is drawn only where the profile's `outputs` names `tree` beside it (ADR-434).
_Avoid_: the website (the folder, where this is the files stage 6b draws), HTML tree, static site, web export

**Website**:
The one folder `<working directory>/website/`, whose name holds no run, which a publish to it refreshes from the last drawing's website rendering, and which an operator opens, syncs or has `vespera serve` serve on loopback alone (ADR-333). It holds the pages, its search index and the copies: never code. What it holds beyond what its own publishes listed is the operator's, and stays. Vespera sends it to no remote host: remote reach is the operator's own sync or proxy. It carries the deliverable tree's marker, so no agent reads it (ADR-283).
_Avoid_: site (the operator's Confluence Cloud site), portal, web output, wiki, mirror

**Retrieval record**:
One unit of the deliverable a store for retrieval holds: a cluster's synthesis doc, a topic overview, or one passage of a cluster's member, its chunk's text as the chunk cache keeps it, each with its vector and its place, the topic, the subtopic, the cluster, the citations, the deliverable language and the generation run (ADR-434). Composed at stage 6b only where a plugin the profile's `outputs` names reads them, and handed to it beside the drawing of pages, never through it. Its id is its content key, the cluster's or the topic's key and, for a passage, the member's content hash and the chunk's ordinal, so the same place has the same id in every drawing; its vector is under the scoring run's embedder identity (ADR-228). The retrieval plugin draws them into `retrieval/records.jsonl` under the deliverable root, a line each, and sends them nowhere.
_Avoid_: chunk (the chunk cache's unit, which a passage's text is), document, embedding row, vector entry, export

**Publish**:
The one act by which this project delivers anything to a destination: `vespera publish`, which delivers the rendering of the generation run the working directory's last `vespera run` reached, once that run's writing is finished, to each destination `--to` names, one after another, and to the operator's Confluence Cloud site alone where it names none (ADR-333, ADR-393). Given `--invocation <id>`, it delivers instead the rendering of the generation run that earlier `vespera run` reached, from the tree at the output folder its report names, and replaces with it what a later publish sent; the control panel offers those as its earlier deliverables (ADR-439). Given `--deliverable <folder or generation run>`, it delivers instead the rendering in that one tree as it stands, for the generation run its marker names, whether or not a kept report names it: the rendering's own files decide whether it is sent, not the ledger, so a deliverable whose writing is not finished is sent too, with a line saying so (ADR-484); the control panel offers such a folder among its earlier deliverables where no kept report names its run, and not where a kept report says that run is not finished (ADR-486). To that site it sends the Confluence rendering, as pages under the one parent the operator names, updating in place what an earlier publish sent, one tree for each deliverable language whose pages are matched by their place, and moving to the space's trash the pages of that language's tree the rendering no longer has, never touching another language's (ADR-308, ADR-328, ADR-378); a tree an earlier version made is taken as a language's tree only where its root page holds the title that tree takes, and is otherwise left as it stands, a new tree made beside it (ADR-480); a tree's root page goes under the title the profile's `confluenceRootTitle` gives, `Vespera_<code>` by default, and a title changed in the profile retitles it in place (ADR-398), while a root page retitled on the site, its title neither the tree's nor the one the publish last sent it, has its tree left beside a new one, each page under it retitled with the root page's title (ADR-485). To the website it writes what has changed by digest, and removes what its own previous publish listed and the rendering no longer does. One destination stopping does not stop the next; each has its own closing line, the invocation exits 1 if any stopped, and publishing again resumes. It reads no document's text and is not a stage; no run id moves. Nothing else is said to publish: stage 6b draws, the control panel starts the command, and `vespera serve` serves.
_Avoid_: upload, export

**Page list**:
The file of the Confluence rendering that a publish reads, listing the rendering's pages and the files carried on them ([#610](https://github.com/algernon28/vespera/issues/610)). It is `confluence/pages.json`, a JSON list of the pages, parents first, each with its stable key, its parent's, its title, its body and its files, sizes and digests (ADR-312, ADR-316).
_Avoid_: manifest (the deliverable's `documents.csv`), index (`index.html`, whose counterpart is the root page), load plan, sitemap, table of contents

**Seed partition's page**:
Retired by ADR-396, with the seed partition. It was the Confluence rendering's parent page for one seed partition, under the root page and over the pages of its clusters ([#610](https://github.com/algernon28/vespera/issues/610)). The HTML tree gave a seed partition a heading on the index and a folder, and no page (ADR-274 §1.4). In its place a topic has a page: in the HTML tree the topic's overview is that page, and on Confluence the overview sits above the table of the topic's clusters (ADR-396).
_Avoid_: partition page, section page, category page, folder (Confluence Cloud's folders, ruled out by map [#604](https://github.com/algernon28/vespera/issues/604))

**Cluster folder**:
The folder of the deliverable a cluster's pages lie in, `<topic>/<cluster>/`, or `<topic>/<subtopic>/<cluster>/` where its topic is crowded, named with the cluster's place in its topic's one sequence and the slug of its cluster label (ADR-112, ADR-280, ADR-396, ADR-415). It holds the cluster's page or pages, `index.html` and, where the cluster is past `clusterPageByteCeiling`, `index-2.html` on (ADR-303), and the copy of each of the cluster's survivors, and nothing else: the pictures a page shows are inlined in it (ADR-286). Its counterpart under `confluence/` holds the cluster's page bodies and its pictures' files, and no copy (ADR-312, ADR-314); its counterpart under `website/` holds its pages, and no copy until a publish writes them into the website (ADR-333). A rendering, like the label it is named from: never the cluster's identity.
_Avoid_: group folder (group is how a cluster renders for a reader, never a name of ours), page folder

**Cluster page**:
An HTML file of a cluster folder in the HTML tree that lists the cluster's membership: `index.html`, the cluster's first page, and, where the cluster's one-page size, the bytes of its page written whole, pictures inlined, is greater than the profile's `clusterPageByteCeiling`, `index-2.html` to `index-<N>.html`, each holding the next entries in membership order (ADR-286, ADR-303). Unset, a cluster has one page. The writing stands on the first page alone, and every page links the first, the previous, the next and the last. The index links the first page.
_Avoid_: part (a conversion in parts, ADR-178, and a `.part` file being written), segment, chunk, sheet, cluster file, subpage
_Renders as_: **page**, and **pagina** in a deliverable whose language is Italian (ADR-321)

**Copy**:
A survivor's file, byte for byte as stage 2 read it, put in its cluster folder under its original's own file name, made safe for every operating system and cut to 100 code units and, with `.part` after it, to 255 UTF-8 bytes, with its occurrence id added before the extension only where that name collides with another in the folder (ADR-280), and put there only once its bytes hash to the key stage 2 recorded (ADR-274 §2). Its name is worked out from the cluster's members, never by reading the original. Read from the archive, never written there, and recorded nowhere but in the tree. In the Confluence rendering it is a file on its cluster's page under the same name, its bytes the HTML tree's copy, never written a second time (ADR-313). In the website rendering it is only listed, and a publish writes it into the website, beside its cluster's pages under the same name (ADR-333). Not the "copy" of a representative occurrence: that is a file occurrence in the archive sharing a content identity with others, and a copy is the deliverable's, made whether or not the survivor has duplicates. Also a code set member's file, byte for byte, put under `code/<set>/` at its path below its code set's folder, each element of that path made safe and cut as a copy's name is, and put there only where its size and last-modified time, read before and after its bytes are streamed, equal what the walk recorded, no digest being taken (ADR-296): code is never hashed (ADR-277), and nothing in the tree rests on its content.
_Avoid_: duplicate (a file occurrence sharing a content identity), mirror, backup, export, the original (the file in the archive it was made from), attachment (Confluence's word for a file on a page)

**Copy outcome**:
What became of one survivor's or code set member's copy in one drawing of the tree: `copied`, `changed`, `gone`, `no-room` or `not-copied` (ADR-274 §2.3). `changed` is bytes that no longer hash to stage 2's key, or, for a code set member, a size or a last-modified time that differs from the walk's (ADR-296). A fact about that file, stated in its membership entry or the index's row of its code set, and in its manifest row; it fails nothing, removes nothing and writes no row of the ledger, and the next invocation tries every copy that does not stand again.
_Avoid_: copy status, copy error, copy verdict (a verdict is about a document, and it removes one)

### Cached artifacts

**Instrument**:
Anything whose version changes what a cached artifact means: the extractor, the chunker, the tokenizer, the embedder. Each carries an **identity** that keys the rows it produced, so a changed instrument mints new rows rather than overwriting the old ones — which is what lets two of them coexist for comparison. An identity is composed of what the instrument's runtime reports about itself plus what we asked of it, never of where it is served: two deployments answering alike are one instrument, and moving a port is not a change. It refuses a blank value, because an instrument that cannot say what it is cannot be told apart from one that can.
_Avoid_: engine, tool, model (each names one instrument at most, and "model" now names two different things — the embedding model and the generation model — so it never travels alone)

**Extraction cache**:
Stored extractor output, keyed so that an engine swap can never silently serve output produced by a different model. It keeps answers about the content only: a conversion, or a failure the converter blamed on the document. An answer the converter blamed on itself, or a timeout it reported, is never kept and never served, so the next read asks again (ADR-183).
_Avoid_: extraction results, parsed store

**Chunk cache**:
Stored chunk boundaries. Chunking is an artifact rather than a function here — determinism comes from persistence, because a calibrated threshold is meaningless against boundaries that move between runs.
_Avoid_: splits, segments
