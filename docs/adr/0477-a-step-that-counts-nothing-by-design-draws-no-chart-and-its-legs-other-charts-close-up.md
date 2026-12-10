# ADR-477 — A step that counts nothing by design draws no chart, and its leg's other charts close up

> **Partly amended — see [ADR-481](0481-generations-chart-and-bar-count-the-clusters-it-goes-through-and-no-bar-shows-a-share-before-its-main-counter-counts.md).** Of §4: its example of a step whose main counter said nothing is the generation where its walk goes through no cluster, not where it copies no survivor. The rest of this record stands.

- **Date**: 2026-12-09
- **Status**: accepted on 2026-12-09.
- **Release**: patch
- **Decided**: by the operator on [#1006](https://github.com/algernon28/vespera/issues/1006), having seen *no count reported* under `seed-corpus-comparison` on a finished run, that a step expected to produce no chart shows nothing at all: no chart and no *no count reported*. With no operator there to ask further, on the evidence of the records and the code, taking the fewest moving parts that leave every record true, this record's own: which steps those are, derived from ADR-446 §1's table of main counters and held to it by a test (§1); that nothing stands in the chart's place, the leg's other charts filling its grid as ADR-432 §2 fills it (§2); that the jar still writes the step's chart file and the window draws nothing of it (§3); that *no count reported* stays for every step that has a chart (§4); and the tests.
- **Amends**: [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §2, *"one `step-chart-<step>` for each of its steps, in step order: the fifteen `LineChart`s of the job's steps"* and *"relevance's five in a row of three and one of two"*: one for each of its steps that draws a chart (§1), fourteen, and relevance's four in a row of three and one of one (§2). §5, its four states and *"The window tells a chart's state from its file alone"*: of a step that draws a chart; a step that draws none is in no state and says nothing (§2, §3). §10, *"`ProgressCharts`"*: it holds the steps that draw no chart (§1). It carries a note at its head.
- **Amends**: [ADR-438](0438-a-steps-chart-is-kept-under-its-run-as-it-freezes-and-an-invocation-finding-the-step-finished-earlier-draws-it.md) §2 and §4, an invocation finding a step finished in an earlier invocation drawing the chart kept under its run, or saying *finished in an earlier invocation*: not for a step that draws no chart, whose chart kept under its run is still written (§1 there) and drawn nowhere (§3). It carries a note at its head.
- **Keeps**: [ADR-446](0446-a-steps-chart-draws-its-done-from-the-steps-main-counter-alone.md) §1 and §2, each step's main counter, the seed-corpus comparison having none, and a step that ran and whose main counter said nothing holding no `done` point; its Consequence *"A step whose main counter says nothing in an invocation says no count reported"*, of a step that draws a chart. [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md) §1, the bar, the seed-corpus comparison's keeping its last line; §2 to §4, of every chart drawn; its refused alternative *"A chart with nothing to plot taken out of its leg's grid"*, whose ground, the grid moving at each step that starts, §2 here does not meet. [ADR-455](0455-no-count-yet-is-said-only-by-a-chart-holding-no-point.md), *no count yet* and *no count reported* said only by a chart holding no point. ADR-432 §3's lines, §4's fifteen files, their shape and `format` 1, the window reading them, and §6's freezing. [ADR-418](0418-every-stages-chart-is-written-empty-as-the-job-of-vespera-run-begins-and-frozen-only-within-its-invocation.md) §1 and §4, the fifteen files written empty as the job begins and the census's chart. [ADR-412](0412-stage-0s-chart-is-kept-under-the-walk-the-census-keeps-and-a-new-key-empties-no-other-stages-chart.md) §2, the census's `done`, its entries walked. [ADR-361](0361-the-cockpits-steps-fold-into-the-progress-pages-four-legs-and-its-copy-of-their-table-is-held-to-the-pages-by-a-test.md), the legs, their steps' rows and bars, the seed-corpus comparison's among them. [ADR-285](0285-the-control-panel-is-a-second-jar-of-this-build-under-a-package-of-its-own-outside-the-nine-modules-linking-no-class-of-the-jar.md) §3, the window linking no class of the jar. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.
- **Settles**: [#1006](https://github.com/algernon28/vespera/issues/1006).

## Context

**What the operator saw.** On a finished run the relevance leg's second chart, `seed-corpus-comparison`'s, said *no count reported*. The operator read it as something gone wrong; the step had finished normally.

**Why it says so.** The seed-corpus comparison says no counter: its statements' labels hold a `/`, which no counter's label admits, and ADR-446 §1 names it no main counter. Its chart's `done` therefore holds no point at any sample, and it records no kind of verdict, so its chart holds no point at all. Its file, written by `JobSampler` as every step's is (ADR-432 §4), is frozen with a `done` line of no sample, and ADR-450 §2 as ADR-455 §2 has it draws such a chart as its words alone: *no count reported*. The same file kept under the seed-measurement run (ADR-438 §1) draws the same words in a later invocation finding the step finished. What the words say of a step whose main counter said nothing, they say of this step every time it runs.

**Which steps have no `done` by design.** ADR-446 §1's table, held in `JobSampler` as `MAIN_COUNTER`, names a main counter for thirteen of the fifteen steps. Of the other two, the census has its own `done`, the entries walked its own line says (ADR-412 §2, ADR-418 §4), and its chart draws a line on every invocation that walks. The seed-corpus comparison has none. A step added to the job later with no main counter would be a second such step.

**What the window knows.** The window links no class of the jar (ADR-285 §3); it reads the jar's files and holds as text what it must know of the steps before any file is read: the legs and their steps (`Legs.ALL`, held to the report's tables by `pipeline.TheControlPanelsLegsAreTheReportsTest`) and the steps that judge, whose value axis names verdicts (`ProgressCharts.JUDGING`). It draws every chart as it is built, saying *not started* before any file is read (ADR-450 §2). A chart file says nothing of whether its step has a main counter, and a chart of no point is drawn alike whether its step counted nothing by design or its main counter said nothing.

**The grid.** ADR-432 §2 fills a leg's grid with its charts in step order, a row at a time, a last row of fewer leaving the rest of its width empty. ADR-450 refused taking a chart with nothing to plot out of the grid because the grid would move its charts at each step that starts.

## Decision

### 1. Which steps draw no chart

**A step of the job draws no chart where ADR-446 §1 names it no main counter and it is not the census**, whose `done` is its entries walked (ADR-412 §2). Today that is the seed-corpus comparison alone.

- **The window holds those steps as text**, in `ProgressCharts`, as it holds the legs and the steps that judge, since it links no class of the jar.
- **A test holds them to `JobSampler`'s table**: every step of `Legs.ALL` draws a chart where the table names it a main counter or it is the census, and draws none otherwise. A step added to the job with no main counter fails it until the window draws no chart of it; a step later given a main counter, as the seed-corpus comparison would be by a counter of its own, fails it until the window draws its chart.
- **Which steps draw no chart is decided by the step alone**, never by a file or a reading: it is the same from the moment the window is drawn, whatever the working directory holds.

### 2. Nothing stands in its place, and its leg's other charts close up

**For a step that draws no chart the window draws no `step-chart-<step>` and no `step-chart-words-<step>`**: no title, no axes, no words, *not started*, *no count yet*, *no count reported* and *finished in an earlier invocation* among them, and no empty slot.

- **Its leg's grid holds the charts of its other steps, in step order**, as ADR-432 §2 fills it: as many columns as fit, a row at a time, a last row of fewer leaving the rest of its width empty. At the window's opening size the relevance leg holds four charts, seed extraction, embedding scoring and relevance scoring in a row of three, the relevance floor alone in a second. The other legs are as they were.
- **The grid moves at no reading.** A chart is left out by its step, as the window is drawn; no chart enters or leaves the grid as steps start or finish, which is what ADR-450 refused.
- **The step's row stays**, its bar, its percent, its state and its Stop as ADR-361 and ADR-450 §1 draw them. Only its chart goes.

### 3. The jar writes the step's chart file as before, and the window draws nothing of it

**`JobSampler` behaves as before.** It writes `chart-step-seed-corpus-comparison.json` empty as the job begins, starts and freezes it as every step's (ADR-432 §4 and §6, ADR-418 §1), and keeps it under the step's run as it freezes (ADR-438 §1). **The window reads the fifteen files as before and draws nothing of the file of a step that draws no chart.**

### 4. *No count reported* stays for every step that draws a chart

**A step that draws a chart says what ADR-432 §5, ADR-450 §2 and ADR-455 have it say**, unchanged: a frozen chart none of whose lines holds a point says *no count reported*. That is the case of a step whose main counter said nothing in the invocation, as the generation where it copies no survivor (ADR-446's Consequences), and it is informative: the step was expected to count and did not. Content redundancy where no occurrence is signed draws its kind's line and says nothing (ADR-455 §2).

### 5. The modules, and run ids

**In the control panel**: `ProgressCharts` alone, building no chart for a step of §1 and leaving it out of its leg's grid. **In the jar**: `JobSampler`'s javadoc alone, naming the test of §1. **No behaviour of the jar changes**, so no stage's version moves and **no run id moves** (ADR-222). The chart files, their `format` 1, `report.json` and `report.html` are unchanged.

## Alternatives refused

- **A fixed list with no test holding it to the table.** A step added with no main counter would say *no count reported* on every run until someone met it, as this one did.
- **The window telling such a step from its file**, a chart frozen with no point. A step whose main counter said nothing leaves the same file; that case is the one *no count reported* is for (§4). And the window would draw *not started* until the step ran, then take the chart away, moving the grid at a reading.
- **A field of the chart file saying the step has no main counter.** A change to the jar, the file's shape and its readers, for what the step's name already says; a file not yet written, or written by an earlier version, would say nothing, and the window draws before it reads any file.
- **An empty slot where the chart stood**, so that the relevance leg keeps its five cells. A gap in a row reads as a chart missing, which is something shown; ADR-432 §2's grid has no empty cell but at a last row's end.
- **The jar writing no chart file for the step.** A change to `JobSampler`, ADR-418 §1's fifteen files and ADR-438 §1's kept charts, for nothing the operator would see; a file an earlier invocation wrote would stay, as nothing deletes a chart's file (ADR-432 §4).
- **Other words for the step**, as *no count by design*. The operator asked for nothing at all.

## Consequences

- **The relevance leg shows four charts**, and no chart under it says *no count reported* where nothing went wrong.
- ***No count reported* now always means a step expected to count counted nothing.**
- **A step added with no main counter is caught by the test** before it ships with a chart that can only say *no count reported*.
- **The seed-corpus comparison's chart files are written and kept and drawn by nobody.** They cost a few bytes each.
- ADR-432 and ADR-438 carry a note at their heads pointing here.

## Known limits

- **The window's list is a copy.** It is held to `JobSampler`'s table by a test, as `Legs.ALL` is held to the report's; a build that changed one and not the other does not pass.
- **The test reads `JobSampler.MAIN_COUNTER` by reflection**, the window linking no class of the jar; a rename of that field fails the test, not the window.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.EachStepHasAChartBeneathItsLegTest.eachLegHoldsItsStepsChartsBeneathItsBarsThreeToARowAtTheOpeningSize` | §2, with ADR-432 §2: each leg's pane holds a chart for each of its steps but the seed-corpus comparison, in step order; the relevance leg's four stand in a row of three and one of one at the opening size, the other legs as before |
| `ui.EachStepHasAChartBeneathItsLegTest.aStepThatCountsNothingByDesignDrawsNoChartAndAStepWhoseMainCounterSaidNothingSaysSo` | §2 to §4, the operator's case: the seed-corpus comparison's file frozen with a `done` of no point, as the jar writes it, and the generation's the same: the window draws no `step-chart-seed-corpus-comparison` and no `step-chart-words-seed-corpus-comparison`, the step's row stands, and no text of the relevance leg's charts says *no count reported*; the generation's chart says *no count reported* and shows no axis |
| `ui.EachStepHasAChartBeneathItsLegTest.aStepDrawsAChartWhereTheJarNamesItAMainCounterOrItIsTheCensus` | §1: over a working directory holding no chart file, each step of `Legs.ALL` draws a chart where `JobSampler`'s table names it a main counter or it is the census, and none otherwise; the steps drawing none are the seed-corpus comparison alone |

ADR-450's and ADR-455's tests stand: none of them draws the seed-corpus comparison's chart, and the javadoc of `aChartKeptWithLinesAndNoCountSaysItReportedNone`, which gave it as its example, no longer does.

## What this does not decide

- **A count for the seed-corpus comparison.** Were it given a counter, and the table a main counter for it, §1's test would ask for its chart again.
- **The report's step, its bar and its percent**, unchanged (ADR-450 §1).
- **Whether the window reads a file it draws nothing of.** It reads the fifteen as before; leaving one unread is no part of this record.

## What the implementation owes

Beside turning the tests above green:

- **`ProgressCharts`** holds the steps that draw no chart, `seed-corpus-comparison`, as text; its constructor builds no chart for them and adds none to their leg's grid; `show` draws nothing of their files. Its class javadoc, *"The cockpit's fifteen charts"*, says fourteen, one for each step but those of §1, citing this record.
- **`JobSampler.MAIN_COUNTER`** keeps its name and shape, a `Map` from a step's name to its main counter's label, which §1's test reads; its javadoc names that test.
- **`README.md`**'s operator text, *"Beneath an open part's steps, a chart for each of its steps"*, says the seed-corpus comparison draws none.
- **`docs/architecture.md`**'s control-panel paragraph, *"each open leg holding a chart for each of its steps"*, says the seed-corpus comparison draws none, citing this record; `node docs/render-docs.mjs` is run after it, so that its `--check` passes.
- **`CONTEXT.md`**'s Control panel entry, *"beneath each leg's bars a chart for each of its steps"*, says the seed-corpus comparison draws none, citing this record; corrected with this record.
- Nothing else: `Legs`, `Looking`, `StepChartFile`, `StepsChart`, the stylesheet and every class of the jar but `JobSampler`'s javadoc are unchanged.
