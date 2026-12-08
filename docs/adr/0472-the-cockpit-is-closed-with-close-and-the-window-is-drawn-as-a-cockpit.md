# ADR-472 — The cockpit is closed with `close()`, and the window is drawn as a cockpit, not as a root

- **Date**: 2026-12-08
- **Status**: accepted on 2026-12-08.
- **Release**: patch
- **Decided**: on [#992](https://github.com/algernon28/vespera/issues/992), what the records are brought in line with: the rename the operator decided on [#985](https://github.com/algernon28/vespera/issues/985), `Cockpit.closed()` becoming `close()`, `Cockpit` implementing `AutoCloseable`, and `ControlPanelWindow.drawn(ControlPanelState)` returning the `Cockpit` (§1, §2); that a short later record, this one, covers it, and a note at the head of each record amended says so (§3).
- **Settles**: [#992](https://github.com/algernon28/vespera/issues/992).
- **Amends**: [ADR-342](0342-the-control-panel-is-a-javafx-window-inside-the-vespera-jar-opened-by-the-jar-started-with-no-argument-and-its-loopback-server-and-pages-are-gone.md) §2, its third step's *"whose root `ControlPanelWindow.drawn(ControlPanelState)` draws"*; [ADR-344](0344-the-control-panels-window-is-one-cockpit-run-and-stop-the-steps-as-bars-beside-the-output-the-progress-pages-three-charts-the-profile-and-the-folders-to-include-starting-from-the-real-configuration.md) §1, *"its root drawn by `ControlPanelWindow.drawn(ControlPanelState)`"*; [ADR-414](0414-the-analysis-reports-open-in-a-reports-window-of-their-own-a-tab-each-and-the-cockpit-keeps-its-list-and-two-tabs.md) §7, *"`closed()` closes it beside the Profile window"*; [ADR-469](0469-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md) §13, *"in `Cockpit.closed`"*. Each carries a note at its head.
- **Keeps**: ADR-342 §2's other steps, the window ADR-344 §1 describes and the ids of its parts; ADR-414 §7's other lines; ADR-469 §13's other sentences, the thread's start, its stop at a drawing that finds the window no longer showing, and `Handover.stop`.

## Context

The rename shipped with #988 and left four records naming what the code no longer has:

- ADR-469 §13 names `Cockpit.closed`, where the reading thread stops with the window.
- ADR-414 §7 names `closed()`, which closes the Reports window beside the Profile window.
- ADR-344 §1 and ADR-342 §2 say `ControlPanelWindow.drawn(ControlPanelState)` draws the window's root. It now returns the `Cockpit` drawn on no stage, which holds the root, for a test that looks at the layout; it is not public.

A settled record is reopened only by a later record, so none of the four is edited below its note.

## Decision

### 1. `Cockpit.close()` shuts down what the cockpit holds

`Cockpit` implements `AutoCloseable`, and `close()` is what `closed()` was: it stops the window's reading thread with its handover, stops the check clock, and closes the Profile window, the Reports window and the Architecture window. The stage's `setOnHidden` calls it. Wherever a record says `Cockpit.closed` or `closed()` of the cockpit, it reads `Cockpit.close()`, and its sentence otherwise stands: the reading thread stops with the window (ADR-469 §13) and the Reports window closes beside the Profile window (ADR-414 §7).

### 2. The window is drawn as a cockpit

`ControlPanelWindow.drawn(ControlPanelState)` returns the `Cockpit` drawn from the state, its folder dialogs and its reports opened by nothing, on no stage; it is not public. The window's root is that cockpit's `root()`, which `shownOn` and so `start` set on the scene. Wherever a record says `drawn(ControlPanelState)` draws the root, it reads: the root is the cockpit's, drawn through `ControlPanelWindow`, which is still the one class of the control panel that extends `Application` (ADR-342 §2). A cockpit drawn on no stage holds a reader thread and a check clock, so what draws one closes it, in a `try` with the cockpit as its resource.

### 3. How the records are brought in line

This record covers the rename; the four records amended carry a note at their head naming it and the sentence it changes, as the repository's records do (ADR-456, ADR-469). No other record names `closed()` of the cockpit or `drawn` as drawing the root, and `CONTEXT.md` names neither.

### 4. Run ids

No class of `corpus`, `extraction`, `similarity`, `embedding` or `synthesis` changes: no run id moves.

## Consequences

- **No record's current reading names `closed()` or says `drawn(ControlPanelState)` draws the root** without a note at its head, and this record, saying otherwise.
- **Nothing in `src/main` changes**: the code is as this record has it.

## Alternatives refused

- **Editing the four records' lines.** A settled record is reopened only by a later record.
- **A note in each record and no record of its own.** A note points at a record that holds the decision; the rename is a decision the records' sentences rest on, and a record cites it where a later one must.
- **Leaving the rename to the code's own javadoc.** The records are what the sentences are cited from; the javadoc does not reach them.

## Tests

The rename's behaviour is held already: `ui.ACockpitDrawnOnNoStageIsClosedWithItsTestTest` closes a cockpit drawn on no stage and finds no reading thread left. The record's claim of the four records is held by `node docs/check-claims.mjs` and `node docs/render-docs.mjs --check`, which read the index, the notes and the registered file.

Not held by a test: that no `drawn(state)` site leaves its cockpit open, and that `drawn(state)` starts no check clock, which [#993](https://github.com/algernon28/vespera/issues/993) pins.

## What this does not decide

- **Whether a helper that draws a cockpit may run anything between `drawn(state)` and the `try` that closes it**, which #993 decides.

## What the implementation owes

None: `Cockpit.close()` and `ControlPanelWindow.drawn(ControlPanelState)` are as §1 and §2 have them.
