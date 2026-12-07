# ADR-465 — A test of a caption rests the pointer and does not only read its text

- **Date**: 2026-12-07
- **Status**: accepted on 2026-12-07.
- **Release**: patch
- **Decided**: in [#976](https://github.com/algernon28/vespera/issues/976): that a test class of the control panel that reads a caption's installed text also rests the pointer on the control, through `RestingPointer`, or is listed with the reason its claim is the words alone (§1); that a build check holds it (§2); and that the architect's rule for tests says the same (§3).
- **Rests on**: [ADR-462](0462-a-caption-opens-over-the-control-it-explains-enabled-or-disabled.md), which made `RestingPointer` the shared means of proving that a caption opens.
- **Read with**: [ADR-458](0458-a-profile-rows-caption-is-its-short-description-and-its-full-explanation-is-behind-its-toggle.md) §2, the measurement that an enabled control takes the pointer's moves itself.
- **Settles**: [#976](https://github.com/algernon28/vespera/issues/976).

## Context

A caption that never opened over an enabled control, and a popup 6710 px wide, each shipped with every test green, because each test read the text installed on the node (`getTooltip().getText()`, `WindowForTests.caption(`, the property key `javafx.scene.control.Tooltip`) and none moved the pointer. The text says what a caption says and nothing of what the operator sees.

## Decision

### 1. A test that claims a caption opens rests the pointer

**A claim that a caption is shown to the operator is held by a test that shows it**: the pointer rests on the control, through `RestingPointer`, and the caption that opens is read. A test class under `src/test/java/io/algernon/vespera/ui` that reads the installed text and never uses `RestingPointer` is allowed only where its claim is the words alone, the provenance a save writes or the value a marker's caption holds, and is listed with that reason. A class that opens a caption by events fired at the node itself is not resting the pointer, since the events skip the picking that ADR-458 §2 measured, and is listed with that reason until `RestingPointer` hands over the open tooltip.

### 2. A build check holds it

`ATooltipTestRestsThePointerNotOnlyReadsTheTextTest` reads the test sources of the package, comments taken out, and fails on a class that reads a caption's text and names no `RestingPointer.` call, unless the class is in its list. An entry fails the check when its class is gone, no longer reads a caption, or has come to use `RestingPointer`, so the list only shrinks to what is true. Every entry carries a reason.

### 3. The architect's rule

The architect's rules for tests carry one line saying the same: a claim that something is shown to the operator is proven only by a test that shows it. No agent writes the file that holds the rules (ADR-215), so the operator installs the line.

## Alternatives refused

- **Moving every listed class onto `RestingPointer` now.** A class whose claim is a caption's words gains nothing from a pointer, and each move is a change of its own.
- **A check of the whole test tree.** The two defects were in the control panel's tests, and the shared pointer is that package's.

## Consequences

A new test of a caption that reads its text fails the build until it rests the pointer or is listed with a reason. No stage's version is touched, and no run id moves.

## Known limits

The check sees the calls it looks for as text, and no other way of reading a caption. A class that names `RestingPointer.` in code but never proves a caption opens passes it.

## Tests

`ATooltipTestRestsThePointerNotOnlyReadsTheTextTest` holds §1 and §2: it fails on a class that reads a caption's text with no `RestingPointer`, on a class that names it only in a comment, and on a stale or missing entry.
