# ADR-486 — Earlier deliverables lists a deliverable folder no kept report names, and Publish names it by its folder

- **Date**: 2026-12-11
- **Status**: accepted on 2026-12-11.
- **Release**: minor
- **Decided**: by the operator on [#1024](https://github.com/algernon28/vespera/issues/1024), the fuller ticket, and on [#1028](https://github.com/algernon28/vespera/issues/1028), closed as its duplicate, the work continuing under #1024; wanting the window to offer what `vespera publish --deliverable` (ADR-484) sends from the command line: that *Earlier deliverables* also lists the folders under the working directory's `deliverable` folder, and the deliverable root in use, that carry a `vespera-deliverable.txt` marker and that no kept report names, marked as such; and that publishing one asks ADR-439 §7's confirmation and starts `publish --deliverable`. With no operator there to ask further, on the evidence of the records and the code, taking the fewest moving parts that leave every record true, this record's own, #1024's *To decide* items 1 to 5 answered by §3 and §4, §5, §1, §6 and §2 in that order: which folders are read and what makes one a row (§1); that a folder is one no kept report names where no kept `vespera run`'s copy reached the generation run its marker names, so that a folder a report names is listed once, by its report, or not at all where that report says its writing is not finished (§2); that a folder whose marker cannot be read is not listed (§1); that the row says no kept report names it, and nothing of whether its writing is finished, which the window cannot read (§3, §5); where such rows stand in the list (§4); the command and the confirmation's words (§6); and when the list is read (§7).
- **Amends**: [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §6, whose list holds the deliverables the kept `vespera run`s drew, read from the copies in `logs`: it also holds a row for each deliverable folder of §1 no kept report names, after those rows, and `EarlierDeliverable` gains `of(Path, String, ZoneId)` (§1 to §4, §7); and §7, whose Publish starts `publish --invocation <id>` with a row chosen and whose confirmation names the row's date: with a row no kept report names chosen it starts `publish --deliverable <folder>` and asks in §6's sentence, and its boxes are that row's destinations even where no copy of a `vespera run`'s report is kept (§6). It carries a note at its head.
- **Amends**: [ADR-479](0479-a-cluster-turned-down-once-is-asked-once-more-in-the-same-invocation-and-the-window-offers-only-what-publish-delivers.md) §6, *"`EarlierDeliverable` lists a generation run's row only where … the copy it is read from says the generation step's work under that run is finished"*: so it is still of every row read from a copy, and a generation run a kept copy reached and says is not finished has no row of any kind (§2); a row no kept report names is listed with its writing unknown to the window, `vespera publish --deliverable` delivering it finished or not (ADR-484 §5), so that the window still offers only what publish delivers (§5). It carries a note at its head.
- **Amends**: [ADR-484](0484-a-publish-may-name-a-deliverable-folder-and-sends-its-rendering-as-it-stands-judged-by-its-own-files.md) §7, *"The window: Unchanged"*, its row of `ChildCommand.ARGUMENTS` *"Never passed"*, its Keeps line's *"ADR-439 §6 and §7 and ADR-479 §6: the window lists rows read from the kept copies alone"*, its Consequences' *"The window does not offer it"* and its *What this does not decide*'s first bullet: the window lists such a folder and Publish passes `--deliverable` (§1 to §6); a folder whose run a kept copy says is not finished is still published from the command line alone (§2). It carries a note at its head.
- **Amends**: [ADR-345](0345-the-cockpit-replaces-the-browser-control-panel-its-tree-writes-the-folders-not-walked-and-publish-offers-each-destination.md) §4 as ADR-439 amended it, whose Publish starts `publish --invocation <id> --to <destinations>` with a row chosen: with a row no kept report names chosen, `publish --deliverable <folder> --to <destinations>` (§6). It carries a note at its head.
- **Keeps**: [ADR-285](0285-the-control-panel-is-a-second-jar-of-this-build-under-a-package-of-its-own-outside-the-nine-modules-linking-no-class-of-the-jar.md) §3: the window links no class of the jar and opens no database, `java.sql` not among its modules, so it reads the marker itself, as `EarlierDeliverable` already reads a named root's (ADR-439 §3, §6), and a contract test holds its reading to `DeliverableRoot`'s (§1). [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §6's rule that the list reads the copies and, of each folder, its marker and whether each destination's list is there, and no other file of a tree. [ADR-479](0479-a-cluster-turned-down-once-is-asked-once-more-in-the-same-invocation-and-the-window-offers-only-what-publish-delivers.md) §7: a deliverable a kept run reached and left not finished is finished by one `vespera run`, and the window lists no row for it. [ADR-484](0484-a-publish-may-name-a-deliverable-folder-and-sends-its-rendering-as-it-stands-judged-by-its-own-files.md) §1 to §6: what `--deliverable` takes, refuses and sends, and its line for a deliverable not finished, are the jar's, unchanged. [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §4 and [ADR-047](0047-the-pipeline-never-blocks.md): the jar asks nothing; the window asks once. [ADR-098](0098-getting-from-a-folder-to-a-curated-archive-is-four-invocations-and-the-operator-is-told-the-next-value-not-the-stage.md): the window shows no run id but in the path of a folder, as every row's output folder does.
- **Settles**: [#1024](https://github.com/algernon28/vespera/issues/1024), its *Records owed* this record; [#1028](https://github.com/algernon28/vespera/issues/1028), its duplicate.

## Context

**What the window lists.** *Earlier deliverables* holds one row for each generation run a kept `vespera run`'s copy in `logs` reached, read from the newest copy that reached it, where its tree still stands where that copy places it, holds a destination's list, and the copy says the generation step's work under the run is finished (ADR-439 §6, ADR-479 §6). Chosen, a row's Publish starts `publish --invocation <id>` (ADR-439 §7).

**What the command line reaches and the window does not.** `vespera publish --deliverable <folder or generation run>` sends the rendering of any folder whose marker names the run that drew it, whether or not a kept report names it, and whether or not its writing is finished, saying so in one line where the ledger records it not finished (ADR-484 §1, §5). The window offers none of these (ADR-484 §7): a folder whose `logs` are gone, or whose run no kept copy reached, is published from the command line alone.

**What the window can read.** It names types of `java.base` and of its own package and no class of the jar (ADR-285 §3): no connection to `vespera.db` is possible, so whether a generation step is recorded finished is known to it only from a copy's runs reading (ADR-479 §6). Of a tree it reads its marker and whether each destination's list is there (ADR-439 §6). The marker is two lines, `working-directory=` and `generation-run=`, and a third, `vespera=`, since ADR-431; `DeliverableRoot` reads one that cannot be read, or lacks either of the two, as no marker (ADR-276 §3), and `--deliverable` refuses a folder holding none (ADR-484 §3).

## Decision

### 1. The folders read, and what makes one a row

**`EarlierDeliverable` reads, beside the copies, each folder directly under `<working directory>/deliverable`, and the deliverable root in use where it names a folder other than that one; each is a row no kept report names where all three hold:**

- **its marker can be read and holds both lines**, read as `DeliverableRoot` reads it (ADR-276 §3): a marker absent, unreadable, not UTF-8, or lacking `working-directory=` or `generation-run=` makes no row, as it makes no deliverable folder for `--deliverable` (ADR-484 §3). The working directory it names is not compared with the one chosen, as ADR-484 §1 does not compare it;
- **no kept report names it**, as §2 has it;
- **it holds at least one destination's list**, as a row read from a copy must (ADR-439 §6): `<folder>/<destination>/<list>` for a destination of `ChildCommand.DESTINATIONS`, the row's `destinations` being those, in that order.

**The deliverable root in use is the Output folder field's text as the window holds it**, the value whose renderings ADR-345 §4's boxes are read from: blank, or naming `<working directory>/deliverable` as `ControlPanelState.namesTheSameFolder` compares, it adds no folder; otherwise the folder it names, absolute and normalised, is read as one tree, its marker at its top (ADR-276 §3). Its subfolders are not read: a named root holds one tree. **A folder reached both ways is one row, spelled as under `<working directory>/deliverable`**: the root in use and a folder directly under `<working directory>/deliverable` are the same folder where `ControlPanelState.namesTheSameFolder` says so, by their real paths where both exist, as ADR-276 §2 compares, so that a root named through a link, or on Windows with a trailing dot or in another case, adds no row of its own, and a folder under `<working directory>/deliverable` whose real path cannot be read is compared by its path alone, keeping none of the others from being compared; the row's folder is the one read under `<working directory>/deliverable`, absolute and normalised, the path §3 shows, §4 orders and §6 passes.

**A folder that cannot be listed, or a marker that cannot be read, is passed over**, the listing never throwing (ADR-439 §6).

`EarlierDeliverable` gains `public static List<EarlierDeliverable> of(Path workingDirectory, String deliverableRoot, ZoneId zone)` and `static Listing read(Path workingDirectory, String deliverableRoot, ZoneId zone)`; `of(workingDirectory, zone)` is `of(workingDirectory, "", zone)`. `Listing.keepsARun` is unchanged: whether a copy of a `vespera run`'s report that can be read is kept, so that rows of §1 alone leave it `false`.

### 2. A folder a kept report names

**A folder is named by a kept report where any kept `vespera run`'s copy that can be read names, in `arrivedAt`, the generation run its marker names**, whatever that copy's runs reading says and whether or not its tree stands where the copy places it. Such a folder is no row of §1:

- **where a row is read from a copy for that run**, it is that row, once, and Publish names its invocation, as ADR-439 §7 has it;
- **where the newest copy that reached the run says its writing is not finished**, it has no row at all, as ADR-479 §6 and §7 have it: one `vespera run` finishes it, and `vespera publish --deliverable` sends it as it stands;
- **where the copy's tree no longer stands where that copy places it**, it has no row either (Known limits).

### 3. The row

**A row no kept report names is `new EarlierDeliverable("", "", "", folder, destinations, false)`**: no invocation, no date, no corpus root, never the latest. An empty `invocation` is what tells it from a row read from a copy, whose invocation is never empty. Its words are

```
no kept report names it — output folder: <folder>; drawn: <destinations>
```

`<folder>` absolute and normalised, and for a folder reached both ways the spelling under `<working directory>/deliverable` (§1), `<destinations>` joined by `, `. A row read from a copy keeps its words.

### 4. Where it stands in the list

**After every row read from a copy, which stay newest first, the rows no kept report names stand in the order of their folders' paths**, absolute and normalised, as `Path` compares them. They carry no date to order them by (§3).

### 5. Whether its writing is finished

**The row says nothing of it: the window cannot read it.** No copy names the run (§2), and the ledger is the one place that records it, which the window does not open (ADR-285 §3). The confirmation says the deliverable is sent finished or not (§6), and where the ledger records it not finished, the child says so in ADR-484 §5's line, which the output panel shows as it shows every line of the child. ADR-479 §6's rule that the window offers only what publish delivers holds: `--deliverable` delivers it either way (ADR-484 §5).

### 6. Choosing one, the boxes, and Publish

**Chosen, a row no kept report names is published as ADR-439 §7 publishes any row, but for three things:**

- **The boxes** are its `destinations`, whether or not a copy of a `vespera run`'s report is kept: a chosen row's destinations are offered first, and only with no row chosen do ADR-439 §7's latest row, or ADR-345 §4's renderings where no run's copy is kept, decide.
- **The command** is `ChildCommand.publishDeliverable(java, jar, values, destinations, folder)`, whose arguments are `publish --deliverable <folder> --to <destinations>`, `<folder>` the row's folder made absolute and normalised, never a generation run's id, `--to` staying the last of the command's own arguments, before `--db-dir`, so that a publish to Confluence is still given the token typed (ADR-359 §3). It refuses a `folder` that is `null` with an `IllegalArgumentException`, `no deliverable folder was named`, and refuses its destinations and launch values as `publish` does. `command-line-publish` shows it (ADR-344 §4). `ChildCommand.ARGUMENTS`' row `publish deliverable` has the control `earlier-deliverables` and the reason *The row chosen in Earlier deliverables that no kept report names, by its folder, absolute (ADR-486).*; the row `publish invocation` reads *The row chosen in Earlier deliverables that a kept report names (ADR-439 §7).*
- **The confirmation** is asked wherever Confluence or the website is ticked, such a row never being the latest, before the API token is asked for and before anything starts: `Dialogs.confirm` with ADR-439 §7's title `Publish an earlier deliverable`, its answers `Publish` and `Cancel`, and the sentence

```
The deliverable in <folder>, which no kept report names, is sent as it was drawn, its writing finished or not, and replaces what is published to <where>; what it does not hold is taken off there.
```

`<where>` as ADR-439 §7 has it. Cancel starts nothing and asks nothing more; `retrieval` alone asks nothing.

**The jar then decides as ADR-484 has it**: a folder whose rendering is not drawn to its end, whose page list is of another format, or whose body is not at its digest is refused in ADR-484's lines, which the window shows as it shows any child's.

### 7. When the list is read

**As ADR-439 §6 has it, as the window opens, as another working directory is chosen and as the window's child ends; and as the Output folder field's text changes**, the reading being of the working directory chosen and of that text together, and a reading begun before a later one dropped, as now.

### 8. The modules, and run ids

**No run id moves.** The change is the control panel's, outside the modules; no class of the jar, no profile key, no field of the report and no option of the jar changes.

## Alternatives refused

- **Marking a row unfinished from the ledger**, as ADR-484 §5's line does. The window opens no database and cannot (ADR-285 §3); reading `vespera.db` through the child would start a command for a list. The issue asked for the mark; §5 says what is shown in its place.
- **Listing a run a kept copy says is not finished, by its folder, marked unfinished.** The window could read that much from the copy, but ADR-479 §6 and §7 chose that it is not offered, and that one `vespera run` finishes it; a publish of it would be replaced as the next run writes what is missing. The command line still sends it.
- **Listing a folder whose marker cannot be read, refused.** The window would offer what the jar refuses (ADR-484 §3), and ADR-479 §6 chose the window offers only what publish delivers; its remedy is no act of the window's.
- **Telling a folder named by a report by its path rather than its run.** A folder of a run a copy says is not finished would then be listed by its folder, which is the refused alternative above by another road.
- **Dating such a row by its marker's modification time, and ordering by it.** A folder moved or copied carries the copy's time, the marker is rewritten at each drawing, and the date would be a reading of the window's no record names; the path names the folder the operator reads on disk.
- **Passing the generation run's id rather than the folder.** An id is looked for in two places (ADR-484 §1); the path is the one the row shows, and names that folder alone.
- **A component of `EarlierDeliverable` saying a row is read from a copy.** The empty invocation says it, and every row read from a copy has one.
- **Reading the subfolders of a named deliverable root.** A named root holds one tree, at its top (ADR-276 §3).

## Consequences

- **A deliverable folder no kept report names, its marker readable, is published from the window**, its writing finished or not, after one confirmation.
- **A deliverable a kept run left not finished is still not offered**, and is published from the command line alone.
- **`README.md`**'s Earlier deliverables paragraph and its `--deliverable` paragraph say so; **`CONTEXT.md`**'s Publish and Control panel entries say what Publish offers.
- ADR-439, ADR-479, ADR-484 and ADR-345 carry a note at their heads pointing here.

## Known limits

- **Whether such a deliverable's writing is finished is not shown before it is sent** (§5); the child's line says it, after the confirmation.
- **A run a kept copy reached, its tree gone from where that copy places it, has no row, though a folder of that run stands under `deliverable`** (§2). The command line publishes it by `--deliverable`.
- **A folder another working directory drew, moved under this one's `deliverable`, is listed**, its marker's working directory not compared (§1), and published with this working directory's Confluence values and to its website, as ADR-484's Known limits have it.
- **The list is read as the Output folder field changes**, so a folder named there while it is typed is read for each text; each reading is a whole one, of the copies in `logs`, the markers and the lists (§7), and a later one drops an earlier.
- **A folder holding a list whose drawing did not finish is listed**, as a row read from a copy is, and the jar refuses it in ADR-333 §11's line.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.EarlierDeliverablesListTheFoldersNoReportNamesTest.aMarkedFolderNoReportNamesIsListedAfterTheReportsRowsInTheOrderOfItsPath` | §1, §3, §4: two marked folders no kept report names, listed after the row a copy gives, in the order of their paths, each with no invocation, no date and not the latest |
| `…aFolderAReportNamesIsListedOnceByItsReportAndOneWhoseReportSaysItIsNotFinishedNotAtAll` | §2: a marked folder whose run a finished copy reached is that copy's row alone; one whose run the newest copy reaching it says is not finished has no row |
| `…aFolderWithNoMarkerOrAMarkerLackingALineOrNoListIsNotListed` | §1: no marker, a marker lacking `generation-run=`, one lacking `working-directory=`, a marker that is a folder, and a marked folder holding no list, none listed |
| `…theDeliverableRootInUseIsListedWhereNoReportNamesItsRun` | §1: a named root whose marker names a run no copy reached is listed, its subfolders not read, and a root naming `<working directory>/deliverable` adds no row |
| `…aFolderReachedBothWaysThroughALinkIsOneRowSpelledAsUnderTheDeliverableFolder` | §1: the Output folder naming `<working directory>/deliverable/<run>` through a symbolic link to `deliverable`, one row, spelled as under `<working directory>/deliverable`; skipped where no link can be made |
| `…aFolderReachedBothWaysWithATrailingDotIsOneRowOnWindows` | §1, on Windows alone: the Output folder naming that folder with a trailing dot, one row, spelled as under `<working directory>/deliverable` |
| `…aFolderReachedBothWaysInAnotherCaseIsOneRowOnWindows` | §1, on Windows alone: the Output folder naming that folder in capitals, one row, spelled as under `<working directory>/deliverable` |
| `…aFolderWhoseRealPathCannotBeReadKeepsAFolderReachedBothWaysOneRow` | §1, on Linux alone: a folder under `<working directory>/deliverable`, sorted first, whose real path is longer than the system reads, does not keep the Output folder, naming another folder there through a link, from being one row |
| `…aWorkingDirectoryKeepingNoRunsReportListsItsMarkedFolders` | §1: with no copy of a run's report kept, the marked folder is listed, and the listing says no run's copy is kept |
| `…aFolderRowsWordsSayNoKeptReportNamesIt` | §3: the row's words |
| `ui.PublishOfADeliverableFolderNamesItsFolderTest.theChildIsGivenTheFolderAbsoluteBeforeItsDestinations` | §6: `publish --deliverable <folder absolute> --to <destinations>` before `--db-dir`, the token carried where Confluence is ticked |
| `…noFolderIsRefusedBeforeACommandLineIsBuilt` | §6: a `null` folder refused in its words |
| `…theArgumentsTableSaysEarlierDeliverablesSetsDeliverable` | §6: `publish deliverable`'s control is `earlier-deliverables` |
| `ui.ChildCommandTest.onlyRunLabelAndPublishCanBeBuilt`, its words widened | §6: no public constructor, and `label`, `publish`, `publishDeliverable` and `run` the only factories |
| `ui.PublishDeliversAFolderNoReportNamesTest.aFolderChosenNamesItsFolderAndAsksBeforeTheChildStarts` | §2, §3, §6: the report's rows listed once each and the folder row after them; chosen, its boxes, the command line naming the folder, the confirmation's sentence, Cancel starting nothing and Publish starting the child |
| `…aFolderChosenWhereNoRunsReportIsKeptOffersItsOwnBoxes` | §6: with no copy kept, the folder row chosen offers its own destinations, not the renderings at the root in use |
| `…theOutputFolderFieldsTextIsTheDeliverableRootTheListReads` | §1, §7: with no folder under `<working directory>/deliverable` and the Output folder field blank, no row; the path of a marked folder elsewhere, whose run no copy reached, typed into `vespera.deliverable-root`, its row alone; the field blank again, no row |
| `engine.pipeline.TheWindowAndTheJarReadADeliverablesMarkerAlikeTest.aFolderIsListedExactlyWhereTheJarReadsItsMarker` | §1, ADR-285 §3: for each of seven markers, the window lists the folder exactly where `DeliverableRoot.generationRunOf` reads a run from it |
| `ui.EarlierDeliverablesAreListedFromTheRunsReportsTest.aFolderKeepingNoRunsReportListsNothing`, renamed in its words | §1: no logs, or a label's copy alone, list nothing where no folder carries a marker |

## What the implementation owes

- **`EarlierDeliverable`**: `of(Path, String, ZoneId)` and `read(Path, String, ZoneId)` (§1), `of(Path, ZoneId)` as `of(path, "", zone)`; the folders of §1 read after the copies, the root in use added only where `namesTheSameFolder` holds it the same as no folder already read under `<working directory>/deliverable`, nor `deliverable` itself, the marker read as `DeliverableRoot.markerOf` reads it, §2's set being the generation runs every kept `vespera run` copy that can be read names in `arrivedAt`; rows of §3 appended in §4's order, also where no copy is kept; `words()` for an empty invocation as §3; the class javadoc.
- **`ChildCommand`**: `public static ChildCommand publishDeliverable(Path java, Path jar, LaunchValues values, List<String> destinations, Path folder)` as §6; `ARGUMENTS`' two rows as §6.
- **`ControlPanelState.Plan`**: the chosen row's folder beside its invocation, `null` where none; `commandOf` building `publishDeliverable` where it is given.
- **`Cockpit`**, within the Earlier deliverables list and its Publish alone: `plan()` passing the folder of a chosen row whose invocation is empty; `offeredDestinations()` giving a chosen row's destinations before asking `keepsARun`; `begin` asking §6's sentence for such a row; `readEarlierDeliverables` reading with the Output folder field's text, and read again where the working directory or that text differs from the last reading's (§7).
- Nothing else: no class of the jar, `DeliverableRoot` among them, changes.
