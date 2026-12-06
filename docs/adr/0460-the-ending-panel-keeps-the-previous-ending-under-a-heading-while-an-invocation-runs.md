# ADR-460 — The ending panel keeps the previous ending under a heading while an invocation runs

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: minor
- **Decided**: by the operator on 2026-12-06, on [#961](https://github.com/algernon28/vespera/issues/961): that the ending's tab stays while an invocation runs, showing the ending of the invocation before it under a heading that says so, so that it cannot be taken for the running one's (§1, §4); that it does not take the selection as an invocation starts, the output's tab being selected (§5); and that as the invocation ends the tab shows its ending and is selected, as before (§5). Turned down by the operator: the panel moved into the sidebar, and the tab kept but greyed out (Alternatives refused). This record's own: that the panel keeps what it drew before the start and reads nothing again (§1); that a hold of another process is met the same way (§2); what stands where nothing was shown before the start (§3); the heading's words, place and colour, and the tab's title (§4); that the buttons and the link of the ending kept work as before, and that nothing of the header changes (§6); what choosing another working directory does (§7); and the tests.
- **Amends**: [ADR-417](0417-an-ending-panel-beneath-the-output-says-how-the-last-invocation-of-the-working-directory-ended-and-why.md) §2, *"Nothing shows while an invocation runs. The panel is not shown from the moment the window starts a child … nor while the window's child runs, nor while another process's holder line is held on the working directory chosen. So it is cleared as the next invocation starts"*: from that moment, and while either runs, the panel keeps the ending it showed, under a heading, and is cleared only where it showed none (§1 to §3). [ADR-454](0454-the-output-and-the-ending-panel-are-two-tabs-of-one-pane.md) §2, *"Where the panel goes, as an invocation starts … the ending's tab is taken away and the output's is selected"*, and its Keeps line's *"nothing shown while an invocation runs"*: as an invocation starts the output's tab is selected and the ending's stays where the panel keeps an ending, titled *Previous invocation* (§4, §5). [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §8, *"Nothing of the three shows while an invocation runs, the panel showing nothing then (ADR-417 §2)"*: the gates, the next value and the files of the ending kept stay with it (§1). Each carries a note at its head.
- **Keeps**: ADR-417 §2's four cases, which ending is the last of the working directory chosen, and its *When it reads*: as the window opens, as another working directory is chosen, as the window's own child ends and at the tick where another process's hold ends; its §3, what the panel says of each ending; §4, its buttons, as [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) and later records leave them; §5, its colours and texts. ADR-454 §1, the two tabs and their ids, and §2's selection as the panel shows an ending anew, and the operator's own selection between. [ADR-436](0436-the-jar-and-the-control-panel-use-no-working-directory-nothing-names-and-browse-chooses-one.md) §4, the panel while no working directory is chosen. ADR-432 §8: no Report tab, the status line of the invocation running standing in the header. [ADR-393](0393-a-working-directory-is-named-for-its-corpus-root-and-day-chosen-from-a-list-and-publish-takes-what-the-last-run-reached.md) §4: the list cannot be changed while the window's own child runs. [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §8: which report is the watched invocation's. [ADR-404](0404-the-values-wanted-are-read-from-the-working-directory-shown-as-the-window-opens-another-is-chosen-or-an-invocation-ends.md) §5: when the values wanted are read again.
- **Settles**: [#961](https://github.com/algernon28/vespera/issues/961).

## Context

**What the operator meets.** The moment an invocation starts, by Run, Publish, Save my labels or Auto Label, the *Last invocation* tab goes and *Output* alone stands (ADR-417 §2, ADR-454 §2); it comes back only as the invocation ends. The same happens while another process holds the working directory chosen. While watching an invocation, the operator cannot look at how the one before it ended, to see whether the same fault comes back.

**What the window holds of that ending.** The panel draws an ending from one reading: the window's own child's `Ending` with the report it wrote, or the `report.json` at the top of the working directory chosen (ADR-417 §2). Once an invocation holding the working-directory lock starts, it rewrites `report.json` as it goes (ADR-362 §3): the earlier invocation's ending is no longer in the file. Nothing else in the working directory holds it in a form the panel reads, the copies under `logs/` being named by an invocation id the window does not keep.

**Who can start or hold one.** The window starts one child at a time, on the row chosen, and the list cannot be changed while it runs (ADR-393 §4). Another process's hold of the working directory chosen is seen from its holder line (ADR-362 §8, ADR-404 §5); while it lasts Run, Save my labels, Auto Label and Publish are off, and the list can still be changed. With no row chosen, nothing starts and no holder line is read (ADR-436 §3, §4).

## Decision

### 1. The panel keeps what it drew

**From the moment the window starts a child, and while the window's child runs, the ending panel keeps the ending it showed**: every text, its stripe and kind in their colour, the gates, the next value, the files and the deliverable's index where it showed them, and the buttons it offered, as they stood. **Nothing is read again for it** while the child runs: neither `report.json`, which the child rewrites, nor any copy under `logs/`, nor the index's presence. Above its texts stands the heading of §4.

**As the child ends**, the panel reads as ADR-417 §2 has it, the child's own ending being the last of the working directory, and shows that ending, with no heading.

### 2. Another process's hold, the same way

**At the tick where another process is seen holding the working directory chosen**, its holder line naming neither the control panel's own process nor its child, the panel keeps the ending it showed, as §1 has it, under the same heading, and reads nothing again while the hold lasts. **At the tick where the hold is seen to end**, the panel reads as ADR-417 §2 has it and shows what it finds, with no heading, or goes where it finds none.

### 3. Where nothing was shown before

**Where the panel showed no ending as the child started or the hold was seen**, the working directory chosen never having had an invocation or its `report.json` not being that JSON (ADR-417 §2's fourth case), **the ending's tab is not there while the invocation runs**, as before this record, and *Output* stands alone. As it ends, the panel reads as §1 and §2 have it.

The panel saying no working directory is chosen (ADR-436 §4) is never kept: with no row chosen nothing starts and no holder line is read, so no invocation runs on such a panel.

### 4. The heading, and the tab's title

| Part | Id | What it is |
| --- | --- | --- |
| The heading | `ending-previous` | the first text of the panel, above `ending-when`, reading whole `Previous invocation, not the one running now`; a `SelectableText`, in the stylesheet's `field-name` style, bold, in `-vespera-ink` |
| The tab | `ending-tab` | titled `Previous invocation` while the panel keeps an ending, and `Last invocation` otherwise (ADR-454 §1) |

**The heading is shown, and laid out, only while the panel keeps an ending** (§1, §2), and is gone as the panel shows an ending anew. Every other text of the panel says what it said before the start, `ending-when`'s *Last invocation, `<day and minute>`* among them: the heading above it says which invocation that is.

**Its colour is the ink, neither the error colour nor the accent.** Those two are the stripe's and the kind's, saying how the ending kept ended (ADR-417 §5); a heading in either would read as that ending's kind, or as the state of the invocation running. `-vespera-dim` is for the date and the facts, which a reader may pass over, and the heading must not be passed over. The ink on the surface stands at 16.78 : 1 in the light theme and 13.05 : 1 in the dark, as ADR-417 §5 measured it, so the heading stands at AA in both. No token and no stylesheet rule is added: `field-name` and the ink are the stylesheet's.

**The tab's title says it before the tab is selected**: with *Output* in front, the tab beside it reads *Previous invocation*, so the operator knows what is one click away, and that it is not the running invocation's.

### 5. Which tab is selected

- **As the window starts a child, or a hold of another process is seen** (§1, §2), **the output's tab is selected**, whichever was, and the ending's stays second where the panel keeps an ending.
- **Between those and the end, the operator selects either tab**, and it stays selected until the end, as ADR-454 §2 has it.
- **As the child or the hold ends**, the panel shows an ending anew and its tab is selected, titled *Last invocation*, as ADR-454 §2 has it; where the reading finds none, the ending's tab goes and the output's is selected.

### 6. What the ending kept offers, and the header

**The buttons and the link of the ending kept stay as they were drawn, and do what they did.** Open profile, shown where the ending's line names the Profile window, opens it, as the sidebar's Open profile does while an invocation runs; the deliverable's index, where the ending's report names one, is handed to the system as before; Open the logs folder, where it was drawn, hands the working directory's `logs` folder to the system as [ADR-457](0457-the-ending-panel-opens-the-logs-folder-in-place-of-copying-its-texts.md) §3 has it, checking at the press that the folder is still there. Nothing is greyed out or hidden for the invocation running: each acts on the ending kept, the profile or the working directory's folders, and stops or changes nothing of the invocation running. Which buttons the panel's row holds is ADR-417 §4's and the later records' that change it, not this record's.

**No Report tab exists** (ADR-432 §8): the status line of the invocation running stands in the header, as before, and is the window's one account of it until it ends. The panel and the header therefore name two invocations while one runs: the header the running one, the panel, under its heading, the one before.

### 7. Choosing another working directory

**While the window's own child runs, no other working directory can be chosen** (ADR-393 §4), so the ending kept is always that child's working directory's, and nothing more is decided for that case.

**While another process holds the working directory chosen, the list can be changed.** The ending kept belongs to the working directory it was read for: choosing another drops it, and the panel reads the one chosen as ADR-417 §2 has it. Where that one is held by no other process, its ending shows anew, selected, with no heading. Where it is held, no ending was shown for it before the hold, so §3 holds: no ending's tab, and *Output* selected. Choosing the first back while its hold lasts finds no ending kept for it either, the one kept having been dropped.

### 8. The modules, and run ids

**In `io.algernon.vespera.ui`**: `Cockpit`, which keeps the panel and its tab as §1 to §7 have it in place of taking them away, and `EndingPanel`, which draws the heading. No class of the jar changes and `io.algernon.vespera.ui` is in no module, so **no run id moves**.

## Consequences

- While an invocation runs, how the one before it ended is one click away, beside the output, under a heading and a tab title that say which it is.
- The output is in front as an invocation starts, as before, and nothing of the column moves.
- An ending kept can be older than the working directory's latest invocation where that one was refused before the lock: the panel keeps what it showed, which ADR-417 §2 already allows as the last a report records.
- The README's paragraph on what the window shows, `docs/architecture.md`'s on the control panel, and `CONTEXT.md`'s Ending panel say that the panel keeps the previous ending while an invocation runs.
- ADR-417, ADR-432 and ADR-454 carry a note at their heads pointing here.

## Alternatives refused

- **The panel moved into the sidebar**, beside the output while an invocation runs. The sidebar holds the settings of the next invocation and is 420 px wide; the panel's lines, its faults and files, would wrap into a column of their own.
- **The tab kept, greyed out**, while an invocation runs. It says the previous ending is there and does not let the operator read it.
- **`report.json` read again as the invocation starts**, before the child's first write. The child may write first: the reading then finds the running invocation's report and draws it as an ending without its last write, the very confusion the heading is there to prevent.
- **The ending kept read from the copy under `logs/`**, `report-<invocation>.json`. The window keeps no invocation id for the ending it shows, and the panel already holds what it drew.
- **The heading in the accent or the error colour.** Each is a kind's colour, and would read as how an invocation ended.
- **The tab selected as an invocation starts**, keeping what was in front. The operator chose the live output in front, nothing jumping to the panel.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheEndingPanelTest.theOutputsTabIsSelectedAsAnInvocationStartsAndTheEndingsAgainAsItEnds` | §4, §5: the window opened on an earlier ending, its tab selected; the window's own child started, both tabs stand, the ending's titled *Previous invocation*, and the output's selected; the operator selects the ending's, and it stays selected, then the output's; the child stopped, the ending's tab titled *Last invocation* and selected |
| `ui.TheEndingPanelTest.theOperatorsStopIsShownAsStoppedByYouAtItsStepAndThePreviousEndingShowsWhileTheChildRuns` | §1, §4: the earlier ending as the window opens; the child started and its own running report read, the panel still shows the earlier ending as it was, every text the same, beneath the heading, in the ink, selectable; the operator's Stop shows Stopped by you at its step, the heading gone |
| `ui.TheEndingPanelTest.onceItEndedThePanelShowsTheReportsGatesNextValueAndFilesAndTheyStayWhileAChildRuns` | §1 with ADR-432 §8: the gate, the next value and the files of the earlier ending stay while the window's child runs |
| `ui.TheEndingPanelTest.aHoldOfAnotherProcessKeepsThePreviousEndingUnderItsHeadingAndAnotherFolderChosenDropsIt` | §2, §5, §7: another process seen holding the working directory chosen, its running report written, the panel keeps the earlier ending under the heading, its tab titled *Previous invocation*, the output's selected; another working directory chosen, held by nobody, shows its own ending, selected, with no heading; the held one chosen back shows no ending's tab; the hold ended, its report having ended, the panel shows that ending, dated, with no heading, its tab titled *Last invocation* and selected |
| `ui.TheEndingPanelTest.anInvocationStartedWhereNothingWasShownHasNoEndingsTabUntilItEndsAndThenItsOwn` | §3: a working directory never used, the window's child started, *Output* stands alone, selected; stopped, its own ending shows, its tab titled *Last invocation* and selected, with no heading |

`ui.TheEndingPanelTest.theOperatorsStopIsShownAsStoppedByYouAtItsStepAndNothingShowsWhileTheChildRuns` and `ui.TheEndingPanelTest.onceItEndedThePanelShowsTheReportsGatesNextValueAndFilesAndAChildStartingTakesThemAway` are renamed as above, ADR-417's, ADR-432's and ADR-457's Tests sections saying so in place.

## What the implementation owes

- `Cockpit`: at the tick where the window's child is seen started or running, or another process's hold of the working directory chosen is seen, keep the ending panel and its tab where the panel shows an ending of an invocation, retitle the tab *Previous invocation*, have the panel show its heading, and select the output's tab once; take the tab away only where the panel shows none (§1 to §3, §5); drop what is kept as another working directory is chosen (§7); at the child's or the hold's end, read and show as before, the tab titled *Last invocation*. Its javadoc cites this record.
- `EndingPanel`: the heading `ending-previous`, shown only while the panel keeps an ending, gone at the next `shows`.
- The tests above passing.
