# ADR-461 — An invocation computes each value it is not given, and stops only where one cannot be computed

> **Partly amended — see [ADR-470](0470-an-invocation-going-on-once-more-runs-a-second-job-its-report-running-between-the-two-the-sampler-holding-each-jobs-own.md).** Of *What this does not decide*, its first bullet: going on once more is a second job of the one invocation, its report running between the two jobs. The rest of this record stands.

- **Date**: 2026-12-05
- **Status**: accepted on 2026-12-05.
- **Release**: minor
- **Decided**: by the operator: that a `vespera run` given none of `boilerplateDocumentFrequencyFloor`, the relevance labels, `relevanceScoreFloor` and `arrangementApproved` goes from the census to the deliverable in one invocation, computing each (§1); that the boilerplate floor sits at the largest drop between the rows of stage 3's measurement, held between 0.2 and 0.8, and is 0.5 where there is no clear drop (§2); that the labels and the relevance floor are computed by the local model and ADR-197's rule (§3), and `arrangementApproved` is `auto` (§4); that a value the operator set always wins, and a computed one is written into `profile.yaml` with a provenance saying Vespera computed it and how, shown and edited in the Profile window as any value (§5); that an invocation stops only where a value cannot be computed, saying in plain words what it needs and that Run carries on from there (§6); that the cockpit outlines the row of the value wanted and scrolls it into view (§7); that every word the operator sees for a step stopped for a value is plain, on the steps' bars and legs, `report.html`, the Architecture window and the ending panel (§9); and that the release is minor. Under the operator's delegation: what a drop is, when one is clear, and what no rows give (§2); the provenance words (§2, §3, §4); which values are the operator's and which Vespera's, and that a value Vespera computed is computed again (§5); that the labelling happens at the relevance report and the invocation goes on from embedding scoring once where the floor it computed is not the one it scored under (§3); which stops remain and their words (§6); that the Profile window outlines the row too (§7); what the closing line says of the values computed (§8); the words of §9, and that `report.json` keeps `stopped at a gate` as data (§9.4); the classes and the tests.
- **Amends**: [ADR-080](0080-the-boilerplate-floor-is-a-gate-applied-before-signatures-are-computed.md), *An unset floor is a gate*: an unset floor is computed (§2), and only one the operator wrote that cannot be read stops stage 4. [ADR-088](0088-the-relevance-threshold-is-read-off-a-stratified-sample-of-sixty-labels-and-an-unset-floor-does-not-stop-the-run.md), *The engine does the arithmetic; it never writes the number*: `vespera run` writes it, by §3. [ADR-098](0098-getting-from-a-folder-to-a-curated-archive-is-four-invocations-and-the-operator-is-told-the-next-value-not-the-stage.md), *Four invocations*, and [ADR-107](0107-the-arrangement-gate-approves-a-named-6a-run-and-the-path-becomes-five-invocations.md), *Five invocations*: the path is one invocation where nothing stops it (§1). [ADR-197](0197-a-local-model-answers-the-relevance-questions-and-the-floor-is-a-rule-over-the-labels-so-no-document-reaches-a-hosted-model.md) §4, the floor's provenance, which §5 marks; §5, *Arrangement approval: it stays by hand*, which §4 replaces where the operator approves nothing; and §6's reason for an option and no key, *"a key would make an unattended `run` call a model"*: a `run` calls the local model where the floor is not set (§3). [ADR-317](0317-arrangementapproved-may-hold-auto-a-standing-approval-the-operator-writes-that-opens-the-gate-on-every-arrangement-this-invocation-arrives-at.md) §2, *The default is unchanged*: unset is computed as `auto` (§4). [ADR-294](0294-the-control-panel-learns-what-the-next-invocation-wants-from-a-file-the-jar-writes-with-the-closing-line.md) §2, what each closing line writes: the lines of §6 and §8. [ADR-442](0442-the-architecture-window-draws-the-reference-picture-and-lights-what-runs-from-what-the-cockpit-reads.md) §2's table, its row `relevance-report`: it calls Ollama, labelling the label file's documents, where §3 has it label. By §9, the words drawn for a step the report gives as `stopped at a gate`: [ADR-442](0442-the-architecture-window-draws-the-reference-picture-and-lights-what-runs-from-what-the-cockpit-reads.md) §5's word *⏸ at a gate* and its legend, and §3's line above the drawing once the command ended at such a step; [ADR-361](0361-the-cockpits-steps-fold-into-the-progress-pages-four-legs-and-its-copy-of-their-table-is-held-to-the-pages-by-a-test.md) §3 and §4, the word a step's row and a leg's summary draw; [ADR-393](0393-a-working-directory-is-named-for-its-corpus-root-and-day-chosen-from-a-list-and-publish-takes-what-the-last-run-reached.md) §5, the state in the Folders list row's `legReached`; [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §8, the ending panel's line of each gate; [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §5, `report.html`'s steps and its section of the gates, and [ADR-324](0324-the-timeline-of-the-steps-folds-into-four-legs-each-one-bar-open-where-the-job-is-and-a-fold-outlives-the-reload-in-the-pages-address.md) §3, the timeline's state of a step and a leg; neither `report.json`'s value nor any rule of a leg's state or of which legs are open. `CONTEXT.md`'s **Profile**, *"Authored by a person, never guessed at"*, and **Gate**, *"leave it unset and the run ends there"*: by §5 and §6.
- **Keeps**: [ADR-197](0197-a-local-model-answers-the-relevance-questions-and-the-floor-is-a-rule-over-the-labels-so-no-document-reaches-a-hosted-model.md) §2, §3 and §4's rule, what the model is told, a person's label always winning, and the lowest relevant score; §6's refusals, which stop §3's labelling as they stop `vespera label --auto`; [ADR-264](0264-the-private-paths-guard-refuses-only-what-reads-or-writes-outside-the-allow-list-and-a-working-directory-is-open-as-the-place-it-lies-in.md) and `AGENTS.md`: a label, a floor and an approval are the operator's or a local model's and Vespera's rule, never an agent's. [ADR-260](0260-a-shingle-reaches-the-boilerplate-floor-by-exact-decimal-arithmetic.md)'s exact arithmetic and [ADR-262](0262-stage-3-writes-the-page-the-boilerplate-floor-is-read-off.md)'s page, which the floor is still read off by an operator who sets it. [ADR-120](0120-a-profile-values-type-is-its-keys-and-an-unreadable-value-is-a-third-state-beside-unset.md), an unreadable value a third state, never computed over. [ADR-343](0343-the-note-saved-with-a-profile-value-is-filled-in-for-the-operator-set-in-the-control-panel-or-the-provenance-already-saved-and-a-value-changed-under-its-old-note-is-saved-with-the-filled-in-one.md), a value saved in the control panel saved with *set in the control panel*. [ADR-154](0154-a-stage-reads-the-upstream-run-this-invocation-arrived-at-and-an-approval-opens-only-this-invocations-arrangement.md) §2 and ADR-317 §1, `auto` opening on this invocation's arrangement alone. [ADR-047](0047-the-pipeline-never-blocks.md): nothing waits for a person. [ADR-361](0361-the-cockpits-steps-fold-into-the-progress-pages-four-legs-and-its-copy-of-their-table-is-held-to-the-pages-by-a-test.md)'s legs and the job's fifteen steps, §2's copy of the report's rule, §4's bar full for a step stopped at a gate and §5's legs open; [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3, `report.json`'s values and format; [ADR-387](0387-a-step-still-running-in-the-report-of-a-child-that-ended-is-drawn-stopped-or-failed.md) §1, a step still running in the report of a child that ended, whose words §9 does not touch; [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md), a step's bar and its percent. Observe before enforce: a value is computed from its measurement, never before it.
- **Read with**: [ADR-329](0329-vespera-pulls-into-ollama-at-the-step-that-needs-it-a-model-ollama-does-not-serve-and-never-pulls-one-it-serves.md), by which the label model is pulled at the step that needs it; [ADR-374](0374-every-text-line-and-marker-of-the-window-its-charts-and-each-analysis-reports-native-view-stands-at-aa-in-both-themes.md), whose contrast the outline of §7 meets.

## Context

**A run stops at each value it lacks and asks for it.** Four stop the path the README tabulates: `boilerplateDocumentFrequencyFloor` before stage 4 (ADR-080), the relevance labels and `relevanceScoreFloor` once stage 5 has written the label file (ADR-088), and `arrangementApproved` before generation (ADR-107). Each ends the invocation with a line of the shape *"… Next: write X into profile.yaml, and run again"*, and the control panel draws the value with a Save. An operator new to the tool reads that as a fault, and has to carry a number by hand from a read-only report into a field.

**Three of the four already have a rule or a reader that can supply them.** `vespera label --auto` has a local model label the sample and sets `relevanceScoreFloor` by the rule that loses no documentation, writing it into `profile.yaml` with its provenance and never over a person's value (ADR-197 §4). `arrangementApproved: auto` opens generation on whatever arrangement the invocation arrives at (ADR-317). The boilerplate floor has a measurement and no rule: stage 3 writes `document-frequency.html` (ADR-262), one row a share of the documents measured, rounded down to the hundredth, with the passages found in that share, the fewest documents any of them is found in, k, and the documents measured, N. A passage is boilerplate where it is found in at least `ceil(floor × N)` documents, taken in exact decimals (ADR-260), so a floor equal to a row's share marks that row and every row after it, and none before.

**What a boilerplate floor separates.** A footer, a disclaimer and a stock sentence sit on rows of high share, few and far apart; text quoted between documents sits on the rows of low share, which follow one another a hundredth apart. On the page the two are told apart by the gap above the low rows: shares of 0.95, 0.42 and 0.38, then nothing down to 0.06, put the floor at 0.38, catching the footer, the disclaimer and *please find attached* and not a clause quoted in 6% of the documents. Measured as a difference, 0.95 to 0.42 is the wider gap; measured as a ratio, the gap from 0.06 to 0.38, six times, is the widest, and 0.42 to 0.95 is twice. Document frequency is read in ratios: 6% and 38% are a different kind of passage, 42% and 95% the same kind.

## Decision

### 1. One invocation, by default

**A `vespera run` whose profile holds none of the four goes from the census to the deliverable in one invocation.** Each value it needs and the profile does not hold is computed at the step that needs it, written into `profile.yaml`, and the invocation carries on:

| Value | Computed at | From | By |
| --- | --- | --- | --- |
| `boilerplateDocumentFrequencyFloor` | stage 4a's start, before a run of stage 4 is minted | the rows of the content census this invocation arrived at, over the shingle window stage 2's run was minted under (`DocumentFrequency.shares`) | §2 |
| the relevance labels, and `relevanceScoreFloor` | the relevance report, once it has written the label file | the label file's documents and the labels recorded for the seed set | §3 |
| `arrangementApproved` | the arrangement step, once it has arrived at an arrangement | nothing: it is `auto` | §4 |

`seedFolder` and `embeddingModel` are not computed (§6).

### 2. The boilerplate floor: the largest drop, held between 0.2 and 0.8

Over the rows `document-frequency.html` shows for the content census this invocation arrived at:

1. **The rows of share 0.00 take no part**: a share shown as zero has no ratio, and a passage in under 1% of the documents is under the lower rail whatever the rule gives.
2. **A drop** is between two rows next to each other in ascending order of share, the lower L and the higher H, and **is the higher's share divided by the lower's**, each share as the page shows it.
3. **The largest drop** is the greatest of them; of two equal, the one between the higher rows.
4. **A drop is clear where H's share is more than twice L's.** Rows a hundredth apart never make one: the most they make is 0.02 over 0.01, twice.
5. **The floor is H's share**, as the page shows it: rounded down to the hundredth and never up, so it marks H's row and every row after it as boilerplate and none before (the README's rule, ADR-260's arithmetic).
6. **The rails**: a floor under 0.2 is raised to 0.2, and one over 0.8 held to 0.8.
7. **No clear drop gives 0.5**: fewer than two rows above 0.00, or a largest drop that is not clear. **No rows at all**, no passage being found in two documents or more, N being 0 among them, **gives 0.5**, which marks nothing, there being no passage for it to mark.

The value is written as a decimal in plain notation, `0.38`, `0.2`, `0.8` or `0.5`, its provenance one of these, the shares as whole percents:

| Case | Provenance |
| --- | --- |
| a clear drop within the rails | `computed by Vespera: largest drop, between 38% and 6% of documents` |
| a clear drop over 0.8 | `computed by Vespera: largest drop, between 95% and 6% of documents, held to 0.8` |
| a clear drop under 0.2 | `computed by Vespera: largest drop, between 12% and 3% of documents, raised to 0.2` |
| no clear drop | `computed by Vespera: no clear drop between the rows of document-frequency.html, so 0.5` |
| no rows | `computed by Vespera: no passage is found in two documents or more, so 0.5` |

### 3. The relevance labels and floor: the local model and ADR-197's rule, at the relevance report

**Where `relevanceScoreFloor` is unset, or Vespera's (§5), the relevance report step, once it has written the label file, labels it and computes the floor**, as `vespera label --auto` does and under its rules:

1. **The label file holding a label typed and not recorded stops it** (§6), asking nothing, as ADR-197 §6 refuses `--auto`.
2. **The labeller's refusal is asked first** (ADR-197 §6), and the label model is pulled where Ollama does not serve it and pulls are on (ADR-329). A refusal, a model not served, or Ollama not answering stops it (§6); the labels recorded before it stopped are kept.
3. **Each document of the file no label is recorded for is put to the local labeller**; a label a person set, or a model set earlier, is not asked again. Its answers are recorded as the model's (ADR-197 §3), and the file is rewritten with every recorded label and who set it.
4. **The floor is ADR-197 §4's rule over the labels the seed set holds under the embedder identity this run scores with**, written with the provenance `computed by Vespera: the rule that loses no documentation, the lowest score among 41 relevant labels, 31 of them set by <labeller identity>`, `none of them set by a model` where none was. **No label saying relevant stops it** (§6).
5. **Where the floor written is not the one the scoring run was minted under, the steps after the relevance report do nothing in that job, and the invocation goes on once more from embedding scoring**, which arrives at a scoring run minted under the floor written, as one written by hand would, and on to the deliverable. Steps finished under a run already recorded are not done again (ADR-115). **Going on once more, it computes nothing again**, and no invocation goes on a third time.

`vespera label --auto` stays as ADR-197 has it, its floor's provenance the same words, ending `, by vespera label --auto`.

### 4. `arrangementApproved`: `auto`

**Where `arrangementApproved` is unset, or Vespera's (§5), and `relevanceScoreFloor` is set**, the operator's or computed, the arrangement step, once it has arrived at an arrangement, writes `auto` with the provenance `computed by Vespera: no arrangement was approved, so every arrangement is written over unread`, and generation opens on it as ADR-317 §1 has it. **Where `relevanceScoreFloor` is unset, because §3 could not compute it, `arrangementApproved` is not computed**, and nothing is written over a cut nobody made. An approval the operator wrote, a name or `auto`, is read as ADR-107 and ADR-317 read it.

### 5. A value the operator set wins; a value Vespera computed is computed again

**A value is Vespera's where its provenance begins `computed by Vespera`, or ADR-197's `set by the rule that loses no documentation`**, whoever wrote the line. **Every other value is the operator's**, an unreadable one among them (ADR-120), and nothing is computed over it: it is used as it stands, or stops the invocation as an unreadable value does today.

**A value unset, or Vespera's, is computed at its step in each invocation that reaches it**, from what that invocation arrived at, so a computed floor follows a new walk or a new sample; and at most once in an invocation. It is written into `profile.yaml` only where its value or provenance differs from what the file holds, holding the working-directory lock the invocation holds, every other key of the file left as it was.

**A computed value is a profile value like any**: the Profile window shows it, its provenance after *Where this value came from:*, and edits it. A value changed there is saved with *set in the control panel* (ADR-343) and is the operator's from then on; emptied and saved, it is computed again by the next invocation. A changed value redoes the runs from its stage, as any change does; the provenance enters no run's identity.

### 6. Where an invocation still stops, in plain words

**An invocation stops only where a value it needs cannot be computed.** Its closing line then says what is wanted, why Vespera could not compute it, what to do, and that running again carries on from there; **it holds none of the words *gate*, *stage*, *invocation* or *Next:***. `next-invocation.properties` names the invocation `run`, and the value wanted where there is one, so that the control panel outlines its row (§7).

| Where it stops | Wanted | The closing line |
| --- | --- | --- |
| `seedFolder` unset, or naming no folder | `seedFolder` | `Vespera needs your seed folder: a few documents you already know you want kept, which nothing in the archive can tell it. Set seedFolder, in the Seed folder section or in profile.yaml, and run vespera run again (Run, in the control panel), which carries on from where this stopped.` |
| no embedding model named in the profile or in configuration | `embeddingModel` | says that no model to compare documents with is named, and that `embeddingModel` names one |
| no seed document gave any text, or a seed file could not be opened | `seedFolder` | says which, and that the seed folder needs documents whose text can be read |
| a value the operator wrote cannot be read (ADR-120) | that key | quotes it, and says it is not a number |
| the label file holds labels typed and not recorded | none, invocation `label` | says how many, and that Save my labels (`vespera label`) records them |
| Ollama did not answer the labeller | `relevanceScoreFloor` | `The relevance cut-off could not be computed: Ollama did not answer when Vespera asked <labeller identity> to label the documents in relevance-labels.yaml (<the exception's message>). Start Ollama, with Start Docker in the control panel, and run vespera run again (Run, in the control panel), which carries on from the relevance report; or set relevanceScoreFloor yourself. Labels recorded before it stopped are kept.` |
| the labeller refused (ADR-197 §6), or its model is not served and not pulled | `relevanceScoreFloor` | as the row above, with the refusal for the reason |
| no label says relevant | `relevanceScoreFloor` | says how many documents were labelled and that none was relevant to the seed documents, and that a seed folder of other documents, or a floor of the operator's, is wanted |
| `arrangementApproved` names an arrangement this invocation did not arrive at | `arrangementApproved`, with the arrangement | says the value names another arrangement, and offers this one's name or `auto` |
| no survivor was grouped | none | says nothing was left to arrange |

Each such stop ends the invocation as a stop at a missing value does today: exit code 0, every step it finished recorded, the report's step `stopped at a gate` with the key wanted.

### 7. The cockpit outlines the row wanted, and scrolls it into view

**Each row the cockpit draws for a value the next invocation wants carries the style class `asked`**, drawn with an outline on its four sides in the accent, 2 px, at 3 : 1 against the surface in either theme (ADR-374); **the first is scrolled into view** where its column scrolls. **The Profile window does the same with its row of each such key**, as it opens and as the values wanted are read again while it is open, its form scrolled so that the first such row stands inside it. A row of a value not wanted carries no outline. Where the next invocation wants nothing, no row is outlined.

### 8. The closing line names what was computed

**Where an invocation computed a value and did not stop**, its closing line names each value it wrote, with the value, before what it says of the deliverable: `Vespera computed boilerplateDocumentFrequencyFloor 0.38, relevanceScoreFloor 0.579 and arrangementApproved auto, and wrote each into profile.yaml with how it was computed; change any in the Profile window, and running again redoes what it changes.`

### 9. A step waiting for a value says so in plain words

**Every word the operator sees for a step, a leg or a stage the report gives as `stopped at a gate` is plain**, as the closing line is (§6):

| Where | Was | Drawn |
| --- | --- | --- |
| the cockpit's step row and leg summary (ADR-361 §3, §4) | `stopped at a gate` | `waiting for you` |
| the Folders list row's last leg reached (ADR-393 §5) | `relevance, stopped at a gate` | `relevance, waiting for you` |
| the Architecture window's stage (ADR-442 §5) | `⏸ at a gate` | `⏸ needs you`, as short as the word it replaces, so that it fits the narrowest stage's box clear of its outline (ADR-447) |
| its legend (ADR-442 §5) | `⏸ double: at a gate` | `⏸ double: needs you` |
| its line above the drawing, once the command ended at such a step (ADR-442 §3) | `Ended: vespera run finished, at step seed-corpus-comparison (stage 5), stopped at a gate.` | `Ended: vespera run is waiting for you at step seed-corpus-comparison (stage 5): it needs Seed folder (seedFolder).` |
| the ending panel's line of each step waiting (ADR-432 §8) | `seed-corpus-comparison stopped at a gate: no value for seedFolder` | `seed-corpus-comparison is waiting for you: it needs Seed folder (seedFolder)` |
| `report.html`'s steps table and timeline, a step's and a leg's state (ADR-362 §5, ADR-324 §3) | `stopped at a gate` | `waiting for you` |
| `report.html`'s section of the steps waiting (ADR-362 §3, §5): heading, caption, item | *Gates*; *Steps stopped at a gate, the profile value each waits for and the analysis reports to read it from.*; `<step> wants <key>` | *Waiting for you*; *Steps waiting for you, the value each needs and the analysis reports to read it from.*; `<step> is waiting for you: it needs <key>` |
| `report.html`'s steps tile, on hover | *How many of the job's steps have finished or stopped at a gate.* | *How many of the job's steps have finished or are waiting for you.* |

1. **The value is named by its title and its key**, the title the Profile window's row of the key carries (`profile-texts.json`), the key in brackets: *Seed folder (seedFolder)*, *Relevance cut-off (relevanceScoreFloor)*. A key with no title is named by the key alone; a step waiting with no key recorded is said waiting, with no *it needs*. `report.html` names the key alone, in `<code>`, its template reading no text of the control panel's.
2. **The ending panel's line keeps its analysis reports** after the value, `, read off <reports>`, as ADR-432 §8 has it.
3. **The Architecture window's line** says *is waiting for you* in place of how the command ended, where it ended as `ENDED` and the first step in job order that failed, was stopped or is waiting is waiting; where it ended otherwise, the step's word after its stage is *waiting for you*, followed by *: it needs …* as above.
4. **`report.json` keeps `stopped at a gate`**, as each step's and each leg's `state`, and keeps its `gates`, and its `format` does not move. It is data, not a word drawn: the control panel's legs, the Architecture window's fold and `report.html`'s `data-state` attribute and its colour rule read it, `Legs.statesOf` and `InvocationReport`'s leg rule are held to each other on it (ADR-361 §2), and a report kept from an earlier invocation is read as it was written. The words are drawn from it where they are drawn, and nowhere else.
5. **`waiting` stands as it is**, the word of a step the job has not reached; *waiting for you* is the only state word with *you* in it.

### 10. What changes, by class, and run ids

- **New classes of `pipeline`**: `BoilerplateFloorKnee`, §2's rule, `over(DocumentFrequency.Shares)` giving a `Computed` of the floor, a `BigDecimal`, and its provenance; `ComputedValues`, §5's mark and rule, `isVesperas(ProfileValue)`, and the writing of each computed value only over an unset or Vespera's one, `boilerplateFloor(Profile, BoilerplateFloorKnee.Computed)` giving the profile to save.
- **`RedundancyJobConfiguration`, `RedundancyResolutionTasklet`, `RedundancyGate`**: the floor computed and written before the gate decides (§2).
- **`RelevanceReportTasklet`**, and **`AutoLabelling`**, whose asking, recording and rewriting it shares: §3; `AutoLabelling` recognises §5's mark.
- **`ArrangementTasklet`, `ArrangementGate`, `GenerationTasklet`**: §4.
- **`VesperaCommand.Run`**: §3.5's going on once more.
- **`NextAction`**, **`NextInvocationFile`**'s contents, **`StageFiveGates`**: §6 and §8, the key a seed that gave no text wants.
- **`profile.Profile`**: `withBoilerplateDocumentFrequencyFloor(value, provenance)` and `withArrangementApproved(value, provenance)`.
- **`ui`**: `WantedValues`, `ProfileForm` and `ProfileRow`, and `control-panel.css`'s `asked` rule (§7); `Architecture`'s step table, `relevance-report` calling Ollama; §9's words: `StepsChart`'s step rows and leg summaries, `WorkingDirectoryRow`'s last leg reached, `Architecture.Lit.GATE`'s words and the line above the drawing, `ArchitectureView`'s legend, and `EndingPanel`'s line of each step waiting, `Legs.statesOf` keeping the report's value.
- **`ReportHtml`** and **`report.html.mustache`**: §9's words, each step's and leg's state drawn apart from its `data-state`, which keeps the report's value.
- **`PipelineHoldsOnlyTheRulesOnRecordTest`**: the two new classes on record as holding no rule in ADR-222's sense, a verdict, a cache key, a cluster or text of the deliverable: they write a profile value, which enters a run's identity as configuration, as one written by hand does; and the collaborators the classes above name gained.
- **Documents**: the README's *The path is five invocations*, its table and the sentences after it, which say the path is one invocation, what each computed value is computed from and where a run still stops; *What you have to decide, and where to read it*, which says the four are computed where unset; `AGENTS.md`'s *as far as the next missing value*; `docs/running-stage-by-stage.md`; the README's two sentences on the parts open where the job *first stopped at a gate*, which say *first waits for you* (§9); and `CONTEXT.md`'s **Profile** and **Gate**, and an entry **Computed value**: a profile value Vespera wrote, by a rule on record, from a measurement or a local model's labels, marked by its provenance, written only over an unset value or its own, _Avoid_ default (a preset's word), guess, auto value.

**No run id moves.** No class of `corpus`, `extraction`, `similarity`, `embedding` or `synthesis` changes, so no stage's version moves, and `pipeline` and `profile` are in none (ADR-222, ADR-274 §5). A computed value enters a run's identity as the same value written by hand does, the provenance in none: a run minted under a computed floor is the run minted under that floor written by the operator, and a profile that already holds the four values arrives at the runs it arrived at before.

## Consequences

- A new working directory with a seed folder reaches a deliverable in one invocation, the model labelling up to the sample's sixty documents once.
- A working directory whose `arrangementApproved` was left unset to be asked about each arrangement is no longer asked: its next invocation writes `auto` and the deliverable. Writing an arrangement's name keeps the read before generation, as ADR-107 has it.
- `vespera run` calls the local model where the relevance floor is not the operator's, so Ollama and the label model are needed by a run that writes a deliverable, as they were by the generation.
- A computed boilerplate floor, or relevance floor, moves with what it is computed from, and moves stage 4's runs, or the scoring run's, with it, as a floor written by hand and changed would.
- An invocation that goes on once more from embedding scoring empties the steps' charts as it goes on (ADR-432); a step finished before draws its kept chart.
- The README's invocation count, which `docs/check-claims.mjs` reads against its table, changes with the table.

## Alternatives refused

- **The largest drop as a difference of shares.** On the rows of the Context it puts the floor at 0.95, under the footer alone; the gap that tells a stock sentence from a quoted clause is a ratio.
- **The ratio over the rows of share 0.00, by their fewest documents.** A row of 0.00 gathers every count under 1% and names its least, 2, so its ratio to the row of 0.01 grows with N and outweighs any real drop on a large archive.
- **A value computed once and kept, like one the operator wrote.** A floor read off one walk would stand over the next, the measurement it was read off gone.
- **A value computed and not written.** The operator could not see or change what the run used, and the Profile window would show unset beside a run that applied a floor.
- **Recording the labels typed in the label file.** An operator part-way through labelling would have the model label the rest.

## What this does not decide

- **Whether going on once more, §3.5, is a second job or a flow of the one job.**
- **Whether `document-frequency.html` marks the row the computed floor sits at.**
- **Whether `vespera label --auto` asks again a label a model set**, which it does, as ADR-197 has it, and §3 does not.

## Tests

| Method | What it holds |
| --- | --- |
| `pipeline.TheBoilerplateFloorIsComputedAtTheLargestDropTest.theOperatorsExampleSitsAtTheRowAfterTheLargestDrop` | §2: rows of 0.00, 0.01 to 0.06, 0.38, 0.42 and 0.95 give 0.38, *largest drop, between 38% and 6% of documents* |
| `…aDistributionWithNoClearDropIsHalf` | §2.4, §2.7: rows 0.01 to 0.30, a hundredth apart, give 0.5, *no clear drop* |
| `…aDropBelowTheLowerRailIsRaisedToIt` | §2.6: a largest drop at 0.12 gives 0.2, *raised to 0.2* |
| `…aDropAboveTheUpperRailIsHeldToIt` | §2.6: a largest drop at 0.95 gives 0.8, *held to 0.8* |
| `…noRowsIsHalf` | §2.7: no rows give 0.5, *no passage is found in two documents or more* |
| `pipeline.AComputedValueIsWrittenOnlyOverItsOwnTest.anUnsetValueIsWrittenWithHowItWasComputed` | §2, §5: an unset floor is written with the value and the provenance computed |
| `…aValueTheOperatorSetWins` | §5: a floor the operator wrote, value and provenance, is left as it is |
| `…aValueVesperaComputedIsComputedAgain` | §5: a floor whose provenance begins `computed by Vespera` is written over with the one computed now |
| `…anUnreadableValueIsNotComputedOver` | §5: a floor that is not a number, written by the operator, is left as it is |
| `pipeline.AnInvocationGivenNoValueEndsWithTheDeliverableInvocationTest.anInvocationGivenNoValueEndsWithTheDeliverable` | §1, §3, §4, §8: one `vespera run` over a profile naming the seed folder alone ends with a generation run and its index on disk; the boilerplate floor, the relevance floor and `arrangementApproved`, `auto`, are in `profile.yaml`, each with a provenance beginning `computed by Vespera`; the closing line names the three |
| `…aValueTheOperatorSetIsUsedAndNotComputed` | §5: a boilerplate floor the operator wrote stands in the profile as written, stage 4's run is minted under it, and the invocation still ends with the deliverable |
| `pipeline.AnInvocationStopsInPlainWordsWhereOllamaDoesNotAnswerInvocationTest.theClosingLineSaysOllamaDidNotAnswerAndThatRunningAgainCarriesOn` | §6: a labeller whose Ollama does not answer stops the invocation with exit code 0 and no generation run; the closing line says Ollama did not answer and that running again carries on from the relevance report, holding neither *gate* nor *Next:*; `next-invocation.properties` names `run` and wants `relevanceScoreFloor` |
| `ui.TheValueAStopWantsIsOutlinedTest.theRowWantedIsOutlinedInTheCockpitAndInTheProfileWindowScrolledIntoView` | §7: with `relevanceScoreFloor` wanted, the cockpit's row of it is outlined on its four sides; in the Profile window its row is outlined and stands inside the form's view, and the seed folder's row is not outlined |
| `ui.AStepWaitingForAValueSaysSoInPlainWordsTest.theArchitectureWindowSaysWhichStepIsWaitingForYouAndWhatItNeeds` | §9, §9.1, §9.3: a `vespera run` ended at `seed-corpus-comparison` for want of `seedFolder`: stage 5 drawn waiting, its word *⏸ needs you*; the line above the drawing `Ended: vespera run is waiting for you at step seed-corpus-comparison (stage 5): it needs Seed folder (seedFolder).`; neither says *gate* |
| `…theStepThatWaitsAndItsLegReadWaitingForYou` | §9, §9.4: on the steps chart the step's row and the relevance leg read *waiting for you*, a finished step *finished*; the report keeps `stopped at a gate` |
| `…theEndingPanelsLineOfEachStepThatWaitsSaysWhatItNeeds` | §9, §9.1, §9.2: the ending panel's lines `seed-corpus-comparison is waiting for you: it needs Seed folder (seedFolder)`, `redundancy-signature is waiting for you: it needs Repeated text (boilerplateDocumentFrequencyFloor), read off document-frequency` and, with no key, `relevance-floor is waiting for you`; none says *gate* |
| `pipeline.TheReportPageSaysAStepIsWaitingForYouTest.reportHtmlSaysWaitingForYouAndReportJsonKeepsTheStepsState` | §9, §9.4: `report.html`'s steps table and timeline give the step, and the timeline its leg, as *waiting for you*; its section is headed *Waiting for you* and says `seed-corpus-comparison is waiting for you: it needs <code>seedFolder</code>`; the steps tile's hover says *finished or are waiting for you*; no word drawn says *at a gate*; `report.json` keeps `stopped at a gate` for the step and the relevance leg, and `seedFolder` as the gate's key |

The tests that hold a stop at one of the four values, or its words, are amended in the change that builds this record to set the value as the operator, or to claim the computed one, and those that hold §9's words as they were to claim the new ones, the report's values left as they are: among them `NextActionTest`, `NextActionNamesTheNextInvocationTest`, `RedundancyGateLineTest`, `ArrangementGateAutomaticTest`, `LocalLabellingInvocationTest` the whole-job tests that end at stage 4 for want of the floor, `TheArchitectureTest`, `TheArchitectureWindowTest`, `EveryBarOfTheStepsCarriesItsPercentTest`, `TheEndingPanelTest`, `EachWorkingDirectoryIsARowOfWhatItsReportSaysTest` and `TheControlPanelReadsTheReportTheJarWritesTest`. That §3's labelling pulls the label model is held by no test of this record: `AModelOllamaDoesNotServeIsPulledInvocationTest` holds the pull's rule.

## What the implementation owes

§10's classes, rules and documents, with each test above green and the amended ones with it.
