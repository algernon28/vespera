# ADR-457 — The ending panel opens the logs folder in place of copying its texts

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: minor
- **Decided**: by the operator, on [#962](https://github.com/algernon28/vespera/issues/962): that the ending panel's *Copy details* goes, and that a button in its place opens the folder the invocation's logs are in, `<working directory>/logs`, which holds each invocation's output file `output-<id>.log` and `vespera.log`, in the system's file manager, through the window's one hand-off to the system (§1, §3). This record's own, under the operator's delegation: the button's id, words and caption, and its place in the row (§1); that it is shown only where the working directory chosen has a `logs` folder, and when that is read (§2); what a press hands over, and what a failed open says (§3); that the folder alone is opened, no file selected in it (§4); and the tests.
- **Amends**: [ADR-417](0417-an-ending-panel-beneath-the-output-says-how-the-last-invocation-of-the-working-directory-ended-and-why.md) §4, *"**`ending-copy`, Copy details**, is shown whenever the panel is. It puts on the system's clipboard the panel's texts shown, `ending-when` to `ending-facts` in that order, a line each, a text not shown left out, and nothing else"*: `ending-copy` is not drawn, nothing of the panel puts anything on the clipboard, and `ending-open-logs` stands in its place (§1 to §4); its §1 table's buttons, *"`ending-open-profile`, `ending-open-report`, `ending-copy`"*, and §7's *"and copies its texts"*, accordingly. It carries a note at its head.
- **Amends**: [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §8, *"Open profile and Copy details stay, Copy details copying the three parts beneath the others, top to bottom, a line each"*: Open profile stays, and Copy details goes with what it copied (§1). It carries a note at its head.
- **Amends**: [ADR-436](0436-the-jar-and-the-control-panel-use-no-working-directory-nothing-names-and-browse-chooses-one.md) §4, its table's row *"`ending-copy` | *Copy details*, as ADR-417 §4 has it: the kind and the line, a line each"*: while no working directory is chosen the panel shows no `ending-copy` and no `ending-open-logs`, there being no working directory to hold a `logs` folder (§2). It carries a note at its head.
- **Keeps**: ADR-417 §2, §3, §5 and §6: which ending the panel shows and when, what it says, its colours, and every text of it a `SelectableText` (ADR-364 §8), by which any of its texts is still selected and copied; §4's `ending-open-profile`, and ADR-432 §8's Open report not drawn. ADR-436 §4's `ending-choose-folder` and every other row of its table. [ADR-454](0454-the-output-and-the-ending-panel-are-two-tabs-of-one-pane.md): the panel in the *Last invocation* tab, and which tab is selected. [ADR-344](0344-the-control-panels-window-is-one-cockpit-run-and-stop-the-steps-as-bars-beside-the-output-the-progress-pages-three-charts-the-profile-and-the-folders-to-include-starting-from-the-real-configuration.md) §6: what the window opens outside itself it hands over through `Dialogs.handToTheSystem`, which `ControlPanelWindow` answers with JavaFX's `HostServices.showDocument`, no other class naming `HostServices`, and a window a test draws hands nothing to the system. [ADR-430](0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md) §8: what a control is for it says in a caption on mouse over.

## Context

**What *Copy details* does.** ADR-417 §4 gave the ending panel a button, `ending-copy`, shown whenever the panel is, that puts the panel's texts on the system's clipboard a line each; ADR-432 §8 added the gates, the next value and the files to what it copies, and ADR-436 §4 kept it beside *Choose a folder…* while no working directory is chosen. Every one of those texts is already a `SelectableText` (ADR-417 §5), so each is selected and copied with the mouse and Ctrl+C.

**What the operator does next.** After reading how an invocation ended, the operator turns to its logs: the jar writes the whole output of each invocation that writes its report to `logs/output-<id>.log` and its own log to `logs/vespera.log`, both in the working directory's `logs` folder (ADR-270 §1, ADR-364 §2). The panel names neither file's folder, and the operator finds it by hand.

**What the window already opens outside itself.** A document that is no report of the window, the deliverable's index the ending panel links among them, is handed to the system through `Dialogs.handToTheSystem`, which `ControlPanelWindow` answers with `HostServices.showDocument` (ADR-344 §6). `HostServices` hands a `file:` address to the system's own opener, which opens a folder in its file manager; it says nothing of an opener that does not start, and throws only where the hand-off itself cannot be made.

## Decision

### 1. The button

| Part | Id | What it is |
| --- | --- | --- |
| The button | `ending-open-logs` | *Open the logs folder*; its caption, *Opens this working directory's logs folder, which holds each invocation's output file and vespera.log, in your system's file manager.* |

**It stands where `ending-copy` stood**, last in the panel's row of buttons beneath its texts, after `ending-open-profile` and `ending-choose-folder`, in the stylesheet's one style for buttons (ADR-417 §5). Its caption is installed on it as every caption of the window is, wrapping at the window's width for one (ADR-430 §8).

**`ending-copy` goes**, and with it every copy the panel made to the clipboard: no part of the ending panel writes to the clipboard. A text of the panel is copied by selecting it, as any text of the window is (ADR-364 §8).

### 2. When it is shown

- **It is shown, and laid out, only where the working directory chosen holds a folder named `logs`**: `<working directory>/logs` is there and is a directory. A working directory with no `logs`, or with a file of that name, shows no `ending-open-logs`, and the rest of the panel is as ADR-417 §2 to §4 have it.
- **Whether it is there is read each time the panel shows an ending anew**, as ADR-417 §2 has the panel read the ending again: as the window opens, as another working directory is chosen, as the window's own child ends and as another process's hold ends. It is not read between those: a press finds out whether the folder is still there (§3).
- **While no working directory is chosen it is not shown** (ADR-436 §4): there is no working directory to hold a `logs` folder.
- **The ending shown is the working directory chosen's** (ADR-417 §2), so the folder the button opens is that working directory's, whichever invocation's ending the panel shows.

### 3. Pressed

- **It hands `<working directory>/logs` to the system** through `Dialogs.handToTheSystem`, as the folder's `Path.toUri()`, which the window carries out with `HostServices.showDocument` (ADR-344 §6): the system's file manager opens the folder. The press reads no file of the folder, lists nothing of it and copies nothing, and the panel, its texts and its buttons stay as they are; `outcome` is not changed by a press that hands the folder over.
- **An open that fails**, found in the only two ways the window can find one, is said on the cockpit's usual line, `outcome`, and nothing else changes:
  - where `<working directory>/logs` is no longer a directory at the press, nothing is handed over, and `outcome` says `the logs folder could not be opened: <the folder's path> is not there`;
  - where the hand-off throws, `outcome` says `the logs folder could not be opened: <the exception's message, or its class's simple name where it has none>`.

### 4. The folder alone

**The button opens the folder, and selects no file in it.** Selecting the invocation's own output file would take a command of each system's own, `explorer /select,` on Windows, `open -R` on macOS, a D-Bus call to the file manager on Linux, started by the window as a process of its own and outside `Dialogs.handToTheSystem`, the window's one hand-off (ADR-344 §6). The folder holds the output file of each invocation by its id and `vespera.log`, so the operator finds the file the panel's ending names among a few.

### 5. The modules, and run ids

**In `io.algernon.vespera.ui`**: `EndingPanel` and `Cockpit`. No module of the jar changes, so **no run id moves**.

## Alternatives refused

- **Keeping *Copy details* beside the new button.** Every text it copied is selectable, and the operator found it of little use.
- **Opening `vespera.log`, or the invocation's output file, in place of the folder.** Two files hold what the operator reads next, and an invocation refused before it took the lock writes no output file of its own; the folder holds both, whichever the ending is.
- **Selecting the invocation's output file in the file manager** (§4). A command per system, started as a process the window owns, for a file the operator finds by its id.
- **`java.awt.Desktop.open`.** It would bring AWT's toolkit into a JavaFX window, throws where the system has no desktop it knows, a headless test JVM among them, and is a second hand-off beside ADR-344 §6's.
- **Showing the button wherever a working directory is chosen, and saying at the press that `logs` is not there.** A button that can only fail where the folder has never been made says nothing the panel needs to say; a press still finds a folder removed since the panel read it (§3).
- **Reading whether `logs` is there at each tick of the window's clock.** The panel is read again as ADR-417 §2 has it, and the folder appears with the first invocation that writes to it, whose ending makes the panel read again.

## Consequences

- **The logs of the ending shown are one press away**, in the system's file manager, the output file of each invocation and `vespera.log` together.
- **Copying the panel's texts in one go is gone**: each text is selected and copied on its own.
- **`HostServices` says nothing of a file manager that does not start**, so an open the system cannot carry out leaves `outcome` as it was; on a Linux machine with no opener `HostServices` knows, the press opens nothing.
- **A `logs` folder removed while the panel shows** leaves the button shown until the panel reads again; a press then says the folder is not there.
- **The README's *What the window shows*** says *Open the logs folder* stands in the panel wherever the working directory has a `logs` folder, in place of *Copy details*; **`CONTEXT.md`'s Ending panel entry** says the panel opens that folder.
- ADR-417, ADR-432 and ADR-436 carry a note at their heads pointing here.

## What this does not decide

- **Opening the folder from anywhere but the ending panel**, the sidebar's Folders section among them.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheEndingPanelTest.openTheLogsFolderIsOfferedOnlyWhereTheWorkingDirectoryHasOneAndHandsThatFolderToTheSystem` | §1 to §3: as the window opens on a working directory with a `logs` folder, `ending-open-logs` is offered, *Open the logs folder*, with its caption, and `ending-copy` is drawn nowhere in the window; a press hands that folder's address alone to the system and leaves `outcome` as it was; a working directory with no `logs`, and one with a file named `logs`, offer none; the first chosen again offers it; its `logs` removed, a press hands nothing and says the folder is not there; the hand-off throwing, a press says its message, or its class's simple name where it has none |
| `ui.TheEndingPanelTest.theLastEndingOfTheWorkingDirectoryChosenIsShownDatedAndNothingWhereItHasNone` | amended: no Copy details is pressed or claimed; the endings shown, of working directories with no `logs` folder, offer no Open the logs folder (§2) |
| `ui.TheEndingPanelTest.onceItEndedThePanelShowsTheReportsGatesNextValueAndFilesAndAChildStartingTakesThemAway` (renamed `ui.TheEndingPanelTest.onceItEndedThePanelShowsTheReportsGatesNextValueAndFilesAndTheyStayWhileAChildRuns` by ADR-460, #961) | amended: no Copy details is pressed, and nothing is claimed of the clipboard (§1) |
| `ui.TheEndingPanelTest.aFailedChildIsShownWithItsLineItsFaultTheStepItStoppedAtItsExitCodeAndItsTime`, `ui.TheEndingPanelTest.aChildRefusedBeforeTheLockIsShownWithItsLastLineOfOutput`, `ui.TheEndingPanelTest.aDefectOfTheControlPanelSaysItIsABugOfTheControlPanelNotOfYourSettings`, `ui.TheEndingPanelTest.theOperatorsStopIsShownAsStoppedByYouAtItsStepAndNothingShowsWhileTheChildRuns` (renamed `ui.TheEndingPanelTest.theOperatorsStopIsShownAsStoppedByYouAtItsStepAndThePreviousEndingShowsWhileTheChildRuns` by ADR-460, #961), `ui.TheEndingPanelTest.anEndedChildIsShownWithItsClosingLineWhenItEndedAndHowLongItTook`, `ui.TheEndingPanelTest.anEarlierInvocationWhoseReportNeverEndedIsShownAsEndedWithoutItsLastWrite` | amended: where each held Copy details offered, it holds no Open the logs folder offered, its working directory holding no `logs` folder (§2) |
| `ui.NoWorkingDirectoryIsChosenTest.withNothingNamedOrListedTheListPointsToBrowseAndTheEndingPanelSaysNoneIsChosen` | amended: while no working directory is chosen the panel offers *Choose a folder…* and no Open the logs folder, and no Copy details (§2) |

## What the implementation owes

- `EndingPanel`: `ending-copy`, its clipboard copy and the `Clipboard` imports gone; `ending-open-logs` with its words and caption, made with `Captions.on`, last in the row (§1); a constructor `EndingPanel(Runnable openProfile, Consumer<URI> handToTheSystem, Runnable chooseAFolder, Consumer<String> say)`, and `shows(Said said, Path workingDirectory)` offering the button where `workingDirectory.resolve("logs")` is a directory (§2) and pressing it as §3 has it; `showsThatNoneIsChosen()` offering it nowhere. Its javadoc cites this record.
- `Cockpit`: the panel built with `this::say`, and `shows` given the working directory chosen.
- The tests above passing.
