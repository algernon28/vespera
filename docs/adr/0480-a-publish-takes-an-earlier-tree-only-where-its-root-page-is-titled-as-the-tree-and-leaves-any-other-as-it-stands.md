# ADR-480 — A publish takes an earlier tree only where its root page is titled as the tree, and leaves any other as it stands

- **Date**: 2026-12-10
- **Status**: accepted on 2026-12-10.
- **Release**: patch
- **Decided**: by the operator on [#1014](https://github.com/algernon28/vespera/issues/1014), having seen a tree an earlier publish made, whose root page they had retitled `vespera_old` to keep it, taken by a publish whose tree is `vespera_it`: that a publish never replaces a tree the operator did not ask it to replace, and that a new top page title means a new tree beside the others. With no operator there to ask further, on the evidence of the records and the code, taking the fewest moving parts that leave every record true, this record's own: that an earlier tree is taken only where its root page holds, character for character, the title the publish gives its tree, which no root page an earlier version left holds until the operator gives it that title (§1); that giving it that title is how the operator asks, from the command line and the control panel alike, with no option and no question of the window's (§2); which pages are then looked at, in which order, and what stops (§3); that a tree drawn in another language is never taken, whatever its title (§4); the lines (§5); that the trash step keeps to the tree being published (§6); and the tests.
- **Amends**: [ADR-328](0328-the-confluence-rendering-is-one-tree-updated-in-place-by-each-publish-its-pages-keyed-and-titled-by-their-place-with-no-run-id-and-a-page-it-no-longer-has-moved-to-the-trash.md) §6, *"None: the publish makes the tree new. One: that tree is taken. … Two or more: the publish stops"* and its *"Why taken, and not left beside the new one"*: an earlier tree is taken only where its root page is titled as this tree, and every other is left as it stands beside the tree the publish makes (§1, §3); its line is §5's. It carries a note at its head.
- **Amends**: [ADR-378](0378-each-deliverable-language-is-a-tree-of-its-own-its-titles-carrying-its-code-and-an-earlier-tree-taken-by-its-heading.md) §5, *"Which is taken, every earlier tree being read first"*, its stop on a heading naming neither language for every earlier tree and its stop on two drawn in one language: the earlier tree whose root page holds this tree's title is the one looked at, its heading read, and the others are left whatever their heading, none read (§3, §4); and the head's *"the tree ADR-328 made is taken as the tree of the language it was drawn in"*, which holds only where its root page is titled as that language's tree (§1). §7's rows of an earlier tree left and taken are §5's here, and the closing line gains a clause. It carries a note at its head.
- **Amends**: [ADR-398](0398-the-confluence-root-pages-title-is-a-profile-value-vespera-and-its-code-by-default-and-a-change-retitles-it-in-place.md) §5, whose lines include *"the tree <its root page's title> an earlier publish made is taken as the tree <title>: …"*: that line is §5's here. It carries a note at its head.
- **Amends**: [ADR-320](0320-a-publish-sends-each-page-whole-its-files-before-its-body-before-it-creates-the-next-and-says-how-far-it-has-got.md) §4, the closing line, which gains the clause of an earlier tree taken (§5). It carries a note at its head.
- **Keeps**: ADR-378 §2, a language's tree found by its label `vespera-<code>` and its keys `<code>:<place>`, and §5's look-up of the tree's own root page by its title where it lost its label, before any earlier tree is looked for; ADR-378 §5's pages of a tree taken, those under its root page, the lower id of one key, the taking's writes and their order, the root page keyed last, and a taking stopped part way finished by the next publish; ADR-328 §6's stops at the parent's read and listing; ADR-378 §3 and §6, and ADR-328 §7, the titles checked before any write and a page no tree owns stopping the publish; ADR-328 §5, the removal to the trash; [ADR-398](0398-the-confluence-root-pages-title-is-a-profile-value-vespera-and-its-code-by-default-and-a-change-retitles-it-in-place.md) §3, the title a publish gives its tree, and §6, a changed title retitling the language's own tree in place; [ADR-308](0308-vespera-publishes-the-confluence-rendering-to-the-operators-cloud-site-itself-on-an-explicit-publish-with-a-token-read-from-the-environment-alone.md), a publish only on the operator's asking; [ADR-359](0359-the-publish-reads-its-confluence-values-from-the-profile-and-the-control-panel-passes-the-token-to-its-child-alone.md), the values a publish reads; [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §7, the window's confirmation before an earlier deliverable replaces what is published, unchanged; [ADR-316](0316-the-page-list-is-pages-json-in-confluence-each-page-keyed-by-its-run-and-place-with-its-parent-title-body-files-sizes-and-digests.md), the page list; [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no run id moving (§7).
- **Settles**: [#1014](https://github.com/algernon28/vespera/issues/1014).

## Context

**What the operator saw.** The parent held a tree an earlier publish made, whose root page the operator had retitled `vespera_old` to keep it. A publish whose tree is `vespera_it` made no tree beside it: it took it. Its pages were labelled and keyed as the Italian tree's, retitled and sent the new bodies, and the pages the new page list lacks were moved to the trash. They can be restored from Confluence's page history and its trash.

**Why it did.** `Publisher.Run.earlierTree` does what ADR-328 §6 and ADR-378 §5 decide. Where no page is keyed `<code>:root`, by its label or by the tree's title, the parent's children are listed and each one's property read; a child keyed `root`, the form ADR-328 made, or `<run>:root`, the form ADR-310 and ADR-316 made, is an earlier tree's root page, whatever its title or labels; its heading tells its language, and the one earlier tree of this language is taken: its pages labelled `vespera-<code>`, keyed `<code>:<place>` and freed of their earlier label, the root page last, then sent as this tree's, and the pages of the tree whose key the list does not hold moved to the trash (ADR-328 §5). The property decides; a title the operator changed protects nothing.

**What titles an earlier tree's root page holds.** An earlier version titled it `Vespera` (ADR-328 §1) or `Vespera <marker>`, twelve hexadecimal characters (ADR-310 §3). The title a publish gives its tree, ADR-398 §3's, always carries the language's code, two lower-case letters, `en` or `it`, after an underscore or where `{language}` stood; the default is `Vespera_<code>`. Neither earlier form holds `en` or `it`, and `Vespera_<code>` is neither earlier form, so a root page an earlier version left never holds the title a publish gives its tree until someone retitles it so.

**What a publish looks up already.** Where the label's search finds no root page, the page titled as the tree is looked up in the space, by reads alone: keyed `<code>:root`, it is the tree's own root page, which lost its label; keyed any other way, or not at all, it stops the publish before any write, *"a page titled <title> stands in the space and is not the page <code>:root of this rendering, so it was left as it stands"* (ADR-378 §5, ADR-320 §3). So today an earlier tree whose root page the operator retitled as the tree stops the publish, and one retitled anything else is taken.

**What the window knows.** The control panel lists the earlier deliverables of a working directory from its own files and asks before one replaces what is published (ADR-439 §7). It reads nothing of the site: what trees stand under the parent is known only to the publish, its child, once it has read the site.

**The two records' own reasons.** ADR-328 §6 took the earlier tree so the parent ends with one tree, the reader's links, comments and watchers kept, its files not sent again. ADR-378 kept that for each language, and stopped on a heading naming neither language and on two trees of one language, because a tree passed over would leave a second tree beside it. The operator now wants exactly that second tree, unless they ask otherwise.

## Decision

### 1. An earlier tree is taken only where its root page is titled as the tree

**A tree an earlier publish made, of ADR-328's form or ADR-310's, is taken as this language's tree only where its root page holds, character for character, the title the publish gives its tree** (ADR-398 §3), stands directly under the parent named, and its heading names this rendering's language (§3, §4). Every other earlier tree is left as it stands, every page of it, and the publish makes its own tree beside it, as it does where there is none.

So the case of #1014 makes a tree `vespera_it` beside `vespera_old` and writes nothing to any page of `vespera_old`; and an earlier tree no one retitled, `Vespera` or `Vespera <marker>`, is left beside the tree `Vespera_<code>` the first publish in each language makes.

### 2. How the operator asks

**The operator asks a publish to take an earlier tree by giving its root page, on the site, the title the publish gives its tree**, before the first publish of that language under that parent: `Vespera_it` by default for an Italian rendering, or whatever `confluenceRootTitle` or `VESPERA_CONFLUENCE_ROOT_TITLE` gives (ADR-398 §3). It is the same act from the command line and from the control panel, it names the one tree to be taken, and it is undone by retitling the page again before publishing.

**There is no option of `vespera publish` and no question of the window's for it.** `vespera publish`'s options and the control panel's Publish are unchanged (ADR-439 §7).

### 3. Which pages are looked at, in order

Where the label's search finds no page keyed `<code>:root`, the publish looks up the page titled as its tree in the space, by reads alone, as ADR-378 §5 has it. Then:

| The page so titled | What the publish does |
| --- | --- |
| keyed `<code>:root` | it is the tree's own root page, which lost its label, as ADR-378 §5 has it: labelled at its turn, and no earlier tree looked for |
| keyed `root` or `<run>:root`, `<run>` sixty-four hexadecimal characters, standing directly under the parent named, its heading naming this rendering's language | its tree is taken: its pages, the taking's writes, their order and a taking stopped part way are ADR-378 §5's |
| keyed so, standing directly under the parent, its heading naming the other language | the publish stops before any write, in ADR-320 §3's line naming the title, as for any page no tree of this language owns (§4) |
| keyed so, standing directly under the parent, its heading naming neither language | the publish stops before any write, with ADR-378 §5's reason, the language it was drawn in not being told |
| keyed so, standing anywhere else | the publish stops before any write, in ADR-320 §3's line naming the title |
| keyed any other way, or not at all | the publish stops before any write, in ADR-320 §3's line naming the title, as before |
| none | the parent's children are listed as ADR-328 §6 has it, every answer that stops there stopping here, and each child's property read; every earlier tree's root page among them is left as it stands, said in a line (§5); no page is taken, no heading read, and the publish makes its tree |

- **Its heading** is read as ADR-378 §5 reads it, of the one root page so titled, and a read answered with anything but `2xx` stops the publish before any write.
- **A left tree's heading is not read.** A heading naming neither language, or two earlier trees of one language under the parent, stop nothing: the publish takes neither, so neither's language matters to it.
- **Its pages are only those under its root page**, labelled with its earlier label and keyed in its earlier form, as ADR-378 §5 has it; a page of a left tree is never labelled, keyed, retitled, sent a body or moved to the trash.

### 4. A tree drawn in another language is never taken

**Whatever its root page's title, an earlier tree whose heading names the other language is not taken.** Titled as this tree, it is a page of the space this tree does not own holding one of the list's titles, and stops the publish before any write, as ADR-378 §6 stops any such page; titled any other way, it is left, as every earlier tree not so titled is (§3). So an earlier tree drawn in English and retitled `Vespera_it` stops an Italian publish and is left as it stands; to have it taken, it is published in English under the title an English publish gives its tree.

### 5. What it says

As rows of ADR-320 §4's table, in place of ADR-378 §7's rows of an earlier tree:

| When | Line |
| --- | --- |
| Before the first page, for each earlier tree left under the parent | `the tree <its root page's title> an earlier publish made is left as it stands: a publish takes an earlier tree only where its root page is titled <the tree's title>` |
| Before the first page, where an earlier tree is taken | `the tree <the tree's title> an earlier publish made is taken as this tree: its <n> pages are updated in place`, or `its 1 page is updated in place` |
| At the end, in the closing line, after the files' count and before ADR-328 §5's clauses of the pages removed and left | `; <n> pages of a tree an earlier publish made were taken into it`, or `; 1 page of a tree an earlier publish made was taken into it`, where a tree was taken |

ADR-378 §7's *"… was drawn in <the language's English name>, and is left as it stands for a publish in <that name> to take"* is said no more: a publish in that language leaves it too, unless its root page is titled as that language's tree. ADR-328 §5's rows, the pages moved to the trash, each removal's line and the closing line's count of the pages removed and left, are unchanged, so the closing line names a tree taken and counts the pages it moved to the trash.

### 6. The trash step keeps to the tree being published

**The pages moved to the trash are the pages of this language's tree whose key the list does not hold** (ADR-328 §5): those found by the label `vespera-<code>` and a key `<code>:<place>` (ADR-378 §2), and, where an earlier tree is taken, its pages once taken. A left tree's pages carry the label `vespera` or `vespera-<marker>` and keys of their earlier form, so none is among them, and none is asked for its children or sent a `DELETE`. The step itself is unchanged.

### 7. The modules, and run ids

`confluence`'s `Publisher` alone changes: where the earlier tree is found, which is taken and which left, the stops it no longer makes, and the lines. `ConfluenceApi`, `ConfluenceTitles` and `ConfluenceSite` keep their requests and their rules; `pipeline`'s `VesperaCommand` and the control panel are unchanged. No stage's version names `confluence` (ADR-320 §7, ADR-222): **no run id moves** and the page list is drawn as before.

## Alternatives refused

- **Taking the earlier tree whatever its title**, as ADR-328 §6 and ADR-378 §5 have it: it is what took `vespera_old`.
- **An option of `vespera publish`, `--replace <title or id>`, and in the window a question naming the tree, as ADR-439 §7 asks before an earlier deliverable replaces what is published.** The window knows its earlier deliverables from its own files; the trees under the parent are known only once the child has read the site. Naming one in a question would need the child to stop with an exit code of its own naming the tree, the window to ask, and a second child started with the option: a new option, a new exit code and a new dialog, for what the operator does on the site in one retitle, which is the same from both places and names the one tree.
- **Taking an earlier tree only where its title is the one an earlier version gave it**, `Vespera` or `Vespera <marker>`, the operator not having retitled it: a title no publish gives a tree now, so the operator who never touched it would still have it taken without asking.
- **Leaving every earlier tree, with no way to take one**: the operator who wants the pages' addresses, comments and watchers kept, ADR-328 §6's reason, would have none.
- **Stopping the publish wherever an earlier tree stands under the parent untitled as the tree, for the operator to choose**: the first publish in each language after an upgrade would stop, where the operator asked for a new tree beside.
- **Reading every left tree's heading, to name its language in its line**: the line would say nothing the operator acts on, and a heading naming neither would keep a publish from making a tree beside a tree it does not touch.
- **No listing of the parent's children where nothing is so titled**: the publish would leave the earlier trees unsaid, where the operator wants to know.

## Consequences

- **A publish writes to no page of a tree an earlier publish made unless its root page is titled as the tree being published.** The case of #1014 makes a new tree beside the old one.
- **An operator who upgrades** with a tree an earlier version made under the parent gets a new tree beside it on the first publish in each language, a line saying the earlier one is left. To keep its pages instead, its root page is retitled as the tree before that first publish; once the language's tree stands, no earlier tree is looked for (ADR-378 §5), so taking it then means the new tree's root page is first moved away from the parent or to the trash.
- **Fewer stops**: a heading naming neither language and two trees of one language stop a publish only where it would take one.
- **`README.md`**'s *A tree an earlier version published* and *What it tells you*, and **`CONTEXT.md`**'s **Publish** entry, say what §1 to §5 have.
- **ADR-320, ADR-328, ADR-378 and ADR-398 carry a note at their head** pointing here. ADR-328's and ADR-378's Tests rows naming the two methods of `PublishUpdatesOneTreeInPlaceIT` this record renames name them as renamed.

## What this does not decide

- **The language's own tree whose root page the operator retitled on the site.** It is found by its label and its key, whatever its title (ADR-378 §2), and the next publish retitles its root page to the tree's title, as ADR-398 §6 has a changed title retitle it, decided by the operator. A publish cannot tell a root page retitled on the site from a title changed in the profile: the page's property holds no title it was sent. Whether such a tree should be left and a new one made beside it is the operator's to decide, against ADR-398 §6, for a title changed in the profile and for a root page retitled on the site alike, on [#1018](https://github.com/algernon28/vespera/issues/1018); it is not decided here.
- **A taking stopped part way, after which its root page is retitled** or the tree's title changed: its pages the taking had set, labelled `vespera-<code>` and keyed `<code>:<place>`, are the language's tree's by ADR-378 §2, and are updated or moved to the trash as its pages, though their root page is left.
- **Other earlier trees under the parent where one is taken**: they are left, and no line names them.
- **A site that compares titles regardless of case.** A publish compares a title character for character, whatever the site answers to its search by title, so a root page whose title differs from the tree's only in case is not titled as the tree and stops nothing on the reads: an earlier tree's root page so titled is left, and said in §5's line, like any earlier tree not titled as the tree, and is never taken; the publish's first write is then the create of the tree's root page under its title, which meets whatever the site answers to a title differing from a page of the space's only in case. *Unmeasured*: whether Confluence Cloud refuses that create, and whether it answers a search by title regardless of case.
- **Anything on Data Center**, as ADR-308 §9.

## Tests

The publish's half against `StubConfluence` is in `PublishUpdatesOneTreeInPlaceIT`, tagged `confluence`, under a local `verify` (ADR-320 §6). Two tests answer the site in memory with no connection opened, untagged, so CI runs them.

| Method | What it holds |
| --- | --- |
| `confluence.AnEarlierTreeIsTakenOnlyUnderTheTreesTitleTest.anEarlierTreeTheOperatorRetitledIsLeftAndTheFirstWriteCreatesTheNewTreesRootPage` | an Italian tree of ADR-328's form under the parent, its root page retitled `vespera_old`, and a publish whose tree is `vespera_it`: the line says the earlier tree is left, and the one write the publish sends, before the site refuses it, creates `vespera_it` under the parent; no write names a page of the earlier tree (§1, §3, §5) |
| `confluence.AnEarlierTreeIsTakenOnlyUnderTheTreesTitleTest.anEarlierTreeTitledAsTheTreeSaveForCaseIsLeftAndTheFirstWriteCreatesTheNewTreesRootPage` | the same, its root page retitled `VESPERA_IT` and the site answering a search by title regardless of case: the earlier tree is left, said in the line, and the one write creates `vespera_it` under the parent (§1, §5; *What this does not decide*) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aTreeTheOperatorRetitledIsLeftWholeAndANewTreeIsMadeBesideIt` | the same against the stub site: the publish goes to its end creating three pages under the parent, titled, labelled and keyed as the Italian tree; every page of the earlier tree, one the list no longer has among them, holds the same title, body, version, labels, property and files as before; no write names any of them, and nothing is moved to the trash; no line says a tree is taken (§1, §5, §6) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.twoTreesAnEarlierPublishMadeInOneLanguageAreBothLeftAndANewTreeIsMadeBesideThem` | two English trees of ADR-310's form under the parent: an English publish goes to its end creating its own tree, says of each that it is left, and writes to no page of either (§3, §5) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.anEarlierTreeTitledAsTheTreeIsTakenByItsLanguageAndLeftByTheOther` | an Italian tree of ADR-328's form whose root page is titled `Vespera_it`: an English publish leaves it, saying so, and makes `Vespera_en`; an Italian publish takes it, ids kept, retitled, labelled `vespera-it` alone and keyed `it:`, its files not sent again, saying so before the first page and in the closing line (§1, §3, §5) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.anEarlierTreeOfTheOtherLanguageOrUnderAnotherParentTitledAsTheTreeStopsThePublishBeforeAnyWrite` | an English tree of ADR-328's form under the parent, and an Italian one under another parent, each with its root page titled `Vespera_it`: an Italian publish stops naming the title, sending nothing but reads, every page of the earlier tree as it stood (§3, §4) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.anEarlierTreeWhoseHeadingNamesNeitherLanguageStopsThePublishBeforeAnyWrite` | titled as the tree, such a tree stops the publish with ADR-378 §5's reason, nothing written; titled `Vespera`, it is left and the publish goes to its end making its tree (§3) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aTreeOfTheMarkersFormHeadedInEnglishIsTakenAsVesperaEnItsPlacesUnpadded` | an ADR-310 tree whose root page is titled `Vespera_en` is taken, its places read without their padding, with §5's line (§1, §5) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aTakingStoppedPartWayIsFinishedByTheNextPublishInItsLanguageTheRootPageKeyedLast` | as ADR-378 has it, the root page titled `Vespera_it` (§3) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aRootPagesBodyTheSiteWillNotGiveStopsThePublishBeforeAnyWrite` | as ADR-378 has it, the root page titled `Vespera_en` (§3) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aHeadingInMarkupWithANoBreakSpaceIsReadAsItsLanguage` | as ADR-378 has it, the root page titled `Vespera_it`, with §5's line (§3, §5) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.ofTwoEarlierPagesOfOneKeyUnderTheRootTheLowerIdIsTakenAndAPageOutsideTheTreeIsNot` | as ADR-378 has it, the root page titled `Vespera_it` (§3) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aParentsListingAnswered404StopsThePublishBeforeAnyWrite`, unchanged | the listing of the parent's children still stops the publish where it is answered `404` (§3) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.twoLanguagesAreTwoTreesUnderOneParentAndAPublishOfOneWritesToNoPageOfTheOther`, unchanged | the trash step moves the English tree's page alone (§6) |

## What the implementation owes

- `Publisher.Run.publish` and `earlierTree`: the order of §3, the earlier tree found by the page titled as the tree, the parent's listing only for §5's lines of the trees left, no heading read of a left tree, and the stops of two trees of one language and of a left tree's heading gone.
- `Publisher.Run.take` and `closingLine`: §5's lines.
- `Publisher`'s class javadoc and `package-info`'s, where they say how an earlier tree is found and taken.
