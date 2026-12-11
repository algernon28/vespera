# ADR-483 — The cockpit's header spans the window above the sidebar and holds Preflight's rows, and the sidebar none

- **Date**: 2026-12-11
- **Status**: accepted on 2026-12-11.
- **Release**: minor
- **Decided**: by the operator on [#1016](https://github.com/algernon28/vespera/issues/1016), having seen the header beside the sidebar cut the working directory's line to *Working…* and the theme switch's two words to *…*: that the header spans the window's whole width, above the sidebar and the main column alike, and that below it the window stands as it does now, the sidebar on the left, Profile first, and ADR-417's grip between the sidebar and the main column (§1); that the header holds the Preflight section's content and the section leaves the sidebar, which keeps eleven sections (§3); that the header is five columns, left to right: the corpus root, the working directory, the invocation's lines and the database's size; Preflight's rows of the two folders and their holders; the Docker daemon, Docling and Ollama with Preflight's image row and its row of the `nvidia` runtime; the two models in force; and the theme switch (§2); that the columns never wrap to a second row, and that where the window is too narrow for them, the paths, a holder's words and a warning of the driver are cut with an ellipsis, the whole line on mouse over, while no mark, no theme word and no name of a service is cut (§5); that at the opening size no text of the header is cut (§6); that the header is as high as its tallest column, one line a row, nothing wrapped and no scroll (§4); and that ADR-440's rules stand unchanged in their new place, every holder row drawn *KO*, a holder said once, and the window's own child drawing no row (§3). The ids, the length of path §6 holds and the size the rows are drawn in are decided here.
- **Amends**: [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §1, *"Top to bottom: the header, the outcome line, the card of the actions …"*: the main column is the outcome line, the card of the actions and `output-and-legs`, the header standing above the sidebar and the column both (§1); §8, *"in the column `where`, `child` and `database-size` stand in"*: in `header-where`, beneath `database-size`, `where` being two lines (§2). It carries a note at its head.
- **Amends**: [ADR-440](0440-the-preflight-section-is-the-folders-and-their-holders-a-row-each-of-a-name-a-mark-and-words-a-holder-said-once.md) §1, *"The section `preflight` holds one node, `preflight-list`, and nothing else"*: there is no section `preflight`; `preflight-list` holds the rows of the two folders and their holders, in the header's second column, and `docling-image` stands in `preflight-services`, in its third (§2, §3); §2's grid, as wide as its column gives it, its rows in the header's size (§3). Its rows, marks, words, captions, conditions and §3 to §8 stand. It carries a note at its head.
- **Amends**: [ADR-445](0445-the-gpu-image-starts-only-where-docker-has-the-nvidia-runtime-and-the-control-panel-offers-the-toolkit-or-the-cpu-image.md) §5, *"The Preflight section. After its rows of ADR-440 §1, `docling-image` among them, it gains"*: `graphics-card` and `graphics-card-warning-<n>` stand in `preflight-services` after `docling-image`, in the header's third column (§2). Their conditions, marks, words, captions and when the card is asked stand. It carries a note at its head.
- **Amends**: [ADR-430](0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md) §2, *"In the header, between the titles … and the theme switch, as a node of id `docker-check`"* and *"in two columns of at most three rows, so it is no taller than the titles"*: the Docker daemon, Docling and Ollama are `docker-check`, in the header's third column, and the two models `models-check`, in its fourth; the header is as high as its tallest column (§2, §4). Its rows, their ids, marks, classes and captions, each column's fixed width and the smaller size than the titles stand. It carries a note at its head.
- **Amends**: [ADR-442](0442-the-architecture-window-draws-the-reference-picture-and-lights-what-runs-from-what-the-cockpit-reads.md) §1, *"The sidebar holds a twelfth section, the last, `architecture`"*: the eleventh, still the last (§3). It carries a note at its head.
- **Amends**: [ADR-344](0344-the-control-panels-window-is-one-cockpit-run-and-stop-the-steps-as-bars-beside-the-output-the-progress-pages-three-charts-the-profile-and-the-folders-to-include-starting-from-the-real-configuration.md) §1, its table's row *"The header | `where`, `child` | the corpus root and the working directory"*: `where-corpus-root` and `where-working-directory`, a line each, in `header-where` (§2). It carries a note at its head.
- **Keeps**: ADR-440 §2's marks, *OK* of class `ok` and *KO* of class `ko`, each also of class `preflight-mark`, and its three columns of name, mark and words, the words cut with an ellipsis where they are wider; §3's words and caption; §4, a holder said once; §5, free space said in each folder's words alone; §6 and §7, the image and the models read from the header's check. [ADR-476](0476-the-windows-own-child-holding-the-folders-draws-no-holder-row-in-the-preflight-section.md) whole: a held line naming the pid of the child the look finds running draws no row, each line judged alone before two are compared, and every holder row drawn is *KO*. ADR-432 §1's `output-and-legs`, its divider and the output 300 px high as the window opens, and §8's status line and stale mark beneath the database's size while an invocation is watched. [ADR-417](0417-an-ending-panel-beneath-the-output-says-how-the-last-invocation-of-the-working-directory-ended-and-why.md) §1's `sidebar-grip`, the sidebar no narrower than 220 px. ADR-430 §2's rows, marks and fixed widths, §7's download panel floating at the top right over the main column and moving nothing, and §8, an explanation a caption on mouse over. [ADR-389](0389-the-profile-is-edited-in-a-window-of-its-own-opened-from-the-first-section-of-the-sidebar.md): Profile the sidebar's first section. [ADR-377](0377-a-profile-row-is-one-line-its-provenance-in-a-tooltip-a-list-is-tags-a-code-set-named-by-its-folder-and-no-label-file.md) §6: a selectable line cut short shows *…* over its end. [ADR-364](0364-the-output-panel-is-copyable-text-of-the-whole-output-from-a-file-of-its-own-and-every-text-of-the-window-is-copyable.md) §8: every text of the header can be selected and copied. [ADR-381](0381-every-view-inside-the-control-panels-window-follows-its-light-and-dark-switch-at-once-its-popups-included.md): the switch moves every view at once. [ADR-382](0382-each-stage-has-a-chart-of-its-own-in-two-rows-frozen-once-it-finishes-and-kept-under-its-run-beside-the-report.md) §3: the database's size a line of the header.
- **Settles**: [#1016](https://github.com/algernon28/vespera/issues/1016).

## Context

**Where the header stands.** The cockpit's root is a `BorderPane`: on its left the sidebar, a scroll of one accordion, 420 px wide as the window opens, and its grip, `sidebar-grip` (ADR-417 §1); in its centre the main column, whose first part is the header, an `HBox` of three: the titles, `where`, `child`, `database-size` and, while an invocation is watched, `report-status` and `report-stale` (ADR-432 §8); the check list, `docker-check`, a grid of five rows in two columns, the Docker daemon, Docling and Ollama on the left and the two models on the right, each name and each mark at a width of its own (ADR-430 §2); and the theme switch, *Theme* above *Light*, the switch and *Dark* (ADR-344 §1). At the opening size, 1,500 by 960, the header is the 1,040 px the sidebar leaves, less the column's padding.

**What is cut.** `where` is one line, *Corpus root: ‹path›    Working directory: ‹path›*. The `HBox` shrinks the titles and the theme switch's box to fit, so that `where` shows *…* over the working directory's path, and *Light* and *Dark*, each a selectable line that shows *…* where its text runs past its edge (ADR-377 §6), show nothing but *…*.

**The Preflight section** is one of the sidebar's twelve sections, closed unless the operator opens it: `preflight-list`, a grid of a name, a mark and words in three columns, the corpus root's and the working directory's rows, *OK* where found and *KO* where not, their words *Found, ‹n› GiB free*, a holder's row, *KO*, beneath its folder or once for both, its words *vespera run (pid 44072) since 23:19* and its line whole the caption, then `docling-image` where Docling runs another image than the one Run would use, and, for the GPU image, `graphics-card` and a row for each warning of the driver or the card, the warning whole its caption (ADR-440, ADR-445 §5, ADR-476). What it says is the same kind of state as the header's check: whether what Run needs is there.

**The widths.** The check list's names stand at 104 px and its marks at 72 px, in a font of 11 px; the header's other lines are of 15 px. *Docling's image*'s words are both images whole; *Docker has no nvidia runtime; Start Docker offers to install the NVIDIA Container Toolkit* is the widest fixed words a row draws.

**The window has no least width.** `ControlPanelWindow` sets the size it opens at and none it may not be made narrower than.

## Decision

### 1. The header spans the window, above the sidebar and the main column

The header, of id `header`, is the top of the cockpit's root: as wide as the scene, its left edge at the scene's left and its right edge at the scene's right. Below it, as now:

- **the sidebar** on the left, Profile its first section, and `sidebar-grip` at its right edge, ADR-417 §1's, no narrower than 220 px;
- **the main column** beside them: the outcome line, the card of the actions and what the next invocation wants, then `output-and-legs` (ADR-432 §1), taking the height the header leaves;
- **the download panel**, floating at the main column's top right and moving nothing beneath it (ADR-430 §7).

Nothing of the sidebar, its grip or the main column stands beside the header or above its bottom edge.

### 2. Five columns, left to right

The header is one row of five columns, each a node of its own, a child of `header`, in this order, their tops aligned:

| Column | Id | What it holds, top to bottom |
|---|---|---|
| 1 | `header-where` | `where-corpus-root`, *Corpus root: ‹path›*; `where-working-directory`, *Working directory: ‹path›*, each *not chosen* where its field is empty, as `where` read; `child`; `database-size`; then, while an invocation is watched, `report-status` and `report-stale` (ADR-432 §8) |
| 2 | `header-preflight` | `preflight-list`: `corpus-root`, `corpus-root-holder`, `working-directory`, `working-directory-holder`, `holder` (ADR-440 §1, ADR-476) |
| 3 | `header-services` | `docker-check`: the Docker daemon, Docling and Ollama (ADR-430 §2); beneath it `preflight-services`: `docling-image` (ADR-440 §6), `graphics-card` and `graphics-card-warning-<n>` (ADR-445 §5) |
| 4 | `header-models` | `models-check`: the embedding model and the generative model (ADR-430 §2) |
| 5 | `header-theme` | the theme switch: *Theme* above *Light*, the switch and *Dark* (ADR-344 §1) |

- **`where` goes**: its one line is two, a path each, so that neither runs into the other.
- **The check list is two grids**, `docker-check` the three services and `models-check` the two models, each row's name `check-<row>`, its mark `check-<row>-mark` and its percent `check-<row>-progress`, as ADR-430 §2 and §7 have them, each name and mark at the width of its own the stylesheet gives it, so that a mark growing to *KO ↓ 45%* moves nothing.
- **Column 1 takes the width the others leave**; columns 2 to 5 stand at their natural width while the window is wide enough for all five (§5).

### 3. Preflight's rows stand in the header, under ADR-440's rules

Every row ADR-440, ADR-445 §5 and ADR-476 draw is drawn as they draw it, in the column §2 names: its ids, `preflight-<row>`, `preflight-<row>-mark` and `preflight-<row>-words`; its name, its mark, *OK* of class `ok` or *KO* of class `ko`, each of class `preflight-mark`; its words; its caption; the condition under which it is present; and the order of the rows within their grid. So:

- **every holder row drawn is *KO*** (ADR-440 §2);
- **one process holding both folders is said once**, `holder`, *Both held by*, its two lines the caption (ADR-440 §4);
- **a held line of the child the snapshot's look finds running draws no row**, each line judged alone before two are compared (ADR-476 §1, §2).

`preflight-list` and `preflight-services` are each a grid of ADR-440 §2's three columns, the words taking the width the grid's column leaves. The rows are drawn in the check list's size, 11 px, a row as high as a row of the list, so that a column of Preflight's rows stands beside the list in one size. They are drawn whenever the window is: nothing opens or closes them.

**The sidebar holds no Preflight section.** `preflight` is not drawn, and the sidebar holds eleven sections, in this order: `profile`, `folders`, `services`, `seed-folder`, `topics`, `labels`, `code-sets`, `outputs`, `command-options`, `reports`, `architecture`. The Folders section is open as the window opens, as now.

### 4. The header is as high as its tallest column

The header's height is the natural height of its tallest column, with the header's own padding: each row on one line, no text of the header wrapping, and no scroll in or around it. It grows and shrinks as rows come and go, a holder, the image, the card and its warnings, and the status line while an invocation is watched; the main column takes what it leaves. ADR-430 §2's *"so it is no taller than the titles"* goes.

### 5. A window too narrow for the five columns

The five columns stay on one row at every width; none wraps to a second row. Where the scene is narrower than the five at their natural width:

- **Cut with an ellipsis, the whole line its caption on mouse over**: the two paths, `where-corpus-root` and `where-working-directory`, whose caption is the line whole; a holder's words, whose caption is its line or lines whole (ADR-440 §3, §4); and a warning of the driver or the card, whose caption is the warning whole (ADR-445 §5). The cut shows *…* over the line's end (ADR-377 §6).
- **Never cut**: a mark, *OK*, *KO*, *–* and *↓ ‹n›%*, of the check list's rows and of Preflight's; the name of each service and model, `check-<row>`; and the theme switch's words, *Theme*, *Light* and *Dark*. Each is at least as wide as its text whole.
- **Every other text** of the header stands as its record has it: a Preflight row's words cut by its grid (ADR-440 §2), a row's name as wide as the widest name its grid shows (ADR-440 §2), and the other lines of column 1 selectable lines that show *…* where cut (ADR-377 §6).

The captions of `where-corpus-root` and `where-working-directory` are set whether or not the line is cut, as a holder's is.

### 6. The opening size cuts nothing

At the opening size, 1,500 by 960, with both folders found and nothing holding them, no image row and no row of the card, and each folder's path at most 64 characters, no text of the header is cut: the corpus root's and the working directory's lines whole, every Preflight row whole, every name and mark of the check list whole, and *Theme*, *Light* and *Dark* whole. 64 characters hold an archive on a drive's second level of folders, `D:\Archivio\Documenti\…` or `/home/‹user›/archives/…`, with room to spare.

### 7. No run id moves

Every change is the control panel's, which no stage's version names.

## Alternatives refused

- **The header widened inside the main column, by a narrower sidebar.** The sidebar is the operator's to size (ADR-417 §1); a narrower one cuts its own forms, and the header would still lose to it what the operator gives it.
- **Preflight both in the header and in the sidebar.** The same rows twice, drawn by one pane into two parents, or by two panes that can disagree between two snapshots.
- **The columns wrapping to a second row at a narrow width.** The header's height would change with the window's width, and the output and the legs lose their room to it.
- **A scroll in the header, or a fixed height.** A scroll hides a *KO*; a fixed height either wastes the column or cuts a row.
- **`docker-check` kept one grid of five rows across two columns.** Preflight's image and card rows, a name, a mark and words, would stand between the services and the models, and a long image name would move the models' column.

## Consequences

- **A *KO* of the folders, a holder, the image or the card is in view whatever section is open**, beside the check it rests on.
- **The sidebar starts below the header**: its sections and the main column are the header's height shorter than the window.
- **The header grows with what is wrong**: a holder, an image that differs, a card without its runtime and each warning a row more, in its column.
- ADR-432, ADR-440, ADR-445, ADR-430, ADR-442 and ADR-344 carry a note at their heads pointing here.

## Known limits

- **Below the width at which every text §5 never cuts is whole**, the header is wider than the scene and its right end, the theme switch first, is out of view: the window has no least width (What this does not decide).
- **A path longer than §6's 64 characters** may be cut at the opening size; its caption holds it whole.
- **An image row or a row of the card at the opening size** takes column 3 as wide as its words, and column 1 may then cut a path, the caption holding it whole.

## What this does not decide

- **A least width of the window.** None is set; §5 says what is cut where the window is narrower than the header's columns, and the first Known limit what happens below what §5 can cut.
- **Which of the texts §5 cuts gives way first**, where more than one must.
- **The colours and fonts of the header's lines**, which stay the stylesheet's, every colour a token (ADR-381 §2).

## Tests

| Method | What it holds |
|---|---|
| `ui.TheHeaderSpansTheWindowTest.theHeaderSpansTheSceneAboveTheSidebarItsGripAndTheMainColumn` | §1: at the opening size, `header`'s left edge at the scene's, its right edge at the scene's, within a pixel; the sidebar, `sidebar-grip` and the card of the actions each wholly below its bottom edge |
| `ui.TheHeaderSpansTheWindowTest.theHeadersFiveColumnsStandInOrderOnOneRow` | §2: `header`'s children are the five columns, by id, in order, each left of the next and their tops aligned; `where-corpus-root` and `where-working-directory` in the first, each saying its folder's path, with `child` and `database-size` beneath them and `where` not drawn; `preflight-list` in the second; `docker-check` in the third, its three rows; `models-check` in the fourth, its two rows; `theme-toggle` in the fifth |
| `ui.TheHeaderSpansTheWindowTest.theFoldersPreflightRowsStandInTheHeaderAndTheSidebarHoldsNoPreflightSection` | §3: the two folders found, `preflight-corpus-root` and `preflight-working-directory` in `header-preflight`, *OK* of class `ok`, their words *Found, ‹n› GiB free*; a check keeping another image, `preflight-docling-image` in `header-services`, below `check-ollama`, *KO* of class `ko`, its words both images; the sidebar's sections exactly §3's eleven, in order; and no node `preflight` in the window |
| `ui.TheHeaderSpansTheWindowTest.theImageAndTheCardsRowsStandBeneathTheServicesAndTheHeaderIsAsHighAsItsTallestColumn` | §4: with the image row drawn, the header's height its tallest column's natural height and its padding, within a pixel; no `ScrollPane` in the header or holding it |
| `ui.TheHeaderSpansTheWindowTest.atTheOpeningSizeNoTextOfTheHeaderIsCut` | §6: paths of 64 characters, at the opening size, no selectable line of the header shows its ellipsis, `where-corpus-root`, `where-working-directory`, *Theme*, *Light* and *Dark* among them, and no name or mark of the check list draws a text other than its own |
| `ui.TheHeaderSpansTheWindowTest.tooNarrowThePathsAreCutTheirLineTheCaptionAndNoMarkNameOrThemeWordIs` | §5: 1,000 px wide with paths of 64 characters, the five columns still on one row; `where-corpus-root` and `where-working-directory` show their ellipsis, each its line whole the caption; no mark, no name of the check list and none of *Theme*, *Light* and *Dark* is cut |

Amended, where this record overturns what they held:

- **`ui.ThePreflightSectionTest`**: opens no section, `preflight` being gone, and reads Preflight's rows from `preflight-list` then `preflight-services`, in the header (§3).
- **`ui.TheGraphicsCardQuestionTest`**: the same, for `thePreflightSectionSaysWhetherDockerHasTheNvidiaRuntimeAskingOnceWhileTheDaemonAnswers` and `anAnswerOfTheCardStillBeingAskedWhenDockerStopsAnsweringIsNotKept` (§2, §3).
- **`ui.TheOutputsSectionTest`** and **`ui.TheProfileWindowTest`**: the sidebar's sections are eleven, `preflight` not among them (§3).
- **`ui.EachStepHasAChartBeneathItsLegTest.theOutputSpansTheColumnAboveTheLegsBehindADividerAndTheLegsScrollOnTheirOwn`**: the header found by `header`; the split as wide as the column that holds it, not as the header, which spans the window; the header's first column's lines `where-corpus-root`, `where-working-directory`, `child` and `database-size` (§1, §2).
- **`ui.TheInvocationsStatusLineTest`**: the header's first column's lines read from `header-where`, `where` being two lines (§2).
- **`ui.TheControlPanelsThemeTest.theSwitchStandsAtTheHeadersRightBetweenLightAndDarkAndTheWindowOpensLight`**: the header found by `header` (§1).
- **`ui.TheWindowChecksAndStartsNothingAsItOpensTest.theCheckIsAListOfFiveRowsInTwoColumnsInTheHeaderBetweenTheTitlesAndTheThemeSwitch`**: the services in the header's third column and the models in its fourth, between the Preflight column and the theme switch; its claim that the list is no taller than the titles goes (§2, §4).
- **`ui.ACutShortLineShowsAnEllipsisTest.theWindowsCutLinesShowIt`** and **`ui.EveryTextOfTheWindowCanBeCopiedTest`**: `where-corpus-root` in place of `where` (§2).

## What the implementation owes

Beside turning the tests above green:

- **`Cockpit`**: `header` the root's top, of the five columns of §2, column 1 growing; `where-corpus-root` and `where-working-directory` in place of `where`, each with its caption the line whole (§5); no section `preflight`; its javadoc's count of the sidebar's sections.
- **`CheckList`**: `docker-check` and `models-check`, two grids, handed to the cockpit apart.
- **`PreflightPane`**: `preflight-list` the folders' and holders' rows and `preflight-services` the image's and the card's, each a grid of ADR-440 §2's columns, both drawn from one snapshot as now; its javadoc citing this record.
- **`ThemeSwitch`**: its box `header-theme`, its three words never narrower than their text.
- **`control-panel.css`**: Preflight's rows in the header at the check list's size; `models-check` drawn as `docker-check` is; the marks, the check list's names and the theme's words held at their text's width; every colour a token.
- **The README's** paragraph on what the window shows: eleven sections, and Preflight's rows in the header, above the sidebar; **`CONTEXT.md`'s** Control panel entry, *"its Preflight section says"*: its header says.
