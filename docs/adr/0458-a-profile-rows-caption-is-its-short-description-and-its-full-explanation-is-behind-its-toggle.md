# ADR-458 — A profile row's caption is its short description, and its full explanation is behind its toggle

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: minor
- **Decided**: by the operator, in [#953](https://github.com/algernon28/vespera/issues/953): that every option of the Profile window shows on mouse over a short explanation of what it does, over its title, its key and its control, a disabled control included (§1, §2); that the caption is the key's short description followed by where the value came from, as before (§1); that the full explanation leaves the caption and stays reachable from the row, behind its ▸ (§3); that the sidebar's sections of a key follow the same rule (§4); that each short description is one or two plain sentences of at most about twenty-five words saying what the option does, those that do not being rewritten (§5); and that every tooltip wraps at `Captions.WIDTH`, set in code (§6). This record's own: the control's wrapper, its id and what it holds (§2); that the explanation takes the short description's place as the first line behind the toggle, and the short description's line goes (§3); that a section's title alone carries its caption and the explanation of a section's key is read in its row of the Profile window (§4); the bound as twenty-five words between white space and two sentences, and the four rewritten descriptions' words (§5); that the data file's `tooltip` and `ProfileKey.tooltip()` keep their names (§7); and the tests.
- **Amends**: [ADR-377](0377-a-profile-row-is-one-line-its-provenance-in-a-tooltip-a-list-is-tags-a-code-set-named-by-its-folder-and-no-label-file.md) §1, whose provenance is the last part of the title's tooltip *after the key's own tooltip text*: it follows the key's short description, and the caption stands on the title, the key and the control (§1, §2); §3, whose title's tooltip holds the key's own tooltip text, and whose details open with the short description, `<prefix><key>.short`: the title's caption is §1's, and the details open with the full explanation, `<prefix><key>.explanation` (§3); §4, whose short descriptions are *one sentence each* and whose tooltips are shown in the title's tooltip: a short description is one or two sentences of at most twenty-five words, four of them are reworded, and the explanation is shown behind the toggle (§3, §5); §8, whose Code sets title's tooltip holds `codeSetFolders`' tooltip text: it holds §1's caption (§4); and its Consequences, *"JavaFX's tooltip wraps them at the width the stylesheet gives it"*, and its §13's *"a tooltip wrapping at a width the stylesheet gives it"*: the width is set in code (§6). [ADR-384](0384-whether-the-models-run-locally-or-in-the-cloud-is-the-profiles-to-say-local-by-default-and-cloud-refused-at-the-start.md) §7, whose disabled choice of where the models run stands in a holder, `<prefix>modelsRunOn.holder`, carrying *Cloud is not supported yet.*: it stands on the row's wrapper, `<prefix>modelsRunOn-captioned`, carrying §1's caption, which says the same (§2). [ADR-435](0435-the-profile-may-list-the-topics-by-name-a-survivor-going-to-the-name-its-chunks-are-nearest-and-none-listed-infers-them.md) §9 and [ADR-434](0434-the-profiles-outputs-choose-what-stage-6b-draws-and-a-retrieval-plugin-draws-records-and-vectors-into-a-jsonl-file.md) §11, whose Topics and Outputs sections open with their key's title and its tooltip: it carries §1's caption (§4). None of these records is edited; this one is read with them.
- **Read with**: [ADR-430](0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md) §8: explanations are captions on mouse over, never text in the window, a control that can be disabled standing on a wrapper that carries its caption; the Profile window's rows keep their ▸ and their titles' captions. This record follows §8's wrapper (§2) and holds to its rule (§3).
- **Keeps**: ADR-377 §1's provenance, *Where this value came from: ‹provenance›* after an empty line, none where the file states none or a blank one; §2, what a save writes; §3's one line, its toggle and its captions *Show what this does, what a change redoes and its reports* and *Hide them*, the line of the value in use, the cost line, the warnings and the reports, in that order after the first line behind the toggle; §4's data file, its titles, its explanations as written, and its rules of words, which bind the short descriptions as before; §7's tags, each remove button keeping its caption *Remove ‹item›*. ADR-389: the Profile window, a row for every key. ADR-364 §8: every text of a row is a `SelectableText`, and a tooltip's text is not copied.

## Context

**A row today** (`ProfileRow`) carries one caption, on its title: the key's `tooltip` text from `profile-texts.json`, then the provenance (`ProfileRow.tooltipOf`). Of the twenty-eight keys' texts, the longest is some 300 words, and most run from 100 to 250. The key in brackets and the control carry none. The one-line `short` text is shown only behind ▸, as the first line of the details. The choice of where the models run is a disabled `ComboBox` in a holder carrying *Cloud is not supported yet.*; a number whose *set* box is unticked is a disabled `Spinner` carrying nothing, and JavaFX shows no tooltip over a disabled control.

**The sidebar's sections** of a key, Code sets, Outputs and Topics, open with the key's title carrying the same caption as a row's title; Seed folder's section is a `ProfileRow` (`seed-`), as the rows of the values the next invocation wants are (`wanted-`).

**A tooltip's width.** `Captions.of` makes every tooltip of both windows: wrapping on, and at most `Captions.WIDTH`, 480 px, wide. Measured on the Headless platform before it did, with only the stylesheet's `.tooltip { -fx-max-width: 480px }` to bound it, a title's tooltip of a 300-word explanation opened 6,710 px wide and 30 px high, one line, at x 0: its `wrapText` was true and its `maxWidth` -1. The stylesheet's `-fx-max-width` does not reach a `Tooltip`.

**The short descriptions**, measured by white space, hold from 10 to 22 words, and each is one sentence. Four of them name what the value measures without saying what it does to the operator's files or pages, or use a word of this project's: `boilerplateDocumentFrequencyFloor`'s is a noun phrase, *How common text must be …*; `configurationSettingShareFloor`'s ends *this sets how mostly*; `clusterResolution`'s speaks of shorter pages where the value sets how finely documents are grouped; and `outputs`' says *renderings are drawn*.

## Decision

### 1. A row's caption is its short description and where the value came from

**The caption of a row is the key's short description, then, where the file states a provenance that is not blank, an empty line and *Where this value came from: ‹provenance›***, the provenance whole, as ADR-377 §1 words it; the short description alone where the file states none or a blank one. `ProfileRow.captionOf(ProfileKey, Optional<Stated>)` gives it, in place of `tooltipOf`.

**Three nodes of the row's first line carry it**: the title, `<prefix><key>.title`; the key in brackets, `<prefix><key>.key`; and the control's wrapper, `<prefix><key>-captioned`, with the controls inside it (§2). They carry one tooltip, made by `Captions.of`, whose text a load sets, so they read alike after every load. It holds for every row `ProfileRow` draws: the Profile window's (`profile-`), Seed folder's (`seed-`) and the values wanted's (`wanted-`).

### 2. The control stands on a wrapper

**A row's control stands on a wrapper, `<prefix><key>-captioned`, as ADR-430 §8 has it**: a node holding the control alone, never disabled, carrying the caption, so that a pointer resting on a disabled control, a number whose *set* box is unticked or the choice of where the models run, shows it. The control is what stood to the right of the title and the key: the text field; the folder's field and *Browse*; the choice; the tags and their box; the *set* box and the number; or the value and *Edit it in its section*. The wrapper takes the control's place in the line and grows as the control grew, the control filling it, so no control moves.

The choice of where the models run stands on its row's wrapper, `<prefix>modelsRunOn-captioned`, which replaces its holder, `<prefix>modelsRunOn.holder`; *Cloud is not supported yet.* goes with the holder, the key's short description saying that using the models in the cloud is not supported yet. **An enabled control takes the pointer's moves itself, and they reach no node above it**: measured on the Headless platform with its own pointer, resting on an enabled text field, the field of a choice, a tag's text or the box that adds a tag opens no caption the wrapper carries, and resting on a tag's remove button with its caption taken away opens none either. A caption installed on the wrapper alone opens over a disabled control, which takes no moves, and over the wrapper's own edges. **So the caption is also set on every control inside the wrapper that has no caption of its own**: the field, the folder's field and *Browse*, the choice and its field, each tag's text and the box that adds a tag, the *set* box, the number and its field, the value and *Edit it in its section*, a tag drawn later included. A control that has a caption of its own keeps it, and its caption opens there, the moves stopping at it: a tag's remove button, *Remove ‹item›*.

### 3. The full explanation is behind the toggle

**The first line behind the toggle is the key's full explanation**, `<prefix><key>.explanation`, a `SelectableText.Wrapping` holding the key's `tooltip` text whole. The short description's line, `<prefix><key>.short`, goes: its words are the caption. The rest of the details follow it as ADR-377 §3 orders them: the line of the value in use, the cost line, its warnings and the reports. The toggle's captions stand, *Show what this does, what a change redoes and its reports* naming the explanation among what it shows.

**This holds to ADR-430 §8.** What a control is for is said in a caption on mouse over: the caption says what the option does. The explanation behind the toggle is shown only once the operator opens the row, as the cost line and the reports already were, and is never text the window shows unasked. §8's last paragraph leaves the Profile window's rows their ▸, and Seed folder's row in the cockpit had its ▸ and details before §8; neither changes.

### 4. The sections of a key

**The titles of the sidebar's Code sets, Outputs and Topics sections**, `code-set-title`, `outputs-title` and `topic-title`, carry §1's caption of their key, its provenance set at each load as before. A section's title is its one caption of the key: its fields, boxes and buttons are the section's own and carry none of it, and a refused topic's row keeps its reason. **The full explanation of the three keys is read behind ▸ in each key's row of the Profile window**, which every key has (ADR-389); the sections gain no toggle. Seed folder's section is a `ProfileRow`, and §1 to §3 hold for it whole.

### 5. The short descriptions

**A short description is one or two plain sentences, at most twenty-five words, a word being what stands between white space, ending in a stop and saying what the option does**, under ADR-377 §4's rules of words. Each of the twenty-eight was read against this. Twenty-four stand as `profile-texts.json` holds them; four are reworded:

| Key | Was | Is |
| --- | --- | --- |
| `boilerplateDocumentFrequencyFloor` | How common text must be, like a letterhead or footer, to be ignored when finding documents that say the same thing. | Text found in at least this share of your documents, like a letterhead, is ignored when finding documents that say the same thing. |
| `configurationSettingShareFloor` | Text files made mostly of program settings are left out and get no page; this sets how mostly. | A text file in which at least this share of lines are program settings is left out as configuration and gets no page. |
| `clusterResolution` | A higher number makes more, shorter pages; a lower number makes fewer, longer ones. | How finely your documents are split into groups: a higher number makes more, smaller groups, each with its own page. |
| `outputs` | Which renderings are drawn: the HTML pages, Confluence, the website and the retrieval records. | Which outputs Vespera makes: the HTML pages, the Confluence pages, the website, and a file of records for your own search store. |

### 6. Every tooltip wraps at `Captions.WIDTH`, set in code

**Every tooltip of the control panel's window and of the Profile window is made by `Captions.of`**, which turns wrapping on and sets its maximum width to `Captions.WIDTH`, 480 px, about twelve words a line; `Captions.on` installs one so made where a node has a caption of its own. The stylesheet does not bound a tooltip's width, its `-fx-max-width` never reaching a `Tooltip`; its `.tooltip` rule sets colours alone. A caption, the long provenance an operator may write among them, wraps within that width and opens on the screen.

### 7. Names

**`profile-texts.json`'s `tooltip` and `ProfileKey.tooltip()` keep their names**: they hold the key's full explanation, which §3 shows, and their javadoc says so. `ProfileKey.shortDescription()` is the caption's text. No id other than §2's and §3's changes. Two tests of ADR-377's keep the names its Tests section gives them, `theToggleOpensItsDescriptionInUseLineCostWarningsAndReports` and `theTitlesTooltipHoldsTheExplanationAndWhereTheValueCameFrom`, and hold §3's details and §1's caption under them.

### 8. The modules, and run ids

**In `io.algernon.vespera.ui`**: `ProfileRow`, `CodeSetsPane`, `OutputsPane`, `TopicsPane`, `ProfileKey`'s javadoc and `profile-texts.json`; and the README's paragraph on the Profile window, which says what resting the pointer and pressing ▸ show. The control panel lies in no module of the jar's twelve, so **no run id moves**.

## Alternatives refused

- **The full explanation in the caption, shortened.** A caption of 150 to 300 words is not read on mouse over, and a cut one hides what the row behind ▸ can hold whole.
- **The short description behind the toggle as well as in the caption.** The same words twice in one row; the explanation begins where the caption ends.
- **One caption on the row's whole first line.** The toggle carries a caption of its own, and a tag's remove button another; a node's own caption opens where the pointer rests, the moves stopping at the control they reach, so a caption on the line would open over none of its controls and the row's caption would still be set on each.
- **A toggle in each section of a key**, opening its explanation there. Three more toggles and details for three keys whose row in the Profile window already holds them.
- **The data file's `tooltip` renamed `explanation`.** A change of every reader of the file and of the tests that hold its texts, for a name the operator never reads.

## Consequences

- **The operator reads what an option does where the pointer rests**, on its title, its key or its control, enabled or not, in one or two sentences, with where its value came from.
- **The whole explanation is one press of ▸ away**, as selectable text that copies.
- **Every caption opens on the screen at a readable width**, however long its provenance.

## Known limits

- **A section's controls show no caption of its key**: an Outputs box disabled because the HTML pages are unticked says nothing on mouse over of why (§4).

## Tests

| Method | What it holds |
| --- | --- |
| `ui.AProfileRowsCaptionIsItsShortDescriptionTest.theTitleTheKeyAndTheControlCarryOneCaption` | §1, §2: for every key, the title, the key and `<prefix><key>-captioned` carry its short description, then the provenance where stated; each wrapper holds one node, under which the control lies, and is not disabled |
| `ui.AProfileRowsCaptionIsItsShortDescriptionTest.restingThePointerOnTheTitleTheKeyOrADisabledControlOpensTheCaption` | §1, §2: the platform's pointer resting on a floor's title, its key and its disabled number, and on the disabled choice of where the models run, opens each row's short description |
| `ui.AProfileRowsCaptionIsItsShortDescriptionTest.restingThePointerOnAnEnabledControlOpensTheCaption` | §2: the platform's pointer resting on an enabled text field, an editable choice, a tag's text and the box that adds a tag opens each row's caption |
| `ui.AProfileRowsCaptionIsItsShortDescriptionTest.restingThePointerOnATagsRemoveButtonOpensItsOwnCaption` | §2: the platform's pointer resting on a tag's remove button, inside the wrapper, opens *Remove ‹item›*, not the row's caption |
| `ui.AProfileRowsCaptionIsItsShortDescriptionTest.behindEachRowsToggleIsTheFullExplanation` | §3: every row, opened, shows `<prefix><key>.explanation` first, reading the key's explanation whole, and no `.short` line |
| `ui.AProfileRowsCaptionIsItsShortDescriptionTest.theSectionsTitlesAndTheSeedFoldersRowCarryTheShortDescription` | §4: the Outputs and Topics titles, and Seed folder's title, key and control, carry §1's caption |
| `ui.TheCodeSetsSectionTest.theCodeSetsProvenanceIsInTheirTitlesTooltip` | §4: the Code sets title carries §1's caption |
| `ui.TheProfileRowIsOneLineTest.theTitlesTooltipHoldsTheExplanationAndWhereTheValueCameFrom` | §1: the title's caption with a provenance, a blank one and none |
| `ui.TheProfileRowIsOneLineTest.theToggleOpensItsDescriptionInUseLineCostWarningsAndReports` | §3: the details' order, the explanation first |
| `ui.TheProfileRowIsOneLineTest.theSeedFolderAndAWantedValueAreDrawnAsTheProfileWindowsRows` | §1: Seed folder's and a wanted value's titles carry their short descriptions |
| `ui.WhereTheModelsRunIsShownAndNotEditedTest.theRowShowsItsValueGreyedOutAndASaveWritesNothingOfIt` | §2: the disabled choice on `profile-modelsRunOn-captioned`, not disabled, carrying the short description |
| `ui.TheProfileTextsTest.everyShortDescriptionIsOneOrTwoSentencesOfAtMostTwentyFiveWords` | §5: the bound, for every key |
| `ui.TheProfileTextsTest.theShortDescriptionsRewrittenReadAsTheRecordWordsThem` | §5: the four rewritten, as the table words them |
| `ui.EveryTooltipWrapsAtAReadableWidthTest.hoveringATitleShowsItsTooltipWrappedAtTheCaptionWidth`, `everyTooltipInBothWindowsWrapsAtTheCaptionWidth` | §6: a long caption opens no wider than `Captions.WIDTH`, and every tooltip of both windows wraps at it |
| `ui.EveryTextOfTheWindowCanBeCopiedTest.everyTextShownOutsideAControlIsSelectableText` | §3: a wheel over the explanation scrolls the form it lies in |

## What the implementation owes

- `ProfileRow`: `captionOf(ProfileKey, Optional<Stated>)` in place of `tooltipOf`, the short description then the provenance; one `Captions.of` tooltip set on the title and on the key and installed on the control's wrapper, `<prefix><key>-captioned`, which holds the control alone, is never disabled, grows in the line as the control did and is filled by it; `load` setting that tooltip's text; `whereTheModelsRunControl` returning the choice alone, its holder and *Cloud is not supported yet.* gone; the details' first line `<prefix><key>.explanation`, a `SelectableText.Wrapping` of `key.tooltip()`, the `.short` line gone; the row's tooltip also set on every control inside the wrapper that carries none of its own, a choice's and a number's editor and each tag's text and the add box among them, tags drawn after a load or an edit included, a remove button keeping *Remove ‹item›*. Its javadocs cite this record.
- `CodeSetsPane`, `OutputsPane`, `TopicsPane`: the title's tooltip made from `key.shortDescription()` and set at load by `ProfileRow.captionOf`. Their javadocs cite this record.
- `ProfileKey`: the javadocs of `shortDescription()`, the caption's text, and of `tooltip()`, the explanation behind the toggle.
- `profile-texts.json`: §5's four short descriptions.
- `README.md`: the Profile window's paragraph says that resting the pointer on the title, the key or the control, disabled or not, shows one or two sentences on what the value does and the provenance where stated, and that ▸ opens the full explanation, the value in use, what a change redoes and the reports.
- The tests above passing.
