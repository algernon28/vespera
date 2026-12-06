# ADR-455 — *No count yet* and *no count reported* are said only by a chart holding no point

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: patch
- **Decided**: by the operator on 2026-12-06, having found byte-level reduction's chart, running, its out-of-scope, broken and code lines climbing, say *no count yet* over them: that the words confuse there, and that a running chart says *no count yet* only where none of its lines holds a point (§1); and, asked, that *no count reported* follow the same rule (§2). This record's own: the test.
- **Amends**: [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md) §2, its rows **Running, no count yet** and **Ran, or kept under its run, and reported no count**, each *"`done` holding no point"*: and no line holding a point (§1, §2). It carries a note at its head.
- **Keeps**: ADR-450 §1, §3 and §4: the bar's count and total, a chart holding no point showing its words alone, and a chart's start at its step's start; its §2's rows *not started* and *finished in an earlier invocation*, and a chart with a count saying nothing; its Consequence *"A chart is drawn empty nowhere: it shows a point, or words"*. [ADR-446](0446-a-steps-chart-draws-its-done-from-the-steps-main-counter-alone.md) §1 and §2: each step's main counter and the chart's `done`.

## Context

**What the operator met.** ADR-450 §2 has a chart whose `done`, its step's main counter, holds no point say *no count yet* while it runs and *no count reported* once frozen, whatever its kinds' lines hold. Byte-level reduction says its main counter only as it goes through its files, and its kinds, out-of-scope, broken, duplicate-of, superseded-by and code, from its first reading on: for minutes its chart drew those lines climbing, its axes and its grid, with *no count yet* centred over them. The words read as the chart being empty, which it was not; a frozen chart of kinds and no `done` read the same with *no count reported*.

## Decision

### 1. A running chart says *no count yet* only where it holds no point

| State | The file | The words |
| --- | --- | --- |
| **Running, no point** | `key` given, `finishedAt` `null`, `finishedEarlier` `false`, and no line holding a point | *no count yet* |
| **Running, a kind's line holding a point and `done` none** | as above, a kind's line holding a point | none |

### 2. A frozen chart says *no count reported* only where it holds no point

| State | The file | The words |
| --- | --- | --- |
| **Ran, or kept under its run, no point** | `finishedAt` given or `finishedEarlier` `true`, lines given, and no line holding a point | *no count reported* |
| **Ran, or kept under its run, a kind's line holding a point and `done` none** | as above, a kind's line holding a point | none |

A chart holding no point shows its words alone (ADR-450 §3); one whose kinds' lines hold points shows them, its axes and its grid, and says nothing, its legend saying which lines it draws. Its `done` line is drawn from the reading at which the main counter first speaks, as before.

### 3. The modules, and run ids

**In the control panel**: `ProgressCharts` alone. No module of the jar changes, so **no run id moves**.

## Alternatives refused

- ***Done: no count yet***, naming the line the words are about. Still words over a plot that has lines, and a word the legend already shows.
- **The words moved out of the plot, under the title.** A second place for words in a chart that has one (ADR-432 §5).

## Consequences

- **A chart says *no count yet* or *no count reported* only while it has nothing to draw**; once any of its lines holds a point, it draws them and says nothing.
- **That a step drew kinds and no count is read off its legend**, `done` standing there with no line.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.EachStepHasAChartBeneathItsLegTest.aRunningStepWithNoCountYetSaysSo` | §1: content redundancy, not finished, its `done` holding no point and a kind one: it says nothing and shows its axes; the content census, not finished, no line holding a point: it says *no count yet* and shows no axis |
| `ui.EachStepHasAChartBeneathItsLegTest.aChartSaysNothingBeforeItsStepStartsAndSaysWhyItDrawsNoCount` | §2: content redundancy, finished, its `done` holding no point and a kind one: it says nothing and shows its axes; the content census, finished, no point: *no count reported*, no axis |

## What the implementation owes

- `ProgressCharts.wordsOf`: *no count yet* and *no count reported* only where the chart holds no point. Its javadoc cites this record.
- The tests above passing.
