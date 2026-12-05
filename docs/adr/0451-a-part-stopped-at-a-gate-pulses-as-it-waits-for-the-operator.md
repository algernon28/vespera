# ADR-451 — A part stopped at a gate pulses as it waits for the operator

- **Date**: 2026-12-05
- **Status**: accepted on 2026-12-05.
- **Release**: minor
- **Decided**: by the operator: that a part of the Architecture window lit *at a gate* moves, so that the drawing of a run stopped at a gate says that it waits for the operator, and that the window's motion switch is seen to act there. This record's own: that its outline pulses on the timeline a running part's does, fading half as deep (§1), that nothing else moves at a gate (§2), and the test.
- **Amends**: [ADR-442](0442-the-architecture-window-draws-the-reference-picture-and-lights-what-runs-from-what-the-cockpit-reads.md) §6, *"Two things move, and nothing else: the outline of a running part pulses, and along a wire carrying data run arrows"*: a third moves, the outline of a part at a gate (§1).
- **Keeps**: ADR-442 §5, a state told by a colour, an outline and a word, the gate's double outline and *⏸ at a gate*; §6's switch, *as the system*, *on* and *off*, the motion stopping while the window is hidden or minimized, and a finished, failed, stopped or waiting part never moving; §3, what lights a part. [ADR-447](0447-the-architecture-windows-texts-stand-clear-of-their-outlines-and-the-products-parts-carry-their-official-logos.md), the drawing's sizes and logos. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.

## Context

ADR-442 §6 moves a running part's outline and the arrows along a wire carrying data, and nothing else. A run stopped at a gate has ended: no part runs and no wire carries data, so the drawing stands still whatever the switch says, and the switch reads as one that does nothing. A gate is the one ending that waits on the operator: the stage lit at a gate is where the next run takes up, once its value is given.

## Decision

### 1. A part at a gate pulses

**The outline of a part lit at a gate pulses on the one timeline that pulses a running part's** (ADR-442 §6), in the same cycle, **fading half as deep**: from its full opacity to `1 − (1 − f) / 2`, where a running part's fades to `f`, the faintest it reaches. It pulses whether the invocation has ended or not, for as long as the report read lights it at a gate; its double outline, its colour and its word stand as ADR-442 §5 draws them, so that it is not taken for a running part at any point of its cycle.

### 2. Nothing else moves at a gate

A wire carries data only where its far part runs (ADR-442 §6), so no runner moves at a gate. With motion off, or the window hidden or minimized, the part at a gate stands still at its full opacity, as a running part does.

### 3. The modules, and run ids

**In the control panel**: `ArchitectureView` alone. No class of `pipeline` or of a stage's module changes, so **no run id moves**.

## Alternatives refused

- **A slower pulse for a gate than for a running part.** It needs a second timeline or a cycle that does not close on itself, for a difference its depth already makes.
- **The gate's arrows moving into the gate.** No data goes there while the run is stopped; an arrow running would say it does.

## Consequences

- **The drawing of a run stopped at a gate moves**, with motion on, at the stage the next run takes up.
- **The motion switch is seen to act after a run has stopped at a gate**, and still does nothing where the run finished, failed or was stopped.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheArchitectureWindowTest.aPartAtAGatePulsesHalfAsDeepAsARunningOneAndStandsStillWithMotionOff` | §1, §2: a report whose content redundancy is stopped at a gate, its child ended, read with motion on: posed half way through its cycle, content redundancy's outline stands at `1 − (1 − f) / 2`, every finished part's at 1, and no runner shows; with motion off, its outline stands at 1 at every point of the cycle |
