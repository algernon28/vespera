# ADR-467 — Embedding scoring's `done` is the characters it has embedded, moving with each chunk

> **Partly amended — see [ADR-478](0478-embedding-scorings-chart-counts-the-tokens-the-runtime-reported-and-their-total-is-shown-once-the-step-finishes.md).** Of §3 and §4: embedding scoring's chart `done` is the tokens the runtime reported for the chunks it has embedded, its file's `doneUnit` `tokens` and its value axis *Done (tokens)*; its `done` and `total` in the report stay the characters while the step has not finished, and are its tokens once it has, `progress` naming them with `doneUnit`; and `report.json`'s `format` is 2, as ADR-392 §5 made it, not the 1 §4 says it keeps: the field is added and the format stays 2. Of §6: the chart counts tokens; nothing is estimated. Of §7: `embedding`'s `ChunkEmbedder` changes, and four stages' run ids move. Of its Tests: the chart's `done` they held in characters is held in tokens by ADR-478's tests. The rest of this record stands.

> **Partly amended — see [ADR-481](0481-generations-chart-and-bar-count-the-clusters-it-goes-through-and-no-bar-shows-a-share-before-its-main-counter-counts.md).** Of §3: where nothing has been counted, embedding scoring is given no `done` and no `total` in the report, and neither its main counter's latest line nor its last line is read for them; its chart holds no point and its bar moves without a fraction. The rest of this record stands.

- **Date**: 2026-12-07
- **Status**: accepted on 2026-12-07.
- **Release**: patch
- **Decided**: on [#975](https://github.com/algernon28/vespera/issues/975), which proposed weighting stage 5c's progress by the characters of the text it embeds, the total summed over the corpus survivors and the usable seeds and `done` moving with each chunk of the occurrence being embedded, read at every reading as ADR-459 reads a main counter, and left to its record which steps take the weighting, the unit the chart and the bar show, where a step run again starts, whether to say that characters are not tokens, and that no run id moves. This record's own: that embedding scoring alone takes it (§1); that the characters counted are the letters and digits stage 2 and seed extraction recorded, `alphanumeric_char_count`, and not `character_count`, which only a change to `extraction` could read (§2); that the main counter keeps its label, line and cadence and moves the step's `done` no longer (§3); that the chart's file names its `done` as characters, its value axis says so and the bar shows its percent alone (§4); that a step run again counts from 0 over the whole total (§5); that nothing is said of tokens, no time being estimated anywhere (§6); and the tests.
- **Amends**: [ADR-446](0446-a-steps-chart-draws-its-done-from-the-steps-main-counter-alone.md) §1, its row `embedding-scoring`, as [ADR-459](0459-a-steps-done-is-its-main-counters-count-at-every-reading-and-not-only-at-its-lines.md) §1 and §4 read it, *"their main counter's count at the sample"*: embedding scoring's chart `done`, and its `done` and `total` in the report, are the characters it has embedded and the characters it embeds in all, at the reading (§2, §3). ADR-459 §2's table, its row of the thirteen steps: twelve, embedding scoring being this record's. [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §2, its axes, the value axis titled *Done (count)* on a step that records no kind of verdict: *Done (characters)* on a chart whose file names its `done` in characters (§4); and §4, the chart file's fields: a `doneUnit` beside them, written for embedding scoring alone (§4).
- **Keeps**: ADR-446 §1's other rows and its label of embedding scoring's main counter, `Stage 5c (embedding scoring, corpus survivors)`; its §2's other bullets and §3. ADR-459 §1 to §4 for the twelve other steps, and for embedding scoring §1's bullets and §4's reading of the report off the main counter's latest line, and else the step's last line, where nothing has been counted. [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md) §2 to §4. [ADR-370](0370-every-bar-of-the-cockpits-steps-carries-its-whole-percent-drawn-on-it-and-nothing-else-of-the-window-changes.md) §2, a bar's percent worked out on the file's whole numbers. ADR-432 §3's lines, §4's `format` 1 and its other fields, §5 and §6. [ADR-438](0438-a-steps-chart-is-kept-under-its-run-as-it-freezes-and-an-invocation-finding-the-step-finished-earlier-draws-it.md), a chart kept under its run and drawn by an invocation finding the step finished. [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3, `report.json` and its `format` 1. [ADR-093](0093-logging-is-explicit-and-process-scoped-console-plus-rolling-file-per-item-and-per-step-at-info.md) and [ADR-192](0192-every-loop-in-every-stage-reports-its-progress-and-no-counter-floods-the-log.md) §4 and §8, each counter's label, its line and its cadence. [ADR-144](0144-a-chunk-the-runtime-refuses-as-too-long-is-split-until-every-piece-fits.md), a chunk refused as too long split until every piece fits. [ADR-211](0211-no-class-holds-every-survivor-of-a-run-another-tables-rows-are-read-a-page-of-survivors-at-a-time.md), no set of a run's survivors held. [ADR-209](0209-the-ledger-is-four-records-behind-one-type-no-capability-module-names-spring-batch-and-a-tables-sql-is-its-owners.md), a table named only by its owner. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.

## Context

**What embedding scoring counts.** Its main counter, `Stage 5c (embedding scoring, corpus survivors)`, counts each corpus survivor once all its chunks are embedded (ADR-446 §1), and ADR-459 draws the chart's `done` and the bar from that count at every reading. A second counter, `Stage 5c (embedding scoring, corpus survivor chunks)`, counts each chunk and says a line every 1,000, with no total; then the usable seeds are embedded under two counters of their own, `seeds` and `seed chunks`, while the main counter stands at its total.

**Where it stands still.** The time a survivor takes is the time its chunks take: one call to the embedding model each (`ChunkEmbedder.embed`), more where the chunk is refused as too long and split until every piece fits (ADR-144). A survivor of many chunks, each refused and split, holds the main counter at one count for minutes: the chart is flat, the bar does not move, and the chunk counter's next line, a thousand chunks on, can be an hour away. Reading the main counter at every reading (ADR-459) does not help, since it does not move inside one survivor.

**What is known before a chunk is sent.** Stage 2 recorded, for every survivor, a row of `extraction_metric` under its run, and seed extraction one for every seed under the seed-measurement run: a row exists exactly where the occurrence's cache key does, and the step finds no conversion to chunk without one. Two of its columns count characters: `character_count`, the normalised text's length, spaces included, and `alphanumeric_char_count`, its letters and digits. The second is read today through `ExtractionMetrics.alphanumericCharCounts`, for at most 1,000 occurrences a statement; no method of `extraction` hands out the first. A survivor's chunk count is known once it is chunked, before its first chunk is sent.

**What moves a run id.** A stage's run id names the last commit touching each module its version spans (ADR-058, `StageModules`), and every stage but byte-level reduction names `extraction`: a method added to `ExtractionMetrics` moves the run ids of extraction, content census, content redundancy, the seed measurement, embedding scoring, arrangement and generation. `pipeline` and the control panel are named by none.

**What the window shows of a step.** The step's row draws a bar and its percent (ADR-370), and its chart the `done` line over the seconds of the invocation, its value axis titled *Done (count)*. Nothing in the window or in `report.html` estimates the time a step has left: the report's one rate is of the verdicts a removing step records each minute (ADR-268 §3).

## Decision

### 1. Embedding scoring alone is weighted by characters

| Step | Its `done` |
| --- | --- |
| `embedding-scoring` | the characters it has embedded (§2) |
| the twelve other steps ADR-446 §1 names a main counter for | their main counter's count at the reading (ADR-459), unchanged |
| `census` and `seed-corpus-comparison` | as ADR-459 §2 has them, unchanged |

- **Generation's embeddings are not on its main counter.** Generation embeds each writing for the retrieval records once, through `RecordInputsOf` and `WritingEmbedder`, while its main counter counts the survivors it copies; weighting that counter moves nothing during those calls.
- **Relevance scoring** reads the vectors embedding scoring stored, and embeds a listed topic's name once each (ADR-435); its main counter counts survivors whose cost is a read.
- **The extraction and seed extraction** convert a file in each item; the characters of its text are not known until it is converted, so no total can be summed before the step starts.
- **The redundancy signatures** shingle text already extracted and call no model: no item of theirs waits on one.

### 2. What embedding scoring counts

**The total is the characters of every corpus survivor of the seed-measurement run and of every usable seed**: each one's `alphanumeric_char_count`, the survivor's under the extraction run it was extracted under, the seed's under the seed-measurement run, the same rows and runs from which the step reads each one's cache key (ADR-206 §4).

- **It is summed before the first chunk is sent**, after the survivors are counted and the usable seeds read: the survivors are gone through as the ledger reads them, a page of at most 1,000 at a time, and `ExtractionMetrics.alphanumericCharCounts` asked of each page; the usable seeds, which the step already holds, asked in the same way. No set of survivors is held (ADR-211), and the sum is said as the survivor count is, by `TimedStatement`'s lines.
- **An occurrence with no row weighs 0.** None is expected: the step stops on an occurrence it finds no cache key for, and a cache key row exists exactly where a metrics row does.

**`done` is the characters of every occurrence the step has finished in this invocation, plus the current occurrence's characters times the chunks of it embedded, divided by the chunks it was cut into**, rounded down.

- **For each occurrence, survivors first and then the usable seeds**, the step: reads its cache key and chunks its cached conversion; asks its characters, by its id, of `ExtractionMetrics.alphanumericCharCounts`; tells the measure its characters and its chunk count; after each chunk is embedded, tells it one more chunk is; once its chunks are embedded, tells it the occurrence is finished, which adds its characters whole; and only then counts it on the survivors' or the seeds' counter.
- **At each boundary between two occurrences `done` is exact**: the sum of the characters of the occurrences finished. **When the step ends it is the total**, the same rows being summed for both.
- **Between two boundaries it moves with each chunk**: a survivor of 48,000 characters cut into 12 chunks adds 4,000 at each.
- **It is held from the first chunk embedded, or the first occurrence finished, in this invocation**, whichever comes first; before then it holds nothing, as a main counter that has counted nothing does (ADR-459 §1).
- **It is made on the step's own thread**, known to the step execution as ADR-459 §1 makes a counter known, the latest made replacing an earlier, and read once at each reading, `done` and `total` off one instance.
- **A chunk split because it was refused (ADR-144) is one chunk**: it is counted once every piece of it is embedded.

### 3. Where it is read, and what the main counter keeps

**At each reading, embedding scoring's chart `done` is the characters it has embedded, and its `done` and `total` in the report are those characters and the total**, in place of its main counter's count and total (ADR-459 §1, §4). The chart's `done` and the bar agree at every reading.

- **Where nothing has been counted, the report reads as ADR-459 §4 has it**: off the main counter's latest line, and else the step's last line; and the chart's `done` holds no point. Since each occurrence's characters are counted before its main counter counts it (§2), the main counter never counts while the characters stand at nothing.
- **The main counter keeps its label, its line and its cadence**, and so do the chunk counters and the seeds' counters: the log's lines are unchanged, and the report's `progress` line is still the step's last line, a count of survivors, chunks or seeds.
- **The main counter's count moves no `done` of embedding scoring**, read or said. ADR-446 §1 keeps naming it, and the report reads its latest line before any character is counted.

### 4. The unit the chart and the bar show

**The chart's file of embedding scoring names its `done` in characters**: `"doneUnit": "characters"`, beside ADR-432 §4's fields, written by every chart of embedding scoring this invocation draws, from its first sample. No other step's file carries it, and a file without it counts its `done` as ADR-432 §3 has it.

```json
{
  "format": 1,
  "step": "embedding-scoring",
  "key": { "embedding-scoring": "<run id>" },
  "finishedAt": null,
  "finishedEarlier": false,
  "doneUnit": "characters",
  "lines": [
    { "name": "done", "seconds": [0, 5, 10], "values": [0, 1000, 5000] }
  ]
}
```

- **A chart drawn from one kept under its run** (ADR-438 §3) carries the kept chart's `doneUnit`, and none where the kept chart has none: a chart kept before this record counts its survivors, and is drawn as counting them.
- **`format` stays 1.** The field is added, and a reader of format 1 that does not know it draws the chart as it did; the window reads nothing else that changed.
- **The window titles the chart's value axis *Done (characters)* where its file names its `done` in characters, and as ADR-432 §2 has it otherwise**, decided at each reading as the chart's words are (ADR-450 §3). Its ticks are a count's, shortened as ADR-371 §3 has them: *48M*.
- **The bar shows its percent alone, unchanged** (ADR-370): a fraction has no unit. Its words stay *running N%*.
- **`report.json` keeps `format` 1**, its step's `done` and `total` now characters for embedding scoring: the window reads them for the fraction alone, and `report.html` draws the `progress` line and neither number.
- **What the log says, and the `progress` line, stay in survivors, chunks and seeds**: *2,600 of 4,015 (64%)* beside a bar at another percent is the log's count beside the share of text embedded.

### 5. A step run again counts from 0 over the whole total

**Embedding scoring run in an invocation after one that did not finish it counts, in its chart and its bar, from 0 over the whole total**, as its main counter does.

- **It goes through every survivor and every usable seed again.** A step not recorded finished runs whole (`TaskletSteps.once`), and `ChunkEmbedder.embed` calls the model for every chunk, a vector already stored under its identity included, storing nothing new: it is idempotent at the row, not at the call. The work of the invocation is the whole total, and a `done` started at what is stored would draw as done the chunks the step is about to send again.
- **It is ADR-459 §3's rule**: a step's `done` and bar count the work of this invocation.
- **A step found recorded finished** embeds nothing and draws the chart kept under its run, or says it finished in an earlier invocation (ADR-438).

### 6. Nothing is said of tokens

**The window and the report say nothing of characters not being tokens.** Neither estimates the time a step has left, so no estimate is shown to qualify; the chart and the bar say how much text is embedded, which is what they show.

### 7. The modules, and run ids

**In `pipeline`**: a class holding the measure of §2, `CharactersEmbedded`, listed in `PipelineHoldsOnlyTheRulesOnRecordTest` as holding no rule, a chart and a bar deciding no verdict, cache key, cluster or text of the deliverable; `EmbeddingScoringTasklet`, which sums the total and tells the measure, and names `ExtractionMetrics` among its collaborators on record; and `JobSampler`, which reads it for embedding scoring and writes `doneUnit`. **In the control panel**: `StepChartFile`, which reads `doneUnit`, and `ProgressCharts`, which titles the axis. **No file of `extraction`, `embedding` or any module a stage's version names changes**: `ExtractionMetrics.alphanumericCharCounts` is read as it is. `StageModules` lists `pipeline` for no stage (ADR-222), and no stage lists the control panel, so **no run id moves**.

## Alternatives refused

- **`character_count`, the issue's proposal.** No method of `extraction` hands it out, and `extraction_metric` is named only by `extraction` (ADR-209); a method added there moves the run ids of seven of the eight run stages, extraction to generation, for a chart. Letters and digits weigh the same text with the spaces and the punctuation left out, and the chart's purpose, to move with the text embedded, is served the same.
- **`done` in survivors, the current one counted by the share of its chunks embedded.** It keeps the log's unit, but a survivor of 48,000 characters and one of 200 count alike at their boundaries, so the bar's pace would still swing with each survivor's length; and a count of survivors with a fraction is one the log never says.
- **A `done` in survivors on the chart and in characters on the bar.** The chart and the bar would disagree at every reading, which ADR-459 §4 ended.
- **The value axis titled by the step's name.** A chart kept under its run before this record counts survivors, and would be drawn under *Done (characters)*.
- **The chunk counter read as `done`.** It has no total, so the bar would move without a fraction (ADR-450 §1), and it restarts for the seeds.
- **A `done` started at what the run has already stored.** The step sends those chunks again, at full cost (§5).
- **The other steps weighted too.** §1 says why each moves nothing by it or cannot know its total.
- **A note on the window that characters are not tokens.** There is no estimate for it to qualify (§6).

## Consequences

- **Embedding scoring's chart and bar move at each reading while one survivor of many chunks is embedded**, by its share of characters at each chunk, before the main counter's or the chunk counter's next line.
- **The bar reaches its end with the last seed embedded**, and no longer stands at the survivors' total while the usable seeds are embedded.
- **The chart's `done` and the bar's percent follow the share of text embedded**, and can differ from the share of survivors the log says.
- **A run of embedding scoring reads each survivor's metrics row twice more**: once in the sum and once by its id; both are lookups by the table's primary key.
- **A chart of embedding scoring kept under its run before this record** is drawn with its survivors' count and *Done (count)*.

## Known limits

- **Characters are not tokens.** Text dense with identifiers, numbers or a script the model splits finely takes more of the model's time per character, and a chunk refused and split (ADR-144) costs two calls or more: the chart's slope still varies, and its line is no promise of the time left.
- **The seeds are embedded after the survivors**: where they are long, the bar's last stretch is theirs.
- **A chunk that takes long moves nothing until it returns.** The measure moves once per chunk; a single chunk of minutes still holds the line flat for those minutes.

## What this does not decide

- **Generation's embeddings of its writings**, which no main counter counts (§1).
- **The report's chart of counts**, still drawn from the lines of the latest counter the running step said (ADR-446 §3).
- **A time estimate for a step**, which nothing shows.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.pipeline.EmbeddingScoringsDoneIsTheCharactersItHasEmbeddedTest.doneMovesAtEachReadingWhileOneSurvivorOfManyChunksIsEmbedded` | §2, §3: three survivors of 1,000, 48,000 and 2,000 characters; the first, of one chunk, finished and counted on the main counter, which says its line, *1 of 3 (33%)*; then the second's chunks embedded one, two and three of 12, a reading 10 s after each: `done` 1,000, 5,000, 9,000 and 13,000 at seconds 0 to 30, never the main counter's 1, no other line said, and the report's step `done` 13,000 of `total` 51,000 |
| `…doneIsTheCharactersOfTheOccurrencesFinishedAtEachBoundaryAndTheTotalAtTheEnd` | §2: survivors of 1,000 and 48,000 characters, then a seed of 2,000 in three chunks, a reading at each boundary and after one of the seed's chunks, and the reading that freezes the chart once the step ends: `done` 1,000, 49,000, 49,666 and 51,000, the report's step `done` and `total` 51,000 at the last |
| `…embeddingScoringsChartNamesItsDoneInCharactersAndAnotherStepsDoesNot`, retired: ADR-478 §4 names the unit tokens, held by `engine.pipeline.EmbeddingScoringsChartCountsTheTokensTheRuntimeReportedTest.embeddingScoringsChartNamesItsDoneInTokensAndAnotherStepsDoesNot` | §4: embedding scoring and relevance scoring each count and a reading falls: embedding scoring's file holds `"doneUnit": "characters"`, relevance scoring's no `doneUnit` |
| `engine.pipeline.EmbeddingScoringsDoneIsTheCharactersItHasEmbeddedTest.aChartDrawnFromOneKeptUnderItsRunCarriesTheKeptChartsUnit` | §4, its first bullet: embedding scoring found finished under its run in two working directories, one keeping a chart with `doneUnit` and one a chart kept without: each file beside the report carries the kept chart's lines, the first `doneUnit` `characters`, the second none |
| `engine.pipeline.EmbeddingScoringCountsTheCharactersOfWhatItEmbedsInvocationTest.eachChunkMovesDoneAndARunAgainCountsFromZero` | §2, §5, end to end: a corpus of one survivor whose conversion the chunker cuts in two, and one seed; the first invocation fails as its second chunk is sent, the second runs whole: at each chunk sent in the first, no count and then half the survivor's letters and digits; in the second, no count, half, then the survivor's, over the survivor's and the seed's at every reading, and the frozen chart's last `done` and the report's step `done` and `total` the sum |
| `ui.EachStepHasAChartBeneathItsLegTest.aChartWhoseFileCountsItsDoneInCharactersTitlesItsValueAxisSo` | §4: embedding scoring's file with `doneUnit` `characters` draws its value axis *Done (characters)*; written again without it and drawn again, *Done (count)* |
| `engine.pipeline.EachStepsDoneFollowsItsMainCounterAloneTest` and `engine.pipeline.EachStepsDoneIsItsMainCountersCountAtEveryReadingTest`, their table | §1: the twelve steps whose `done` is their main counter's, embedding scoring no longer among them |
| `engine.pipeline.EachStepsChartIsKeptBesideTheReportTest.eachStepsChartPlotsItsOwnDoneAndTheKindsOfVerdictItRecords` | ADR-432 §3 and ADR-446 §1, kept: relevance scoring in place of embedding scoring among the eight steps worked |
| `engine.pipeline.EachStepsChartIsKeptBesideTheReportTest.aStepIsNotStartedUntilItRunsThoughItsRunIsReached` and `…twoStepsOfOneRunEachDrawAChartOfTheirOwn` | ADR-432 §4, ADR-438 and ADR-450 §4, kept, with §3 here: embedding scoring's `done` the characters it embedded |
| `PipelineHoldsOnlyTheRulesOnRecordTest` | §7: `CharactersEmbedded` on record as holding no rule, and `extraction.ExtractionMetrics` among `EmbeddingScoringTasklet`'s collaborators |

## What the implementation owes

- `CharactersEmbedded`, in `pipeline`: `over(long total)`, made on a thread a step execution is bound to and known to that step execution as `StageProgress` is (ADR-459), the latest made replacing an earlier; `occurrenceChunked(long characters, int chunks)`, `chunkEmbedded()` and `occurrenceFinished()`, called on the step's thread; `static StageProgress.Reached reachedBy(StepExecution)`, null before its first chunk or occurrence, its count and total read off one instance, taking no lock the step's thread waits on and logging nothing.
- `EmbeddingScoringTasklet`: `ExtractionMetrics` injected; the total summed as §2 has it before the survivors' loop, a page of at most 1,000 survivors at a time; each occurrence's characters asked by its id; the measure told in §2's order, the occurrence finished before the survivors' or seeds' counter counts it; every counter's label and cadence unchanged.
- `JobSampler`: embedding scoring's main reading taken from `CharactersEmbedded.reachedBy` in place of `StageProgress.reachedBy`, once per reading, for its chart and its report alike, the fallback of ADR-459 §4 unchanged; `"doneUnit": "characters"` written in every chart of embedding scoring this invocation draws, and a kept chart's `doneUnit` carried where the chart is drawn from it; its javadoc citing this record.
- `StepChartFile` reading `doneUnit`, and `ProgressCharts` titling the value axis from it at each reading.
- No file under `engine/extraction`, `engine/embedding` or any other module `StageModules` lists changes.
- The tests above passing.
