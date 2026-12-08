# ADR-456 — The output panel holds its last ten thousand lines and opens its output file, and the window never waits on its child

> **Partly amended — see [ADR-467](0467-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md).** Of §2: an output file's first load and each growth are read on the window's reading thread, by `OutputFile`, and the panel draws what they read through `OutputPanel.draw`, a growth passed over in one snapshot joined to the next and held to the same bound. Of Known limits and What this does not decide: no read of the tick is made on the toolkit's thread. The rest of this record stands.

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: minor
- **Decided**: by the operator, on [#957](https://github.com/algernon28/vespera/issues/957): that the output panel holds a fixed number of the last lines of what it shows, ten thousand, the output file and `logs/vespera.log` keeping them all (§1); that `ControlPanelState.ending()` makes no timed wait and no wait in a Stop holds the monitor the window's tick takes (§6, §7); and that the Output tab carries a button, *Open the output file*, which opens the output file the panel shows in the system's application for it (§5). This record's own: that the bound is `Child.HELD_LINES` and holds for each of the panel's three sources, a first load of an output file reading its last lines alone (§1, §2); the line the panel puts at its head and its words for a press (§1); what becomes of the view, the selection and the caret as lines are taken from the head (§3); that the forced layout of each tick stays, over the bounded text (§4); the button's place, id, caption, when it is enabled, the hand-off it uses and what a failed open says (§5); that the control panel's end waits outside the monitor too (§7); and the tests.
- **Amends**: [ADR-364](0364-the-output-panel-is-copyable-text-of-the-whole-output-from-a-file-of-its-own-and-every-text-of-the-window-is-copyable.md) §1, *"What it holds is §7's: the watched invocation's whole output"*: it holds the last `Child.HELD_LINES` lines of it (§1); §7's *What the panel shows*, *"the panel's text is replaced, once, by the file's"*: by the file's last lines, and every source's lines past the bound are taken from the head (§1, §2); its Known limits' *"A `TextArea` holds its whole text and lays all of it out"* and its What this does not decide's *"A size past which the panel stops taking the file"*: settled by §1 and §4. It carries a note at its head.
- **Amends**: [ADR-437](0437-start-dockers-and-shut-down-dockers-lines-are-shown-in-the-output-panel-as-each-is-logged.md) §4, whose press's lines are appended without bound, and its What this does not decide's *"A bound on the lines a press holds"*: a press's lines are held to §1's bound, with a head line of their own (§1, §2). It carries a note at its head.
- **Amends**: [ADR-454](0454-the-output-and-the-ending-panel-are-two-tabs-of-one-pane.md) §1, *"`output-tab` … holding `output`"*: the Output tab holds `output-pane`, the row of *Open the output file* above `output` (§5). It carries a note at its head.
- **Amends**: [ADR-307](0307-the-child-the-control-panel-started-ends-with-it-wherever-its-end-runs-the-jvms-shutdown-hooks.md) §3, *"`ControlPanelState.endWithTheControlPanel`, `synchronized` on the state, marks it ending … and ends a child that runs through `Child.endWithin(END_BOUND)`"*: it marks the state ending and takes its child inside the monitor, and kills and waits outside it (§7). Its §1, no child started once the hook has run, stands. It carries a note at its head.
- **Keeps**: [ADR-364](0364-the-output-panel-is-copyable-text-of-the-whole-output-from-a-file-of-its-own-and-every-text-of-the-window-is-copyable.md) §1's following rule, its appending and its context menu, §2's output file, written whole by the jar, and §7's `Child.HELD_LINES`, the held lines' running count, which file is the watched invocation's and the sentence of the lines not shown. [ADR-278](0278-the-control-panel-starts-the-jar-as-its-child-reads-its-output-to-the-end-and-stops-only-its-own-child.md) §3, one thread reading the merged stream to its end, and §5 and §6: Stop kills the descendants, then the child, and returns once the child is gone and its ending is known; a child is said to have ended only once its output has been read to the end. [ADR-285](0285-the-control-panel-is-a-second-jar-of-this-build-under-a-package-of-its-own-outside-the-nine-modules-linking-no-class-of-the-jar.md) §5: `Child` is the only class that ends a process, built only by starting a process builder. [ADR-295](0295-the-control-panel-writes-profile-values-label-answers-and-code-set-names-holding-the-working-directory-lock-one-operator-action-at-a-time.md) §1 and [ADR-306](0306-the-control-panel-reads-a-holder-line-of-its-own-process-as-held-by-nobody-and-serves-the-cluster-page-sizes-as-a-sixteenth-report.md) §1: a start and a write hold the state's monitor, one at a time. [ADR-344](0344-the-control-panels-window-is-one-cockpit-run-and-stop-the-steps-as-bars-beside-the-output-the-progress-pages-three-charts-the-profile-and-the-folders-to-include-starting-from-the-real-configuration.md) §6: a document that is no report is handed to the system through `HostServices`. [ADR-430](0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md) §8: what a control is for it says in a caption on mouse over. ADR-454 §2 and §3: which tab is selected, and the cockpit's one tabs pane.
- **Settles**: parts A and B of [#957](https://github.com/algernon28/vespera/issues/957).

## Context

**What the panel holds today.** `OutputPanel` writes into one `TextArea` with no bound (ADR-364 §1). `fileNamedBy` reads the whole of `logs/output-<invocation>.log` into memory and puts it in with `setText`, an output file of a long run being tens of megabytes; from then on each tick of the window's clock, once a second, appends the whole lines the file gained, and each append calls the panel's `applyCss()` and `layout()` (ADR-364 §1's appending). A `TextArea` draws its text as one text node, so each such pass lays out all of it, however much there is. The child's held lines are bounded at `Child.HELD_LINES`, 10,000, inside `Child`, but the panel appends every line it is given and keeps them all; a press's lines (ADR-437) are appended without bound too. Where the child dropped held lines the panel never showed, `tick` appends `<n> lines are not shown here; the output file and logs/vespera.log hold them` (ADR-364 §7), wherever in the text it then stands.

**How the window asks about its child today.** `ControlPanelState.ending()`, `synchronized` on the state, asks `Child.waitForEnding(LOOK)`, a `Process.waitFor` of 50 ms followed by a join of the reading thread for what is left of it. The tick calls it, through `Cockpit.refresh`, `childRuns()` and the ending panel's reading, on the toolkit's thread, so a child that runs costs the toolkit 50 ms at each such call. `stop()` is `synchronized` too and, inside the monitor, kills the child and its descendants, waits for each to end with no bound (`Child.stop`), then waits up to `ENDING_BOUND`, 10 s, for its ending; a tick taken meanwhile waits for the monitor, and the window draws nothing until the stop is done. `endWithTheControlPanel` waits, inside the monitor, up to `END_BOUND`, 2 s (ADR-307 §1). What `waitForEnding` guarantees is kept by every caller: an ending is reported only once the process has exited and the reading thread has read its output to the end, so that the ending's last line is the output's last line (ADR-278 §5, ADR-362 §8).

**Opening the whole output.** Once the panel holds the last lines alone, the lines before them are in the output file, whose place the operator has to find in the working directory's `logs` folder by hand.

## Decision

### 1. The bound

**The output panel holds at most `Child.HELD_LINES`, 10,000, lines of what its source said**, the last ones, and, where lines of that source are not among them, **one line of its own at its head saying how many**. So its text has at most 10,001 lines, and the panel never holds more of a child's output than the child itself keeps.

- **Its sources** are the three ADR-364 §7 and ADR-437 §4 give it: the watched child's held lines, the output file the accepted report names, and a press of *Start Docker* or of *Shut down Docker* answered to go on. The bound holds for each alike.
- **How many are not shown**, `<n>`, is every line of the source since the panel began showing it that is not in its text: lines the child dropped before the panel showed them, lines of an output file before the last ones read at its first load (§2), and lines the panel took from its head. Each source shown anew, a new child, a foreign holder's file, a press, or the file that replaces the held lines, begins the count again at 0.
- **The head line's words** are ADR-364 §7's for a child's held lines and for an output file, `<n> lines are not shown here; the output file and logs/vespera.log hold them`; for a press, `<n> lines are not shown here`, since a press's lines are logged on the window's own console alone (ADR-437 §3) and in neither file. There is one head line at most: it stands first, its number rewritten as more are taken, and no second one is ever appended within the text.
- **Where nothing has been dropped** there is no head line, and the panel reads as ADR-364 §7 has it.

### 2. What each source gives

- **The child's held lines**: at each tick the lines after the last one shown, by the running count, are appended, as ADR-364 §7 has it; where the count has passed the last line shown by more than the lines held, `<n>` grows by those never shown. The lines past the bound are then taken from the head.
- **An output file, first load**: where the accepted report names a file that is there (ADR-364 §7), the panel's text is replaced, once, by **the file's last 10,000 whole lines**, preceded by the head line where the file holds more. The file is read backwards from its end, a block at a time, until 10,001 line ends are found or its start is reached, and those lines alone are decoded. How many lines lie before them is counted by reading the bytes before them a block at a time for line ends, each block let go once counted, so **the file is never held in memory whole**, whatever its size. A last line not yet ended waits for its end, as ADR-364 §7 has it, and the next read begins at the file's end as it was read. Lines end at a line feed, a carriage return before it taken off, and are decoded as UTF-8 whole, a character across the edge of two blocks among them. **A first load that fails**, the file not opened or not read to the end, shows no file: the panel stays as it was, *Open the output file* stays disabled, nothing of the file is read as growth, and the next reading that names the file tries the first load again, as from the start.
- **An output file, growing**: at each tick the whole lines the file gained are appended, decoded as UTF-8, as ADR-364 §7 has it, and the lines past the bound are taken from the head. Where one tick's growth holds more than 10,000 lines, only its last 10,000 are appended and the rest counted in `<n>`.
- **A press**: at each tick the lines told since the last are appended, in the order told (ADR-437 §4), its own line last on its return, and the lines past the bound are taken from the head. Whether a line told already reads as the press's own line, which ADR-437 §4 then leaves out, is asked of the last `Child.HELD_LINES` lines told alone, so the window keeps no more of a press's lines than the bound; a return line that reads as a line told before those is appended again.

### 3. Following, the selection and the caret under the bound

ADR-364 §1's rule stands: before each change of its text the window reads whether to follow, the view at the bottom and nothing selected. **The lines appended and the lines taken from the head are one change of the text**, made within one tick.

- **Following**: the lines are appended, the lines past the bound taken from the head and the head line written, the caret put at the end and the view set at the new end, so it stands at the last line, as ADR-364 §1 has it.
- **Not following**, the view scrolled up or text selected: the selection's anchor and caret and the `scrollTop` are read first. After the change, the anchor and the caret are each moved back by the characters the change took from the head, the lines taken and any difference in the head line's length; **a position that fell within what was taken goes to the start of the first line still held**, just after the head line. So a selection lying wholly in lines still held keeps its text; one lying partly in lines taken keeps the part still held; and **one lying wholly in lines taken is cleared**, its anchor and caret both at the start of the first line still held. The `scrollTop` is set back by the lines the change took from above the lines it kept, times one line's height as the panel lays it out: the lines taken from the head, **less one where the change writes a head line where there was none**, the head line being a line above the rest. So on the change at which the head line first appears, whatever lines it takes, even none where it brings only lines never shown, the view moves down by that line with the lines in it. The `scrollTop` is never set below 0, so the lines in view stay in view while they are held and the view stands at the top once they are not.
- **A selection cleared by the bound** holds the view no more: where the view is at the bottom at the next change, the panel follows again, by ADR-364 §1's rule.

### 4. One layout of a bounded text a tick

**The window still lays the panel out at once after each change of its text**, its `applyCss()` and `layout()`, so that the view's end and the `scrollTop` set back are read off the new text (ADR-364 §1): the skin would lay the changed text out in the next pulse in any case, so the forced pass moves that work and does not add to it. What changes is what it covers: at most 10,001 lines, where it covered the whole output. A tick that changes nothing lays nothing out.

### 5. *Open the output file*

| Part | Id | What it is |
| --- | --- | --- |
| The Output tab's content | `output-pane` | a column holding `output-actions` and, beneath it, `output`, which takes all the height left |
| The row above the output | `output-actions` | a row holding the button, at its right end |
| The button | `open-output-file` | *Open the output file*; its caption, *Opens the whole output file of this invocation in the application your system opens it with.* |

- **It is enabled only while the panel shows an output file**, from the first load of §2 until the panel is emptied for another source; an invocation that has ended leaves its file shown, and the button enabled, until then. It is disabled while the panel shows a child's held lines, a press's lines or nothing.
- **Pressed, it hands the file the panel shows to the system** through `Dialogs.handToTheSystem`, as `Path.toUri()`, which the window carries out with JavaFX's `HostServices.showDocument` (ADR-344 §6): the application the system opens such a file with opens it. The press reads nothing of the file and copies nothing of it, and the panel's text, its view and the button stay as they are.
- **`HostServices` and not `java.awt.Desktop`**: `HostServices` is the window's one hand-off of a document to the system, which the ending panel's deliverable and the analysis reports' links already use; `Desktop` would bring AWT's toolkit into a JavaFX window, throws where the system has no desktop it knows, a headless test JVM or a Linux machine without GNOME's libraries among them, and adds a module the window names nowhere else. What `HostServices` costs is that it says nothing of an application that does not start.
- **An open that fails**, found in the only two ways the window can find one, is said on the cockpit's usual line, `outcome`, and nothing else changes: where the file is no longer a regular file at the press, `the output file could not be opened: <path> is not there`; where the hand-off throws, `the output file could not be opened: <the exception's message, or its class's simple name where it has none>`.
- **The head line does not name the button.** Its words stand as ADR-364 §7 gives them: they are also shown above a child's held lines, while the button is disabled, and the button stands beside the text it would name, its caption saying what it opens.

### 6. The look at the child waits for nothing

**`Child.endingNow()`** gives the child's ending without waiting: empty while its process is alive or its reading thread has not read its output to the end, and otherwise the ending as `waitForEnding` gives it, its exit code, how it ended and its last line, the output having been read to its end. It makes no timed wait, no `Process.waitFor` and no join.

**`ControlPanelState.ending()` asks `endingNow()`** and keeps the first ending it is given, as it keeps one today; `LOOK` goes. So a look at the child, the tick's and `childRuns()`'s among them, costs the toolkit no wait, and still **reports an ending only once the process has exited and its output has been read to the end**.

### 7. A Stop and the control panel's end wait outside the monitor

- **`stop()`** takes, inside the state's monitor, the child it started, and returns at once where there is none or it has ended. Outside the monitor it stops it, `Child.stop`, the descendants killed first, then the child, as ADR-278 §6 has it, and waits up to `ENDING_BOUND`, 10 s, for its ending, the output read to the end. Back inside the monitor it records that ending where none is recorded yet and the child is still the one it took. **It returns, as today, once the child is gone and its ending is known**, or the bound has passed.
- **A tick taken while a Stop runs returns at once**: it finds the child running, `ending()` empty and `childRuns()` true, until the child's process has exited and its output has been read to the end, and then finds its ending, *Stopped*, since `Child.stop` marks the stop before it kills (ADR-278 §5). A start asked meanwhile is refused at once, with the line that refuses a start while the control panel's own child runs, `<Run|Label|Publish> is not started while the invocation the control panel started runs`.
- **`endWithTheControlPanel`** marks the state ending and takes its child inside the monitor, so that a start being made ends first and none is started after (ADR-307 §1), and kills and waits up to `END_BOUND`, 2 s, outside it.
- **No other wait for a process is made inside the monitor.** A start and a write hold it while they do their own work (ADR-295 §1, ADR-306 §1), and neither waits for a process to end.

### 8. The modules, and run ids

**In `io.algernon.vespera.ui`**: `OutputPanel`, `Child`, `ControlPanelState` and `Cockpit`. No module of the jar changes, so **no run id moves**, and no pass is owed.

## Alternatives refused

- **A virtualised control**, `jfx.incubator.richtext`'s `RichTextArea` or a `ListView` of lines. ADR-364 refused both, the first for a module the pom does not carry (ADR-046) and the second for the selection the operator wanted; the bound makes neither needed.
- **A bound in bytes.** The child's held lines, the head line's count and ADR-364 §7's running count are all in lines; a bound in bytes would cut a line and name nothing the operator counts.
- **A bound larger than `Child.HELD_LINES`.** The held lines would still be at most 10,000, so a larger bound would hold more of an output file than of a child's own lines, and lay out more each tick, for the lines the button now opens whole.
- **The whole output file read and the last lines kept.** The file of a long run is tens of megabytes, all of it held at the first load.
- **The forced layout dropped, the view set at the next pulse.** The view's end and the `scrollTop` set back are read off the laid-out text, and the pulse lays out the same text the forced pass does.
- **A shorter timed wait in `ending()`.** Any wait the toolkit makes once a second for each look is a wait the window cannot draw through, and `endingNow()` reports the same ending without one.
- **A Stop that returns at once and leaves its ending to the tick.** Its callers, the close of the window and *Shut down Docker* among them, go on only once the child is gone (ADR-278 §6, ADR-390 §5).
- **`java.awt.Desktop.open`** for the button: §5.
- **The button copying the file elsewhere, or showing it in a window of the control panel's.** The file is a log naming archive paths; the operator's own application opens it where it lies, and the window writes nothing of what it reads (ADR-278 §3).

## Consequences

- **The panel shows the last 10,000 lines** of a long run's output, its first line saying how many earlier ones are not shown, and *Open the output file* opens all of them once the panel shows the file.
- **Selecting from the start of a long output is done in the output file**, opened by the button, where Select All in the panel covered the whole output before.
- **A selection made in lines the bound then takes is cleared**, where ADR-364 §1 kept every selection.
- **A Stop, the close of the window and *Shut down Docker* leave the window drawing** while the child is stopped, its line saying it runs until its ending is known.
- **The README's *What the window shows*** says the output shows the command's last 10,000 lines, where there are more its first line saying how many are not shown, and that *Open the output file* opens the whole file once it is shown; **`CONTEXT.md`'s Output panel entry** says the panel shows the last 10,000 lines of its source.

## Known limits

- **The time a layout of 10,000 lines takes is not measured.** It is bounded where the whole output was not; a bound found too large is ground for a later record lowering it.
- **The count of an output file's lines before its last ones reads the file once**, at its first load, on the toolkit's thread, a block at a time and holding none of it; the tick's other reads of files on that thread are [#957](https://github.com/algernon28/vespera/issues/957)'s part C, which this record does not decide.
- **`HostServices` says nothing of an application that does not start**, so an open the system cannot carry out leaves `outcome` as it was; and on a Linux machine with no opener `HostServices` knows, the press opens nothing.
- **A child whose output a process outside its descendants still holds open**, one the child started that outlived its own parent, is found running, and *Stop* returns after `ENDING_BOUND` with no ending, until that process ends and the output is read to the end; the window draws throughout.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheOutputPanelTest.itHoldsTheLastLinesOfEachSourceAndSaysHowManyAreNotShown` | §1, §2: the child's held lines past the bound, then more: the last 10,000 alone, under one head line whose count grows; an output file of more than 10,000 lines at its first load: its last 10,000 under the head line counting the lines before them, then its growth: the head line's count grows and the bound holds; a press's lines past the bound: its last 10,000 under its own head line |
| `ui.TheOutputPanelTest.itFollowsAndKeepsTheSelectionWhileTheOldestLinesAreTaken` | §3: at the bottom the view follows past the bound, the caret at the end; scrolled up with a line selected that stays held, the selection keeps its text and the view is set back by the lines taken, not moved to the end; a line selected that the bound then takes, the selection cleared and the caret at the first line still held; back at the bottom with nothing selected, it follows again |
| `ui.TheOutputPanelTest.scrolledUpTheViewKeepsItsLinesAsTheHeadLineFirstAppears` | §3: scrolled up, a tick that brings lines never shown and writes the head line where there was none: the view moves down by that one line, so the lines in view stay in view |
| `ui.TheOutputPanelTest.aFirstLoadReadsCarriageReturnsAnUnendedLineAndACharacterAcrossTwoBlocks` | §2: a file whose lines end with a carriage return and a line feed, whose kept lines lie more than one block after its start and whose last line is not ended: its last lines with neither carriage return nor the unended line, the count before them exact, a character of three bytes across the edge of two blocks decoded whole; the line once ended appended once |
| `ui.TheOutputPanelTest.aFirstLoadThatFailsShowsNoFileAndIsTriedAgain` | §2, §5: the file failing to open at its first load: no file shown, the button disabled and the panel unchanged, a tick reading nothing of it; the next reading loads its last lines alone, under the head line, and enables the button |
| `ui.TheOutputPanelTest.openTheOutputFileIsEnabledOnlyWhileAFileIsShownAndOpensThatFile` | §5: disabled with nothing shown, with a child's held lines and with a press's lines; enabled once the file is shown, a press handing that file's address alone; the file gone, a press handing nothing and saying it is not there; the hand-off throwing, saying its message; the panel's text unchanged by any press |
| `ui.TheEndingPanelTest.theEndingPanelLiesBeneathTheOutputAboveTheLegsAndTheSidebarIsDraggedToSize` | §5 with ADR-454 §1: the Output tab holds `output-pane`, `output-actions` holding `open-output-file`, *Open the output file*, above `output`; its caption on its wrapper `open-output-file-captioned` (ADR-430 §8), which stays enabled while the button, with no file shown, is disabled |
| `ui.ControlPanelStateTest.aLookAtTheChildWaitsForNothingWhileItRuns` | §6: with a child running, a hundred looks at its ending each find it running and together take less than a second |
| `ui.ControlPanelStateTest.aLookAtTheChildWhileAStopRunsReturnsAtOnceAndFindsItRunning` | §7: a child whose output a process outside its descendants holds open, stopped on a thread of its own: while that Stop waits, a look at the child from another thread returns within a second, finding it running, and a Run asked is refused at once; once that process has ended, the Stop returns and the child's ending is *Stopped*, with its last line |
| `ui.ControlPanelStateTest.theEndingIsFoundOnlyOnceTheOutputIsReadToTheEnd` | §6: a child printing a hundred thousand lines and ending: the first look that finds its ending finds every line read, the count at 100,000 and the ending's last line the last printed |

### Tests that change

| Class | What happens |
| --- | --- |
| `ui.AChildEndingAsTheWindowLooksIsDrawnEndedTest` | its child is killed while the toolkit's thread is seen inside the clock's tick, `Cockpit.refresh`, and no longer inside `ControlPanelState.ending`, which waits for nothing (§6) and is no longer caught there; its claim, the child said ended on the tick the ending panel says so, stands |
| `ui.TheEndingPanelTest` | its placement reads the Output tab's `output-pane` (§5) |

## What the implementation owes

- `OutputPanel`: §1 to §4, and a constructor `OutputPanel(TextArea area, Button openTheFile, Consumer<URI> handToTheSystem, Consumer<String> say)` drawing §5 on the button it is given; `OutputPanel(TextArea area)` stays, with a button not drawn, a hand-off that does nothing and a line said nowhere. Every open of the output file, for its first load and for its growth, goes through `OutputPanel.Opening`, `@FunctionalInterface interface Opening { FileChannel open(Path file) throws IOException; }`, nested in `OutputPanel`, given by a package-private constructor `OutputPanel(TextArea area, Button openTheFile, Consumer<URI> handToTheSystem, Consumer<String> say, Opening opening)`, the other two passing `file -> FileChannel.open(file, StandardOpenOption.READ)`, so that a test fails one open. Its javadoc cites this record.
- `Child.endingNow()` (§6); `ControlPanelState.ending()`, `stop()` and `endWithTheControlPanel()` as §6 and §7 have them, `LOOK` gone. Their javadocs cite this record.
- `Cockpit`: `output-pane`, `output-actions` and `open-output-file` with its caption (§5), the panel built with `dialogs::handToTheSystem` and `say`.
- The tests above passing.

## What this does not decide

- **Reading the tick's files off the toolkit's thread**, [#957](https://github.com/algernon28/vespera/issues/957)'s part C.
- **Where a press's lines are kept beyond the window's console** (ADR-437 §3).
- **A smaller bound**, which a measurement of §4's layout would ground.
