# ADR-469 — The window reads on a thread of its own, and its toolkit's thread only draws

- **Date**: 2026-12-07
- **Status**: accepted on 2026-12-07.
- **Release**: minor
- **Decided**: by the operator, on [#958](https://github.com/algernon28/vespera/issues/958): that one thread of the window's own takes one look a second and builds an immutable snapshot of what it read, which the toolkit's thread only draws (§1, §2, §9); that a snapshot is handed over coalesced, never more than one post pending, and a snapshot passed over gives its output's lines to the next (§6); that a snapshot may be one look behind the disk and never behind an act of the operator's, each act numbered and a snapshot read before it dropped (§7); that between the choice of another working directory and that directory's first snapshot the panes bound to it are cleared and disabled (§8); that the snapshot read as the window opens is read before it shows, on the toolkit's thread, as no tick (§1); that ADR-278 §5's one look is one look per snapshot, the holder lines read once in it, and every rule of a drawing taken from it (§4); that the rules of a look are a class of their own with no JavaFX, the report's reading counted in looks (§5); that every file system call the tick made, the folders' statuses, the comparisons of folders and the list's write once a folder is made among them, moves to the reader (§5, §9); that the reads a choice makes and every reading of the working directory's files go through the reader (§10); that no build check bans a file system call from the drawing (§12); the seams the tests use (§11); that a choice of the working directory counts as one wherever it ends, a return between two looks to the folder last looked at among them (§3, §5); that the reader lists the corpus root's folders the Folders section's tree draws (§2, §5, §9); and that `profile.yaml` and the folders not relevant are parsed by the reader, the drawing parsing nothing (§2, §9). This record's own: the names of the types, the act's numbering, the order of a merge and its bound, the thread's name, when it starts and stops, the panes §8 disables, and the tests.
- **Amends**: [ADR-456](0456-the-output-panel-holds-its-last-ten-thousand-lines-opens-its-output-file-and-the-window-never-waits-on-its-child.md) §2's first load and growth of an output file, made by the panel at the tick: the reader makes both and the panel draws what they read (§9); its Known limits' *"The count of an output file's lines before its last ones reads the file once, at its first load, on the toolkit's thread"* and its What this does not decide's *"Reading the tick's files off the toolkit's thread"*: settled here. It carries a note at its head.
- **Keeps**: [ADR-278](0278-the-control-panel-starts-the-jar-as-its-child-reads-its-output-to-the-end-and-stops-only-its-own-child.md) §3, §4 and §5: what the window reads of an invocation, the holder line's rule and how a child ended. [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §8: the report read every `vespera.progress-interval` while an invocation is watched and once as the child ends, and drawn only where it is the watched invocation's. [ADR-404](0404-the-values-wanted-are-read-from-the-working-directory-shown-as-the-window-opens-another-is-chosen-or-an-invocation-ends.md) §1 and §5, [ADR-417](0417-an-ending-panel-beneath-the-output-says-how-the-last-invocation-of-the-working-directory-ended-and-why.md) §2 and [ADR-460](0460-the-ending-panel-keeps-the-previous-ending-under-a-heading-while-an-invocation-runs.md): when `next-invocation.properties` and the ending are read, and what the ending panel keeps. [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §4: when the step charts are read. [ADR-393](0393-a-working-directory-is-named-for-its-corpus-root-and-day-chosen-from-a-list-and-publish-takes-what-the-last-run-reached.md) §4: the list's file written once a folder New… added is there. [ADR-430](0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md) §4: the check's own clock. [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §6: the earlier deliverables read on a thread of their own. ADR-456 §1 to §8 but the reading §9 moves. [ADR-295](0295-the-control-panel-writes-profile-values-label-answers-and-code-set-names-holding-the-working-directory-lock-one-operator-action-at-a-time.md) §1: every write the operator makes stays where it is made.
- **Settles**: [#958](https://github.com/algernon28/vespera/issues/958).

## Context

**What the tick reads.** Once a second a `Timeline` calls `Cockpit.refresh` on the toolkit's thread, and the tick reads and parses files there before it draws: the sizes of `vespera.db` and `vespera.db-wal`; the holder lines of the working directory's `vespera.lock` and of the corpus-root lock, up to four times a tick (`state.holders`, `state.watchedHolder` in the report's reading and in the reading of a hold gone, and `PreflightPane.draw`); `profile.yaml`, for the models in force; `Files.exists` of each folder New… added, and, once one is there, a write of the list's file (`WorkingDirectories.keepWhatWasMade`); the renderings drawn, for Publish's boxes; the folders' statuses of the Preflight section, `Files.isDirectory` and the free space of their file store; folders compared by their real paths (`ControlPanelState.namesTheSameFolder`); at each reading, `report.json` and the fifteen `chart-step-<step>.json`, twice on a fresh watch; the output file's gained bytes, and its first load, which counts the lines before its last ones (ADR-456 §2); and as a child ends, `next-invocation.properties`, the reports written and every row of the list of working directories. A choice of another working directory reads `profile.yaml`, `next-invocation.properties`, `effective-values.properties`, `report.json` and the charts on the same thread. Every one of these waits on the disk the jar writes to during a run, and on Windows on the scan of each file opened; the window draws nothing while it waits.

**What is already off the thread.** The earlier deliverables are read on a thread of their own, a reading begun before a later one dropped (ADR-439 §6). The check of Docker has its own clock (ADR-430 §4). The sources the fields start from, the environment, `.env` and `application.yaml` beside the jar, are read once by `ControlPanel.open` on the thread that launches the toolkit, before the toolkit starts (ADR-344 §3, ADR-397 §10), so no read of theirs is on the toolkit's thread. A look at the child waits for nothing (ADR-456 §6).

**What the window's tests drive.** The tests that show the window, through `WindowForTests`, run on the real clock and wait for what it draws, a tenth of a second at a time within twenty seconds. `TheCockpitsValueTicksTest` reads the charts' axis labels, and drives no clock. `AChildEndingAsTheWindowLooksIsDrawnEndedTest` lands its child's ending inside a tick by catching the toolkit's thread inside `Cockpit.refresh`, which it can do only because the tick reads files.

Nothing here was measured: a read that waits on a slow disk or a scan has no bound the window can know.

## Decision

### 1. One reader, one look a second

**One thread of the window's own, `the control panel reads the working directory`, a platform daemon thread, takes one look a second**: it reads what §2 lists, as the rules of §5 have it, and hands the snapshot over (§6). `ReadingClock` runs it, as `CheckClock` runs the check (ADR-430 §4): one look at a time, the next begun `ReadingClock.EVERY`, one second, after the last ended, so a slow look delays the next and two never overlap; `now()` asks for a look at once; `stop()` ends the thread, a look under way finishing and its snapshot drawn by nothing.

**The toolkit's thread keeps no `Timeline`.** Each snapshot drawn is the window's tick.

**The window opening reads its first snapshot on the toolkit's thread**, through the same `Reader`, in the cockpit's constructor, before the window is shown, and draws it there: nothing is shown yet that a wait could freeze, and the window opens drawn. That reading is no tick. The thread starts once it is drawn.

### 2. The snapshot

**`Snapshot` is an immutable record of one look**: the number of the look, from 1; what it was asked (§3), the act among it; the look at the child and the holder lines (§4); the size of `vespera.db` and its write-ahead log, none where neither is there; the models in force; the renderings drawn; the statuses of the corpus root's and the working directory's folders as the Preflight section and the fields show them; the watched invocation, whether it is the window's own child, and the last report of it accepted (ADR-362 §8); the step charts; the working directory's files as the profile form, the Seed folder, the code sets, the topics, the outputs, the folders not walked and the folders not relevant read them, **parsed**: `profile.yaml`'s text, what `ProfileEdit.read` states of it, what `ProfileRepair.analyse` finds of a file not in the form and the problem that kept it from being read, and the folders not relevant as `NotRelevantFolders.read` lists them, with the problem that kept that file from being read; the corpus root's folders as the Folders section's tree draws them, its first level and each folder along the path of a folder the profile lists not walked, as `InclusionsTree.draw` lists them today; which of the analysis reports the working directory holds, a part of its own, read with the files and as the child ends; `next-invocation.properties`; the effective values; the rows of the list of working directories; the ending panel's reading (ADR-417 §2, ADR-460); and the output's text read this look (§6).

**Every part but the output's text is the state as last read**, carried from look to look and never a mark saying nothing changed, so a snapshot drawn after others were passed over draws all that they read. A part read again carries the number of the look that read it, and the drawing draws it again only where that number is not the one it drew: `next-invocation.properties` read again draws the rows again, as ADR-404 §1 has it, and a look that does not read it leaves the rows and what is typed in them alone.

**The output's text is what this look read**: `Snapshot.Output`, the file it was read from, whether it is the file's first load, the text, and how many of the file's lines it does not hold. It is the one part a snapshot passed over gives to the next (§6). **A look that reads the file the panel shows and finds nothing new gives that file's output with no text**, never `Output.NONE`, so that the lines of a look passed over are not dropped by one that found none; `NONE` is a look that reads no file, the panel showing the child's held lines, a press's lines or nothing.

**The ending panel's reading is the reader's decision, whole**: `Snapshot.EndingReading` says what the panel shows, as `Cockpit.showTheEnding` decided it, and the drawing keeps no copy of that rule. It is that no working directory is chosen (ADR-436 §4); or that the panel is cleared, for the working directory held or run in, which the drawing keeps where it is the one whose ending it showed and takes away otherwise (ADR-460); or an ending read for the working directory chosen, as `EndingPanel.Said`, built on the reader's thread, the deliverable's index among it where its file is there, with whether that working directory holds a `logs` folder (ADR-457 §2); or none read. The instant the window saw its child end is the reader's, taken at the look that first finds the ending.

*Snapshot* names the window's one reading here and nothing that the tree ledger is (ADR-122).

### 3. What a look is asked

**`Snapshot.Asked` is what the toolkit's thread asks the reader to read**, taken from the window's fields as they stand and put where the reader takes it from, a field written on the toolkit's thread alone and read by the reader's: the act's number (§7); the working directory and the corpus root as paths, and the two as their fields hold them, for their statuses; the deliverable root as its field holds it; the progress interval Command options holds; how many times the working directory's files have been asked again since the window opened (§10); and how many times a working directory has been chosen since the window opened (§8). **A choice is counted however it ends**: one that returns, between two looks, to the folder last looked at, another chosen and then that one again, is a choice all the same, since §8 has cleared the panes it draws. The reader reads no JavaFX control.

### 4. One look per snapshot

**ADR-278 §5's one look is one look per snapshot.** `ControlPanelState.look()` takes, inside the state's monitor, at once, how the child ended, whether one was started, the child watched, its command and its held lines, as `ControlPanelState.Look`; the child runs where it was started and no ending is found. **Each holder line is read once per look**: `ControlPanelState.lookAtTheHolders` reads the working directory's and the corpus root's, as `ControlPanelState.HolderLook`, the holders `ControlPanelState.holders` gives and the invocation of another process `watchedHolder` gives, from that one reading. **Every rule of a drawing is taken from that look**: the child's line, the buttons, the report's reading, the ending panel, the reading of a hold gone and the Preflight section's rows.

### 5. The rules of a look

**`LookRules` decides, look by look, what a look reads**, from what it is asked and what the look at the child and the holder lines found, and holds what it must remember between looks; it names no JavaFX type and reads no file. Its `next` gives the look's `LookRules.Plan`:

**Another working directory is chosen**, for each rule below, where the folder asked is not the one last looked at, or where the count of choices asked moved (§3), the folder being the same; in the second case the ending is read, or the panel's clearing said, as at any choice, whatever it is read for, and the window's own child's ending stays the last of the folder where that folder is the child's.

- **The watched invocation, and whether it is the window's own child**, as `Cockpit.readReport` decides it today.
- **The report is read** as the invocation is first watched, as the window's own child is seen ended, and otherwise **once every `intervalSeconds` looks**, the count kept in looks as it was kept in ticks; never where nothing is watched (ADR-362 §8).
- **The ending is read only where what it is read for changed** (ADR-417 §2): the working directory chosen, whether it is held or run in, and the window's own child's ending where that is still the last of it. So as the window opens, as another working directory is chosen, as the child ends, and as a hold ends; never while an invocation runs or a hold stands (ADR-460 §1), and not for an act that changes none of these. The child's ending stops being the last of the working directory where another is chosen or another process is seen holding it, as `Cockpit.showTheEnding` has it today.
- **`next-invocation.properties` is read** as the window opens, as another working directory is chosen, as the child ends and as a hold of another process on the working directory chosen ends (ADR-404 §1, §5).
- **The working directory's files are read** as the window opens, as another working directory is chosen and where the files are asked again (§10); **the rows of the list, the reports written and the effective values** as the child ends (the plan's `readsTheRows`), and the effective values as another working directory is chosen too.
- **The step charts are read** where the files are read and at each reading of the report (ADR-432 §4).
- **The corpus root's folders are listed** as the window opens, where the corpus root asked changes and where the files are read, the folders not walked being among them (`Plan.readsTheCorpusFolders`).

**`report.json` is read at most once a look**: where the report's reading and the ending's fall on one look, both take the one reading.

Each look also reads the database's size, the holder lines, the models in force, the renderings drawn and the folders' statuses; compares folders where a rule compares them, `namesTheSameFolder` among them; and writes the list's file where a folder New… added is now there (`keepWhatWasMade`, ADR-393 §4), on the reader's thread, `WorkingDirectories` being synchronized.

`Looking`, the window's `Reader`, holds a `LookRules` and an output file's reading (§9), reads what the plan says, carries the rest from its last snapshot and builds the next.

### 6. The hand-over

**`Handover` hands each snapshot to the toolkit's thread through an `AtomicReference` and one pending flag**: a snapshot offered where none is pending is posted once through the toolkit's `Executor`, `Platform::runLater` in the window; one offered while one is pending takes its place and posts nothing. So **never more than one post is pending**, whatever the reader's pace and the toolkit's, and the toolkit draws the latest snapshot offered.

**A snapshot that takes a pending one's place takes its output's text first**: `Snapshot.Output.then(later)` is the earlier text followed by the later where both are of the same file and the later is no first load, its count of lines not held the sum of both; and then, where the text holds more than `Child.HELD_LINES`, 10,000, lines, the lines before the last 10,000 are taken from its head and counted with those not held, as ADR-456 §2 takes one tick's growth past the bound. Where the later is of another file, of none, or is a first load, it is the later alone: the earlier lines were of a source the panel no longer shows.

### 7. A snapshot behind an act

**A snapshot may be one look behind the disk, and is never drawn behind an act of the operator's.** Each act that changes what is watched or read numbers it anew on the toolkit's thread, the number carried in what the next look is asked (§3): another working directory chosen, the corpus root's or the deliverable root's field changed, a start of Run, Save my labels, Auto Label or Publish, Stop, and each asking of the working directory's files again (§10). **A snapshot whose act is not the window's latest is dropped as it comes to be drawn**, drawing nothing, and its output's text is kept and put before that of the next snapshot offered, as §6 merges it. Each such act asks for a look at once.

### 8. Between a choice and its first snapshot

**As another working directory is chosen, the panes bound to it are cleared and disabled until a snapshot of that act is drawn**: the Profile section's content, the rows of what the next invocation wants among it, and the Seed folder's, Topics', Labels', Code sets', Outputs' and Reports' sections' content, and the Profile window's form, `profile-form`, disabled and holding no row; no row of what the next invocation wants is drawn, the step charts stand empty under their titles, and the ending panel's tab is not there. So no save is made into the working directory chosen from the form of the one before it. The working-directory list, its buttons and the Folders section stay enabled. Where the Profile window holds an edit not saved, it is asked about first, on the toolkit's thread, before the choice asks for the look, as `loadFiles` asks today: Save or Discard alone, as ADR-389 §4 asks at a change of the working directory. **A field that names the folder the form was loaded from another way is no choice of another working directory** (ADR-389 §4's comparison): nothing is cleared or disabled, and it asks the files again as §10 has it, its question offering Cancel, which keeps the form as it is, the edit in it, enabled.

### 9. Drawing

**`Cockpit.refresh(Snapshot)` only draws**: it compares the snapshot with what it drew and changes nodes alone. It reads no file and calls nothing that reads one: no `ControlPanelState.holders`, `watchedHolder`, `destinationsDrawn`, `namesTheSameFolder` or `effectiveValues`, no `WorkingFolders.readFile` or `writtenReports`, no `FolderStatus.of`, `NextInvocation.read`, `StepChartFile.read` or `InvocationReportFile.read`, and no `EndingPanel.ofTheChild` or `ofAnEarlier`, which look for the deliverable's index. **It parses no file**: no `ProfileEdit.read`, `ProfileRepair.analyse` or `NotRelevantFolders.read`, and no `WorkingFolders.readFile`; `Cockpit`'s drawing of the files, `WantedValues.draw`, `InclusionsPane.draw` and `NotRelevantPane.draw` take what the snapshot parsed. **The Folders section's tree is drawn from the folders the snapshot listed**: `InclusionsTree.draw` lists nothing, and asks no file whether the corpus root is a folder. `EndingPanel.shows` is given whether the `logs` folder is there, and looks for nothing. A comparison of folders it needs is of the paths as text, as `Cockpit.sameFolder` compares them. The stale mark is drawn from the toolkit's own clock at each snapshot drawn (ADR-362 §8).

**The output file is read by the reader and drawn by the panel.** `OutputFile`, with no JavaFX type, makes ADR-456 §2's first load and each growth through `OutputPanel.Opening`, and gives each as a `Snapshot.Output`; a first load that fails gives none, and the next look that names the file tries again. `OutputPanel.draw(Snapshot.Output)` draws a first load as `fileNamedBy` replaced the text, and a growth as `tick` appended it, under ADR-456 §1, §3 and §4, and enables *Open the output file* at a first load; the cockpit then lets the child's held lines go. A file the panel drew through `draw` is read by no `tick`, which goes on drawing the child's held lines, from the snapshot's look at the child, and a press's lines. The panel's `fileNamedBy` and `tick` keep reading a file through `OutputFile` where the panel is driven without a reader.

### 10. What an act reads

**The choice of another working directory reads through the reader**: its act asks a look at once, which reads the working directory's files, `next-invocation.properties`, the effective values, the step charts and the ending, as §5 has it. **Every asking of the working directory's files again goes through the reader too**, the same way: what `loadFiles` read after a save of the profile, of a code set, a topic, an output, the folders not walked or a value wanted, after a folder not relevant is added or removed, and after the parent's title is saved again (ADR-383), is read by the next look, the asking counted in what it is asked (§3). The window opening reads as §1 has it.

**Writes stay where they are made**: a save of `profile.yaml`, `WorkingDirectoryWrite`'s writes, the list's file written by New…, Browse and Remove from list, and the theme. The list's write once a folder is made is the clock's, not the operator's, and moves with its check (§5).

### 11. The seams

| Type | Where | What it is |
| --- | --- | --- |
| `Reader` | `ui` | `@FunctionalInterface interface Reader { Snapshot read(Snapshot.Asked asked) throws InterruptedException; }` |
| `Looking` | `ui` | `final class Looking implements Reader`, built `Looking(ControlPanelState state)`: the window's reader (§5) |
| `LookRules` | `ui` | `LookRules()`, `LookRules.Plan next(Snapshot.Asked asked, ControlPanelState.Look child, ControlPanelState.HolderLook holders)` |
| `Handover` | `ui` | `Handover(Executor toolkit, LongSupplier act, Consumer<Snapshot> draw)`, `void offer(Snapshot read)`, `void stop()` |
| `ReadingClock` | `ui` | `ReadingClock(Supplier<Snapshot.Asked> asked, Reader reader, Handover handover)`, `start()`, `now()`, `stop()`, `EVERY`, `THREAD`, the thread's name |
| `Cockpit` | `ui` | `Cockpit(ControlPanelState state, Dialogs dialogs, Reader reader, Executor toolkit)`, package-private; `Cockpit(state, dialogs)` gives it `new Looking(state)` and `Platform::runLater` |
| `ControlPanelWindow` | `ui` | `shownOn(Stage stage, ControlPanelState state, Dialogs dialogs, Reader reader)`; `shownOn(stage, state, dialogs)` gives it `new Looking(state)` |

A test gives the window a reader that wraps `Looking`, holding a look or acting as one begins, and gives a `Handover` an executor that keeps what is posted; `LookRules` is driven look by look with no toolkit.

### 12. What holds it

**No build check bans a file system call from the drawing.** §9's list is held by the test whose reader is held (Tests), which finds the toolkit answering while a look waits, and by the code being read against this record.

### 13. Its lifecycle

The thread starts once the first snapshot is drawn (§1), and stops with the window: in `Cockpit.closed`, and at a drawing that finds the window, once shown, no longer showing, as the tick stopped the `Timeline`. `Handover.stop` drops whatever is pending or offered after it.

### 14. The modules, and run ids

**In `io.algernon.vespera.ui`** alone. No module of the jar changes, so **no run id moves**, and no pass is owed.

## Alternatives refused

- **The `Timeline` kept, posting a read to a thread at each tick.** Two clocks, the toolkit's and the reader's, would each have to know whether the other's work was under way; the reader's look is the clock.
- **A queue of snapshots.** A reader faster than the toolkit, or a toolkit held by a dialog, would queue a post a second, each drawn in turn though only the last is the state.
- **The latest snapshot alone, its output's text lost with the ones passed over.** The output file's read moves on at each look, so a snapshot passed over would leave lines the panel never shows and counts nowhere.
- **The reads a choice makes kept on the toolkit's thread.** The choice is the read the operator waits on most, from the same disk.
- **The window opening on a snapshot read later.** Its first drawing would show no working directory's files, and nothing is shown before it in any case.
- **A build check banning `java.nio.file` in the drawing.** The drawing's methods are not a unit a check can name, and the calls that read files are as often `ControlPanelState`'s and `FolderStatus`'s as `Files`'.
- **One thread for each read, or an executor of several.** Reads of the same files would overlap and finish out of order.
- **A snapshot read before an act drawn and then corrected.** For a second the window would show the ending panel a start had just taken away, or the earlier working directory's files under the one chosen.

## Consequences

- **The window draws while the disk waits**: a look held by a slow read or a scan leaves the window answering, drawing the last snapshot, and the next snapshot is drawn when it comes.
- **What the window shows of the disk may be one look behind it**, a second or the length of a slow look, and is never behind what the operator did: a snapshot read before an act is not drawn.
- **For the moment between a choice and its first snapshot the panes bound to the working directory are empty and disabled.**
- **Holder lines are read once a look**, where a tick read them up to four times, and every part of one drawing agrees on them.
- **A window test that reads, right after an act, what the act's reading draws waits for it**, as `WindowForTests.awaiting` waits; such a test asserts what it asserted.

## Known limits

- **Reads an act makes that this record leaves on the toolkit's thread**: a row read as New… or Browse adds a folder to the list, and the row read where the list draws a folder not read before; the Folders section's tree listing the folders under a folder the operator opens that the snapshot did not list, below its first level and off the path of every folder not walked; the profile read as the parent's title is asked again after a publish; the theme read as the window opens. Each is the operator's and once. So are the checks a press makes of what it hands to the system: *Open the logs folder*'s `Files.isDirectory` (ADR-457 §3) and *Open the output file*'s `Files.isRegularFile` (ADR-456 §5).
- **A hold the window never sees** (ADR-404's limit) is one that starts and ends between two looks; a slow look widens the gap.
- **The test whose reader is held finds the toolkit answering while the reader's own work waits**; a file system call left in the drawing outside the reader is found by no test.
- **The panel's `fileNamedBy` and `tick` keep a reading of their own** for a panel driven without a reader; the window drives none.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheWindowReadsOffTheToolkitsThreadTest.whileALookWaitsTheWindowAnswersAndDrawsTheNextSnapshotOnceItComes` | §1, §9: a look held for four seconds, the database grown meanwhile: the toolkit answers each time within two seconds and still shows the size before, the look held is on a thread that is not the toolkit's; released, the window draws the size after |
| `ui.TheWindowReadsOffTheToolkitsThreadTest.aChoiceClearsAndDisablesTheWorkingDirectorysPanesUntilItsSnapshotIsDrawn` | §8, §10: each working directory holding a value the next invocation wants and a report of an ended command, the Profile window open; a look held as another working directory is chosen: no row of what the next invocation wants is drawn and they are disabled, neither the first's nor the second's, no ending's tab is there, and `profile-form` holds no row and is disabled; released, the second's row, the ending's tab and the profile's rows are drawn, enabled |
| `ui.TheWindowReadsOffTheToolkitsThreadTest.aChoiceBackToTheFolderLastReadIsDrawnAgainOnceItsSnapshotComes` | §5, §8: a look held as another working directory is chosen and then the first again: nothing of either is drawn and what is left is disabled; released, the first's row, the ending's tab and the profile's rows are drawn again, enabled |
| `ui.TheWindowReadsOffTheToolkitsThreadTest.aFolderAddedAsNotRelevantIsDrawnInTheList` | §10: a folder typed and added as not relevant: the working directory's file lists it, and the window's list of folders not relevant draws it |
| `ui.TheHandoverTest.snapshotsOfferedFasterThanTheyAreDrawnPostOnceAndDrawTheLatest` | §6: five snapshots offered with none drawn post once, and the one post draws the fifth, its output the five looks' lines in order; one offered after it is drawn posts again |
| `ui.TheHandoverTest.aSnapshotReadBeforeTheLatestActIsNotDrawnAndItsLinesGoToTheNext` | §7: a snapshot of an act before the latest draws nothing as it comes to be drawn; the next snapshot, of the latest act, draws with the dropped one's lines before its own |
| `ui.TheHandoverTest.theLinesOfSnapshotsPassedOverAreJoinedInOrderToTheLastTenThousand` | §6: ten thousand lines then five of the same file, joined: the last ten thousand, five counted not held; a first load then a growth: the load's lines, its count, then the growth's; a first load of another file after a growth: the load alone |
| `ui.TheHandoverTest.aLookThatFindsTheFileUnchangedKeepsTheLinesOfTheLooksPassedOver` | §2, §6: `OutputFile` over a file of the test's: a look that finds nothing new gives that file's output with no text; a first load, a growth and that look offered with none drawn draw once, every line in order |
| `ui.TheLookRulesTest.theReportIsReadAsAnInvocationIsFirstWatchedThenEveryIntervalOfLooksAndAsItsChildEnds` | §5: an interval of three: read at the first look, the fourth and the seventh; a new child, at once; its child ended, at once, between two readings |
| `ui.TheLookRulesTest.theEndingIsReadOnlyWhereWhatItIsReadForChanged` | §5: read as the first look is taken, not at the next, not for a save; read as another working directory is chosen, not while another process holds it, again as the hold ends, not while the window's own child runs, again as it ends, not at the next |
| `ui.TheLookRulesTest.aChoiceThatReturnsBetweenTwoLooksToTheFolderLastLookedAtIsAChoice` | §3, §5: two looks at one working directory, then a look at it with the count of choices moved by two, another working directory chosen and then this one between the looks: the ending, the next invocation's file and the files are read at the first and the third look, and at neither the second nor the fourth |

### Tests that change

| Class | What happens |
| --- | --- |
| `ui.AChildEndingAsTheWindowLooksIsDrawnEndedTest` | its child is killed as one of the reader's looks begins, through a reader wrapping `Looking`, on the thread that takes the look and not on the toolkit's, which no longer reads files and is no longer caught inside a tick (§1, §4); its claim, the child said ended on the tick the ending panel says so, stands |
| `ui.TheValuesTheNextInvocationWantsTest.aWantedValueSavedIsLoadedAgainAndSavedASecondTime` | after the first Save it waits, through `WindowForTests.awaiting`, for the row's caption to end with the filled-in words, the files read again a look later (§10), before it types and saves the second value; its claims stand |
| `ui.TheProvenanceSavedWithAValueTest.aValueChangedInTheWindowIsSavedWithSetInTheControlPanel` | after the Save it waits, through `WindowForTests.awaitingProfile`, for both titles' captions to end with the filled-in words (§10); its claims stand |
| `ui.TheProfileRowIsOneLineTest.aRowStaysOpenThroughASaveAndAResetAndClosesForAnotherWorkingDirectory` | after the Save it waits for the row's caption to end with the filled-in words, and after the working directory's field names the other folder for the row to be drawn again, enabled (§8, §10), before it reads whether each row is open; its claims stand |
| other window tests reading right after an act | read through `WindowForTests.awaiting` what the act's look draws, asserting what they asserted (Consequences) |

## What the implementation owes

- `Snapshot`, a record, with `long look()`, `long act()`, `Snapshot.Asked asked()`, `Snapshot.Output output()` and the parts of §2; `static Snapshot empty(long act, long look)`, a snapshot of that act and look that read nothing, which is what the drawing compares the first snapshot with; `Snapshot withOutput(Snapshot.Output output)`.
- `Snapshot.Asked`, `record Asked(long act, Optional<Path> workingDirectory, Optional<Path> corpusRoot, String corpusRootText, String workingDirectoryText, String deliverableRoot, int intervalSeconds, long filesAsked, long choices)`, `choices` counted by the cockpit at each choice of the working directory, the list's or the field's, that §8 clears for.
- `Snapshot.WorkingFiles`, `record WorkingFiles(long read, Optional<String> profile, String profileProblem, Map<ProfileKey, ProfileEdit.Stated> stated, Optional<ProfileRepair.Analysis> notInForm, Optional<String> notRelevant, String notRelevantProblem, List<String> notRelevantFolders)`: `profileProblem` holds a problem of reading or of parsing, `stated` is empty where there is one or where `notInForm` is present, as `Cockpit.loadFiles` had them.
- `Snapshot.CorpusFolders`, a part of `Snapshot`, `record CorpusFolders(long read, Optional<Path> corpusRoot, boolean isFolder, Map<String, List<String>> subfolders)`: `subfolders` keyed by a folder's path from the corpus root with `/` between its names, `""` for the corpus root, each the names of its subfolders sorted as `InclusionsTree.Folder.load` sorts them, holding the corpus root and each folder along the path of a folder not walked; `InclusionsTree.draw(Snapshot.CorpusFolders listed, List<String> notWalked)`, a folder's `load` taking its names from `listed` where they are there and listing it itself otherwise (Known limits).
- `Snapshot.Output`, `record Output(Optional<Path> file, boolean firstLoad, String text, long notShown)`, `static final Output NONE`, of no file and no text, and `Output then(Output later)` as §6 has it.
- `ControlPanelState.Look`, `record Look(Optional<Ending> ending, boolean started, Optional<Watched> child, String command, Child.Held held)` with `boolean runs()`; `ControlPanelState.look()`. `ControlPanelState.HolderLook`, `record HolderLook(Holders holders, Optional<Watched> foreign)`; `ControlPanelState.lookAtTheHolders(Optional<Path> workingDirectory, Optional<Path> corpusRoot)`, each lock file read once.
- `LookRules` and `LookRules.Plan`, `record Plan(Optional<ControlPanelState.Watched> watched, boolean ownChild, boolean readsTheReport, boolean readsTheEnding, boolean readsTheFiles, boolean readsTheNextInvocation, boolean readsTheRows, boolean readsTheCorpusFolders)`, as §5 has it.
- `Snapshot.EndingReading`, `record EndingReading(long read, Kind kind, Optional<String> folder, Optional<EndingPanel.Said> said, boolean logsThere)` with `enum Kind { NONE_IS_CHOSEN, CLEARED, READ }`: `folder` the working directory held or run in for `CLEARED` and the one read for `READ`, `said` empty for `READ` where nothing was read, `logsThere` whether `<folder>/logs` is a folder; `read` the number of the look at which what it says last changed, so where `Cockpit.showTheEnding`'s comparison of what the panel is read for found a change. The drawing draws it where `read` is not the number it drew: `NONE_IS_CHOSEN` as `showsThatNoneIsChosen`; `CLEARED` keeping the panel where `folder` is the working directory whose ending it shows and taking it away otherwise; `READ` showing `said` for `folder`, or taking the panel away where `said` is empty. It keeps no `childIsStillTheLast`, `childFolder`, `noticedAt` or comparison of its own. `EndingPanel.ofTheChild` and `ofAnEarlier` called by the reader alone; `EndingPanel.shows(Said said, Path workingDirectory, boolean logsThere)`. `Snapshot.Written`, `record Written(long read, Map<String, Boolean> reports)`.
- `Reader`, `Looking`, `Handover`, `ReadingClock` with `THREAD` = `the control panel reads the working directory`, `OutputFile` and `OutputPanel.draw(Snapshot.Output)`, as §1, §5, §6, §9 and §11 have them.
- `NotRelevantPane`: an add or a remove that writes asks the files again, as the other panes' saves do (§10). `Cockpit`'s clearing of §8 forgets what it drew of every part it clears, so that the snapshot of that act draws each again.
- `Cockpit`: its package-private constructor of §11; the first snapshot as §1 has it; `refresh(Snapshot)` as §9; each act of §7 numbering it anew and asking a look at once; §8's panes; `loadFiles` asking the files again (§10); no `Timeline`. `ControlPanelWindow.shownOn` of §11. `PreflightPane.draw` drawing from the snapshot's holders and statuses.
- Each javadoc cites this record; `Cockpit.runs`' cites §4.
- The tests above passing.

## What this does not decide

- **The reads Known limits leaves on the toolkit's thread.**
- **A bound on a look**: a look that never returns leaves the window drawing its last snapshot, and nothing says so.
- **Whether the check's clock (ADR-430 §4) and the reader become one thread.**
