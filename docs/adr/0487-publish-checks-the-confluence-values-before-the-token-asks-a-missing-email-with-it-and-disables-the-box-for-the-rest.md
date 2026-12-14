# ADR-487 — Publish checks the Confluence values before the token, asks a missing email with it, and disables the box for the rest

- **Date**: 2026-12-11
- **Status**: accepted on 2026-12-11.
- **Release**: patch
- **Decided**: by the operator on [#1012](https://github.com/algernon28/vespera/issues/1012), that a publish to Confluence started from the control panel no longer asks for the API token where the profile lacks a value the publish reads, *"right now the UI only asks for the token, and if the email is not in the profile it breaks"*, the issue's two answers left unchosen. Under the operator's delegation, open to reopening on #1012: that the window checks the four values by `ConfluenceSite`'s rule, read from the profile as the window last drew it (§1); that a missing `confluenceEmail` is asked for in the token's dialog and saved in the profile, the issue's answer (b) (§3); that a missing site, space or parent, or a parent named twice, disables Confluence's box and says why beside it, the issue's answer (a) (§2); what an edit unsaved in the Profile window does then (§4); what Confluence's box is between a choice of another working directory and that directory's first snapshot (§2); what a profile not in the window's form comes to (§1, Known limits); and the tests. The issue's acceptance test for a missing email, *"no token is asked"*, is answered by §3 instead: the email is asked with the token, and nothing starts until both are typed.
- **Amends**: [ADR-359](0359-the-publish-reads-its-confluence-values-from-the-profile-and-the-control-panel-passes-the-token-to-its-child-alone.md) §3, *"Publish asks for the token where Confluence's box is ticked"*: where `confluenceEmail` is missing it asks for the email beside the token, in one dialog, and saves it (§3); and its last bullet, the four plain values shown and saved in the Profile window: the email is also saved from that dialog, as ADR-383 §3 saves the parent's title from its warning (§3). [ADR-345](0345-the-cockpit-replaces-the-browser-control-panel-its-tree-writes-the-folders-not-walked-and-publish-offers-each-destination.md) §4, *"A box is drawn as it is added, Confluence's ticked and the website's not"*: Confluence's box is drawn disabled and not ticked where §1's rule finds the site, the space or the parent missing, or the parent named twice, and ticked as it is enabled (§2). [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §7, *"Confluence's is ticked as a box is added, and the others not, as before"*: as §2 has it; and its confirmation, asked *"before it asks for the API token"*: before the email and the token where §3 asks both. [ADR-469](0469-the-window-reads-on-a-thread-of-its-own-and-its-toolkits-thread-only-draws.md) §8, *"the panes bound to it are cleared and disabled until a snapshot of that act is drawn"*: Confluence's box is disabled and not ticked, and `confluence-missing` hidden, with them (§2). Each carries a note at its head.
- **Keeps**: [ADR-285](0285-the-control-panel-is-a-second-jar-of-this-build-under-a-package-of-its-own-outside-the-nine-modules-linking-no-class-of-the-jar.md) §3: the window names no class of the jar, and holds the rule in a copy of its own (§1). ADR-359 §3's token, typed each time, passed to that child alone and kept nowhere, and §4: the jar's refusals stand, the window's check standing before them and not in their place (§5). [ADR-383](0383-a-parents-title-naming-no-page-or-several-stops-a-control-panel-publish-with-its-own-code-and-a-warning-asks-for-another.md) §3: the title entered is saved and the publish started again, which checks again. [ADR-389](0389-the-profile-is-edited-in-a-window-of-its-own-opened-from-the-first-section-of-the-sidebar.md) §4 and [ADR-473](0473-a-load-disables-the-profile-form-until-its-snapshot-is-drawn-a-form-kept-staying-enabled.md) §1 to §3: the load that follows the email saved is any other load (§4). [ADR-343](0343-the-note-saved-with-a-profile-value-is-filled-in-for-the-operator-set-in-the-control-panel-or-the-provenance-already-saved-and-a-value-changed-under-its-old-note-is-saved-with-the-filled-in-one.md) §2: the email is saved with its note filled in. ADR-469 §2: the check reads the profile the reader read, on no thread of its own. ADR-345 §4's Publish with no box ticked: it starts nothing and `outcome` says so.
- **Settles**: [#1012](https://github.com/algernon28/vespera/issues/1012).

## Context

**What Publish does today.** With Confluence's box ticked, Publish asks for the API token in a masked field and starts `vespera publish` with it (ADR-359 §3). The values the publish reads besides the token, the site, the space, the parent and the account's email, the child reads from `profile.yaml` alone, since it inherits no `VESPERA_CONFLUENCE_*` variable (ADR-359 §2, §3). Where one is missing, `ConfluenceSite` refuses before anything is sent, naming the key, *"vespera publish sent nothing: confluenceEmail is not set. Set it in the control panel's Profile window, and publish again."* (ADR-359 §4, ADR-389). The operator has typed the token by then, for nothing: nothing in the window said beforehand that a value was missing.

**What the window knows.** The reader reads `profile.yaml` at each look that asks for the files and hands the drawing what it states, key by key (ADR-469 §2, `Snapshot.WorkingFiles.stated`). The control panel links no class of the jar (ADR-285 §3), so `ConfluenceSite`'s rule can be held in the window only as a copy, as `TopicEntries` holds ADR-435 §2's rule.

**The four values are not alike to the operator.** The email is a value the operator knows by heart, typed in the same breath as the token, and a plain profile value (ADR-359 §1). The site's address, the space's key and the parent's id or title are looked up in Confluence; typed into a dialog that opens to ask for a token, they would be guessed.

## Decision

### 1. The rule the window holds

**`ConfluenceValuesCheck`**, a public record of `io.algernon.vespera.ui`, holds `ConfluenceSite`'s rule for a publish the control panel started, given the profile's five plain values and a token:

- **A value is missing where the profile states none, or states it blank.** The parent is missing where neither `confluenceFolderId` nor `confluenceFolderTitle` is stated, not blank.
- **`missing()`** lists what is missing in the jar's order and words: `confluenceBaseUrl`, `confluenceSpaceKey`, `confluenceFolderId or confluenceFolderTitle`, `confluenceEmail`.
- **`parentNamedTwice()`** is true where both `confluenceFolderId` and `confluenceFolderTitle` are stated, not blank.
- **`ConfluenceValuesCheck.of(baseUrl, spaceKey, folderId, folderTitle, email)`** takes each value as the profile states it, null where it states none; the window also builds one from `Snapshot.WorkingFiles.stated`.

**The values read are the profile as the window last drew it**: the snapshot's `stated`, read by the reader (ADR-469 §2). A profile that is not there, or does not load, states nothing, so every value is missing, as `ConfluenceSite` reads no value from it (ADR-359 §2). **A profile not in the form the window reads** (ADR-330 §6), `Snapshot.WorkingFiles.notInForm` present and `stated` empty, **counts as one that does not load**: it states nothing to the window, though the jar may read it (Known limits). Whether the site's address is a Confluence Cloud site's is not checked here (Known limits).

**A test holds the copy to the jar**: for every profile of a table, `ConfluenceSite.of`, given a token and `VESPERA_STARTED_BY=control-panel`, refuses naming exactly `missing()`, in that order, where it is not empty; else refuses the parent named twice where `parentNamedTwice()`; else gives a site.

### 2. A missing site, space or parent disables Confluence's box

**Where Confluence's box is drawn and §1 finds `confluenceBaseUrl`, `confluenceSpaceKey` or the parent missing, or the parent named twice, the box `publish-to-confluence` is disabled and not ticked**, and a line, `confluence-missing`, a `SelectableText.Line` standing in the action row after `publish-to`, says why:

| Where | The line |
| --- | --- |
| one key missing | `Confluence cannot be ticked: <key> is not set. Set it in the Profile window.` |
| several | `Confluence cannot be ticked: <key>, <key> are not set. Set each key in the Profile window.` |
| the parent named twice, nothing missing | `Confluence cannot be ticked: the parent is named both by confluenceFolderId and by confluenceFolderTitle. Clear one in the Profile window.` |

`<key>` being §1's words, in its order, `confluenceEmail` never among them (§3). The line is shown, and takes room, only while the box is disabled, as `topic-warning` says why Add is disabled (ADR-435 §9).

- **The box is enabled where a snapshot drawn finds none of those missing and the parent named once, and is ticked as it is enabled**, as a box is ticked as it is added (ADR-345 §4); the line is hidden.
- **A box drawn between two snapshots is checked as it is drawn**: where a choice of an earlier deliverable made or cleared draws Confluence's box again (ADR-439 §7), the box is drawn disabled and not ticked, and the line shown, by the values the last snapshot drew, before anything else is done on the toolkit's thread; a Publish pressed before the next snapshot finds it so.
- **Between a choice of another working directory and that directory's first snapshot, Confluence's box is disabled and not ticked, and the line hidden**, as the choice clears and disables the panes bound to the working directory (ADR-469 §8), before anything else is done on the toolkit's thread: the values the last snapshot drew are the directory's before, and nothing is drawn, asked or saved from them. A Publish pressed then asks for no token and no email and saves nothing into the directory chosen, Confluence not being ticked. The first snapshot of the choice drawn, the box and the line are drawn by §1 from that directory's values, the box ticked as it is enabled.
- **Publish delivers the boxes ticked**: the website's or the retrieval records' where ticked, and with none ticked it starts nothing and `outcome` says *Publish is not started: no destination is ticked*, as ADR-345 §4 has it. A Publish with Confluence's box disabled asks for no token and no email, Confluence not being ticked, and ADR-439 §7's confirmation names only what is ticked.
- **The website's and the retrieval records' boxes are unaffected**: a publish to them alone needs no token and no Confluence value, as before.

### 3. A missing email is asked with the token, and saved

**Where Confluence's box is ticked and §1 finds `confluenceEmail` alone missing**, Publish asks, after ADR-439 §7's confirmation where one is asked and in place of ADR-359 §3's masked field, **one dialog: `Dialogs.emailAndToken(title, sentence)`**, holding a field for the email, which shows what is typed and starts empty, and a masked field for the token, with **Publish** and **Cancel**. Its title is `Publish to Confluence`; its sentence:

`profile.yaml names no email for the Confluence account. Type the account's email, which is saved as confluenceEmail in the Profile window, and its API token, which is passed to this publish alone and kept nowhere:`

- **Cancelled, or with either field holding nothing but blanks, it saves nothing and starts nothing**, and `outcome` says `Publish is not started: the email and the API token were not both typed`.
- **Typed, the email, its blanks around removed, is saved as `confluenceEmail`** before anything starts, as ADR-383 §3 saves the parent's title: through `ControlPanelState.write`, holding the working directory's lock (ADR-295 §1), with the provenance ADR-343 §2 fills in, `set in the control panel` for a key the file stated without one. The window checks nothing of its form, as the Profile window checks none (ADR-330 §5's checks hold no rule for it). **A save refused** (the file not read, or not written) starts nothing, `outcome` holding the refusal; an email written meanwhile by another program is overwritten, not refused (Known limits).
- **Saved, the files are asked for again** (`Cockpit.loadFiles`, §4), **and the publish is started with the token typed**, as ADR-359 §3 starts it. The child reads the email from `profile.yaml`, where it now stands; the next Publish finds it there and asks for the token alone.
- **The token is what ADR-359 §3 has it**: passed to that child alone and kept nowhere. The dialog clears both fields as it closes.

**The email is never saved into a working directory whose first snapshot since its choice is not drawn**, Confluence's box being disabled then (§2).

**Where the email is stated, Publish asks for the token alone**, in ADR-359 §3's masked field and words, as before.

### 4. An edit unsaved in the Profile window

**The email is written into `profile.yaml` whatever the Profile window holds**, and the load that follows is any other load: where the Profile window holds an edit unsaved, ADR-389 §4's question is asked, *Save*, *Discard* or *Cancel*, and ADR-473 §1 and §2 hold of the form. **The publish starts whatever the answer**: the email it reads is in the file already, and the question settles the form alone.

- **An edit of another key** is saved by *Save*, dropped by *Discard*, and kept, unsaved, by *Cancel*, as at any load.
- **An edit of `confluenceEmail` itself** is a value the file changed since the form was drawn: *Save* is refused for it as ADR-330 §5 refuses one, `profile-outcome` holding the refusal and the form kept; *Discard* draws the email typed in the dialog. The publish carries the email typed in the dialog either way.

### 5. The jar, unchanged

**`ConfluenceSite` refuses as before.** The window's check stands before the jar's and not in its place: a profile changed between the snapshot drawn and the start, an address that is not a Cloud site's, and every publish typed on the command line are refused by the jar with ADR-359 §4's and ADR-372's lines.

### 6. The texts of the Profile window

The tooltips of `confluenceEmail` and `confluenceSpaceKey` in `profile-texts.json` say what the window does when each is empty: the email, that Publish asks for it with the token and saves it; the space, that Confluence's box beside Publish cannot be ticked and the line beside it names the setting. `confluenceBaseUrl`'s *"Left empty, Publish to Confluence cannot start"* and the parent's *"If both or neither are filled in, Publish sends nothing and tells you to fix it"* stand.

### 7. The modules, and run ids

**In `io.algernon.vespera.ui`** alone: `ConfluenceValuesCheck`, `Cockpit`'s Publish and its boxes, and `Dialogs.emailAndToken`. No module of the jar changes: **no run id moves**, and no pass is owed.

## Alternatives refused

- **(a) for every value, the email among them**: Confluence's box disabled until the email is set in the Profile window. It ends the token typed for nothing, but sends the operator to another window for the one value they type from memory, and the dialog that asks for the token is open at that moment.
- **(b) for every value**: the dialog asking for the site, the space and the parent too. Each is looked up in Confluence, and the parent is one of two keys, never both; a dialog that opens to ask for a token is no place to get them right.
- **Publish disabled, not the box**: a publish to the website would wait on Confluence's values, which it does not read (ADR-333 §6).
- **The reason in the box's caption alone**: the operator learns why only by resting the pointer on a disabled box; Add says why it is disabled in a line (ADR-435 §9).
- **`profile.yaml` read again as Publish is pressed**: a read of a file on the toolkit's thread, against ADR-469 §2, for a race the jar's refusal still answers (§5).
- **The jar's class linked from the window**: ADR-285 §3.
- **The email held for this publish alone and not saved**: the next Publish would ask again, and the publish typed on the command line would not find it; ADR-359 §1 has it a plain value of the profile.

## Consequences

- **No token is typed for a publish that will refuse for a value missing from the profile as the window drew it.**
- **Publish to Confluence with no email in the profile takes one dialog, and the email is in the profile from then on.**
- **The confluence box can be disabled**, with a line saying why; until the site, the space and the parent are set, a publish delivers the other destinations ticked.

## Known limits

- **The address is not checked for form** (§1): a `confluenceBaseUrl` that is no Confluence Cloud site's is refused by the jar after the token is typed, as before. The Profile window's Save does not refuse one either.
- **A profile changed by another program between the snapshot drawn and Publish pressed** is checked as drawn; the jar refuses what it finds missing (§5).
- **The dialog's email field starts empty**, not with an email the Profile window holds unsaved.
- **The email's save reads `profile.yaml` on the toolkit's thread** (§3), as ADR-383 §3's save of the parent's title does, though the refused alternative of reading it again as Publish is pressed cites ADR-469 §2 against such a read: the save reads what the file states for `confluenceEmail` to fill in its provenance, a read the publish then waits on.
- **A profile not in the window's form states nothing to the window** (§1), though the jar may read it: Confluence's box is disabled and the line says the site, the space and the parent *are not set* where the file states them. The Profile window shows the file not in form and offers its repair (ADR-330 §6); once repaired, the next snapshot draws the box by the values stated.
- **The email's save passes no value drawn** to `ProfileEdit.refusalOfSave`, as the title's save passes none: an email another program wrote into `profile.yaml` since the snapshot drawn is overwritten with the one typed, not refused. No refusal for *the file changed beneath it* ever fires for the email; a save is refused only where the file cannot be read or written, or `ProfileEdit.refusalOf` refuses the value.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.aMissingEmailIsAskedWithTheTokenAndSavedBeforeTheChildStarts` | §3: a profile naming the site, the space and the parent and no email, Confluence ticked, Publish pressed: one dialog asks for the email and the token, in its title and sentence, and no masked field alone; `profile.yaml` then states the email typed, `set in the control panel`, its other values as written; the child, reading `profile.yaml` as it starts, finds the email there and the token in its environment; no file holds the token |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.cancelledOrAnsweredWithBlanksTheDialogSavesAndStartsNothing` | §3: cancelled, the email blank, then the token blank: each time no child is started, `outcome` says the two were not both typed, and `profile.yaml` is byte for byte as written |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.aMissingBaseUrlDisablesTheBoxSayingWhyAndPublishAsksNothing` | §2: a profile naming the space, the parent and the email and no site: Confluence's box disabled and not ticked, the line naming `confluenceBaseUrl` and the Profile window; Publish pressed asks nothing, starts nothing, and says no destination is ticked |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.noProfileNamesTheThreeKeysAndAParentNamedTwiceIsSaidSo` | §1, §2: a working directory with no `profile.yaml`: the line names the site, the space and the parent, not the email; a profile naming every value and the parent both by id and by title: the line says so |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.theBoxIsEnabledAndTickedOnceTheProfileWindowSavesTheSite` | §2: the site saved in the Profile window, the box is enabled and ticked and the line hidden |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.aBoxDrawnAgainBetweenTwoSnapshotsIsDisabledAsItIsDrawn` | §2: no `profile.yaml`, the latest deliverable drawing Confluence and the website and an earlier one the website alone; the earlier chosen, then, in one action on the toolkit's thread, the choice cleared, the box read and Publish pressed: the box drawn again is disabled and not ticked, the line names the three keys, nothing is asked and no child starts |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.aChoiceOfAnotherWorkingDirectoryAsksNothingAndSavesNothingBeforeItsFirstSnapshot` | §2, §3, ADR-469 §8: working directory A stating the site, the space and the parent and no email, B stating all four; A drawn, the box enabled and ticked; in one action on the toolkit's thread, B chosen in the list, the box read and Publish pressed: the box disabled and not ticked, the line hidden, no dialog asked for the email and the token, and B's `profile.yaml` byte for byte as written |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.theWebsiteAloneIsPublishedAskingNothingWhileConfluencesBoxIsDisabled` | §2: no profile, the website ticked, Publish pressed: nothing asked, a child started with no token |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.anEditUnsavedInTheProfileWindowIsAskedAboutAndThePublishStartsWhateverTheAnswer` | §4: the Profile window holding an edit of `confluenceRootTitle` unsaved, the email typed in the dialog: ADR-389 §4's question asked once, answered Cancel; the email saved, the root title not, the form still holding the edit, and the child finding the email |
| `ui.PublishChecksTheConfluenceValuesBeforeTheTokenTest.anEditOfTheEmailUnsavedIsRefusedBySaveAndDiscardDrawsTheEmailTyped` | §4: the Profile window holding an edit of `confluenceEmail` unsaved, the email typed in the dialog and ADR-389 §4's question answered Save: `profile-outcome` names the refusal, the form still holds the edit, and the child finds the email typed in `profile.yaml`; at the next load, answered Discard: the form draws the email typed |
| `publish.confluence.TheWindowAndTheJarCheckTheConfluenceValuesAlikeTest.everyProfileOfATableIsCheckedAlike` | §1: for each of 243 profiles, each of the five values none, blank or set, the jar's answer is the window's |

The child that reads the email is `ui.AnEmailCheckingChildForTests`, a jar of the tests' own, as `ATitleCheckingChildForTests` is.

### Tests that change

| Method | What happens |
| --- | --- |
| `ui.PublishToConfluenceAsksForTheTokenTest.theTokenTypedReachesTheChildAndIsWrittenNowhere` | the working directory's `profile.yaml` names every Confluence value, so that the box is enabled; its claims stand |
| `ui.PublishToConfluenceAsksForTheTokenTest.aTitleNamingNoPageAsksForAnotherSavesItAndPublishesAgain` | the profile also names the site and the email; the claim of what `profile.yaml` states names them too; its other claims stand |
| `ui.PublishToConfluenceAsksForTheTokenTest.aTitleNamingSeveralAsksTooAndCancelOrBlanksSaveAndStartNothing` | the profile also names the site and the email; its claims stand |
| `ui.TheArchitectureWindowTest.aPublishLightsTheDestinationsItWasStartedWithAndNoBoxTickedSince` | the working directory's `profile.yaml` names every Confluence value, so that Confluence's box is enabled and ticked; its claims stand |

## What the implementation owes

- `ConfluenceValuesCheck`: a public record of `io.algernon.vespera.ui`, `missing()` and `parentNamedTwice()`, `public static of(String baseUrl, String spaceKey, String folderId, String folderTitle, String email)` and a package-private `of(Map<ProfileKey, ProfileEdit.Stated>)`; the line of §2 where the box is disabled, and whether the email alone is missing.
- `Cockpit`: at each snapshot drawn, Confluence's box disabled and not ticked, or enabled and ticked as it is enabled, by §1 from `snapshot.files().stated()`, and `confluence-missing` shown with §2's line or hidden; and the same as the box is drawn between two snapshots, by the earlier deliverables' choice (`drawDestinations`), from the values the last snapshot drew; as another working directory is chosen (`clearTheWorkingDirectorysPanes`), the box disabled and not ticked, `confluence-missing` hidden, and the values held for the check (`statedNow`) dropped, until the first snapshot of the choice is drawn; `begin`, for a publish with Confluence ticked and the email missing, asks `Dialogs.emailAndToken` in place of `Dialogs.masked`, saves the email as `saveTheTitle` saves the title, calls `loadFiles` and starts the publish with the token. Kept to the Publish row's boxes and the token's dialog.
- `Dialogs.emailAndToken(String title, String sentence)` returning `Optional<Dialogs.EmailAndToken>`, a record of `email` and `token`; empty where cancelled. `Dialogs.NONE` answers empty. The dialog is themed as every dialog of the window (ADR-381 §1) and clears its fields as it closes.
- `profile-texts.json`: §6's two tooltips.
- Each javadoc cites this record where it implements it.
- The tests above passing.

## What this does not decide

- **Whether the window checks the site's address for form** (Known limits).
- **Whether the Profile window's Save refuses an address that is no Cloud site's.**
- **Whether a profile not in the window's form gets a line of its own**, pointing to the Profile window's repair, in place of §2's *are not set* (Known limits).
