# ADR-478 — Embedding scoring's chart counts the tokens the runtime reported, and their total is shown once the step finishes

> **Partly amended — see [ADR-481](0481-generations-chart-and-bar-count-the-clusters-it-goes-through-and-no-bar-shows-a-share-before-its-main-counter-counts.md).** Of its Keeps: ADR-467 §3's reading of the report off the main counter's latest line, and else the step's last line, where nothing has been counted, is no longer kept; before its first character is counted, embedding scoring is given no `done` and no `total`. The rest of this record stands.

- **Date**: 2026-12-09
- **Status**: accepted on 2026-12-09.
- **Release**: patch
- **Decided**: by the operator on [#1008](https://github.com/algernon28/vespera/issues/1008), having seen *Done (characters)* under `embedding-scoring`: that its chart shows progress alone, done over elapsed time, with no total drawn; that its `done` is the tokens the runtime reported, Ollama's `prompt_eval_count` summed over each call, the pieces of a chunk split as ADR-144 has it included, and its value axis *Done (tokens)*; that the bar keeps ADR-467's percent, characters done over characters in all, since tokens have no total while the step runs; that no token count is estimated anywhere; that once the step is done its token total, the tokens done at its end, is shown in the report and in the window, the chart's last point equal to it; and that words were weighed and set aside, whitespace words following tokens worse than characters do on text dense with identifiers. With no operator there to ask further, on the evidence of the records and the code, taking the fewest moving parts that leave every record true, this record's own: where the tokens are read (§1); what the step's tokens are and from when they are held (§2); the report's `done` and `total` while the step runs and once it has finished (§3); the chart file's unit, a kept chart's, and what the window draws of each (§4); what `report.html` draws (§5); a runtime that reports no tokens (§6); a step run again (§7); the modules and the run ids that move (§8); and the tests.
- **Amends**: [ADR-467](0467-embedding-scorings-done-is-the-characters-it-has-embedded-moving-with-each-chunk.md) §3, *"At each reading, embedding scoring's chart `done` is the characters it has embedded, and its `done` and `total` in the report are those characters and the total"*: the chart's `done` is the tokens the runtime reported (§2), and the report's are the characters while the step has not finished and its tokens once it has (§3); *"The chart's `done` and the bar agree at every reading"*: they count two units, and agree in that both move at each chunk. §4, *"`"doneUnit": "characters"` … written by every chart of embedding scoring this invocation draws"*: `"doneUnit": "tokens"` (§4); *"The window titles the chart's value axis *Done (characters)* where its file names its `done` in characters"*: and *Done (tokens)* where it names it in tokens (§4); *"`report.json` keeps `format` 1, its step's `done` and `total` now characters for embedding scoring"*: characters until the step has finished, then tokens, its `progress` saying so (§3). §6, *"Nothing is said of tokens"*: the chart counts them and names them; nothing is still estimated (§2). §7, *"No file of `extraction`, `embedding` or any module a stage's version names changes"* and *"no run id moves"*: `embedding`'s `ChunkEmbedder` changes, and four stages move (§8). Its Known limit *"Characters are not tokens"*, as it reads of the chart: the chart is in tokens; it still reads of the bar. It carries a note at its head.
- **Amends**: [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §2, the value axis's titles: *Done (tokens)* on a chart whose file names its `done` in tokens (§4); §6, a frozen chart's title ending with the time its step finished: on a chart whose file names its `done` in tokens, with that `done`'s last value after it (§4). It carries a note at its head.
- **Amends**: [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3, a step's `progress`, *"the last progress line ADR-265 §3 admits, with its counter's `done` and `total` where it has one"*: with `doneUnit` beside them where they are tokens (§3); §5, `drawn`'s `steps` as rows of formatted cells: the progress cell of a step whose `progress` names its unit in tokens gives their total after its line (§5). It carries a note at its head.
- **Keeps**: ADR-467 §1, §2 and §5, embedding scoring alone weighted, the characters it counts and their total, and a step run again counting from 0; §3's reading of the report off the main counter's latest line, and else the step's last line, where nothing has been counted, and the main counter keeping its label, its line and its cadence; §4's first bullet, a chart drawn from one kept under its run carrying the kept chart's `doneUnit`, and its bar showing its percent alone. [ADR-091](0091-there-is-no-tokenizer-the-runtime-counts-tokens-and-the-embedder-identity-is-what-ollama-reports.md): the runtime is the only tokenizer, and nothing counts a token before the call. [ADR-144](0144-a-chunk-the-runtime-refuses-as-too-long-is-split-until-every-piece-fits.md), a chunk refused as too long split until every piece fits. [ADR-459](0459-a-steps-done-is-its-main-counters-count-at-every-reading-and-not-only-at-its-lines.md) §1, a measure made on the step's thread, known to the step execution and read once at each reading, and §3, a step's `done` counting the work of this invocation. [ADR-438](0438-a-steps-chart-is-kept-under-its-run-as-it-freezes-and-an-invocation-finding-the-step-finished-earlier-draws-it.md), a chart kept under its run as it freezes and drawn by an invocation finding the step finished. [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md) and [ADR-455](0455-no-count-yet-is-said-only-by-a-chart-holding-no-point.md), a chart with no point saying *no count yet* while its step runs and *no count reported* once frozen. [ADR-370](0370-every-bar-of-the-cockpits-steps-carries-its-whole-percent-drawn-on-it-and-nothing-else-of-the-window-changes.md), a bar's whole percent. [ADR-371](0371-a-size-of-memory-is-written-in-powers-of-1024-and-only-a-count-axis-of-the-cockpit-is-shortened-to-k-m-b-and-t.md) §3, a count axis's ticks shortened. [ADR-477](0477-a-step-that-counts-nothing-by-design-draws-no-chart-and-its-legs-other-charts-close-up.md), embedding scoring among the steps that draw a chart. ADR-362 §3's `format`, 2, and its other fields.
- **Settles**: [#1008](https://github.com/algernon28/vespera/issues/1008).

## Context

**What the operator saw.** Embedding scoring's chart is titled *Done (characters)* (ADR-467 §4). The embedding model works in tokens, and the operator expects the chart to count what it works in.

**Why it counts characters.** ADR-467 needed a total before the first chunk is sent, for the bar's percent, and the letters and digits stage 2 and seed extraction recorded, `alphanumeric_char_count`, give one. Nothing in Vespera counts tokens ahead of a call: ADR-091 leaves the runtime the only tokenizer, and a tokenizer of Vespera's own would not be the model's.

**What the runtime says after a call.** Ollama's answer to an embedding call carries `prompt_eval_count`, the tokens it evaluated. Spring AI 2.0.0's `OllamaEmbeddingModel` puts it in the response's usage, `EmbeddingResponse.getMetadata().getUsage().getPromptTokens()`, and gives 0 where the answer carries none, as its chat model does for generation, which `ClusterSynthesis` reads (ADR-123). Ollama 0.33.2, the image `compose.yaml` pins and the integration tests run, sums into `prompt_eval_count` the count its runner returns for each input of the call. `docs/research/embedding-tokenizer-sourcing.md` §3.4 records that `/api/embed` returned no token count under 0.33.0. `ChunkEmbedder.embed`, the one class that calls the embedding model for a chunk, returns nothing today; it calls the model once for a chunk, and once for each piece where the runtime refuses the chunk as too long and it is split (ADR-144).

**What the bar and the report need.** The bar draws the fraction of the report's `done` over its `total` (ADR-370), and the window reads those two numbers for nothing else (ADR-467 §4). A total in tokens is known only once the last chunk is embedded.

**What moves a run id.** A stage's version is the last commit touching each module it names (ADR-058, `StageModules`); seed measurement, embedding scoring, the arrangement and generation name `embedding`.

## Decision

### 1. The tokens are what the runtime reported for each chunk, read where the chunk is embedded

**`ChunkEmbedder.embed` returns the tokens the runtime reported for the chunk**: the `prompt_eval_count` of each call whose vector makes the chunk's vector, as Spring AI hands it, summed.

- **A chunk embedded in one call** counts that call's tokens.
- **A chunk refused as too long and split** (ADR-144) counts the tokens of each piece's call, summed over every piece; the call refused carries no answer and counts none.
- **A call whose answer carries no count** counts 0 (§6).
- **A chunk whose vector is already stored counts its tokens too**: the call is made whatever is stored (ADR-467 §5), and the runtime evaluates the text again.
- **Nothing counts a token before the call** (ADR-091): the count is the runtime's, read from its answer. `embedAlone` is unchanged.

### 2. The step's tokens

**Embedding scoring's tokens are the sum of the tokens `ChunkEmbedder.embed` returned for every chunk the step has embedded in this invocation**, the corpus survivors' and then the usable seeds'.

- **A measure, `TokensEmbedded`, holds them.** It is made on the step's thread before the first chunk is sent, known to the step execution as ADR-459 §1 makes a measure known, the latest made replacing an earlier, and told after each chunk the tokens returned for it. It is read once at each reading.
- **It moves once per chunk**, by the chunk's tokens, a split chunk's pieces together.
- **It is held from the first chunk for which a token was reported**; before then it holds nothing, and the chart's `done` holds no point (ADR-459 §1).
- **It has no total, and nothing estimates one**: no tokens per character, no tokens per survivor, no time left.

### 3. The report's `done` and `total`

| Embedding scoring at the reading | The report's `done` and `total` | The chart's `done` |
| --- | --- | --- |
| running, or ended unfinished | the characters it has embedded, of the characters in all (ADR-467 §2) | the tokens it has, none where none is held |
| finished in this invocation, its tokens held | its tokens, `done` and `total` alike, with `"doneUnit": "tokens"` | the same tokens |
| finished in this invocation, no token held | the characters, `total` of `total`, as ADR-467 has it | no point (§6) |

- **The bar's percent is characters done over characters in all while the step runs**, as ADR-467 has it: tokens have no total until the step ends. Once it has finished, tokens over tokens is 100%, as characters over characters was: the bar does not change.
- **At the reading at which the step stands finished, the report's `done` and the chart's `done` are read off one measure at one reading**: the chart's last point and the report's count are the same number.
- **At each reading the steps' states are read before the measures.** The step's thread tells the measure a chunk's tokens before the step can stand finished, so a reading that finds the step finished finds every chunk's tokens in the measure. Read the other way, the last chunk could be reported and the step finish between the two reads: the reading would freeze the chart, keep it under its run (ADR-438) and give the report a count short of that chunk, and a frozen chart takes no later point.
- **`progress` names its unit where its `done` and `total` are tokens**: `"doneUnit": "tokens"`, beside `line`, `done` and `total`, and nowhere else. `report.json` keeps its `format`, 2; the field is added, and a reader that does not know it reads the fraction as before.
- **An invocation that finds the step finished in an earlier one** embeds nothing and reports, as before, no count of it; the chart it draws, kept under its run, carries the total (§4).

### 4. The chart's unit, a kept chart's, and what the window draws

**The chart file of embedding scoring names its `done` in tokens**: `"doneUnit": "tokens"`, written by every chart of embedding scoring this invocation draws, from its first sample, in place of ADR-467's `characters`. No other step's file carries a `doneUnit`.

- **A chart drawn from one kept under its run carries the kept chart's `doneUnit`** (ADR-467 §4, kept): `tokens` for one kept from this record on, `characters` for one kept under ADR-467, and none for one kept before it. Each is drawn in its own unit; nothing converts one into another, and a step's chart is one file at a time, this invocation's or the one kept.
- **The window titles the value axis from the file, at each reading**: *Done (tokens)* where the file names its `done` in tokens, *Done (characters)* where in characters, and as ADR-432 §2 has it otherwise. Its ticks are a count's, shortened as ADR-371 §3 has them.
- **A frozen chart whose file names its `done` in tokens gives their total in its title**: after the time its step finished, a comma and the `done` line's last value grouped by thousands, then *tokens*: *embedding-scoring, finished at 14:02, 61,000 tokens*. A frozen chart counts the step that finished, in this invocation or, kept, in the one in which it finished; a chart frozen with no `done` point gives no total. A chart not frozen gives none: while the step runs, its last point is the tokens so far, and no total is shown.
- **The bar is unchanged** (ADR-370): its percent alone, *running N%* while the step runs.

### 5. What `report.html` draws

**In the table of steps, the progress cell of a step whose `progress` names its unit in tokens gives their total after its line**: the line, a space, an em dash and a space, then the total grouped by thousands and *tokens*, as *Stage 5c (embedding scoring, seeds): 12 of 12 (100%) — 61,000 tokens*; with no line, the total and *tokens* alone. `ReportHtml` makes the cell's text, and the template is unchanged.

### 6. A runtime that reports no tokens

**A call whose answer carries no count adds nothing, and the measure is held only from the first token reported.** Where the runtime reports none for any call of the step, embedding scoring's chart holds no `done` point: it says *no count yet* while the step runs and *no count reported* once frozen (ADR-450 §2, ADR-455), which is what happened; its file still names its `done` in tokens. The report keeps the characters, as §3's last row has it, and no token total is shown anywhere.

- **No other count stands in**: characters drawn on an axis titled in tokens, or tokens estimated from them, would be a number the runtime never reported.
- **A runtime reporting for some calls and not others** gives the sum of those it reported.
- **The runtime Vespera pins reports a count**: a test of the integration suite embeds a chunk on the pinned Ollama and measures the count it returns (ADR-468).

### 7. A step run again

**Embedding scoring run in an invocation after one that did not finish it counts its tokens from 0**, as ADR-467 §5 counts its characters: it sends every chunk again (`TaskletSteps.once`), each call's tokens counted, so the total shown once it finishes is that of every chunk the step sent in the invocation that finished it, the whole step's. An invocation that does not finish it shows no total, and keeps no chart under its run (ADR-438 §1).

### 8. The modules, and run ids

**In `embedding`**: `ChunkEmbedder.embed` returning the tokens of §1. **In `pipeline`**: `TokensEmbedded`, listed in `PipelineHoldsOnlyTheRulesOnRecordTest` as holding no rule, a chart's count and a report's cell deciding no verdict, cache key, cluster or text of the deliverable; `EmbeddingScoringTasklet`, which makes the measure and tells it each chunk's tokens; `JobSampler`, which reads it for the chart and, once the step has finished, for the report, and writes `doneUnit`; `InvocationReport`, which writes `progress`'s `doneUnit`; `ReportHtml`, which draws §5's cell. **In the control panel**: `StepChartFile`, which reads `doneUnit` as written, and `ProgressCharts`, which titles the axis and a frozen chart from it. **`docs/report/report.schema.json`** gives `progress` the optional `doneUnit`, `tokens`.

**By `StageModules` (ADR-058): seed measurement, embedding scoring, the arrangement and generation move**, the arrangement approved again unless `arrangementApproved` holds `auto`; the walk, byte-level reduction, extraction, content census and content redundancy do not. The change to `embedding` shapes no vector, cache key or verdict: what moves the four is ADR-058's rule that any commit to a module a stage names moves its version.

## Alternatives refused

- **A token total estimated while the step runs**, the tokens so far per character times the characters in all: the operator asked for no estimate.
- **Tokens counted ahead of the call by a tokenizer of Vespera's own**: it undoes ADR-091, and a tokenizer that is not the model's would not count what the model counts.
- **Words in place of tokens**: whitespace words follow tokens worse than characters do on text dense with identifiers.
- **The report's `done` and `total` in tokens while the step runs**: there is no total in tokens, and the bar needs one.
- **The report keeping characters once the step has finished**: the operator asked for the token total in the report.
- **The tokens read in `pipeline`, behind `ChunkEmbedder`**, by a wrapper around Spring AI's `EmbeddingModel` or a handler of its observations, so that no file of `embedding` changes and no run id moves. The count is the embedding call's own answer, and `ChunkEmbedder` is the class that makes the call; a wrapper would read `embedding`'s calls from outside its seam and wrap the model for relevance scoring and generation too, and no observation registry is configured to carry them. A run id that moves with a commit that shapes nothing is ADR-058's accepted cost.
- **The characters drawn where the runtime reports no token**: one axis would count two units, under a title naming one (§6).
- **A `doneUnit` of `characters` in the report while the step runs**: the window reads the fraction alone, and nothing would read it.
- **The token total in the step's row in the window, beside its bar**: the row is the bar's, and its percent the fraction's; the chart is where the tokens are drawn, and its title gives the total on a chart kept under its run too.
- **A new `format` for the chart file or the report**: a field is added, and a reader that does not know it draws and reads as before.

## Consequences

- **Embedding scoring's chart counts the tokens the model was given**, its slope the tokens a second, under *Done (tokens)*.
- **Its bar and its chart count two units while it runs**: the bar the share of the text's letters and digits embedded, the chart the tokens so far, with no total.
- **Once it has finished, its token total stands in three places, the same number in each**: the frozen chart's last point and title, the report's `done` and `total`, and the progress cell of `report.html`; and the chart kept under its run ends at it, though the last chunk be reported as the sampler reads (§3).
- **A chart of embedding scoring kept under its run under ADR-467 is drawn in characters**, *Done (characters)*, with no total in its title; one kept before ADR-467, as a count.
- **Four stages' run ids move** with the change that builds this record (§8).
- ADR-467, ADR-432 and ADR-362 carry a note at their heads pointing here.

## Known limits

- **The count is the runtime's**, the tokens it evaluated, which include what it adds to each input, as a model's opening and closing tokens: a chunk split in pieces counts those once for each piece.
- **The tokens of a call the runtime refused are not counted**, though the runtime may have read the text before refusing it.
- **A chunk that takes long moves nothing until it returns**, as under ADR-467.
- **Tokens are counted per chunk, not per second of the model's time**: a chunk refused and split costs a refused call and two more, and the chart's slope still varies.

## What this does not decide

- **Generation's embeddings of its writings**, which no main counter counts (ADR-467 §1).
- **A count of tokens for a step found finished in an earlier invocation in its report**: the report counts the work of the invocation, and the chart kept under the run carries it.
- **A time estimate for a step**, which nothing shows.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.embedding.ChunkEmbedderTest.aChunksTokensAreWhatTheRuntimeReportedForIt` | §1: a chunk of three words, the runtime reporting each input's words and two more: `embed` returns 5 |
| `…aChunkRefusedAndSplitCountsItsPiecesTokensSummed` | §1, with ADR-144: a chunk of three words refused at two, split into one word and two: `embed` returns 3 and 4 summed, 7, and the refused call adds nothing |
| `…aRuntimeReportingNoTokensGivesNone` | §1, §6: a runtime whose answers carry no count: `embed` returns 0, and the vector is stored as before |
| `engine.embedding.OllamaClientIT.aRealContainerReportsTheTokensOfAChunkItEmbeds` | §1, §6: on the pinned Ollama, a chunk of 100 words each one token embedded through `ChunkEmbedder.embed` returns at least 100 |
| `engine.pipeline.EmbeddingScoringsChartCountsTheTokensTheRuntimeReportedTest.theChartsDoneIsTheTokensReportedWhileTheReportKeepsTheCharacters` | §2, §3: a survivor of one chunk reported at 250 tokens, then three of a long survivor's twelve chunks at 5,000 each, a reading after each: the chart's `done` 250, 5,250, 10,250 and 15,250, and the report's 13,000 of 51,000 characters with no `doneUnit` |
| `…onceTheStepFinishesItsTokensAreTheReportsDoneAndTotalAndTheChartsLastPoint` | §3, §5: two survivors and a seed embedded whole, 61,000 tokens, and the step finished: the frozen chart's last `done` 61,000, the report's `done` and `total` 61,000 with `"doneUnit": "tokens"`, and `report.html`'s progress cell its line then *— 61,000 tokens* |
| `…aRuntimeReportingNoTokensLeavesTheChartWithNoPointAndTheReportInCharacters` | §6: every chunk reported at 0 tokens and the step finished: the chart's `done` holds no point and its file names tokens, the report's `done` and `total` the 51,000 characters with no `doneUnit`, and no progress cell says *tokens* |
| `…theLastChunksTokensReportedAsTheStepFinishesAreInTheFrozenChartTheKeptChartAndTheReport` | §3, the order of the reads: the seed's last chunk reported at 250 tokens and the step turned finished as the sampler asks the step's status at a reading, then a further reading: the frozen chart's last `done`, the last `done` of the chart kept under the run (`charts/<run>/chart-step-embedding-scoring.json`) and the report's `done` and `total` all 61,000 |
| `…embeddingScoringsChartNamesItsDoneInTokensAndAnotherStepsDoesNot` | §4: embedding scoring's file holds `"doneUnit": "tokens"`, relevance scoring's no `doneUnit` |
| `engine.pipeline.TheReportFollowsItsSchemaTest.aReportNamingEmbeddingScoringsCountInTokensFollowsTheSchema` | §3, with ADR-362 §3: the report of the job that gives 61,000 tokens above, embedding scoring's `progress` naming `"doneUnit": "tokens"` and no other step's naming a unit, follows `docs/report/report.schema.json` field by field |
| `engine.pipeline.EmbeddingScoringsDoneIsTheCharactersItHasEmbeddedTest.doneMovesAtEachReadingWhileOneSurvivorOfManyChunksIsEmbedded` | §3, ADR-467 §2 kept: while the step runs, no token reported, the report's `done` at each of four readings is 1,000, 5,000, 9,000 and 13,000 characters, of 51,000 |
| `…doneIsTheCharactersOfTheOccurrencesFinishedAtEachBoundaryAndTheTotalAtTheEnd` | §3, §6, ADR-467 §2 kept: the report's `done` at each boundary in characters, and at the end, no token having been reported, the characters' total of total |
| `engine.pipeline.EmbeddingScoringCountsTheCharactersOfWhatItEmbedsInvocationTest.eachChunkMovesDoneAndARunAgainCountsFromZero` | §2, §3, §7, end to end: the scripted model reporting 7 tokens a call, the first invocation failing at the survivor's second chunk: its tokens none then 7 as each chunk is sent, the second's none, 7 and 14, and the frozen chart's last `done` and the report's `done` and `total` 21, `doneUnit` `tokens`; the characters as ADR-467 has them at each call |
| `engine.pipeline.EachStepsChartIsKeptBesideTheReportTest.aStepIsNotStartedUntilItRunsThoughItsRunIsReached` and `…twoStepsOfOneRunEachDrawAChartOfTheirOwn` | ADR-432 §4 and ADR-438, kept, with §2 here: embedding scoring's `done` the 300 tokens reported |
| `ui.EachStepHasAChartBeneathItsLegTest.aChartWhoseFileCountsItsDoneInTokensTitlesItsValueAxisSoAndGivesTheirTotalOnceFrozen` | §4: embedding scoring's file in tokens, running: *Done (tokens)* and a title naming no total; frozen: the title ending *, 61,000 tokens*; frozen in characters, as kept under ADR-467: *Done (characters)* and no total |
| `ui.EachStepHasAChartBeneathItsLegTest.aChartWhoseFileCountsItsDoneInCharactersTitlesItsValueAxisSo` | §4, a chart kept under ADR-467: *Done (characters)*, and *Done (count)* without a unit |

## What the implementation owes

Beside turning the tests above green:

- **`ChunkEmbedder.embed`** returns `long`, the tokens of §1: each call's `getMetadata().getUsage().getPromptTokens()`, 0 where it is null, summed over the pieces of a split chunk; `embedAlone` keeps returning its vector. Its javadoc cites this record.
- **`TokensEmbedded`**, in `pipeline`, package-private and final: `static TokensEmbedded counting()`, made on a thread a step execution is bound to and known to that step execution as `CharactersEmbedded` is, the latest made replacing an earlier; `void reported(long tokens)`, called on the step's thread after each chunk, holding the measure from the first positive count; `static Long reachedBy(StepExecution)`, null before then or where none was made, taking no lock the step's thread waits on and logging nothing. Listed in `PipelineHoldsOnlyTheRulesOnRecordTest` as holding no rule, with this record cited.
- **`EmbeddingScoringTasklet`**: the measure made beside `CharactersEmbedded` before the survivors' loop, and told the tokens `embed` returns for each chunk; every counter's label and cadence unchanged.
- **`JobSampler`**: embedding scoring's chart `done` from `TokensEmbedded.reachedBy` at each reading; its report `done` and `total` from `CharactersEmbedded.reachedBy` as before, and, at a reading at which the step is `finished` and `TokensEmbedded.reachedBy` holds a count, that count for both, read once at the reading for the chart and the report alike, and read, as `CharactersEmbedded` and every main counter are, after the steps' states at that reading (§3); `"doneUnit": "tokens"` in every chart of embedding scoring this invocation draws, a kept chart's `doneUnit` carried as before; its javadoc citing this record.
- **`InvocationReport`**: a step's `progress` carries `doneUnit` where the sampler gives one, and nothing where it gives none; the sampler hands it on `InvocationReport.Step`, the tests that build a `Step` by hand (`ReportHtmlTest`, `TheReportPageSaysAStepIsWaitingForYouTest`) giving none.
- **`ReportHtml`**: §5's cell, the total grouped as `ReportHtml.count` groups, `%,d` under `Locale.ROOT`.
- **`StepChartFile`** gives the chart's `doneUnit` as written, or none; **`ProgressCharts`** titles the value axis from it at each reading, and a frozen chart's title from it and the `done` line's last value, grouped `%,d` under `Locale.ROOT` as the window's counts are, as §4 has them.
- **`docs/report/report.schema.json`**: `progress` gains the optional `doneUnit`, a string of the one value `tokens`; written with this record.
- **`README.md`**, **`docs/architecture.md`** and **`CONTEXT.md`**: what they say of embedding scoring's chart, written with this record, `node docs/render-docs.mjs` run after the second.
- No file of `extraction`, `similarity`, `synthesis` or `corpus` changes.
