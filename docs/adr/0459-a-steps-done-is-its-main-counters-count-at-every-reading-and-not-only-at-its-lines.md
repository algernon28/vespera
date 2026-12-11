# ADR-459 — A step's `done` is its main counter's count at every reading, and not only at its lines

> **Partly amended — see [ADR-481](0481-generations-chart-and-bar-count-the-clusters-it-goes-through-and-no-bar-shows-a-share-before-its-main-counter-counts.md).** Of §2, its first bullet: the generation draws the clusters its first walk has gone through, from its first, and not its survivors copied. Of §4: where the main counter has counted no item, the step is given no `done` and no `total`, and nothing is read off its last line; a running step whose chart says *no count yet* shows a bar moving without a fraction. The rest of this record stands.

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: patch
- **Decided**: on [#959](https://github.com/algernon28/vespera/issues/959), which proposed drawing a step's `done` from Spring Batch's read count of the step, keeping the counters' lines as they are, and left to its record which count, the steps it covers, where a resumed extraction's `done` starts and whether the bar follows. This record's own: that `done` is the main counter's own count, read at each reading, and neither the step execution's read count nor its write count (§1); that it covers the thirteen steps ADR-446 §1 names a main counter for, and that the census and the seed-corpus comparison keep theirs (§2); that a resumed extraction counts from 0 over what it has left to read (§3); that the bar follows the same count (§4); and the tests.
- **Amends**: [ADR-446](0446-a-steps-chart-draws-its-done-from-the-steps-main-counter-alone.md) §2, *"At each sample of a step's chart, `done` is the count `N` of the latest line the step's main counter said in this invocation"*, and its first bullet, *"Where the main counter has said no line in this invocation, the sample holds no `done`"*: `done` is the count the main counter has reached at the sample, once it has counted one item in the invocation, whether or not it has said a line (§1); and its Consequence *"A step whose main counter has not spoken yet draws `done` from the reading after it first does"*: from the reading after it first counts. [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md) §1, *"a step's `done` and `total` in the report are read off the latest line its main counter (ADR-446 §1) said in the invocation, where it has said one"*: they are its main counter's count and total at the reading, once it has counted one item, and the step's `progress` is given from then, its `line` null until the step says one (§4). Each carries a note at its head.
- **Keeps**: ADR-446 §1, each step's main counter named by its whole label; its §2's other bullets: no other counter's line nor a statement's moves `done`, a step of one counter keeps it, nothing of an earlier invocation is read, and a step whose main counter counts nothing in the invocation says *no count reported*; its §3, the census's chart, the kinds' lines and the report's chart of counts. ADR-450 §1's `progress` line, the step's last line, and its count and total read off that line where the main counter has counted nothing; its §2 to §4. [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §3's lines and kinds, §4's file, its shape and `format` 1. [ADR-093](0093-logging-is-explicit-and-process-scoped-console-plus-rolling-file-per-item-and-per-step-at-info.md) and [ADR-192](0192-every-loop-in-every-stage-reports-its-progress-and-no-counter-floods-the-log.md) §4 and §8, each counter's label, its line and its cadence. [ADR-181](0181-a-stopped-stage-2-resumes-from-what-its-committed-chunks-recorded-and-redoes-only-the-rest.md), a stopped stage 2 resuming from what its committed chunks recorded. [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3, `report.json` and its `format` 1. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.

## Context

**Where `done` comes from.** ADR-446 §2 draws a step's `done` from the latest line its main counter said in the invocation, and ADR-450 §1 the bar's count and total from the same line. A counter over a known total `T` says its line every `max(1, min(5% of T, max(1,000, 1% of T)))` items, and a running counter every 1,000 below 100,000 (`StageProgress`, ADR-093, ADR-192 §8). Over a total of 20,000 or more, the first line falls at the thousandth item. Until then the chart's `done` holds no point and says *no count yet* (ADR-450 §2), and the bar has no count of the main counter. The extraction's main counter counts the survivors it still has to read, one occurrence an item; where an occurrence takes seconds to convert, the first thousand take most of an hour, and the chart draws only its kinds' lines, flat while nothing is removed.

**Between two lines.** Nor does `done` move between two of a counter's lines: a reading 999 items after a line draws that line's count. A counter whose total is not a multiple of its cadence says no line at its total, so a frozen chart's last `done` is the last multiple it said.

**The counts Spring Batch keeps.** Three steps are chunk-oriented, the extraction, the redundancy signatures and the seed extraction; the other ten that name a main counter are tasklets, whose step execution's read and write counts stay 0. In a chunk-oriented step, spring-batch-core 6.0.5's `ChunkOrientedStep` counts each item read and written in the chunk's contribution, and applies the contribution to the step execution once, at the chunk's end, whether it commits or rolls back. The read count a reading finds therefore moves 16 at a time in the extraction (`ExtractionJobConfiguration.CHUNK_SIZE`) and 50 in the redundancy signatures, and stands at 0 through the first chunk. The extraction's processor hands its writer nothing for an occurrence that survives, so its write count is of the occurrences it removed, not of those it read; and an occurrence its processor sets aside with a skip is read and never counted by its main counter.

## Decision

### 1. `done` is the main counter's own count at the sample

**At each sample of a step's chart, `done` is the count the step's main counter (ADR-446 §1) has reached at that sample, once it has counted one item in this invocation**: the count its next line would say, read whether or not it has said one.

- **Where the main counter has counted no item in this invocation**, the sample holds no `done`.
- **The counter read is one made on the step's own thread**, as ADR-446 §2 keeps only the lines said there; where the step makes a second counter of its main label, the latest made is read, as ADR-446 §2 reads the latest line.
- **It is the main counter's `N` at every line the counter says**, being the same count: the line drawn does not jump when the counter speaks, and a reading between two lines draws how far the counter has got.
- **A counter of an earlier invocation is never read**, as no line of an earlier invocation is (ADR-446 §2).
- **A frozen chart's last `done` is the count the counter reached**, its total where it went through, whether or not its last item fell on its cadence.
- **Neither of Spring Batch's counts is read.** The read count moves at a chunk's end alone, exists for three steps of the thirteen, and between two chunk ends lies up to a chunk below the main counter's `N`, and above it by each item set aside with a skip, so a chart drawn from it beside the counter's lines would step; the write count of the extraction is of the occurrences it removed.

### 2. The steps it covers

| Step | Its `done` |
| --- | --- |
| the thirteen steps ADR-446 §1 names a main counter for, chunk-oriented or tasklets alike | their main counter's count at the sample (§1) |
| `census` | the entries walked its own line says (ADR-412 §2), unchanged: it walks thousands of entries a second, and the walk recorder lies in `corpus`, which may not depend on `pipeline` (ADR-192 §6) |
| `seed-corpus-comparison` | none, as ADR-446 §1 has it: it has no main counter |

- **No count is defined for a step beyond ADR-446 §1's table.** A step whose main counter counts something other than what the step reads draws that count, as the table chose it: the relevance floor its verdicts, the clustering its topics, the generation its survivors copied. A step that says another counter before its main one still draws no `done` meanwhile: content redundancy before its first near-duplicate candidate, byte-level reduction while it checks for broken files and reads sizes, the generation while it writes its pages before it copies.
- **Every other counter of a step moves `done` nowhere**, counted or said (ADR-446 §1, §2).

### 3. A resumed extraction counts from 0 over what it has left to read

**A stage 2 resumed under its run (ADR-181) counts, in its chart and its bar, the occurrences this invocation reads, from 0, over the survivors it still has to read**, which is what its main counter counts and its lines say (ADR-093's denominator). `done` stands at 0 at the step's start (ADR-450 §4) and climbs to that total; the bar's total is that total.

- **What the stopped invocations' committed chunks recorded is not added to `done`.** It is in the kinds' lines, which hold the counts standing under the run (ADR-432 §3), and in the line stage 2 says as it resumes, naming the occurrences already measured.
- **Every step is the same**: `done` and the bar count the work of this invocation, as every counter does.

### 4. The bar follows the same count

**At each reading, a step's `done` and `total` in the report are its main counter's count at the reading and the total it counts to, null for a running counter, once it has counted one item in the invocation**; where it has counted none, they are read off the step's last line, as ADR-450 §1 has them.

- **The step's `progress` is given from the main counter's first item**, its `line` the step's last line, and null while the step has said none.
- **`report.json` keeps `format` 1.** The line is text for the operator that no reader parses: `InvocationReportFile` reads `done` and `total` alone, and the shipped template draws a null line as an empty cell, as it draws a step with no progress. A step given no count is given no `progress`, as now.
- **The bar and the chart's `done` agree at every reading**, from the main counter's first item.

### 5. The modules, and run ids

**In `pipeline`**: `StageProgress`, whose count and total are read by the sampler at each reading for the step execution it was made under; `JobSampler`, which reads them; and `InvocationReport`, which gives a step's `progress` where it has a count and no line. Each stays listed in `PipelineHoldsOnlyTheRulesOnRecordTest` as holding no rule: a chart and a bar decide no verdict, cache key, cluster or text of the deliverable. **No counter's label or cadence changes**, so no line of the log changes. `StageModules` lists `pipeline` for no stage (ADR-222), so **no run id moves**. The chart file's shape and `format` 1 are unchanged, and the control panel reads both files as it reads them now.

## Alternatives refused

- **Spring Batch's read count, for the three chunk-oriented steps.** It moves a chunk at a time and stands at 0 through the first chunk; the ten tasklets would keep waiting for their counter's first line; a chart drawn from it beside the main counter's lines, or a bar from the counter's total, would differ from the counter by up to a chunk and by the items set aside; and the bar would need a total the step execution does not hold.
- **The write count.** The extraction writes only what it removes.
- **A counter that says its line more often.** The log would carry more lines than ADR-192 §8 lets a counter say, for a chart that needs none.
- **A line of 0 said as each counter starts.** It changes every counter's lines in the log, and a counter would still say nothing between its lines.
- **A resumed extraction's `done` starting at what its run's committed chunks recorded, over all the run's survivors.** The sampler holds no such count; the chart and the bar would disagree with the counter's own `N of T`; and the kinds' lines already show what the run has removed.

## Consequences

- **A step's chart draws `done` from the first reading after its main counter's first item**: the extraction over 20,000 survivors from its first occurrence read, where it waited for its thousandth.
- **The bar holds its fraction from the same reading**, and agrees with the chart at every reading.
- **A frozen chart ends at the count its main counter reached**, its total where the step went through.
- **A running step says *no count yet* only until its main counter's first item** (ADR-450 §2).
- **The chart and the bar can show a count the log never says**: the log keeps its cadence.

## Known limits

- **A main counter made on a thread no step is bound to is never read**, as its lines are never kept (ADR-446 §2). Every shipped one is made on its step's thread: the extraction's, the redundancy signatures' and the seed extraction's by step-scoped beans built on the step's thread, and the tasklets' as they run.
- **ADR-446 §1's table is still kept by hand** (ADR-446's Known limits).

## What this does not decide

- **A `done` for the seed-corpus comparison**, which still says no counter (ADR-446).
- **The report's chart of counts**, still drawn from the lines of the latest counter the running step said (ADR-446 §3).

## Tests

| Method | What it holds |
| --- | --- |
| `engine.pipeline.EachStepsDoneIsItsMainCountersCountAtEveryReadingTest.aStepDrawsDoneFromItsMainCountersFirstCountBeforeItSaysALine` | §1: the extraction's main counter over 20,000 counts 32, then 47, and says no line: `done` 32 at second 0, then 32 and 47 at seconds 0 and 10 |
| `…everyStepsDoneIsItsMainCountersCountBeforeEitherOfItsCountersSaysALine` | §1, §2: each of the thirteen steps' main counter over 20,000 counts 1 to 13 in job order, and its other counter, where it says one, 17, neither saying a line: each chart's `done` is its main counter's count at the reading while it ran and at the one that froze it |
| `…theDoneLineClimbsThroughTheMainCountersFirstLineWithoutAStep` | §1, its third bullet: the extraction's main counter counts 999, 1,000, saying its one line, and 1,001, a reading after each: `done` 999, 1,000 and 1,001 |
| `…aResumedExtractionCountsFromZeroOverWhatItHasLeftToRead` | §3: a run holding 940 `extraction-failed` and 1,256 `degenerate-output`, its main counter over the 15,648 survivors left of 20,000, 3 counted, a reading 5 s after the step's start: `done` 0 and 3 at seconds 0 and 5, the kinds' lines 940 and 1,256 at both, and the report's step `done` 3 of `total` 15,648 |
| `…theBarFollowsTheMainCountersCountBeforeTheStepSaysAnyLine` | §4: the extraction's main counter over 20,000 counts 32 and says no line: the report's step gives `done` 32, `total` 20,000 and a null `line` |
| `…theBarTakesTheMainCountersCountOverAnotherCountersLastLine` | §4: byte-level reduction's sizes read say 4 of 10, then its content hash over 20,000 counts 7 and says no line: the report's step gives `done` 7 of `total` 20,000, its `line` the sizes read's |
| `…aCounterOfTheSeedCorpusComparisonGivesItNoDone` | §2: a counter of the seed-corpus comparison's shape over 20,000 counts 3: its chart's `done` holds no point |
| `…anotherCounterAloneGivesAStepNoDone` | §2, its last bullet: byte-level reduction's sizes read over 20,000 count 4, its main counter nothing: `done` holds no point and the report gives the step no `progress` |
| `…theBarAndTheChartGiveOneCountThoughTheCounterMovesAsTheReadingIsMade` | §4, its third bullet: within each of 50 readings, after the charts are written and before the report's steps are made, the extraction's main counter over 20,000 counts one item on, or at every fifth reading is replaced by a counter of its label over another total that counts 3: at each reading the chart's last `done` and the report's step `done` are the count reached as the reading began, and the report's `total` is that counter's |
| `…theBarAndTheChartGiveOneCountWhileTheMainCounterCountsOnItsOwnThread` | §4, its third bullet: the extraction's main counter counts without pause on a thread its step is bound to while the test's thread makes 50 readings: at each the chart's last `done` is the report's step `done`, and the report's `total` the counter's |
| `engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest` | ADR-446 §1 and §2's other bullets, kept: another counter's line and a statement's move `done` nowhere, nothing of an earlier job is read, the extraction's faults resolved leave its `done`, unchanged; its table of the thirteen steps' labels is shared with the test above |
| `engine.pipeline.EachStepsChartStartsAtItsStepsStartTest.aCensusThatWalksBetweenTwoReadingsDrawsALineFromZero` | §2: the census's `done`, the entries walked its own line says, unchanged |

## What the implementation owes

- `StageProgress`: its count held so that another thread reads its latest value; a counter made on a thread a step execution is bound to known, by its label, to that step execution, the latest made of a label replacing an earlier one; read by the sampler at each reading, never taking a lock the step's thread waits on and logging nothing. Known to the step execution itself, not to its step's name or its id: two jobs of one sampler can hold step executions of one id, as the tests' jobs do, and `EachStepsDoneFollowsItsMainCounterAloneTest.aMainCountersLineOfAnEarlierJobIsNotItsLatestInTheNext` holds that the earlier one is never read.
- `JobSampler`: `takeASample` reading a step's `done` from its main counter's count, where it has counted one item in the invocation, and none otherwise, the census unchanged; the report's `done` and `total` of a step read the same way, and off its last line where its main counter has counted nothing; its javadoc citing this record beside ADR-446 and ADR-450.
- `InvocationReport`: a step's `progress` written where it has a line or a count, its `line` null where it has none.
- The tests above passing.
