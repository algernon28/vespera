# ADR-468 — An amendment predicting runtime behaviour is unmeasured until a test measures it

- **Date**: 2026-12-08
- **Status**: accepted on 2026-12-08.
- **Release**: patch
- **Settles**: what the architect's gate does with an amendment that rests on what a library or the platform will do at run time, rather than on a line of this repository's code, and what its report says of it.
- **Rests on**: [ADR-355](0355-the-architect-probes-how-a-change-behaves-against-each-sentence-of-the-record-it-implements.md) §1, whose probe follows this repository's code, naming its inputs and tracing the lines they pass through.
- **Keeps**: ADR-355 §1 to §3: the gate's ninth item and its four states, a probe that finds its sentence false stopping the change, and the **Probes** line of the report. [ADR-215](0215-no-agent-writes-into-a-claude-folder-and-the-private-paths-guard-closes-each-one-but-for-what-it-names.md) §7: the agent definition lies in a closed `.claude` folder, and the operator installs it.
- **Read with**: [ADR-458](0458-a-profile-rows-caption-is-its-short-description-and-its-full-explanation-is-behind-its-toggle.md) §2 and §6, the measurements the Context cites; [ADR-465](0465-a-test-of-a-caption-rests-the-pointer-and-does-not-only-read-its-text.md) §1, a claim that a caption is shown held only by a test that shows it.

## Context

The architect is the gate before a change lands on `main` (AGENTS.md, "Delegation"). Its ninth item (ADR-355) reads the changed code against each sentence of the record it implements: a probe names the inputs, traces the lines of this repository they pass through, and says what is written. A reader can follow the same lines and see whether the probe holds.

An amendment can rest on something no line of this repository shows: what a library or the platform will do at run time. Which handler of a toolkit fires, what a popup draws and how wide, which node an event of the pointer lands on. Such a claim is a prediction. Reading this repository's code does not make it true or false; only running the library does. Two are known from ADR-458:

- **A caption predicted to replace another.** That a caption installed on a profile row's wrapper would open over a tag's remove button in place of the button's own, *Remove ‹item›*. Measured on the Headless platform with its own pointer, the button keeps its caption, the pointer's moves stopping at the control they reach. The same measurement showed what was wrong instead: an enabled control takes the pointer's moves itself, so a caption on the wrapper alone opened over no enabled control at all (ADR-458 §2). The fix ADR-458 §2 decided, the caption set on each control inside the wrapper, follows the measurement. A fix written to the prediction would have changed the remove button's caption, which was right, and left the captions that never opened.
- **A width predicted from a stylesheet.** The stylesheet's `.tooltip { -fx-max-width: 480px }` reads as bounding every tooltip. Measured, a tooltip of a 300-word caption opened 6,710 px wide on one line: the rule never reaches a `Tooltip` (ADR-458's Context and §6).

In each, the text of the code said one thing and the platform did another, and every test that read the text was green (ADR-465). A probe and a prediction are different kinds of claim, and the gate's definition, before this record, treated them alike.

## Decision

### 1. An amendment resting on runtime behaviour is marked *unmeasured*

**Where an amendment rests on what a library or the platform will do at run time, rather than on a line of this repository's code, the architect marks it *unmeasured* and addresses it to `analyst` as a test to write first.** The test sets up the state and measures what the library or the platform does in it. The fix follows what that test measures, red or green: red, and `spec-implementer` makes it pass; green, and the prediction was false and no fix is owed for it.

An amendment rests on runtime behaviour where its claim cannot be shown by tracing inputs through this repository's lines to the `file:line` where something is written, because it turns on a call into code this repository does not hold: a toolkit's dispatch of events, a popup's layout, what a container or the operating system answers. Examples the definition names: which handler fires, what a popup draws, where an event lands.

### 2. A probe stops a merge by itself, a prediction only once measured true

**A probe traced through this repository's own code that finds its sentence false stops the merge by itself**, as ADR-355 §1 has it. **An unmeasured prediction stops it only once a test measures it true**: the test `analyst` writes then fails, and a failing test stops a merge as any does (the gate's first item).

### 3. The report marks each prediction

The report's **Amendments** line reads: each addressed to one agent, each prediction of runtime behaviour marked *unmeasured*. ADR-355 §2's **Probes** line stands before it, unchanged.

### 4. The definition carries it

`.claude/agents/architect.md` carries §1 and §2 as one paragraph under "Proposing amendments", after the two addressees, and §3 in its "Report". The gate's nine items and item 9's four states are unchanged. No agent writes a `.claude` folder (ADR-215 §7): the operator installs the definition.

### 5. Run ids

No class under `src/main` changes, so no stage's version moves.

## Consequences

- **A fix that turns on a library is written after the library's behaviour is measured**, and not against what the gate predicted of it.
- **Such an amendment costs a test before its fix**, and the test stays in the suite, holding the measured behaviour against a later version of the library or the platform.
- **The report says which amendments were traced and which predicted**, so a reader knows which can be checked by reading this repository and which only by running it.

## Alternatives refused

- **A prediction as a probe, stopping the merge by itself.** A probe is traced through lines any reader can follow; a prediction about a library cannot be, and ADR-458 §2 measured one false.
- **The fix first, a test after it.** The fix is then shaped by the prediction, and a test written after it holds the fix, not the behaviour. A fix to a false prediction changes code that was right.
- **The architect measures it.** It has no editing tool and writes no test, and a measurement no test holds is not kept.
- **Leave runtime predictions out of the gate.** A prediction names a state worth measuring; left out, that state goes unmeasured.

## Tests

- Not held by a test: the definition's paragraph and its **Amendments** line. They are the agent's brief, which the operator installs, and a test of it would pin its words (ADR-216, "Not pinned": the agent definitions). ADR-355's test of the definition's text was retired by ADR-368.
- Not held by a test: that the architect marks a prediction, or what the test it asks for measures. That is the agent's reading, which no test of this repository can run.
- The measurement of the Context's first case is held by `ui.AProfileRowsCaptionIsItsShortDescriptionTest.restingThePointerOnATagsRemoveButtonOpensItsOwnCaption` and `…restingThePointerOnAnEnabledControlOpensTheCaption` (ADR-458 §2).

## What this does not decide

- Whether a change merges while the test an unmeasured amendment asks for is still unwritten. The definition leaves the architect its verdict, merge, request changes or route to `analyst`.
- Whether an agent definition carries the history of its rules. ADR-216 §9 keeps history out of `AGENTS.md`, and ADR-249 and ADR-253 out of the records; neither names the agent definitions.
