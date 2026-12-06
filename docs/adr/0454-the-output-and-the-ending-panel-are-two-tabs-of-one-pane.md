# ADR-454 — The output and the ending panel are two tabs of one pane

> **Partly amended — see [ADR-456](0456-the-output-panel-holds-its-last-ten-thousand-lines-opens-its-output-file-and-the-window-never-waits-on-its-child.md).** Of §1: `output-tab` holds `output-pane`, the row `output-actions` holding *Open the output file*, `open-output-file`, above `output`. The rest of this record stands.

> **Partly amended — see [ADR-460](0460-the-ending-panel-keeps-the-previous-ending-under-a-heading-while-an-invocation-runs.md).** Of §2's *"Where the panel goes, as an invocation starts … the ending's tab is taken away"* and the Keeps line's *"nothing shown while an invocation runs"*: as an invocation starts, or another process's hold is seen, the output's tab is selected and the ending's stays where the panel showed an ending, titled *Previous invocation*, the panel keeping that ending under a heading; it is taken away only where the panel showed none. The rest of this record stands.

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: minor
- **Decided**: by the operator on 2026-12-06. They found the output and the ending panel, stacked one beneath the other, took too much of the column's height. Of four layouts drawn in the real window by a prototype on the branch `prototype/output-and-ending-layout` (stacked, as ADR-417 has it; side by side; two tabs; the ending folded into a strip above the output), the operator chose the two tabs (§1). This record's own: the tabs' ids and names, that the ending's tab is selected whenever the panel shows an ending anew and the output's whenever it goes (§2), and the tests.
- **Amends**: [ADR-417](0417-an-ending-panel-beneath-the-output-says-how-the-last-invocation-of-the-working-directory-ended-and-why.md) §1, *"`output-and-ending`, a `SplitPane` split up and down … `output` above … and beneath it the ending panel's scroll, the divider between them moved by the operator"*, *"The panel stands beneath the output"* and its divider among *"Every part is sized by the operator"*: `output-and-ending` is a pane of two tabs, the output's and the ending panel's, with no divider between them (§1). [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §1, *"ADR-417's split, unchanged within"*, and §8 with its Consequences, *"The cockpit has no tabs"*: the cockpit holds one tabs pane, `output-and-ending`, and no other (§3). Both carry a note at their heads.
- **Keeps**: ADR-417 §2 to §7: which ending the panel shows and when, nothing shown while an invocation runs, what it says, its buttons, its colours and texts. [ADR-436](0436-the-jar-and-the-control-panel-use-no-working-directory-nothing-names-and-browse-chooses-one.md)'s panel while no working directory is chosen. ADR-432 §1's `output-and-legs`, `output-and-ending` its first item opening 300 px high and the legs area beneath, behind the divider the operator drags; its §8, the Report tab and the Inclusions tab gone. [ADR-364](0364-the-output-panel-is-copyable-text-of-the-whole-output-from-a-file-of-its-own-and-every-text-of-the-window-is-copyable.md): `output` itself, unchanged. [ADR-381](0381-every-view-inside-the-control-panels-window-follows-its-light-and-dark-switch-at-once-its-popups-included.md): the tabs drawn by Modena from each theme rule's `-fx-base`, as the Reports window's are (ADR-414), the stylesheet writing no colour for them.

## Context

**What the operator met.** `output-and-ending` opens 300 px high above the legs (ADR-432 §1). Where the working directory chosen has an ending, ADR-417 §1 splits those 300 px between the output, above, and the ending panel, beneath, behind a divider: each gets part of the height, and the panel's texts, its faults and files among them, scroll in what is left. To read either the operator drags the divider, or the one above the legs, which takes height from the steps.

**What the two say, and when.** The output is what the invocation running says, or the last press of *Start Docker* or *Shut down Docker* (ADR-437); the ending panel is how the last invocation ended, and shows nothing while one runs (ADR-417 §2). The operator reads one or the other, rarely both at once.

## Decision

### 1. Two tabs in place of the split

| Part | Id | What it is |
| --- | --- | --- |
| The output's side | `output-and-ending` | a `TabPane`, the first item of `output-and-legs`, its tabs on top, none of them closable |
| The output's tab | `output-tab` | named *Output*, holding `output`; always there, first |
| The ending's tab | `ending-tab` | named *Last invocation*, holding the ending panel's scroll; there only while the panel has something to show (ADR-417 §2, ADR-436), second |

**No divider stands between the output and the ending panel**: each, its tab selected, fills `output-and-ending` whole. The divider above the legs is as ADR-432 §1 has it, `output-and-ending` opening 300 px high.

### 2. Which tab is selected

- **The ending's tab is selected whenever the panel shows an ending anew**: as the window opens with one, as another working directory is chosen, as the window's own child ends, and as another process's hold ends, each time ADR-417 §2 reads the ending again and the panel has one to show; and while no working directory is chosen, as the panel says so (ADR-436).
- **Where the panel goes**, as an invocation starts or the working directory chosen has no ending, the ending's tab is taken away and the output's is selected.
- **Between those, the operator selects either tab**, and it stays selected until the next of them.

### 3. The cockpit's one tabs pane

**`output-and-ending` is the cockpit's one tabs pane.** The Report tab and the Inclusions tab ADR-432 §8 took away stay gone, and no other part of the cockpit is a tab.

### 4. The modules, and run ids

**In `io.algernon.vespera.ui`**: `Cockpit` alone. No module of the jar changes, so **no run id moves**.

## Alternatives refused

The prototype drew these beside the chosen one, in the window, over the operator's own working directory:

- **Stacked, as ADR-417 has it**: the height the operator found too little for both.
- **Side by side**, the output to the left and the panel to the right behind a divider: each gets the whole height and half the width, and the output's long lines, a command's, `up`'s, wrap or scroll sideways.
- **The ending folded into a strip above the output**, opened by a click: the output keeps almost all the height, but an ending that has just happened is one line until opened.

## Consequences

- **The output and the ending panel each get the whole of `output-and-ending`**, and the ending is shown as soon as there is one, without a drag.
- **Seeing both at once takes a click** from one tab to the other.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheEndingPanelTest.theEndingPanelLiesBeneathTheOutputAboveTheLegsAndTheSidebarIsDraggedToSize` | §1 with ADR-432 §1: `output-and-ending` the first item of `output-and-legs`, a tabs pane of two tabs, `output-tab` *Output* holding `output` first and `ending-tab` *Last invocation* holding the ending panel second, neither closable, the ending's selected as the window opens on an ending; the sidebar's grip as before |
| `ui.TheEndingPanelTest.theOutputsTabIsSelectedAsAnInvocationStartsAndTheEndingsAgainAsItEnds` | §2: the window opened on an ending, the output's tab selected by the operator; the window's own child started, the ending's tab gone and the output's selected; the child ended, the ending's tab back and selected |

ADR-432's tests that hold no tabs pane in the cockpit (`ui.EachStepHasAChartBeneathItsLegTest.theOutputSpansTheColumnAboveTheLegsBehindADividerAndTheLegsScrollOnTheirOwn`, `ui.TheInvocationsStatusLineTest.whileAnInvocationRunsItsStatusLineAndStaleMarkStandInTheHeaderUnderTheDatabaseSize`, `ui.TheFoldersSectionHoldsTheInclusionsTreeTest.theInclusionsTreeItsOutcomeItsButtonsAndTheFoldersNotRelevantStandInTheFoldersSection`) hold no tabs pane but `output-and-ending` (§3); and `ui.EveryTextOfTheWindowCanBeCopiedTest.everyTextShownOutsideAControlIsSelectableText`, which held the window had no tab, holds its tabs are `output-tab` and `ending-tab` alone, their titles a control's (§1). The tests that held the control panel's window had no tab as a report or the profile opened elsewhere (`ui.TheAnalysisReportsOpenNativelyTest`, `ui.TheAnalysisReportsWindowTest`, `ui.TheProfileWindowTest`) hold it has none but these two, through `WindowForTests.tabIdsButTheOutputs`.

## What the implementation owes

- `Cockpit`: `output-and-ending` a `TabPane` holding `output-tab` and, while the ending panel shows, `ending-tab`, selected as §2 has it; the split between them and the divider it kept gone. Its javadoc cites this record.
- The tests above passing.
