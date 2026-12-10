# ADR-481 — Generation's chart and bar count the clusters it goes through, and no bar shows a share before its main counter counts

- **Date**: 2026-12-10
- **Status**: accepted on 2026-12-10.
- **Release**: patch
- **Decided**: on [#1013](https://github.com/algernon28/vespera/issues/1013), raised by the operator having seen generation's bar at *running 18%* beside its chart saying *no count yet* for most of a 41-minute step, which proposed that generation's main counter become its clusters, the survivors copied staying a counter of its own; that the bar and the chart read the same counter throughout, so that a running step never shows a percent beside *no count yet*; that every other step of ADR-446 §1's table be checked the same way; and that no run id moves and kept charts are drawn as they are. With no operator there to ask further, on the evidence of the records and the code, taking the fewest moving parts that leave every record true, this record's own: that the main counter is the first walk's clusters counter (§1); that ADR-479's second walk counts on a counter of its own and leaves `done` at the first walk's count (§2); that the bar of a step counts its main counter alone, with no fraction before it has counted (§3); what each other step's check found (§4); and the tests.
- **Amends**: [ADR-446](0446-a-steps-chart-draws-its-done-from-the-steps-main-counter-alone.md) §1, its row for `generation`, *"`Stage 6b (generation, survivors copied)`"*: `Stage 6b (generation, clusters)` (§1); its Consequences *"the generation's while it writes its pages before it copies"* and *"the generation where it copies no survivor"*: of the generation, where its walk goes through no cluster (§1). It carries a note at its head.
- **Amends**: [ADR-459](0459-a-steps-done-is-its-main-counters-count-at-every-reading-and-not-only-at-its-lines.md) §2, its first bullet, *"the generation its survivors copied"* and *"the generation while it writes its pages before it copies"*: the generation draws the clusters its first walk has gone through, from its first cluster (§1); §4, *"where it has counted none, they are read off the step's last line, as ADR-450 §1 has them"*: where it has counted none, the step is given no `done` and no `total` (§3). It carries a note at its head.
- **Amends**: [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md) §1, *"where it has said none, off the step's last line, as before"*: where its main counter has counted nothing, no `done` and no `total` (§3); its tests `beforeItsMainCounterSpeaksAStepsCountIsItsLastLines` and `aStepsCountAndTotalStayItsMainCountersWhileAnotherCounterRunning`, each renamed and turned by §3. It carries a note at its head.
- **Amends**: [ADR-479](0479-a-cluster-turned-down-once-is-asked-once-more-in-the-same-invocation-and-the-window-offers-only-what-publish-delivers.md) §2, its last paragraph, *"The clusters counter, `Stage 6b (generation, clusters)`, opens again over the clusters the second walk goes through … the step's main counter, the survivors copied (ADR-446 §1), is the drawing's, after the last walk, and is not touched"*, and its *What the implementation owes*, *"with the clusters counter opened again over their number"*: the second walk counts on `Stage 6b (generation, clusters asked once more)`, and the clusters counter, now the step's main counter, is not opened again (§2). It carries a note at its head.
- **Amends**: [ADR-192](0192-every-loop-in-every-stage-reports-its-progress-and-no-counter-floods-the-log.md) §4, its row for `Stage 6b (generation, clusters)`, *"a recorded cluster gone through, on every path"* over *"the recorded clusters"*: in the first walk; and a row for the second walk's counter (§2). It carries a note at its head.
- **Amends**: [ADR-477](0477-a-step-that-counts-nothing-by-design-draws-no-chart-and-its-legs-other-charts-close-up.md) §4, its example *"as the generation where it copies no survivor"*: as the generation where its walk goes through no cluster (§1). It carries a note at its head.
- **Amends**: [ADR-467](0467-embedding-scorings-done-is-the-characters-it-has-embedded-moving-with-each-chunk.md) §3, *"Where nothing has been counted, the report reads as ADR-459 §4 has it: off the main counter's latest line, and else the step's last line"* and *"the report reads its latest line before any character is counted"*: before its first character is counted, embedding scoring is given no `done` and no `total`, and no line is read for them, its main counter's no more than another's (§3); and ADR-478's Keeps of that reading, *"§3's reading of the report off the main counter's latest line, and else the step's last line, where nothing has been counted"*. Each carries a note at its head.
- **Keeps**: ADR-446 §1's other rows, a main counter named by its whole label, and §2's other bullets; ADR-459 §1, `done` the main counter's count at each reading from its first item, and §3; ADR-467 and [ADR-478](0478-embedding-scorings-chart-counts-the-tokens-the-runtime-reported-and-their-total-is-shown-once-the-step-finishes.md) but for the reading amended above, embedding scoring's chart counting the tokens and its bar the characters, and the report's `done` and `total` its tokens once the step has finished; ADR-450 §2 to §4 and [ADR-455](0455-no-count-yet-is-said-only-by-a-chart-holding-no-point.md), what a chart says; [ADR-361](0361-the-cockpits-steps-fold-into-the-progress-pages-four-legs-and-its-copy-of-their-table-is-held-to-the-pages-by-a-test.md) §4 and [ADR-370](0370-every-bar-of-the-cockpits-steps-carries-its-whole-percent-drawn-on-it-and-nothing-else-of-the-window-changes.md), a running step given no total drawn as a bar moving without a fraction, its percent `…`; [ADR-438](0438-a-steps-chart-is-kept-under-its-run-as-it-freezes-and-an-invocation-finding-the-step-finished-earlier-draws-it.md), a chart kept under its run drawn as it was kept; ADR-477 §1, the steps that draw no chart; ADR-479 §1 to §3, the second walk, when it is made and what it asks; [ADR-280](0280-a-clusters-folder-holds-its-page-and-a-copy-of-each-of-its-survivors-under-the-originals-own-name-suffixed-only-on-a-collision.md) §3, the survivors copied counter and what moves it; [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3 as ADR-478 left it, `report.json`, its fields and `format` 1, a step's `progress` line still its last line; [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.
- **Settles**: [#1013](https://github.com/algernon28/vespera/issues/1013).

## Context

**What the operator saw.** Generation ran for 41 minutes, nearly all of them asking and writing its clusters. Its bar said *running 18%*, and its chart said *no count yet* for most of the step.

**Why the chart said nothing.** A step's chart draws as `done` its main counter's count, from its first item (ADR-446 §1, ADR-459 §1). Generation's main counter is `Stage 6b (generation, survivors copied)`, which `GenerationTasklet` opens when it draws the tree, after the walk over the clusters, the overviews and, where ADR-479 §2 makes one, the second walk. Until then the chart holds no `done`, and ADR-450 §2 has it say *no count yet*.

**Why the bar said 18%.** The report's `done` and `total` of a step, from which the window draws its bar and its percent, are its main counter's once it has counted an item, and before that are read off the step's last line where that line is a counter's (ADR-450 §1, ADR-459 §4). Generation's last line through its walk is `Stage 6b (generation, clusters): N of T (P%)`, so its bar showed the walk's share while its chart showed nothing. ADR-446's Consequences named the generation's empty chart before it copies, and ADR-459 §2 kept it; neither weighed which loop holds the step's time.

**Generation's counters, in the order it opens them.** `cluster documents opened`, a running counter, and `clusters`, over the arrangement's recorded clusters, opened by the walk's announcement and counted once at the end of each cluster's path, a cluster already written counted as it is found so (`ClusterGeneration.write`, ADR-192 §5); where ADR-479 §2 makes a second walk, `clusters` again, opened over the clusters asked once more, the latest made of a label being the one read (ADR-459 §1); then the drawing's counters, `survivors listed`, `pictures listed`, `survivors copied`, `code copied`, `topics written`, `cluster files written`, `membership entries` and `manifest rows`.

**The fallback elsewhere.** Every step that says another counter before its main one, or within it, shows the other's share on its bar while its chart says *no count yet*: byte-level reduction while it checks for broken files and reads sizes, the clustering through its first topic's cache keys and comparison blocks, the relevance scoring through its seeds' cache keys, the arrangement through the seeds' cache keys it reads to name its topics, the relevance report through its sampled survivors. Each then falls back to the main counter's share when that counts, so the bar's percent drops as the step goes on, which ADR-450 set out to end. A statement's line, *about P% of R rows*, is not a counter's and has never given a count: the content census's grouping of shingle rows and content redundancy's build of `shingle_by_hash` already leave the bar without a fraction.

## Decision

### 1. Generation's main counter is its clusters

**ADR-446 §1's row for `generation` names `Stage 6b (generation, clusters)`.** Its chart's `done`, and its bar (§3), count the clusters the first walk has gone through, from its first, over the arrangement's recorded clusters: the step's work of asking and writing, which holds its time.

- **A cluster already written counts as the walk finds it so**, as the counter counts it now: an invocation going on under a run an earlier one began climbs at once through what is written and then at the pace of its questions. Both are the walk's own work in this invocation (ADR-459 §3).
- **A walk stopped on five answers turned down in a row** (ADR-111) leaves `done` at the clusters gone through when it stopped, and its chart freezes there.
- **`Stage 6b (generation, survivors copied)` stays a counter of its own**, its label, its item, its total and its lines unchanged (ADR-280 §3). It moves no `done` and no bar.
- **Where the walk goes through no cluster**, the step's chart says *no count reported* once frozen (ADR-446 §2, ADR-477 §4), whatever the drawing counted.

### 2. The second walk counts on a counter of its own, and `done` stays at the first walk's count

**Where ADR-479 §2 makes a second walk, it counts the clusters it asks on `Stage 6b (generation, clusters asked once more)`**, over their number, one item at the end of each cluster's path as the first walk's are. The clusters counter is not opened again: the latest counter of the main label stays the first walk's, so `done` and the bar stand at the clusters it went through, its total, through the second walk, the overviews and the drawing, and the chart's `done` never falls.

- **`done` neither starts again nor grows.** Opening the main counter again over the clusters asked once more would drop `done` from the arrangement's clusters to nought and draw work undone, which ADR-446 refused; carrying it on over a grown total would count a cluster asked twice twice, `done` ending above the clusters the arrangement holds, and the bar's share falling as the total grew.
- **The second walk's time shows** as ADR-479 §1 has it: the chart samples through it, its `done` flat at the first walk's count, and the step's `progress` line, its last line, says the second walk's counter, *`Stage 6b (generation, clusters asked once more): 1 of 2 (50%)`*.
- **The counter's label is of a counter's shape** (`StageProgress.LABEL_SHAPE`), so the sampler keeps its lines as the step's last line, and it is in no table of main counters.

### 3. A step's bar counts its main counter alone

**At each reading, a step's `done` and `total` in the report are its main counter's count and the total it counts to, once it has counted one item in the invocation, as ADR-459 §4 has them; where it has counted none, the step is given no `done` and no `total`**, whatever line it said last. The line is not read for a count.

- **A running step whose chart says *no count yet* shows a bar moving without a fraction, its percent `…`** (ADR-361 §4, ADR-370), and the window's status line no percent. The bar and the chart's `done` read one count at every reading, from the step's start to its end.
- **The step's `progress` is given where it has a line or a count**, its `line` the step's last line, whatever counter or statement said it, as now: what the step is doing is still said, beside no fraction.
- **Embedding scoring** keeps ADR-467's characters for its bar while it runs and ADR-478's tokens once it has finished: those are its main count. **Before its first character is counted, it is given no `done` and no `total`**, whatever its survivors' counter, `Stage 5c (embedding scoring, corpus survivors)`, its main counter by ADR-446 §1's label, or its chunks' or seeds' counters have said: that counter's latest line is not read for a count either, as ADR-467 §3 read it. Its chart, counting tokens, holds no point meanwhile, and its bar moves without a fraction. The shipped step counts an occurrence's characters before either of its counters counts it (ADR-467 §2), so no run reaches a survivor counted with no character counted; the line read only ever stood in for a count no run lacked, and nothing is owed in its place.
- **The census and the seed-corpus comparison**, which have no main counter, say no line of a counter's shape, and are given no count, as now.
- **A step finished, stopped at a gate, failed or stopped is drawn as now** from its state where it has no count: full where it finished or stopped at a gate, `—` where it failed or was stopped.

### 4. The other steps, checked

**Each step of ADR-446 §1's table whose main counter opens after another counter, or after a statement, was checked against what the step spends its time on.** None but the generation is moved: in each, the main counter's loop is the step's own work, or no single label spans the work before it.

| Step | Before its main counter's first item | Settled |
| --- | --- | --- |
| `byte-level-reduction` | the broken check, each survivor's prefix and suffix of fixed length read (ADR-192 §3), and the sizes read | kept: the content hash reads every byte of each file sharing a size (ADR-207), the step's bulk; meanwhile its chart says *no count yet* and its bar `…` (§3) |
| `extraction`, `redundancy-signature`, `seed-extraction`, `relevance-floor` | nothing: the main counter is the step's first loop | kept |
| `content-census` | a statement, the grouping of stage 2's shingle rows | kept: a statement gives no count (ADR-446 §2), and `files checked` is a running counter, whose bar has no fraction at any time |
| `content-redundancy` | statements: the build of `shingle_by_hash` and the read of the signed occurrences | kept, as the content census |
| `embedding-scoring` | nothing: its characters count from its first chunk (ADR-467) | kept |
| `relevance-scoring` | the seeds' cache keys read, the topics inferred from the seeds' passages, the seed vectors read, each over the seeds | kept: the seeds are few beside the corpus survivors the main counter counts |
| `clustering` | the first topic's cache keys read and comparison blocks, whose labels name the topic | kept: no one label spans the work inside the topics, and a main counter is one whole label (ADR-446 §1); its chart says *no count yet* through the first topic, its bar `…` |
| `relevance-report` | the sampled survivors opened | kept: a sample, small beside the labels it then matches |
| `arrangement` | the naming of each topic and subtopic by the naming model, one call each and a name never asked again once recorded (ADR-407), and the seeds' cache keys read | kept: no counter counts the naming, so none could name it, and no measurement on record says it holds the step's time; its chart says *no count yet* through it, its bar `…` |

### 5. Kept charts, the modules, and run ids

**A chart kept under its run before this record is drawn as it was kept** (ADR-438): a generation chart kept by an earlier version draws the survivors copied as its `done`, and one kept from now on the clusters. An invocation finding generation finished earlier draws the chart kept, and its own walk, which it does not make, opens no counter.

**In `pipeline`**: `JobSampler`, its table's row and the report's count of a step read from its main counter alone; `GenerationTasklet`, the second walk's counter. Each stays listed in `PipelineHoldsOnlyTheRulesOnRecordTest` as it is: a counter's label and a bar decide no verdict, cache key, cluster or text of the deliverable. **The first walk's lines are unchanged; the second walk's are said under their own label.** No stage's version names `pipeline` (ADR-222), so **no run id moves**. The chart file's shape and `format` 1, `report.json`, its fields and `format` 1, and the window are unchanged.

## Alternatives refused

- **The chart drawing generation's phases one after another**, the clusters, then the copies, on one `done`. A `done` that changes loop falls or jumps where one ends, which ADR-446 refused; drawn as two lines, it breaks ADR-432 §3's one `done`.
- **Keeping the survivors copied as the main counter, the bar's fallback left.** The chart stays empty through the step's time, the issue as raised.
- **The second walk counting on the clusters counter, started again or carried on.** §2 gives why each draws a `done` that is not the clusters gone through.
- **The fallback kept for the steps other than generation.** The operator asked that no running step show a percent beside *no count yet*; and every step it served showed one share, then another, its percent falling as its main counter began.
- **A step's bar given the share of its last counter's line until the main counter counts, and its chart the same.** It would draw `done` from a loop other than the main one, which ADR-446 §1 refused.
- **Moving another step's main counter** without a measurement saying where its time goes. §4 records what was checked; a report like #1013's of another step is the evidence that would reopen its row.

## Consequences

- **Generation's chart climbs through the clusters as they are asked**, from the first, and its bar holds the same share; it stands at the arrangement's clusters while the step asks once more, asks the overviews and draws the tree, its bar at *running 99%* (ADR-370 §2), its `progress` line saying what it does.
- **No running step shows a percent beside *no count yet*.** A step whose main counter has not counted shows a bar moving without a fraction; the share it shows is its main counter's from its first item, and does not fall back to a sub-loop's.
- **Byte-level reduction, the relevance scoring, the clustering, the relevance report and the arrangement show `…` where they showed a sub-loop's share** before their main counter's first item, and their leg's bar counts them as nothing meanwhile (ADR-361 §4).
- **The log says the second walk under its own label**, so a reader of `logs/vespera.log` tells the two walks apart.
- **A generation chart kept by an earlier version counts the survivors copied, and a new one the clusters**, side by side where both are drawn.
- ADR-446, ADR-459, ADR-450, ADR-479, ADR-192, ADR-477, ADR-467 and ADR-478 carry a note at their heads pointing here.

## Known limits

- **A main counter that ends before its step does draws `done` flat at its total meanwhile**: the generation's through the overviews and the drawing, content redundancy's through its containment, the arrangement's through its clusters' labels and page rows. The chart then says the step's main work is done, which it is, and the `progress` line says what it does.
- **The clustering's chart says *no count yet* until its first topic ends**, however long that topic takes.
- **ADR-446 §1's table is still kept by hand** (ADR-446's Known limits).

## What this does not decide

- **A main counter for a step §4 kept**, should a measurement show its time lies elsewhere.
- **The report's chart of counts**, still drawn from the lines of the latest counter the running step said (ADR-446 §3).
- **What the window draws beside a bar moving without a fraction**, which ADR-361 §4 and ADR-370 decide.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.pipeline.GenerationsChartCountsTheClustersItGoesThroughTest.whileGenerationWritesItsClustersBeforeAnyCopyItsDoneHasPointsAndItsBarCountsThem` | §1, §3, the operator's case: generation opens its cluster documents opened and its clusters over 40, counts 7 clusters, a reading, 4 more, a reading 10 s on, no copy made: its chart's `done` holds 7 and 11 at seconds 0 and 10, and at each reading the report gives the step the chart's last `done` over a `total` of 40 |
| `…theSecondWalkAndTheCopiesLeaveDoneAtTheClustersTheFirstWalkWentThrough` | §2: the first walk goes through its 3 clusters, a reading; the second walk counts its 1 cluster asked once more, a reading; the copies count 5 survivors, a reading: `done` 3, 3 and 3, the report's step 3 of 3 at each, its `progress` line the second walk's line, then the copies' |
| `engine.pipeline.EachStepsBarFollowsItsMainCounterTest.noStepIsGivenACountBeforeItsMainCounterCountsWhateverAnotherOfItsCountersSaid` | §3: each step of the shared table that says another counter, that counter alone counting 4 of 10 and saying its lines: the step's chart holds no `done`, and the report gives it no `done` and no `total`, its `progress` line the other counter's |
| `engine.pipeline.EachStepsBarFollowsItsMainCounterTest.embeddingScoringIsGivenNoCountBeforeItsCharactersCountWhateverItsCountersSaid` | §3, its bullet of embedding scoring: its survivors' counter, made on the step's thread, counts 3 of 20 and says a line at each, then its chunks' counter 1,000 and says its first line, no character and no token counted: the report gives the step no `done` and no `total`, its `progress` line the chunks', *`Stage 5c (embedding scoring, corpus survivor chunks): 1,000 so far`*, and its chart holds no point of `done` |
| `engine.pipeline.AClusterTurnedDownOnceIsAskedOnceMoreTest.theSecondWalkCountsOnItsOwnCounterAndGenerationsDoneEndsAtTheClustersItWentThrough` | §1, §2, end to end: three clusters, the first turned down twice: the clusters counter says 1, 2 and 3 of 3 and nothing more, the second walk's counter 1 of 1, and the frozen chart's `done` never falls and ends at 3, the report's step at 3 of 3 |
| `engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest.eachStepsDoneIsItsMainCountersAndNoOtherCounterOfTheStepMovesIt` | §1, through its shared table, whose generation row names the clusters as its main counter and the survivors copied as its other: generation's `done` is the clusters', never the copies' |
| `engine.pipeline.EachStepsDoneIsItsMainCountersCountAtEveryReadingTest.everyStepsDoneIsItsMainCountersCountBeforeEitherOfItsCountersSaysALine` | §1, through the same table |
| `engine.pipeline.EachStepsChartIsKeptBesideTheReportTest.eachStepsChartPlotsItsOwnDoneAndTheKindsOfVerdictItRecords` | §1: generation says its main counter's label, the clusters' |

ADR-450's `engine.pipeline.EachStepsBarFollowsItsMainCounterTest.beforeItsMainCounterSpeaksAStepsCountIsItsLastLines` is renamed `noStepIsGivenACountBeforeItsMainCounterCountsWhateverAnotherOfItsCountersSaid`, its claim turned by §3. Its `engine.pipeline.EachStepsBarFollowsItsMainCounterTest.aStepsCountAndTotalStayItsMainCountersWhileAnotherCounterRunning` is renamed `embeddingScoringIsGivenNoCountBeforeItsCharactersCountWhateverItsCountersSaid`: it held embedding scoring at its survivors' 3 of 20 read off that counter's latest line with no character counted, a claim §3's bullet of embedding scoring turns. `ui.EachStepHasAChartBeneathItsLegTest.aStepDrawsAChartWhereTheJarNamesItAMainCounterOrItIsTheCensus` stands: the table names the same steps.

## What the implementation owes

Beside turning the tests above green:

- **`JobSampler`**: `MAIN_COUNTER`'s row for `generation`, `Stage 6b (generation, clusters)`, its name and shape kept for `EachStepHasAChartBeneathItsLegTest`; `reading` giving a step's `done` and `total` from its main counter's count alone (`mainReached`), and from ADR-478's tokens where that holds, reading no count off `lastLine` or `lastMainLine`; the step's `progress` line still `lastLine`. Its javadoc, *"has counted none off the main counter's latest line, else the step's last line"* and *"and off the last line before"*, and the comment in `reading`, say this record's rule, citing it beside ADR-459.
- **`GenerationTasklet`**: the second walk's `GenerationProgress` opening `Stage 6b (generation, clusters asked once more)` over the clusters it asks, where the first walk's opens `Stage 6b (generation, clusters)`, and nothing else of either changed; `progressLines`' javadoc saying which label each walk counts on, citing this record.
- Nothing else: `StageProgress`, `ClusterGeneration`, `InvocationReport`, the window and every other class are unchanged. The Markdown this record makes false, `README.md`, `docs/architecture.md` and the eight records above, is corrected with it.
