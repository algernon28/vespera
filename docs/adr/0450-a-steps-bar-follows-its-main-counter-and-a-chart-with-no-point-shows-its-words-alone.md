# ADR-450 — A step's bar follows its main counter, and a chart with no point shows its words alone

> **Partly amended — see [ADR-455](0455-no-count-yet-is-said-only-by-a-chart-holding-no-point.md).** Of §2: a chart says *no count yet*, running, or *no count reported*, frozen, only where none of its lines holds a point; one whose kinds' lines hold points and whose `done` holds none says nothing over them. The rest of this record stands.

> **Partly amended — see [ADR-459](0459-a-steps-done-is-its-main-counters-count-at-every-reading-and-not-only-at-its-lines.md).** Of §1: a step's `done` and `total` in the report are its main counter's count and total at the reading, once it has counted one item, whether or not it has said a line, and the step's `progress` is given from then, its `line` null until the step says one. The rest of this record stands.

> **Partly amended — see [ADR-481](0481-generations-chart-and-bar-count-the-clusters-it-goes-through-and-no-bar-shows-a-share-before-its-main-counter-counts.md).** Of §1: where a step's main counter has counted nothing in the invocation, the report gives the step no `done` and no `total`, and reads none off its last line, its `progress` line still that last line; its test `beforeItsMainCounterSpeaksAStepsCountIsItsLastLines` is renamed `noStepIsGivenACountBeforeItsMainCounterCountsWhateverAnotherOfItsCountersSaid`, and `aStepsCountAndTotalStayItsMainCountersWhileAnotherCounterRunning` `embeddingScoringIsGivenNoCountBeforeItsCharactersCountWhateverItsCountersSaid`, embedding scoring given no count before its first character is counted, its survivors' 3 of 20 not read off their line. The rest of this record stands.

- **Date**: 2026-12-03
- **Status**: accepted on 2026-12-03.
- **Release**: patch
- **Decided**: by the operator: that a step's bar stops changing between a percent and a moving bar while the step runs, and that a chart with nothing to plot, its step not started or finished in an earlier invocation, shows words in place of empty axes; that every chart starts at 0 at its step's start, so that a step going through between two readings draws a line and not a lone point (§4); and that a step running whose main counter has not spoken says *no count yet*, and *no count reported* only once frozen (§2). This record's own: that the bar's count and total are the main counter's latest line once it has said one (§1), the words a chart not started says (§2), that a chart kept under its run that holds lines and no count says *no count reported* (§2), that any chart holding no point shows no axis and no grid (§3), and the tests.
- **Amends**: [ADR-446](0446-a-steps-chart-draws-its-done-from-the-steps-main-counter-alone.md) §3, *"The report keeps reading each step's last line, whatever its label, for the report's step, its `progress` line and its `counted` and `total`"*: its `done` and `total` are read off the main counter's latest line once it has said one in the invocation, and off the last line before (§1); its Consequence *"The chart's `done` and the bar's percent can disagree"* no longer holds once the main counter has spoken. [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §5, its rows **Not started**, *"its axes as ADR-425 §4 draws an axis of no number … and no text in its plot"*, and **Finished in an earlier invocation**, *"its axes as ADR-425 §4 draws them"*: a chart not started says *not started* (§2), and a chart holding no point shows no axis, no grid line and no zero line (§3). [ADR-438](0438-a-steps-chart-is-kept-under-its-run-as-it-freezes-and-an-invocation-finding-the-step-finished-earlier-draws-it.md) §4, its row **Finished in an earlier invocation, its chart kept**, *"no words"*: where no line of the chart kept holds a `done`, *no count reported* (§2). ADR-432 §3, its samples, a chart's second 0 its first sample in the invocation: a chart's second 0 is its step's start, where the step started before the chart's first sample, and a point stands there (§4). ADR-432 §5, its row **Ran, and reported no count**: *no count yet* while the chart is not frozen (§2).
- **Keeps**: ADR-446 §1 and §2, each step's main counter and the chart's `done`; the report's `progress` line, read off the step's last line, and its chart of counts ([ADR-268](0268-the-progress-page-shows-what-the-stage-that-removes-occurrences-has-removed-and-draws-to-the-data-viz-method.md) §7, [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3). [ADR-370](0370-every-bar-of-the-cockpits-steps-carries-its-whole-percent-drawn-on-it-and-nothing-else-of-the-window-changes.md) §2, the percent worked out on the file's whole numbers, 99 at most while the step runs. ADR-432 §4's file, its shape and `format` 1, and §6's look of a frozen chart. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.

## Context

**A step's bar.** The control panel draws each step's bar and its percent from the `done` and `total` the report gives the step, and a bar moving without a fraction, its percent `…`, where the step runs and the report gives no total (ADR-361 §4, ADR-370). The report read both off the step's last line (ADR-446 §3). A step that says several counters, one over a known total and another running, *`N so far`*, gave a total at one reading and none at the next: embedding scoring says its corpus survivors over their total, and between two of their lines its corpus survivor chunks so far, so its bar went from a percent to a moving bar and back while it ran, and its percent jumped between its loops.

**A chart with nothing to plot.** ADR-432 §5 draws a chart whose step has not started, or finished in an earlier invocation and kept no chart, with its axes as an axis of no number is drawn, `0` and `0 s` between `-1` and `1`, and the not started one with no words. A chart kept under its run whose lines hold no `done`, the seed-corpus comparison's, which says no counter, was drawn frozen with its axes and no words (ADR-438 §4). Each read as a chart drawn empty.

## Decision

### 1. The report's count and total of a step are its main counter's, once it has spoken

**At each reading, a step's `done` and `total` in the report are read off the latest line its main counter (ADR-446 §1) said in the invocation, where it has said one; where it has said none, off the step's last line, as before.** The step's `progress` line stays its last line, whatever its label, and the report's chart of counts is unchanged.

- A step whose main counter counts over a known total holds one fraction from its first line on, whatever other counter or statement it says after it: its bar fills, and does not change to a moving bar while it runs.
- A step whose main counter is a running one, *`N so far`*, gives no total once it has spoken, and its bar moves without a fraction until it ends.
- The seed-corpus comparison and the census, which have no main counter, keep their last line.

### 2. What a chart says

| State | The file | The words |
| --- | --- | --- |
| **Not started** | not there, or `key` empty and `finishedEarlier` `false` | *not started* |
| **Finished in an earlier invocation, no chart kept** | `finishedEarlier` `true` and no line | *finished in an earlier invocation* |
| **Running, no count yet** | `key` given, `finishedAt` `null`, `finishedEarlier` `false`, and `done` holding no point | *no count yet* |
| **Ran, or kept under its run, and reported no count** | `finishedAt` given or `finishedEarlier` `true`, lines given, and `done` holding no point | *no count reported* |
| **Ran, or kept under its run, with a count** | `done` holding a point | none |

A chart says *not started* from the moment the window draws it, before any file is read.

### 3. A chart holding no point shows its words alone

**A chart none of whose lines holds a point shows no axis, no grid line and no zero line**: its title, its plot's background and its words, centred in it as ADR-432 §5 lays them. The words span the plot, 8 px in from each side, their text centred and wrapping within them, so that their size is the plot's whatever they say. A chart that holds a point, of `done` or of a kind, shows its axes and its grid as before. Which it shows is decided at each reading.

### 4. A chart starts at its step's start

**At a chart's first sample in the invocation, where its step started before that sample, a point is first taken at the step's start, which stands at second 0**, and every later sample's second is counted from there:

- **each kind's line** holds there the count standing as the invocation began, as a sample taken then would;
- **`done`** holds 0 there, **only where a later sample holds a `done`**: a step whose main counter has said nothing draws no `done` point, its origin included, and its chart says *no count yet* or *no count reported* (§2).

A step going through between two readings, as a census that walks its archive in under an interval, draws a line from 0 at its start to its count at the reading that freezes it. A step whose start is not known, or falls at its chart's first sample, has no such point. A chart kept under its run before this record is drawn as it was kept.

### 5. The modules, and run ids

**In `pipeline`**: `JobSampler` alone, which also takes each chart's point at its step's start (§4); it stays listed in `PipelineHoldsOnlyTheRulesOnRecordTest` as holding no rule. **In the control panel**: `ProgressCharts` alone. No stage's version names `pipeline` (ADR-222), so **no run id moves**. The chart file's `format` stays 1, and `report.json` keeps its `format` and its fields.

## Alternatives refused

- **The bar keeps the last fraction it drew while the report gives none.** It would hide a step that moves to a loop of no total for good, and the bar would follow whichever loop last gave a total, its percent still jumping between loops.
- **A chart with nothing to plot taken out of its leg's grid.** The grid would move its charts at each step that starts; the words say why a chart is empty where the operator looks for it.

## Consequences

- **A step's bar and its chart's `done` follow one counter** once the main counter has spoken.
- **A chart is drawn empty nowhere**: it shows a point, or words.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.pipeline.EachStepsBarFollowsItsMainCounterTest.aStepsCountAndTotalStayItsMainCountersWhileAnotherCounterRunning` (renamed `…embeddingScoringIsGivenNoCountBeforeItsCharactersCountWhateverItsCountersSaid` by ADR-481, whose §3 turns its claim) | §1: embedding scoring says its corpus survivors, 3 of 20, then its survivor chunks, 1,000 so far: at the reading after, the report's step holds `done` 3 and `total` 20, and its `progress` line the chunks' |
| `engine.pipeline.EachStepsBarFollowsItsMainCounterTest.beforeItsMainCounterSpeaksAStepsCountIsItsLastLines` (renamed `…noStepIsGivenACountBeforeItsMainCounterCountsWhateverAnotherOfItsCountersSaid` by ADR-481, whose §3 turns its claim) | §1: byte-level reduction's sizes read say 4 of 10, its main counter nothing: the report's step holds `done` 4 and `total` 10 |
| `ui.EachStepHasAChartBeneathItsLegTest.aChartSaysNothingBeforeItsStepStartsAndSaysWhyItDrawsNoCount` | §2, §3: a chart not started says *not started*, one finished in an earlier invocation *finished in an earlier invocation*, one that ran with no count *no count reported*, each of the three holding no point shows no axis; a chart reporting no count but a kind's point shows its axes; a chart with a count shows its axes and says nothing |
| `ui.EachStepHasAChartBeneathItsLegTest.longerWordsAfterShorterOnesAreDrawnWhole` | §3: the extraction's chart drawn saying *not started*, then drawn again from a file of a step finished in an earlier invocation: it draws *finished in an earlier invocation* whole, its words spanning the plot 8 px in from either side |
| `ui.EachStepHasAChartBeneathItsLegTest.aRunningStepWithNoCountYetSaysSo` | §2: content redundancy, not finished, its `done` holding no point and a kind one: it says *no count yet* and shows its axes |
| `engine.pipeline.EachStepsChartStartsAtItsStepsStartTest.aCensusThatWalksBetweenTwoReadingsDrawsALineFromZero` | §4: the census starts, walks 45,000 entries and ends at second 3; the one reading at second 10 freezes its chart, `done` 0 at second 0 and 45,000 at second 10 |
| `engine.pipeline.EachStepsChartStartsAtItsStepsStartTest.aStepWhoseMainCounterHasNotSpokenDrawsNoDoneAtItsStart` | §4: byte-level reduction, only its sizes read said, a reading 10 s after it started: `done` holds no point, each of its five kinds a point at seconds 0 and 10 |
| `engine.pipeline.EachStepsChartIsKeptBesideTheReportTest.twoStepsOfOneRunEachDrawAChartOfTheirOwn` | §4: relevance scoring starts 5 s before its first reading: its `done` 0 at second 0, then its count at seconds 5 and 15 |
| `ui.EachStepHasAChartBeneathItsLegTest.aChartKeptWithLinesAndNoCountSaysItReportedNone` | §2: a chart kept under its run, `finishedEarlier` `true`, its `done` line holding no point and no kind's point: it says *no count reported* and shows no axis |
