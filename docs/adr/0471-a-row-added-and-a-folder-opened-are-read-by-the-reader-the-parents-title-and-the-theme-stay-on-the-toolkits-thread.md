# ADR-471 — A row added and a folder opened are read by the reader; the parent's title and the theme stay on the toolkit's thread

- **Date**: 2026-12-08
- **Status**: accepted on 2026-12-08.
- **Release**: patch
- **Decided**: under the operator's delegation, on [#982](https://github.com/algernon28/vespera/issues/982), which asked, for each of the four reads [ADR-469](0469-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md)'s Known limits leaves on the toolkit's thread as an act of the operator's makes it, whether it goes through the reader or stays: that the row of a working directory added to the list, and of a folder the list draws that it has not read, is read by the reader, the row drawn with the folder's name alone until it comes (§1); that the subfolders of a folder the operator opens in the Folders section's tree, which the snapshot did not list, are listed by the reader, the folder drawing none until they come and the tree not drawn again (§2); that `profile.yaml`, read as the parent's title is asked again after a publish, stays read on the toolkit's thread (§3); and that the light or dark choice, read as the window opens, stays read there (§4). This record's own: the words of a row not yet read, the parts and components that carry a folder opened, that opening a folder is no act, and the tests.
- **Amends**: [ADR-469](0469-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md)'s Known limits, its first bullet's *"a row read as New… or Browse adds a folder to the list, and the row read where the list draws a folder not read before; the Folders section's tree listing the folders under a folder the operator opens that the snapshot did not list"*: both are read by the reader (§1, §2); its *"the profile read as the parent's title is asked again after a publish; the theme read as the window opens"* stand, settled here (§3, §4). Its What this does not decide's first bullet: settled here. Its §3, `Snapshot.Asked`: it gains `opened` (§2). Its What the implementation owes, *"a folder's `load` taking its names from `listed` where they are there and listing it itself otherwise (Known limits)"*: a folder's `load` lists nothing (§2). It carries a note at its head.
- **Keeps**: ADR-469 §1 to §14 but §3's record, which gains a component: one reader, the snapshot, an act numbered and a snapshot read before it dropped, the drawing reading nothing, writes made where they are made. Its Known limits' second bullet's checks a press makes of what it hands to the system. [ADR-383](0383-a-parents-title-naming-no-page-or-several-stops-a-control-panel-publish-with-its-own-code-and-a-warning-asks-for-another.md) §3 and its Known limits: the warning reads the space and the title from `profile.yaml` as it opens. [ADR-393](0393-a-working-directory-is-named-for-its-corpus-root-and-day-chosen-from-a-list-and-publish-takes-what-the-last-run-reached.md) §5: what a row says, once read. [ADR-344](0344-the-control-panels-window-is-one-cockpit-run-and-stop-the-steps-as-bars-beside-the-output-the-progress-pages-three-charts-the-profile-and-the-folders-to-include-starting-from-the-real-configuration.md) §1 and [ADR-345](0345-the-cockpit-replaces-the-browser-control-panel-its-tree-writes-the-folders-not-walked-and-publish-offers-each-destination.md) §2: a folder's subfolders listed when it is first opened and never before, and what a Save of the tree writes. [ADR-381](0381-every-view-inside-the-control-panels-window-follows-its-light-and-dark-switch-at-once-its-popups-included.md): the window and its popups follow the switch. [ADR-295](0295-the-control-panel-writes-profile-values-label-answers-and-code-set-names-holding-the-working-directory-lock-one-operator-action-at-a-time.md) §1.
- **Settles**: [#982](https://github.com/algernon28/vespera/issues/982).

## Context

**What ADR-469 left on the toolkit's thread.** Four reads, each an act of the operator's and made once:

- **A row of the list of working directories.** `Cockpit.readRow` reads it as New… or Browse adds a folder (`drawTheRows`), as a working directory typed in the field names a folder not listed (`selectTheRowOf`), and, through `drawTheRows`, the row of the sources' folder again as Remove from list takes one away; `wordsOfRow`'s `computeIfAbsent` reads it where the list's cell draws a folder whose row it does not hold. `WorkingDirectoryRow.read` reads the folder's `report.json`, lists its `logs` folder and reads its report copies, newest first, until it finds one of a `vespera run`, and reads the holder line of its `vespera.lock`: as many files as the folder keeps reports, on the disk the jar writes to. The reader already reads every row as the window opens and as the child ends (ADR-469 §5's `readsTheRows`).
- **A folder opened in the Folders section's tree.** The reader lists the corpus root's first level and each folder along the path of a folder not walked (ADR-469 §2). A folder below them, opened, is listed by `InclusionsTree.Folder.load` itself, `InclusionsTree.subfoldersOf`, which asks of every entry of the folder whether it is a folder. A folder of an archive holds any number of entries, on whatever disk the archive lies.
- **The parent's title.** As the window's own publish ends 3 or 4, `Cockpit.askForAnotherTitle` reads `profile.yaml` through `ProfileRow.statedIn` for the space and the title the warning names, as ADR-383 §3 says: *"as it opens"*. A title entered is saved by `saveTheTitle`, which reads the same file again and writes it holding the working directory's lock, on the toolkit's thread, as every save of the window is made (ADR-469 §10, ADR-295 §1).
- **The light or dark choice.** `ControlPanelState.darkChosen` reads the file `theme` beside the launch values, in a folder of the user's own, in the cockpit's constructor, before `ControlPanelWindow.shownOn` shows the stage.

Nothing here was measured.

## Decision

### 1. A row is read by the reader, and drawn with the folder's name alone until it comes

**Each look reads the row of every folder the list holds whose row its last snapshot does not hold**, beside ADR-469 §5's reading of every row: `Looking` takes `WorkingDirectories.rows()`, carries the row of each folder its last `Snapshot.Rows` holds, and reads, with `WorkingDirectoryRow.read`, the row of each it does not. The part holds the rows of the folders listed and no other. Where the look read a row, or a folder of the last part is no longer listed, the part takes the look's number, and the drawing draws the rows again (ADR-469 §2); otherwise it is carried as it was.

**The drawing reads no row.** `wordsOfRow` takes the row from the rows the drawing holds; where it holds none of the folder, its words are **the folder's name alone**: the folder's last element, or the folder as text where it has none, and for the sources' folder that followed by ` (from <source>)` as a row read says it (ADR-436 §3); nothing after it. `readRow` goes. `drawTheRows` and `selectTheRowOf` read no row; Remove from list takes the folder's row from the rows held, as now.

**The act that adds a folder asks for its look at once.** Browse, New… and a working directory typed in the field each choose the folder they add, which is a choice of ADR-469 §7: numbered anew, a look asked at once, the panes of §8 cleared. The look of that act reads the row; a snapshot of an earlier act is dropped as ADR-469 §7 drops it, and the row it read is carried by the next.

### 2. A folder opened is listed by the reader, and filled in place

**A folder opened whose subfolders the listing does not hold lists nothing on the toolkit's thread.** `InclusionsTree.Folder.load` takes its names from the latest listing the tree was given, `Snapshot.CorpusFolders.subfolders`, where it holds the folder's path; where it holds none, the folder stays not loaded, draws no subfolder and keeps its arrow, is **waiting**, and the tree hands its path from the corpus root, `/` between its names, to the cockpit.

**The cockpit asks the reader for it.** It keeps the folders waiting, and each one handed to it is put among them and asks for a look at once. **Opening a folder is no act** (ADR-469 §7): it changes nothing a look reads but the folders asked, and a snapshot read before it is drawn, the folder still waiting. What a look is asked carries `opened`, a `Snapshot.Opened`: the number of the corpus root's listing the tree was drawn from, and the folders waiting, in the order they were opened.

**The reader lists them.** On a look whose plan does not list the corpus root's folders afresh (`Plan.readsTheCorpusFolders`), where the listing asked is the number of its last `Snapshot.CorpusFolders` and that part's corpus root is a folder, it lists each folder asked that `subfolders` does not hold, by `InclusionsTree.subfoldersOf` on the corpus root resolved by the folder's names, and adds it to `subfolders`. A part that gained a folder keeps the number of its listing, `read`, and takes the look's number as `opened`. A folder asked of another listing is not listed: the tree it was opened in has been drawn again since.

**The drawing fills the folders waiting in place.** Where a snapshot's listing, `read`, or the working directory's files read are not the ones the tree was drawn from, the tree is drawn again as ADR-469 §9 draws it, and no folder is waiting. Otherwise, where its `opened` is not the one drawn, `InclusionsPane.listed` gives the tree the listing, and `InclusionsTree.listed` gives each folder waiting whose path it now holds its subfolders, each ticked as the folder stands, ticked and not half-ticked, as `load` gives them, and marks it loaded; the folder is no longer waiting. No other folder's box moves, and nothing is drawn again: a box the operator moved and did not save stays as it is. The listing given is the one Reset draws again. ADR-469 §8's clearing empties the folders waiting.

**A folder not walked lies along a path the reader lists** (ADR-469 §2), so the tree's drawing finds every folder it unticks in the listing; where a folder named is not there, it is kept for the next Save as it stands, as now.

### 3. The parent's title stays on the toolkit's thread

**`askForAnotherTitle` reads `profile.yaml` on the toolkit's thread, as now.** ADR-383 §3 names the space and the title the file states as the warning opens, which is a read at that moment: the snapshot's parsing of the working directory's files is of the last look that read them, which no publish's ending asks for, and so may name a title the file no longer states. A look asked for it would read the files again, and drawing them again would redraw every pane of them over an edit of the Profile window not saved, or ask about that edit first (ADR-389 §4), a question with nothing to do with the warning. And the act it opens is a save: the title entered is read and written on the toolkit's thread, as every save is (ADR-469 §10, ADR-295 §1), so the act waits on that file whatever the first read does. It is made only as the window's own publish ends 3 or 4.

### 4. The light or dark choice stays on the toolkit's thread

**`darkChosen` is read in the cockpit's constructor, as now**, before the window is shown, as ADR-469 §1 reads the first snapshot: nothing is shown that a wait could freeze. Read by the reader, the window would open light and turn dark a look later, or wait for that look before it draws; read on the thread that launches the toolkit, it would buy nothing the toolkit's thread loses. The file is one line in a folder of the user's own, not the working directory's and not the archive's.

### 5. The modules, and run ids

**In `io.algernon.vespera.ui`** alone. No module of the jar changes, so **no run id moves**, and no pass is owed.

## Alternatives refused

- **A row kept on the toolkit's thread, as one read once.** It reads as many files as the folder keeps reports, on the jar's disk, the same reads ADR-469 §5 moved for every row as the child ends.
- **A row drawn as `reading…`, or not drawn until read.** The name is what the operator chose and knows, and a row not drawn could not be chosen.
- **The whole tree listed again for a folder opened.** It would draw the tree again, every box the operator moved and did not save put back.
- **Opening a folder an act.** Every snapshot already read would be dropped for a read nothing else depends on.
- **A thread of the tree's own for a folder opened**, as the earlier deliverables are read (ADR-439 §6). The reader lists the same folders, and ADR-469 refused one thread for each read.
- **The parent's title taken from the last snapshot.** ADR-383 §3 would have to be amended to name a title read before the publish, and the save it leads to reads the file on the toolkit's thread all the same.
- **The light or dark choice read with the sources, before the toolkit starts** (ADR-344 §3). The toolkit's thread waits on nothing shown as it reads it.

## Consequences

- **No read of a row or of a folder of the archive is made on the toolkit's thread.**
- **A row added is drawn with its folder's name alone for one look**, a second or the length of a slow look, and then whole.
- **A folder opened below what the snapshot listed draws no subfolder for one look**, and then its subfolders, every box as the operator left it.
- **The parent's title and the light or dark choice are read on the toolkit's thread**, each once, as before.

## Known limits

- **A folder removed from the list and added again between two looks keeps the row read before it was removed.** It is one look behind the disk, as ADR-469 §7 allows.
- **A folder that cannot be listed draws no subfolder**, as now, and nothing says it was not listed.
- **The checks ADR-469's Known limits name of a press**, *Open the logs folder*'s and *Open the output file*'s, stay on the toolkit's thread.
- **The comparisons of folders an act of the list makes** (`ControlPanelState.namesTheSameFolder`, `WorkingDirectories.isTheDefault`), which may ask the file system for real paths, stay on the toolkit's thread.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.ARowAddedAndAFolderOpenedAreReadOffTheToolkitsThreadTest.aWorkingDirectoryBrowsedForIsDrawnByItsNameUntilTheReaderReadsItsRow` | §1: a look held as Browse adds a folder: the list holds the folder, chosen, and its row says its name alone; released, the row says what `WorkingDirectoryRow.read` reads of it, name, corpus root, last invocation, leg reached and next |
| `ui.ARowAddedAndAFolderOpenedAreReadOffTheToolkitsThreadTest.aFolderOpenedBelowTheListingIsListedByTheReaderAndFilledInPlace` | §2: the corpus root holding `a`, with `b` under it, and `z`; `z` unticked, then a look held as `a` is opened: `a` draws no subfolder; released, `a` draws `b`, ticked, and `z` is still unticked |

Both show the window through `ReaderForTests`, as ADR-469's tests do. Neither holds §3 or §4, which change nothing.

### Tests that change

| Class | What happens |
| --- | --- |
| `ui.TheLookRulesTest` | its `asked` gives `Snapshot.Opened.NONE` as `opened` (§2); its claims stand |

## What the implementation owes

- `Snapshot.Opened`, `record Opened(long listing, List<String> folders)`, with `static final Opened NONE = new Opened(0, List.of())`, `folders` copied unmodifiable. `Snapshot.Asked` gains `Opened opened` as its last component.
- `Snapshot.CorpusFolders` gains `long opened`, as its last component, the number of the look that last listed a folder opened, 0 where none; `CorpusFolders.NONE` carries 0.
- `Looking`: the rows as §1 has them; the folders opened as §2 has them, after the plan's listing.
- `InclusionsTree`: built with a `Consumer<String>` that a folder waiting is handed to; `Folder.load` lists nothing and reads the tree's latest listing; `void listed(Snapshot.CorpusFolders listing)` as §2 has it. `InclusionsPane`: passes the folder waiting on, `void listed(Snapshot.CorpusFolders listing)`, Reset drawing the latest listing given.
- `Cockpit`: the folders waiting, put in what a look is asked with the listing the tree was drawn from, a look asked at once as one is handed (`askedNow` taken again and `ReadingClock.now()`, the act not numbered anew), emptied where the tree is drawn again and by §8's clearing; `refresh` giving the listing to `InclusionsPane.listed` where `opened` moved and the tree is not drawn again; `wordsOfRow` as §1 has it; no `readRow`, and no row read by `drawTheRows` or `selectTheRowOf`.
- Each javadoc cites this record where it implements it.
- The tests above passing.

## What this does not decide

- **The reads the comparisons of folders in the list's acts make** (Known limits).
- **A bound on a look**, as ADR-469 leaves it.
