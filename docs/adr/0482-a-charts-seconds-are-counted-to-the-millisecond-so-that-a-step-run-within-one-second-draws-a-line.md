# ADR-482 — A chart's seconds are counted to the millisecond, so that a step run within one second draws a line

- **Date**: 2026-12-10
- **Status**: accepted on 2026-12-10.
- **Release**: patch
- **Decided**: by the operator on [#1010](https://github.com/algernon28/vespera/issues/1010), having seen the relevance floor's chart, finished in the invocation, draw one dot at 0 s: that no chart of a step that ran in the invocation is a lone point. Under the operator's delegation: that a second is counted to the millisecond (§1), and the test.
- **Amends**: [ADR-371](0371-a-size-of-memory-is-written-in-powers-of-1024-and-only-a-count-axis-of-the-cockpit-is-shortened-to-k-m-b-and-t.md) §4, *"to one decimal at most"*: a spacing under 1 s is written to the decimals it needs (§2). [ADR-450](0450-a-steps-bar-follows-its-main-counter-and-a-chart-with-no-point-shows-its-words-alone.md) §4, *"every later sample's second is counted from there"*: a sample's second is the time since the step's start in seconds, a fraction where it is not whole (§1). It carries no note: its other lines stand.
- **Keeps**: ADR-450 §4's point at the step's start and its `done` 0 there only beside a later `done`; ADR-422 §1, a line of one sample drawn as a marker; ADR-432 §4's file and its `format` 1, whose `seconds` are numbers.
- **Settles**: [#1010](https://github.com/algernon28/vespera/issues/1010).

## Context

**What the operator saw.** The relevance floor started and finished inside one second. Its point at the step's start was second 0, and its sample at the reading that froze it was second 0 too, the elapsed time counted in whole seconds and cut down. Two samples of 0 lay at one place: the window drew one dot, its axes `-1` to `1` and `0` to `1 s`.

## Decision

### 1. A second is counted to the millisecond

**A sample's second is the time from the chart's first point, the step's start, to the sample, counted in whole milliseconds and written as seconds**: a reading 437.6 ms after the start stands at `0.437`, not `0`. A step that starts and ends within one reading draws two points apart, a line from its start to the reading. A whole second is written with its decimal, `10.0` where the file held `10`: a number either way, to the window (ADR-432 §4) and to the job reading a kept chart (ADR-438 §2). The file's `format` stays 1; the window draws the numbers the file holds (ADR-382 §4).

### 2. A time tick under one second is written to the decimals it needs

**On an axis of time ticked every less than 1 s, a tick is written to as many decimals as the spacing needs, up to six** (`0.25 s`, `0.05 s`, `0.005 s`), so that two ticks side by side never read alike (ADR-371 §4, whose one decimal stands for a spacing of 1 s or more).

### 3. The modules, and run ids

**In `pipeline`**: `JobSampler`; **in the control panel**: `ProgressCharts`' `timeTick`. No stage's version names `pipeline` (ADR-222), so **no run id moves**.

## Alternatives refused

- **A lone dot with words.** ADR-450 §4 decided that a step going through draws a line, not a point.
- **The reading's second counted up to the next whole second.** It would draw a step as lasting longer than it did.

## Consequences

- **A step that ran within one second draws a line** of at most a second.
- A chart's seconds are no longer all whole numbers.

## Known limits

- **A reading less than a millisecond after its step's start stands at second 0**, beside the step's start, and the chart draws one point there as before (ADR-422 §1).

- **A chart whose samples all sit at one second that is not whole, with no start point, is ticked off its middle** (ADR-425's Known limit, which rests on whole seconds); it needs a chart of one `done` point and no step start, and is accepted.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.pipeline.EachStepsChartStartsAtItsStepsStartTest.aStepThatRunsWithinOneSecondDrawsALineNotALonePoint` | §1: the census starts and ends at second 0 counting 0, the one reading 437.6 ms after its start: `done` holds 0 at second 0 and 0 at second 0.437, the 0.6 ms beyond the last whole millisecond dropped |
| `ui.TheCockpitsValueTicksTest.aCountTickIsShortenedAndASizeTickIsNot` | §2: ticks every 0.25 s, 0.05 s and 0.005 s read distinct, to the decimals the spacing needs |
