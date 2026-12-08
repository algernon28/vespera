# ADR-468 — An amendment predicting runtime behaviour is unmeasured until a test measures it

- **Date**: 2026-12-08
- **Status**: accepted on 2026-12-08.
- **Release**: patch
- **Settles**: what the architect's gate does with an amendment that rests on which outcome a library or the platform produces at run time, where neither its documented contract nor a test of this repository fixes that outcome; whether a change merges before the test such an amendment asks for is written; and what the gate's report says of it.
- **Rests on**: [ADR-355](0355-the-architect-probes-how-a-change-behaves-against-each-sentence-of-the-record-it-implements.md) §1, whose probe follows this repository's code, naming its inputs and tracing the lines they pass through.
- **Keeps**: ADR-355 §1 to §3: the gate's ninth item and its four states, each a probe, a probe that finds its sentence false stopping the change, and the **Probes** line of the report. [ADR-215](0215-no-agent-writes-into-a-claude-folder-and-the-private-paths-guard-closes-each-one-but-for-what-it-names.md) §7: the agent definition lies in a closed `.claude` folder, and the operator installs it.
- **Read with**: [ADR-458](0458-a-profile-rows-caption-is-its-short-description-and-its-full-explanation-is-behind-its-toggle.md) §2 and §6, the measurements the Context cites; [ADR-465](0465-a-test-of-a-caption-rests-the-pointer-and-does-not-only-read-its-text.md) §1 and §2, a claim that a caption is shown held only by a test that shows it, and the build check that holds it.

## Context

The architect is the gate before a change lands on `main` (AGENTS.md, "Delegation"). Its ninth item (ADR-355) reads the changed code against each sentence of the record it implements: a probe names the inputs, traces the lines of this repository they pass through, and says what is written. A reader can follow the same lines and see whether the probe holds.

An amendment can rest on something no line of this repository shows: which outcome a library or the platform produces at run time. Which handler of a toolkit fires, what a popup draws and how wide, which node an event of the pointer lands on. Where the library's documented contract does not fix that outcome, and no test of this repository does, the claim is a prediction. Reading this repository's code does not make it true or false; only running the library does. Two are known from ADR-458:

- **A caption predicted to replace another.** That a caption installed on a profile row's wrapper would open over a tag's remove button in place of the button's own, *Remove ‹item›*. Measured on the Headless platform with its own pointer, the button keeps its caption, the pointer's moves stopping at the control they reach. The same measurement showed what was wrong instead: an enabled control takes the pointer's moves itself, so a caption on the wrapper alone opened over no enabled control at all (ADR-458 §2). The fix ADR-458 §2 decided, the caption set on each control inside the wrapper, follows the measurement. A fix written to the prediction would have changed the remove button's caption, which was right, and left the captions that never opened.
- **A width predicted from a stylesheet.** The stylesheet's `.tooltip { -fx-max-width: 480px }` reads as bounding every tooltip. Measured, a tooltip of a 300-word caption opened 6,710 px wide on one line: the rule never reaches a `Tooltip` (ADR-458's Context and §6).

In each, the text of the code said one thing and the platform did another, and every test that read the text was green (ADR-465). A probe and a prediction are different kinds of claim, and the gate's definition, before this record, treated them alike.

## Decision

### 1. An amendment predicting runtime behaviour is marked *unmeasured*

**Where an amendment rests on which outcome a library or the platform produces at run time, and neither its documented contract nor a test of this repository fixes that outcome, the architect marks it *unmeasured* and addresses it to `analyst` as a test to write first.** The test sets up the state and measures what the library or the platform does in it. The fix follows what that test measures, red or green: red, and `spec-implementer` makes it pass; green, and the prediction was false and no fix is owed for it.

Such a claim cannot be shown by tracing inputs through this repository's lines to the `file:line` where something is written, because it turns on what code this repository does not hold does in a given state: a toolkit's dispatch of events, a popup's layout, what a container or the operating system answers. Examples the definition names: which handler fires, what a popup draws, where an event lands. **A claim that takes a call into a library or the platform to return or throw any outcome its documented contract allows, and traces what this repository's code does with each, is a probe (ADR-355 §1)**: a move that fails, two spellings of one folder compared, a lock refused, among them. A claim is a prediction only where it says *which* outcome the library or the platform produces in a state that neither its documented contract nor a test of this repository fixes. Item 9's four states stay probes.

### 2. A probe stops a merge by itself, a prediction only once measured true

**A probe traced through this repository's own code that finds its sentence false stops the merge by itself**, as ADR-355 §1 has it. **An unmeasured prediction stops it only once a test measures it true**: the test `analyst` writes then fails, and a failing test stops a merge as any does (the gate's first item).

**Until that test is written, the change merges.** The report names the test as owed, as it names an owed ADR, and a ticket for `analyst` is opened before the merge. A change held for another reason gets the test on its own branch first. Holding the merge on a test not yet written would let the prediction stop the merge by itself, which this record refuses. Where the change's own tests cannot show the state, the gate's fifth item, that new production code has tests, or ADR-465's build check stops it, not the prediction.

### 3. The report marks each prediction

The report's **Amendments** line reads: each addressed to one agent, each prediction of runtime behaviour marked *unmeasured*. ADR-355 §2's **Probes** line stands before it, unchanged. An unmeasured amendment whose test is not written when the change merges is named in the report as owed (§2).

### 4. The definition carries it

`.claude/agents/architect.md` carries §1 and §2 as one paragraph under "Proposing amendments", after the two addressees, and §3 in its "Report". The paragraph opens **A prediction of runtime behaviour is _unmeasured_** and cites this record, (ADR-468), as item 9 cites ADR-355, and the paragraph carries no history of the rule. It says, in order: what a prediction is and that it goes to `analyst` as a test to write first, the fix following what the test measures (§1); that a probe tracing this repository's code through each outcome a call's documented contract allows, a failed move, two spellings compared or a lock refused among them, stays a probe, and one that finds its sentence false stops the merge by itself (§1, §2); and that an unmeasured prediction stops the merge only once a test measures it true, the change merging until then and the report naming the test as owed, as it names an owed ADR, a ticket for `analyst` opened before the merge, a change held for another reason getting the test on its own branch first (§2). The gate's nine items and item 9's four states are unchanged. No agent writes a `.claude` folder (ADR-215 §7): the operator installs the definition.

### 5. Run ids

No class under `src/main` changes, so no stage's version moves.

## Consequences

- **A fix that turns on a library is written after the library's behaviour is measured**, and not against what the gate predicted of it.
- **Such an amendment costs a test before its fix**, and the test stays in the suite, holding the measured behaviour against a later version of the library or the platform.
- **A change can merge with an unmeasured amendment outstanding**: the report names the test owed and its ticket keeps it, as an owed ADR is kept.
- **The report says which amendments were traced and which predicted**, so a reader knows which can be checked by reading this repository and which only by running it.
- **Item 9 loses nothing**: a failure partway through a write, two spellings of a name and a refused lock are outcomes a call's contract allows, and a probe traces each.

## Alternatives refused

- **A prediction as a probe, stopping the merge by itself.** A probe is traced through lines any reader can follow; a prediction about a library cannot be, and ADR-458 §2 measured one false.
- **The merge held until the test is written.** That is the prediction stopping the merge by itself, by another road.
- **The fix first, a test after it.** The fix is then shaped by the prediction, and a test written after it holds the fix, not the behaviour. A fix to a false prediction changes code that was right.
- **The architect measures it.** It has no editing tool and writes no test, and a measurement no test holds is not kept.
- **Leave runtime predictions out of the gate.** A prediction names a state worth measuring; left out, that state goes unmeasured.

## Tests

- Not held by a test: the definition's paragraph and its **Amendments** line. They are the agent's brief, which the operator installs, and a test of it would pin its words (ADR-216, "Not pinned": the agent definitions). ADR-355's test of the definition's text was retired by ADR-368.
- Not held by a test: that the architect marks a prediction, what the test it asks for measures, or that the owed test's ticket is opened. That is the agents' reading and work, which no test of this repository can run.
- The measurement of the Context's first case is held by `ui.AProfileRowsCaptionIsItsShortDescriptionTest.restingThePointerOnATagsRemoveButtonOpensItsOwnCaption` and `…restingThePointerOnAnEnabledControlOpensTheCaption` (ADR-458 §2).

## What this does not decide

- Whether agent definitions in general carry the history of their rules. ADR-216 §9 keeps history out of `AGENTS.md`, and ADR-249 and ADR-253 out of the records; neither names the agent definitions. The paragraph of §4 carries none.
