# ADR-473 — A load disables the Profile window's form until its snapshot is drawn, a form kept staying enabled

- **Date**: 2026-12-09
- **Status**: accepted on 2026-12-09.
- **Release**: patch
- **Decided**: on the evidence, no operator being available, on [#997](https://github.com/algernon28/vespera/issues/997), which asked what happens to an edit of the Profile window's form made between an act that asks for the working directory's files again and the drawing of that act's snapshot, and, in its comment, how the claims that a form is kept are made able to fail: that every asking of the files again that draws the form anew disables the form, its rows, Save and Reset, from the act until a snapshot of that act is drawn (§1); that a form kept by Cancel or a refused Save is neither disabled nor drawn, and an edit typed in it while the load waits is kept (§2); that a form waiting holds no edit unsaved (§3); that ADR-469 §8's form disables its Save and Reset too (§4); and that a claim of a form kept reads it once Seed folder's row, drawn by the same snapshot, shows what the test wrote into `profile.yaml` before the act (§5). The operator may reopen it on #997.
- **Amends**: [ADR-389](0389-the-profile-is-edited-in-a-window-of-its-own-opened-from-the-first-section-of-the-sidebar.md) §4, *"An edit is unsaved where a Save of the form would write a key"*: none is while the form waits for the files a load asked for (§3). [ADR-469](0469-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md) §8, *"the Profile window's form, `profile-form`, disabled and holding no row"*: its Save and Reset are disabled with it (§4). Each carries a note at its head.
- **Keeps**: ADR-389 §4's three answers and what each does, *"Cancel … keeps the form as it is, the edit in it, and changes nothing of it"* and *"A Save of the form that writes leaves no edit unsaved, so the load it runs asks nothing"* among them. ADR-469 §7, §8's other panes and its last sentence, *"Cancel, which keeps the form as it is, the edit in it, enabled"*, and §10: the files read by the reader's next look and drawn from its snapshot. [ADR-295](0295-the-control-panel-writes-profile-values-label-answers-and-code-set-names-holding-the-working-directory-lock-one-operator-action-at-a-time.md) §1: every write stays where it is made. [ADR-383](0383-a-parents-title-naming-no-page-or-several-stops-a-control-panel-publish-with-its-own-code-and-a-warning-asks-for-another.md) §3: the parent's title saved asks for the files again, as any load.
- **Settles**: [#997](https://github.com/algernon28/vespera/issues/997).

## Context

**What a load is now.** Since ADR-469 §10 a Save of the form, of Seed folder, of the code sets, topics, outputs, Inclusions or a value wanted, a folder not relevant added or removed, a repair of `profile.yaml`, the parent's title saved (ADR-383 §3), and a field naming the same working directory another way each ask for the files again through `Cockpit.loadFiles`: the act is numbered and a look asked at once, and the form is drawn anew when the snapshot of that act is drawn, a look later. Before, the files were read and drawn inside the act.

**What the form does meanwhile.** `loadFiles` asks ADR-389 §4's question first where the Profile window is open with an edit unsaved. Cancel and a refused Save set `profileKept`, and the snapshot's `drawTheFiles` then leaves the form as it is. Otherwise the form stays as it stood, enabled, and `drawTheFiles` draws every row anew from the snapshot, `ProfileForm.draw` building new rows: an edit typed between the act and the drawing is lost, saying nothing. The window is a look long, milliseconds on a quiet disk and seconds on a loaded one; #994's debugger lost an edit with the reader slowed a second before each look.

**What a Save leaves in the rows.** `ProfileForm.saveNow` writes and asks for the files, the rows still holding the values just written over the file as it was last loaded; its flag `saving` keeps the load it runs from asking about them. Once that load is asked, `unsaved()` is true again until the snapshot draws the form: closing the Profile window, closing the cockpit or a load asked by another pane in that look asks about an edit already written, and a Save pressed again is refused, *"profile.yaml has changed this value since the page was drawn"*.

**The claims of a form kept.** `TheProfileWindowTest` reads the form a Cancel or a refused Save kept (its `formAfterRefusedSave` and the three `form`s of a working directory named another way) right after the act, before that act's snapshot is drawn. `loadFiles` sets `profileKept` and asks for a look, so each claim would hold where `drawTheFiles` ignored `profileKept`. The form's value does not change, so waiting for a value cannot tell the snapshot drawn.

Nothing here was measured.

## Decision

### 1. A load that draws the form anew disables it until its snapshot is drawn

**Where `loadFiles` asks for the files and the form is not kept** (no edit unsaved, a Save that writes, Discard), **the Profile window's form is disabled as the look is asked**: its rows, `profile-form`, and its Save and Reset, `profile-save` and `profile-reset`. It holds its rows as they stand, the values just saved among them. **A snapshot of that act, drawn, draws the form anew and enables it**, as ADR-469 §8's panes are enabled at each snapshot drawn; a snapshot of an earlier act is not drawn (ADR-469 §7). So no edit can be typed between the act and the drawing, and none is lost.

The form is disabled whether or not the Profile window is open: the window opened in the wait shows it disabled.

### 2. A form kept stays enabled and is not drawn

**Where Cancel, the question closed with no answer, or a refused Save keeps the form** (ADR-389 §4), **it is not disabled**, and the snapshot of that act draws every part but the form (`profileKept`, as now). An edit typed in it while the load waits is kept with the rest. This is ADR-469 §8's last sentence, *"keeps the form as it is, the edit in it, enabled"*, through the wait.

### 3. A form waiting holds no edit unsaved

**While the form is disabled, `ProfileForm.unsaved()` is false.** A form disabled by §1 holds no edit the operator has not saved: it was reset by Discard, holds what a Save wrote, or held no edit. So closing the Profile window or the cockpit in the wait closes asking nothing, and a load asked by another pane in the wait asks nothing and leaves the form disabled until the latest act's snapshot draws it. ADR-389 §4's *"A Save of the form that writes leaves no edit unsaved"* holds through the wait, not only for the load the Save runs. A form ADR-469 §8 disabled holds no row, and so no edit, already.

### 4. ADR-469 §8's form disables its Save and Reset too

`ProfileForm.disable` is the one switch of §1 and of ADR-469 §8: it disables the rows, Save and Reset, and enables the three. Under §8 the form holds no row, so its Save wrote nothing; it is disabled now with the rest.

### 5. What a claim of a form kept waits for

**A test that claims a form kept reads it once another part of the same snapshot is drawn**: before the act, it writes a folder into `profile.yaml` as Seed folder's value, as another program does, and reads the form once Seed folder's row in the control panel's window shows that folder. `drawTheFiles` draws that row and decides the form in one call, so the form read after it is the snapshot's decision: where `profileKept` were ignored, the form would show the file's values and the claim would fail. Where an act is made several times, each writes a folder of its own, and the test waits for the last. The window gains no marker for tests.

### 6. The modules, and run ids

**In `io.algernon.vespera.ui`** alone. No module of the jar changes: **no run id moves**, and no pass is owed.

## Alternatives refused

- **The form drawn anew and the edit lost**, as now. An edit typed is dropped saying nothing, against ADR-389 §4's question, whose purpose is that no edit of the profile is lost by loading the files again.
- **The snapshot's form held back wherever the form holds an edit as it is drawn.** After a Save that writes, the rows hold the values written over the file as last loaded and read as an edit, so the form would not be drawn again until a load answered with Discard; and a load asked by another pane writes `profile.yaml` beneath the form, so the edit would be kept over a file it was not loaded from, its Save then refused or written over what that pane saved. Making it right moves the form's loaded values at every save: more parts than §1.
- **The form disabled at every load, a form kept among them.** ADR-469 §8 keeps the form Cancel keeps enabled, and no edit of a form kept is at risk: the snapshot does not draw it.
- **The form cleared as ADR-469 §8 clears it.** The rows the operator just saved would vanish for the length of a look; there is no other working directory's file to hide.
- **The rows alone disabled, Save and Reset left enabled.** A Save pressed again in the wait is refused as a file changed since the form was drawn, and a Reset puts back the values before the Save.
- **A marker of the snapshot drawn in the window, such as the look's number on a node, for the claims of a form kept.** A part of the window no operator reads, kept for tests, where Seed folder's row is drawn by the same call already.

## Consequences

- **No edit of the Profile window's form is lost to a load's snapshot**: the form takes none while a load that will draw it waits, and keeps the one Cancel or a refused Save kept.
- **After every Save of the form, and every load the form is not kept through, the form is disabled for one look**, milliseconds on a quiet disk and the length of a slow look on another, and then drawn, enabled.
- **Closing the Profile window or the cockpit just after a Save asks nothing**, where it asked about the edit just written.
- **Each claim of a form kept can fail**: it reads the form after the snapshot that decides it.

## Known limits

- **The window's other panes a load draws are not disabled**: Seed folder's row, the code sets, topics, outputs, the values wanted, and the Folders section's tree and folders not relevant. An edit typed in one of them between a load and its snapshot is drawn over, as the form's was.
- **Nothing says why the form is disabled** while a slow look waits.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheProfileFormWaitsForTheFilesALoadAskedForTest.aSaveOfTheFormDisablesItUntilItsSnapshotIsDrawnAndClosingItMeanwhileAsksNothing` | §1, §3: an edit saved by the form's Save as a look is held: the form holds the value saved, its rows, Save and Reset disabled, and the Profile window closed meanwhile closes asking nothing; released, the form opened again is drawn anew, the value saved in it, enabled |
| `ui.TheProfileFormWaitsForTheFilesALoadAskedForTest.closingTheCockpitWhileTheFilesASaveAskedForWaitAsksNothing` | §3: an edit saved by the form's Save as a look is held: the form holds the value saved, disabled, and the control panel's window closed meanwhile asks nothing; released, it and the Profile window close |
| `ui.TheProfileFormWaitsForTheFilesALoadAskedForTest.aLoadAskedWithNoEditDisablesTheFormUntilItsSnapshotDrawsWhatTheFileNowStates` | §1: no edit, the folder's title written into `profile.yaml` and Seed folder's Save pressed as a look is held: the form shows the title as it was, disabled; released, it shows the title written, enabled |
| `ui.TheProfileFormWaitsForTheFilesALoadAskedForTest.theProfileWindowOpenedForTheFirstTimeWhileALoadWaitsShowsTheFormDisabled` | §1's last sentence: no edit, the Profile window never opened, the folder's title written into `profile.yaml` and Seed folder's Save pressed as a look is held: the window opened meanwhile shows the form as last drawn, its rows, Save and Reset disabled; released, it shows the title written, enabled, nothing asked |
| `ui.TheProfileFormWaitsForTheFilesALoadAskedForTest.theProfileWindowOpenedAgainWhileALoadWaitsShowsTheFormDisabled` | §1's last sentence: no edit, the Profile window opened and closed, the folder's title written into `profile.yaml` and Seed folder's Save pressed as a look is held: the window opened again meanwhile shows the form as last drawn, its rows, Save and Reset disabled; released, it shows the title written, enabled, nothing asked |
| `ui.TheProfileFormWaitsForTheFilesALoadAskedForTest.aFormKeptByCancelStaysEnabledAndAnEditTypedWhileTheLoadWaitsIsKept` | §2, §5: an edit, a seed folder written into `profile.yaml`, and Seed folder's Save answered Cancel as a look is held: asked once, the form enabled and holding the edit; a second edit typed; released, once Seed folder's row shows the folder written, the form holds the second edit, enabled |

Each shows the window through `ReaderForTests`, which holds the look, as ADR-469's tests do.

### Tests that change

| Method | What happens |
| --- | --- |
| `ui.TheProfileWindowTest.loadingTheFilesAgainWithAnEditUnsavedAsksSaveDiscardOrCancelFirst` | before the refused Save it writes a second seed folder into `profile.yaml`, and reads the form once Seed folder's row shows it (§5); its claims stand |
| `ui.TheProfileWindowTest.namingTheSameWorkingDirectoryAnotherWayAsksSaveDiscardOrCancelAsAnyLoad` | before each spelling it writes a seed folder of its own, and reads the form once Seed folder's row shows the last (§5); its claims stand. Cancel writing nothing is read for each spelling: the file read right after each act is the file as the test wrote it just before that act, so a write by the first spelling is not hidden by the second's seed folder written over it |
| `ui.TheProfileWindowTest.emptyingTheFieldWhereItStandsForTheSameFolderAsksSaveDiscardOrCancelAsAnyLoad` | as the one above, for its one act |
| `ui.TheProfileWindowTest.onWindowsTheWorkingDirectoryNamedInOtherCaseAsksSaveDiscardOrCancelAsAnyLoad` | as the one above, for its one act |
| `ui.TheWindowReadsOffTheToolkitsThreadTest.aChoiceClearsAndDisablesTheWorkingDirectorysPanesUntilItsSnapshotIsDrawn` | §4: what it reads of the Profile window holds whether `profile-save` and `profile-reset` are disabled; while the look is held they are disabled with `profile-form`, and enabled once the second working directory is drawn; its other claims stand |
| `ui.TheWindowReadsOffTheToolkitsThreadTest.aChoiceBackToTheFolderLastReadIsDrawnAgainOnceItsSnapshotComes` | §4: as the one above, while the look is held and once the first working directory is drawn again |

## What the implementation owes

- `Cockpit.loadFiles`: where the form is not kept (`profileKept` false once the question is settled), `profile.disable(true)` before the look is asked; a Save answered that writes returns as now, the load its Save ran having disabled it. No new enabling: `refresh`'s `disableTheWorkingDirectorysPanes(false)` enables it at the snapshot of the act.
- `ProfileForm.disable(boolean)`: disables or enables `profile-form`, `profile-save` and `profile-reset`, the two buttons kept as fields.
- `ProfileForm.unsaved()`: false while the form is disabled.
- Each javadoc cites this record where it implements it.
- The tests above passing.

## What this does not decide

- **Whether the other panes a load draws wait for its snapshot as the form does** (Known limits).
- **A word in the window while the form waits.**
