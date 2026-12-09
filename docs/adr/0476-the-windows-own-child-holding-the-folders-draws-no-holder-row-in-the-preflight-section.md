# ADR-476 — The window's own child holding the folders draws no holder row in the Preflight section

- **Date**: 2026-12-09
- **Status**: accepted on 2026-12-09.
- **Release**: patch
- **Decided**: on [#1003](https://github.com/algernon28/vespera/issues/1003), with no operator there to ask, on the evidence of the records and the code, taking the fewest moving parts that leave every record true: that a held line naming the window's own running child draws no row (§1); that each line is judged alone before two are compared (§2); that the look at the child is taken before the holder lines, so the child's end draws no *KO* (§3); and that a line of another control panel's child is another invocation's (§4).
- **Amends**: [ADR-440](0440-the-preflight-section-is-the-folders-and-their-holders-a-row-each-of-a-name-a-mark-and-words-a-holder-said-once.md) §1, its table's *Present where* of `corpus-root-holder`, `working-directory-holder` and `holder`, and *"Held is as the window reads it"*: a line §1 here names draws no row; §4, *"where the corpus root and the working directory are both held, and both lines have the form and name the same pid, … one row, `holder`"*: only lines left by §1 are compared (§2). It carries a note at its head.
- **Amends**: [ADR-469](0469-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md) §4, which says the look at the child and the reading of the holder lines are each taken once per snapshot and not in which order: the look at the child is taken first (§3). It carries a note at its head.
- **Keeps**: ADR-440 §2: every holder row drawn is *KO*, in the ending red, and its sentence *"Run is held by another invocation"* is now true of every one drawn; §3's words and caption; §1's other rows and §5 to §8. [ADR-306](0306-the-control-panel-reads-a-holder-line-of-its-own-process-as-held-by-nobody-and-serves-the-cluster-page-sizes-as-a-sixteenth-report.md) §1: a line of the working directory naming the control panel's own process is held by nobody, in the section and in the start checks, unchanged. [ADR-278](0278-the-control-panel-starts-the-jar-as-its-child-reads-its-output-to-the-end-and-stops-only-its-own-child.md) §4 as [ADR-285](0285-the-control-panel-is-a-second-jar-of-this-build-under-a-package-of-its-own-outside-the-nine-modules-linking-no-class-of-the-jar.md) §5 amends it: what makes a line held, `HolderLine` and `HolderReading` unchanged. [ADR-395](0395-one-vespera-runs-on-a-machine-at-a-time-and-the-control-panels-own-child-is-let-through.md) §3: the child let through at the machine lock by its parent, which this record does not read. ADR-469 §4's one look and one reading per snapshot, and every rule of a drawing taken from them. [ADR-456](0456-the-output-panel-holds-its-last-ten-thousand-lines-opens-its-output-file-and-the-window-never-waits-on-its-child.md) §6: an ending is found only once the child's process has exited.
- **Settles**: [#1003](https://github.com/algernon28/vespera/issues/1003).

## Context

**What the operator saw.** A `vespera run` the window started as its child, pid 41812, held the corpus root and the working directory, and the Preflight section drew *Both held by — KO — vespera run (pid 41812) since 09:46* in the ending red. Nothing was held against the operator: the window's Run had become its Stop, and the child was the window's own.

**Why it draws.** `PreflightPane.draw` draws a row for each line `Snapshot.holders()` gives, and `ControlPanelState.lookAtTheHolders` gives every held line but one of the working directory naming the window's own process (ADR-306 §1). The child has a pid of its own, so both its lines are held and given, and ADR-440 §2 marks every holder row *KO*, saying Run is held by another invocation. ADR-306 §1 does not reach the child: its reason is that the window's own process cannot be holding the lock while it answers, whereas the child truly holds both locks while it runs.

**What the window already knows.** Each snapshot carries one look at the child, `ControlPanelState.Look`: whether one was started, its `Watched` with the child's pid, and how it ended, an ending found only once its process has exited and its output has been read (ADR-456 §6); it runs where it was started and no ending is found. `Looking.read` takes that look, then reads the holder lines. `LookRules` already leaves the child's pid out of the hold of another process (ADR-404 §5). The start checks refuse a start while the child runs before they read any holder line, in *"… is not started while the invocation the control panel started runs"*.

**When a line of the child's pid is held.** ADR-278 §4: while that pid is a live process started no later than the line's `started` plus a second. A child that has exited leaves its lines in both files; they are not held. A process the system later gives the same pid started after the child ended, and so after the child's lines: those lines are not held, and only a line that process writes of its own is.

## Decision

### 1. A line of the window's own running child draws no row

In the Preflight section, a held line that has the form and whose pid is the pid of the child that the snapshot's look at the child finds running, `Look.runs()` and `Look.child()`'s pid, draws no row: neither `corpus-root-holder`, nor `working-directory-holder`, nor `holder`. Whatever its command, `run`, `label` or `publish`: every child the window starts is its own. The pid alone decides, as in ADR-306 §1, and it is read from the same snapshot as the line (ADR-469 §4).

So while the window's child holds both folders the section is the two folders' rows, each with its mark and words. Nothing in the section says the child: the header's child line, the output, the steps and Stop say it.

The line is not held by nobody: `ControlPanelState.holders`, `HolderLook` and the start checks are unchanged, and Run is still not offered while the child runs. Only the section's drawing leaves the line out.

### 2. Each line is judged alone, then two are compared

§1 is applied to each of the two lines before ADR-440 §4 compares them. Both lines the child's: no holder row. One the child's and the other another process's: the other is said beneath its own folder, *Held by*, *KO*, in ADR-440 §3's words, its line whole the caption, and no `holder` row stands. A line not of the form is never the child's.

### 3. The child's start and its end draw no *KO*

The look at the child is taken before the holder lines are read, in each look of the reader, as `Looking.read` takes them now. Then no snapshot draws the child's line *KO*:

- **While the look finds the child running**, a line of its pid is held only while that process is alive, and is left out by §1 whether or not it was read held. This holds the moment its locks go: a child letting them go as it shuts down, its process still alive and its lines left in the files, is still the child the look found running.
- **Once the look finds the child ended**, its process had exited before the holder lines were read (ADR-456 §6), so its lines are not held and draw nothing. A held line naming that pid then is one written by a process the system gave the pid after: another invocation, *KO*, as ADR-440 §2 has it.
- **Between the start and the child's first lock**, the files hold whatever line was there before; it is drawn as ADR-440 has it, a line of an ended process drawing nothing.

Read the other way round, the holder lines before the look, a child ending between the two would leave its line held beside a look finding it ended, and that snapshot would draw it *KO*.

### 4. A line of another control panel's child is another invocation's

A line is the window's own only by the pid of its own child. A child of another control panel, seen only where the machine lock does not see it (ADR-395's Consequences: two users of one machine, a folder of the locks named only by a configuration file, a folder shared with another machine), has another pid, and its line, `command=run …`, says nothing of whose child it is. It is drawn as ADR-440 has it: *KO*, *vespera run (pid ‹pid›) since ‹time›*.

### 5. No run id moves

Every change is the control panel's, which no stage's version names.

## Alternatives refused

- **A row without *KO* naming the window's own child**, *Run by this window (pid …) since …*. ADR-440 §2's grid has two marks; the row would need a third mark or none, a row id, words and a stylesheet rule in both themes, to say what the header's child line, the output and Stop already say. *OK* would say Run passes, which it does not while the child runs.
- **Reading the child's line as held by nobody in `ControlPanelState.lookAtTheHolders`**, where ADR-306 §1 is applied. The line is held, by the window's child; the reader would need the look passed in, and the start checks, the hold of another process and Run's enablement would read a changed input for no change of theirs.
- **Leaving out a line of the pid of any child the window started, ended or not**, as `LookRules` compares for the hold of another process. A process given that pid after the child ended, holding the folders, would draw no row while Run is held by it.
- **Asking the system whether the line's process is the window's child**, by its parent, as ADR-395 §3 lets the child through. One question per line per look and a new part of the snapshot, for what the look at the child already says.
- **Reading the line's command or its `started` against the child's start.** A line's text vouches for nothing (ADR-306's Alternatives refused); the pid names the process.

## Consequences

- **The operator's case draws the two folders' rows**, each *OK* where found, and no holder row, while the run the window started holds them.
- **A holder row drawn always means another invocation holds Run**, as ADR-440 §2 says it.
- **The section shows nothing of the window's own invocation**; it is said where it was said before.
- **The order of a look is a rule**: a change to `Looking.read` that reads the holder lines before the child breaks §3.
- ADR-440 and ADR-469 carry a note at their heads pointing here.

## Known limits

- **The child's pid given to another process inside one look.** Where the child exits after the look finds it running and, before the holder lines are read, another process is given its pid, takes a lock and writes its line, that one snapshot draws no row for it; the next look finds the child ended. A JVM starts in far more than the time between the two reads.

## Tests

| Method | What it holds |
|---|---|
| `ui.ThePreflightSectionTest.whileTheWindowsOwnChildHoldsBothFoldersNoHolderRowIsDrawnAndAnotherProcessIsStillKo` | §1, the operator's case, read from the files: the window's child started, another live process's two lines in both lock files draw *Both held by*, *KO*, in its words; the same two lines naming the child's pid, the child running, draw the two folders' rows alone, each *OK*, and no text of the section names the child's pid or says *KO* |
| `ui.ThePreflightSectionTest.aLineIsTheWindowsOwnOnlyWhileTheLookFindsItsChildRunningUnderThatPid` | §1 to §4, the held lines given to the window's own reader's snapshots, its look at the child its own: the child running, two lines naming another pid, as another control panel's child writes them, *Both held by*, *KO*, *vespera run (pid ‹n›) since ‹HH:mm›*; two naming the child's pid, no holder row; the corpus root's the child's and the working directory's another's, `working-directory-holder` alone, *Held by*, *KO*, its words and its line the caption; the child stopped and its ending found, two naming its pid, *Both held by*, *KO*, its words, the two lines the caption |

ADR-440's tests stand unchanged: none of them starts a child.

Not held by a test: §3's order inside `Looking.read`, which no test can make two reads land between; its claim is traced through `Looking.read`, `ControlPanelState.look` and ADR-456 §6.

## What this does not decide

- **The header's or the output's words for the window's own invocation**, unchanged.
- **A holder row of the machine lock**, which the section does not show (ADR-440's What this does not decide).

## What the implementation owes

Beside turning the two tests above green:

- **`PreflightPane.draw`** leaves out each line of `snapshot.holders().holders()` whose `HolderLine.parse` pid is `snapshot.child().child()`'s pid where `snapshot.child().runs()`, before ADR-440 §4's comparison of the two (§1, §2); its javadoc says so, citing this record.
- **`Looking.read`** keeps `state.look()` before `state.lookAtTheHolders(...)`, with a line saying why, citing §3.
- Nothing else: `ControlPanelState`, `HolderLook`, `Holders`, `LookRules`, `HolderWords`, `HolderReading` and the stylesheet are unchanged.
