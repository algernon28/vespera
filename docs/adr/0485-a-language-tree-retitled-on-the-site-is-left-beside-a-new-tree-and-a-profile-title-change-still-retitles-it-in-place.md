# ADR-485 — A language's tree retitled on the site is left beside a new tree, and a title changed in the profile still retitles it in place

- **Date**: 2026-12-11
- **Status**: accepted on 2026-12-11.
- **Release**: patch
- **Decided**: by the operator on [#1018](https://github.com/algernon28/vespera/issues/1018): a profile title change retitles the language's own tree in place, as ADR-398 §6 has it (case 1); the language's own tree whose root page was retitled on the site is left, and a new tree is made beside it (case 2); retitling that root page back to the tree's title, before publishing, asks the publish to keep updating it (question 3); and, Confluence's titles being unique within a space, the left tree is freed and each page under its root page has the root page's title added to its own, so the new tree's pages can take their titles. This record's own: the title sent kept in the page's property (§1), how a publish tells the two cases (§2), what freeing writes and in which order (§3), the stops before any write (§4), the line (§5) and the tests.
- **Amends**: [ADR-328](0328-the-confluence-rendering-is-one-tree-updated-in-place-by-each-publish-its-pages-keyed-and-titled-by-their-place-with-no-run-id-and-a-page-it-no-longer-has-moved-to-the-trash.md) §2, the property's value, which gains `title` (§1). It carries a note at its head.
- **Amends**: [ADR-398](0398-the-confluence-root-pages-title-is-a-profile-value-vespera-and-its-code-by-default-and-a-change-retitles-it-in-place.md) §6, *a changed title retitles the tree in place*: it holds for a title changed in the profile, and a root page retitled on the site is left (§2). It carries a note at its head.
- **Amends**: [ADR-378](0378-each-deliverable-language-is-a-tree-of-its-own-its-titles-carrying-its-code-and-an-earlier-tree-taken-by-its-heading.md) §2, a language's tree found by its label and key whatever its root page's title: a tree found so whose root page was retitled on the site is freed and left (§3). It carries a note at its head.
- **Keeps**: [ADR-480](0480-a-publish-takes-an-earlier-tree-only-where-its-root-page-is-titled-as-the-tree-and-leaves-any-other-as-it-stands.md) whole: a freed tree is an earlier tree of ADR-328's form, left as ADR-480 leaves one and taken as it takes one; ADR-398 §3, the title a publish gives its tree; ADR-328 §5, the trash step; ADR-320 §3 and ADR-328 §7, titles checked before any write; [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no run id moving.
- **Settles**: [#1018](https://github.com/algernon28/vespera/issues/1018).

## Context

A root page's property holds its key and the digest of the body sent, not the title sent (ADR-328 §2), so a publish cannot tell a title changed in the profile from a root page retitled on the site: both are "the page keyed `<code>:root` holds a title other than the tree's". ADR-480 left both undecided, naming #1018.

The pages under a language's root page are titled `<text> (<place> · <code>)` (ADR-378 §1), whatever the root page's title. Confluence's titles are unique within a space (ADR-320 §3), so a tree left as it stands holds every title the new tree's pages need, and the new tree could make none of them.

## Decision

### 1. The title sent is kept in the property

**The property's value holds `title` beside `key` and `bodySha256`: the title the publish last sent the page**, on creating it and on sending its body. A page whose digest and title are unchanged but whose property holds no `title`, or another, has its property alone written, and counts as unchanged. A property that holds no `title`, which an earlier version wrote, is read as holding the page's present title.

### 2. How a publish tells the two cases

Where the label's search finds the page keyed `<code>:root` (ADR-378 §2):

| Its title on the site | Its property's `title` | What the publish does |
| --- | --- | --- |
| the tree's title | any | updates the tree in place, as before; this is how the operator asks to keep a tree retitled on the site: by retitling it back before publishing |
| another | none, or the same as the page's | the title was changed in the profile: the tree is retitled in place (ADR-398 §6) |
| another | another than the page's | the root page was retitled on the site: the tree is freed and left (§3), and the publish goes on as where no page is keyed `<code>:root`, ADR-480 §3, making its tree beside it |

The comparison comes first: a tree left is not checked to stand under the parent named, as it is not updated.

### 3. Freeing the left tree

**Every page of the language's tree, those found by the label `vespera-<code>` and a key `<code>:<place>`, is freed, the root page last:**

1. a page under the root page whose title does not already end in ` · <root page's title>)` is sent its own body again, read from the site, under its title with ` · <root page's title>` put before its closing `)`, or ` (<root page's title>)` appended where it has none, with its version plus one; the root page keeps its title;
2. it is labelled `vespera`;
3. its property is keyed in ADR-328's form, `root` or `<place>`, its digest and title kept, the new title where it was retitled;
4. the label `vespera-<code>` is taken off; one gone already is no stop.

A freed tree is an earlier tree of ADR-328's form: each later publish writes to none of its pages, and, as ADR-480's *Consequences* has it, once the language's tree stands no earlier tree is looked for, so taking it back means the new tree's root page is first moved away from the parent or to the trash and the freed root page titled as the tree. Nothing of it is moved to the trash (ADR-480 §6). A freeing stopped part way is finished by the next publish, the root page being freed last, and a title already ending so is not sent again.

### 4. What stops it before any write

Before any write, by reads alone, with the titles of ADR-328 §7:

- a new title longer than Confluence takes (`ConfluenceTitles.LONGEST_TITLE`): `the page <title> of the tree <root page's title>, retitled on the site, would take a title of <n> characters, and Confluence takes at most <limit>. Give its root page a shorter title, and publish again`;
- a page of the space already titled as a new title: ADR-320 §3's line naming that title, `a page titled <title> stands in the space and is not the page <key> of this rendering, so it was left as it stands`.

A page of the tree being freed holding a title the new tree's pages take is not a page that stops the publish, nor one it labels, since it is retitled before they are made.

### 5. What it says

Before the first page, where a tree is freed:

`the tree <root page's title> was retitled on the site from <the title sent>, so it is left beside the tree <the tree's title>: its <n> pages are kept as an earlier publish's, and each page under its root page has · <root page's title> added to its title`

The closing line is unchanged.

### 6. The modules, and run ids

`confluence`'s `ConfluenceApi` (the property's `title`) and `Publisher` change. No stage's version names `confluence` (ADR-320 §7, ADR-222): **no run id moves** and the page list is drawn as before.

## Alternatives refused

- **A new tree beside the one retitled, with no write to it**: its pages hold the titles the new tree's pages take, and titles are unique within the space.
- **Stopping the publish before any write**, for the operator to retitle the root page back or remove the tree: what the operator asked for is a new tree beside.
- **Making the new tree's pages' titles differ instead**: every title of every tree would change for a case only one tree is in.
- **A new tree for a title changed in the profile too**: the readers' addresses, comments and watchers would be lost for the operator's own act on their own tree.
- **Keeping the title sent in the working directory**: a publish from another working directory would not have it.

## Consequences

- **The first publish after the upgrade** writes each page's property once, its `title` added, counting the page unchanged.
- **A root page retitled on the site before the upgrade** holds a property with no `title` and is retitled back, as before; from the first publish on, it would be left.
- **ADR-328, ADR-378 and ADR-398 carry a note at their head** pointing here.

## What this does not decide

- **A freeing stopped between its label and its key**: a page holding both labels, or the earlier label alone with its new key, is no page of the language's tree and is left so.
- **A page under the root page that someone retitled on the site**: it is retitled from its present title, as §3 has it.
- **Anything on Data Center**, as ADR-308 §9.

## Tests

The publish's half against `StubConfluence`, tagged `confluence`, under a local `verify` (ADR-320 §6). Two tests answer the site in memory with no connection opened, untagged, so CI runs them.

| Method | What it holds |
| --- | --- |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aChangedRootTitleRetitlesTheTreeInPlaceAndMakesNoNewTree`, gaining a claim | the root page's property holds the title sent, the new one after the retitling (§1, §2) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aTreeRetitledOnTheSiteIsLeftBesideANewTreeItsPagesRetitledAndFreed` | an English tree published, its root page retitled `vespera_old` on the site: the publish goes to its end creating three pages; the earlier three keep their ids and bodies, the root page titled `vespera_old`, the others titled `Seeds (1 · en · vespera_old)` and `Payroll and leave (1.1 · en · vespera_old)`, all labelled `vespera` alone and keyed `root`, `1`, `1.1`; nothing is moved to the trash; §5's line is said (§2, §3, §5) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aTreeRetitledOnTheSiteIsLeftByEveryLaterPublish` | a second publish after that: no page created, every page of the left tree as it stood, no write naming one, and no line of it (§3) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aTreeRetitledOnTheSiteAndBackIsUpdatedInPlace` | the root page retitled `vespera_old` and back to `Vespera_en` before publishing: no page created, every page keeping its id, label and key (§2) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aRootPageWhosePropertyHoldsNoTitleIsRetitledInPlaceAndItsTitleKept` | the root page's property stripped of `title`, the page retitled `vespera_old`: the publish retitles it `Vespera_en` in place, nothing created, and its property then holds `Vespera_en` (§1, §2) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aNewTitleAPageOfTheSpaceHoldsStopsTheFreeingBeforeAnyWrite` | a page titled `Seeds (1 · en · vespera_old)` standing in the space: the publish stops with ADR-320 §3's line naming it, sending nothing but reads (§4) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.theFirstPublishAfterTheUpgradeWritesEachPropertyAloneCountingItsPageUnchanged` | every page's property stripped of `title`: the publish ends `0 created, 0 updated, 3 unchanged`, sends no body, its only writes three `PUT`s of a property, and each property then holds its page's title (§1) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aFreeingStoppedPartWayIsFinishedWithoutRetitlingAPageTwice` | the root page retitled `vespera_old` and the topic's page already titled `Seeds (1 · en · vespera_old)`: the freeing ends with all three pages freed, the topic's page sent no body, the group's page sent its body once (§3) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aNewTitleLongerThanConfluenceTakesStopsTheFreeingBeforeAnyWrite` | the root page retitled with 230 characters: the publish stops with §4's line naming the group's page and its 261 characters, sending nothing but reads, every page as it stood (§4) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aRootPageRetitledOnTheSiteIsFreedWhenTheProfilesTitleChangedToo` | the root page retitled `vespera_old` and the profile now giving `Hand-overs {language}`: the tree is freed, §5's line naming `Hand-overs en`, and the new tree made under that title (§2, §3, §5) |
| `confluence.PublishUpdatesOneTreeInPlaceIT.aTreeRetitledOnTheSiteUnderAnotherParentIsFreedAndNoStop` | the root page retitled `vespera_old` and a publish naming another parent than the one the tree stands under: no stop, the tree freed where it stands and the new tree made under the parent named (§2) |
| `confluence.ALanguageTreeRetitledOnTheSiteIsFreedTest.aRootPageRetitledOnTheSiteHasItsTreeFreedTheFirstWriteRetitlingAPageUnderIt` | in memory: a root page titled `vespera_old` whose property keeps `Vespera_en`: the first write retitles the page under it `Seeds (1 · en · vespera_old)`, and none before it creates a page (§2, §3) |
| `confluence.ALanguageTreeRetitledOnTheSiteIsFreedTest.aRootPageWhoseTitleItsPropertyKeepsIsRetitledInPlace` | in memory: a root page titled `Manual_en` whose property keeps `Manual_en`: the first write sends the root page's body under `Vespera_en`, in place (§2) |

## What the implementation owes

- `ConfluenceApi`: `Property` gains `title`; `property`, `createProperty` and `updateProperty` read and write it.
- `Publisher.Run.publish`: §2's comparison before the title checks, the freeing's reads and stops before any write, the pages being freed treated as absent by `titled`, the freeing's writes before `take`; `sendBody`: §1's title kept and the property alone written where only it differs; the line of §5.
- `Publisher`'s class javadoc, where it says how the tree is found.
