# ADR-484 — A publish may name a deliverable folder, and sends its rendering as it stands, judged by the folder's own files

> **Partly amended — see [ADR-486](0486-earlier-deliverables-lists-a-deliverable-folder-no-kept-report-names-and-publish-names-it-by-its-folder.md).** Of §7, its Keeps line's *the window lists rows read from the kept copies alone*, its Consequences' *The window does not offer it* and the first bullet of *What this does not decide*: Earlier deliverables lists each folder under the working directory's `deliverable` folder, and the deliverable root in use, whose marker names a generation run no kept report reached, and Publish starts `publish --deliverable <folder>` for it after ADR-439 §7's confirmation; `ChildCommand.ARGUMENTS`' row `publish deliverable` has the control `earlier-deliverables`. A folder whose run a kept copy says is not finished is still published from the command line alone. The rest of this record stands.

- **Date**: 2026-12-11
- **Status**: accepted on 2026-12-11.
- **Release**: minor
- **Decided**: by the operator on [#1015](https://github.com/algernon28/vespera/issues/1015), wanting to publish again a deliverable folder that stands whole in the working directory's `deliverable` folder and that no kept report names: that `vespera publish --deliverable <folder or generation run> --to <destinations>` sends that folder's rendering as it stands; that a generation run's id is looked for in the working directory's `deliverable` folder and at the deliverable root (ADR-334); that it is refused beside `--invocation`; that the folder's language is its page list's, as now; and that replacing an earlier tree follows [#1014](https://github.com/algernon28/vespera/issues/1014)'s rule, never without being asked. With no operator there to ask further, on the evidence of the records and the code, taking the fewest moving parts that leave every record true, this record's own: how a value is told to be a path or an id, and where an id is looked for (§1); that the generation run delivered is the one the folder's marker names (§1); that whether it is sent is decided by the rendering's own files, as every publish's is once its run is chosen, and not by the ledger (§2); the refusals and their words (§3, §4); that a deliverable whose generation step is not recorded finished is sent, with one line saying so, since the operator named its folder (§5); and that the window is unchanged, its listing of such folders left to a record of its own (§7).
- **Amends**: [ADR-393](0393-a-working-directory-is-named-for-its-corpus-root-and-day-chosen-from-a-list-and-publish-takes-what-the-last-run-reached.md) §7, *"a finished one alone is delivered"*: so it is still where no folder is named; a publish naming one by `--deliverable` delivers its rendering, its generation step finished or not (§2, §5). It carries a note at its head.
- **Amends**: [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §1, whose `--invocation` is no longer the one way to name an earlier deliverable: `--deliverable` names one by its folder, and the two are refused together (§1, §3); §5, *"A publish naming no invocation is ADR-393 §7's, unchanged"*: and naming no folder (§6); and its refused alternative *"`--run <generation run's id>`"*: the generation run's id is taken by `--deliverable`, as the name of the folder the operator reads on disk, and the jar still shows no run id the operator did not type (§1). It carries a note at its head.
- **Amends**: [ADR-479](0479-a-cluster-turned-down-once-is-asked-once-more-in-the-same-invocation-and-the-window-offers-only-what-publish-delivers.md) §4, in its reading and not its words: the run's closing line keeps *"This deliverable is not finished, so vespera publish refuses it."* word for word, and it is now true of a publish naming no folder, the one that takes what the run reached (§6); a publish naming its folder by `--deliverable` sends it (§5). `README.md` says so beside the line. §5 and §7, *"It is not published as it stands"*, its refused alternative *"Publish accepting a rendering whose drawing finished, whatever generation's completion"*, and its Keeps reading of ADR-308 §5 and ADR-319 §6, *"a publish sends only the rendering of a generation run whose step is recorded finished"*: so a publish still does where it names no folder; one naming a folder by `--deliverable` sends its rendering whatever generation's completion, saying so in a line where the ledger records it not finished (§5). It carries a note at its head.
- **Amends**: [ADR-333](0333-a-plugin-inside-the-jar-draws-one-rendering-and-delivers-it-to-one-destination-a-publish-names-its-destinations-and-the-website-is-refreshed-in-one-folder-and-served-on-loopback.md) §6, whose *"Each finds its own rendering"* is, where `--deliverable` is given, `<folder>/<plugin's name>` in the folder named (§2). It carries a note at its head.
- **Keeps**: [ADR-308](0308-vespera-publishes-the-confluence-rendering-to-the-operators-cloud-site-itself-on-an-explicit-publish-with-a-token-read-from-the-environment-alone.md) §5 and [ADR-319](0319-a-cluster-whose-answer-is-turned-down-the-last-two-times-it-is-asked-stands-without-writing-and-the-generation-step-finishes-with-it.md) §6, for a publish naming no folder. [ADR-333](0333-a-plugin-inside-the-jar-draws-one-rendering-and-delivers-it-to-one-destination-a-publish-names-its-destinations-and-the-website-is-refreshed-in-one-folder-and-served-on-loopback.md) §7 and §11: the website refreshed by digest, and a rendering whose `drawing.txt` does not say `drawn` refused in §11's line. [ADR-378](0378-each-deliverable-language-is-a-tree-of-its-own-its-titles-carrying-its-code-and-an-earlier-tree-taken-by-its-heading.md) §4: the page list of format 3 alone is read, naming its run and its language, an earlier format refused in words naming it. [ADR-480](0480-a-publish-takes-an-earlier-tree-only-where-its-root-page-is-titled-as-the-tree-and-leaves-any-other-as-it-stands.md): an earlier tree is taken only where its root page is titled as the tree. [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §4 and [ADR-047](0047-the-pipeline-never-blocks.md): the jar asks nothing before it replaces what is published. [ADR-276](0276-the-deliverable-is-drawn-at-a-root-the-operator-may-name-outside-the-corpus-root-and-the-seed-folder.md) §3 and [ADR-213](0213-each-rule-the-deliverable-is-written-by-has-one-class-and-the-cluster-key-the-citation-pattern-and-the-filename-stem-are-each-written-once.md): every tree carries its marker, and `DeliverableRoot` is the one class that reads it. [ADR-439](0439-a-publish-may-name-an-earlier-run-by-its-invocation-and-the-control-panel-lists-the-earlier-deliverables.md) §6 and §7 and ADR-479 §6: the window lists rows read from the kept copies alone. [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3: the report gains no field.
- **Settles**: [#1015](https://github.com/algernon28/vespera/issues/1015).

## Context

**What a publish reaches.** Naming nothing, it delivers the rendering of the generation run the last `vespera run`'s kept copy names in `arrivedAt` (ADR-393 §7); with `--invocation <id>`, that of the generation run an earlier invocation's kept copy names (ADR-439 §1). Either way the run must be named by a copy in `logs`, and its generation step recorded finished in the working store, or the publish refuses (ADR-479 §5). The window lists only rows read from those copies (ADR-439 §6, ADR-479 §6).

**What stays out of reach.** The unnamed root keeps a folder for every generation run, `<working directory>/deliverable/<generation run>/`, and nothing deletes one (ADR-103). A folder whose run no kept copy names, its `logs` gone or its run reached by no copy kept, cannot be published by either route, nor chosen in the window. Where its generation step is not recorded finished, ADR-479 §7's remedy is one `vespera run` arriving at the same generation run. A run's id is the hash of its stage's version, the configuration it consumed, its walk and the runs upstream of it (ADR-048): once a stage's version or a value it reads has changed, the next `vespera run` mints another generation run, and the folder can be neither finished nor reached.

**What the folder says of itself.** Its marker, `vespera-deliverable.txt`, names the working directory and the generation run that drew it (ADR-276 §3), and `DeliverableRoot` reads it. Each rendering's `drawing.txt` says whether its last drawing finished (ADR-333 §11). The Confluence publish reads the page list and refuses, before it sends any request, a list of another format, another generation run, a language that is none or a misshapen tree (`PageList.in`, ADR-378 §4), and a body not at its digest or a file not at its size (`Publisher.unlikeItsList`); the tree's language is the list's (`PageList.drawnIn`). The website's delivery holds each source to the size and digest its list names as it writes it (ADR-333 §7). None of this reads the ledger: the ledger chooses the run, and the rendering's own files decide whether it is sent.

## Decision

### 1. `vespera publish --deliverable <folder or generation run>`

**`--deliverable` names one deliverable folder, and the publish delivers, to each destination `--to` names or to Confluence where it names none, the rendering that folder holds.**

- **A value of a generation run's id's form**, `^[0-9a-f]{64}$` (ADR-048), is looked for first at `<working directory>/deliverable/<id>`, where that is a folder, as ADR-439 §3 has the unnamed root's tree stand; then at the deliverable root in use, `vespera.deliverable-root`, where one other than `<working directory>/deliverable` is named (ADR-276 §1, ADR-334 §1) and `DeliverableRoot.standingFor(<working directory>, <id>)` answers that its tree stands there. Found at neither, §3 refuses it.
- **Any other value is the folder's path**, made absolute against the current directory and normalised, wherever it lies: a deliverable root, a folder under `deliverable`, or one moved or copied elsewhere.
- **The folder is a tree**: its marker at its top, each plugin's rendering in `<folder>/<plugin's name>`.
- **The generation run handed to each destination is the one the folder's marker names**, in its `generation-run=` line, read by `DeliverableRoot` as every marker is: a marker that cannot be read or lacks either line is no marker (ADR-276 §3). The working directory the marker names is not compared with the one in use (Known limits).

**A generation run's id is taken and never shown.** It is the name of the folder the operator reads under `deliverable`; the jar writes it back only in §3's refusal of the id typed, and in no other line. ADR-098's rule, that the jar shows the operator no run id, stands.

### 2. What is delivered, and what decides it

**Each destination in turn, as ADR-333 §6 has it, is handed `<folder>/<plugin's name>` and the marker's generation run, once §4's checks pass, and decides as any publish's destination decides.** Nothing in the plugins changes:

- **Confluence** reads its values (ADR-359), then the page list, of format 3 alone, an earlier format refused in the words *"it is of format <n>, and this publish reads format 3"*, naming the marker's generation run, its language and its pages parents first (ADR-378 §4); then every body against its digest and every file against its size. Each refusal comes before its first request, so nothing is sent. The tree published is the page list's language's (`PageList.drawnIn`), and an earlier tree is taken only as ADR-480 has it.
- **The website** is refreshed from it as ADR-333 §7 has it, each source held to its size and digest as it is written.
- **Retrieval** sends nothing, as ADR-434 §8 has it.

**The jar asks nothing before it replaces what is published** (ADR-439 §4, ADR-047): naming the folder is the operator's asking.

### 3. The refusals before any destination

**Each is said once on standard error, whole, kept in the report as every refusal after the working-directory lock is (`Publish.refuse`), with no destination asked, no site and no folder touched.** The first comes after the destinations' names are checked and before ADR-439 §1's form of an invocation's id; the others as the folder is looked for.

| Where | Exit | The line |
| --- | --- | --- |
| `--deliverable` and `--invocation` are both given | 2 | `vespera publish takes --deliverable or --invocation, not both.` |
| an id found at neither place of §1, no root other than `<working directory>/deliverable` named | 1 | `vespera publish sent nothing: no deliverable folder <id> stands in <working directory>/deliverable. Name another, or publish without --deliverable.` |
| the same, a root other than it named | 1 | `vespera publish sent nothing: no deliverable folder <id> stands in <working directory>/deliverable or at <root>. Name another, or publish without --deliverable.` |
| a path that is no folder that is there | 1 | `vespera publish sent nothing: <folder> is no folder that is there. Name another, or publish without --deliverable.` |
| a value that is no path: not of the id's form, and refused by `Path.of` (`InvalidPathException`: on Windows a character among `<>:"\|?*`, and a NUL on any platform) | 1 | the line above, `<folder>` the value as typed |
| a folder whose marker is absent, cannot be read or lacks either line | 1 | `vespera publish sent nothing: <folder> holds no vespera-deliverable.txt naming the run that drew it, so it is no deliverable folder. Name another, or publish without --deliverable.` |

`<working directory>/deliverable`, `<root>` and `<folder>` are absolute and normalised, but for a value that is no path, whose `<folder>` is the value as typed, there being no path to make absolute; `<id>` is the value as typed. No refusal writes a stack trace.

### 4. Each destination of a folder named

**Where `<folder>/<plugin's name>` holds neither the plugin's list nor its `drawing.txt`, that destination is refused, and the next goes on**, exit 1:

```
vespera publish sent nothing to <name>: <folder> holds no <name> rendering. Name another, or publish without --deliverable.
```

and a bare publish, `vespera publish sent nothing: <folder> holds no Confluence rendering. Name another, or publish without --deliverable.` Where its `drawing.txt` does not say `drawn`, ADR-333 §11's line stands, word for word. Otherwise §2.

### 5. The ledger, and a deliverable not finished

**The ledger is not asked whether to deliver.** Where it lists the marker's generation run as a run of the stage `generation` whose generation step is not recorded finished, one line is written on standard output, once, after the line naming the report and before the first destination:

```
The deliverable at <folder> is not finished: it is sent as it was drawn, each group left unwritten saying so on its page.
```

It is no refusal: the exit code is the destinations', and the report keeps it nowhere, gaining no field. Where the ledger lists the run as finished, or does not list it, there is no such line.

**Why a deliverable not finished is sent here, where ADR-479 refuses it.** ADR-479 refused publishing an unfinished run's rendering because the next invocation arriving at that run writes what is missing and draws the tree again, so what was published would be replaced, and the clusters published as unwritten may then be written. That holds for a publish that chooses the run for the operator, and stands there (§6). A publish naming a folder chooses nothing: the operator names one tree on disk, the case being chiefly one whose run no `vespera run` will reach again (Context), so nothing will write what is missing. What is sent is what the folder holds, every page of a cluster with no synthesis doc saying why in its own sentence (ADR-174), and where a later run does finish the same generation run, publishing the folder again updates the same pages in place (ADR-328). The line says that it is not finished, so the operator is not left to infer it.

**No count of the clusters left unwritten is given.** The run's own closing line said it (ADR-479 §4), each page says it, and a count read here would be a query of the ledger `pipeline` does not hold, for a line that decides nothing.

### 6. Without `--deliverable`

**A publish naming no folder is as ADR-393 §7, ADR-439 and ADR-479 §5 have it, unchanged**, and refuses a deliverable not finished.

### 7. The window

**Unchanged.** Earlier deliverables lists rows read from the kept copies alone (ADR-439 §6, ADR-479 §6), and Publish never passes `--deliverable`. `ChildCommand.ARGUMENTS` gains one row, `publish deliverable`, its control none: *Never passed: a deliverable folder is named on the command line; the window publishes what Earlier deliverables lists (ADR-484 §7).*, so the table holds every option of the jar's model once (ADR-336 §2).

### 8. The modules, and run ids

`VesperaCommand.Publish` lies in `pipeline`, and the marker's reading in `deliverable`'s `DeliverableRoot`; no stage's version names either (ADR-222, ADR-274 §5), and `ChildCommand` lies in the control panel. **No run id moves.** No profile key is added, and the report gains no field. `confluence` and `website` are unchanged.

## Alternatives refused

- **A path alone, with no id.** The operator asked for both, and the id is the folder's own name under `deliverable`; typed alone it reaches the deliverable root in use too, where a path would have to be the root's.
- **Refusing a deliverable not finished under `--deliverable` too**, as ADR-479 §5 refuses it elsewhere. The folder the operator names is chiefly one no run can finish, so the refusal would leave it no way to be published, its remedy never to be met.
- **Deciding from the ledger whether the folder's run is finished, and refusing it then.** The same refusal by another road; and a folder whose run the ledger does not list could not be judged at all.
- **Writing a report copy that names the folder's run, so that `--invocation` reaches it.** A copy is written by its own invocation alone and never rewritten (ADR-362 §4); one made for another would be a false account.
- **Comparing the marker's working directory with the one in use.** A working directory is renamed by renaming its folder (ADR-393), and its markers then name a path no longer there; a folder of a renamed working directory would be refused, the case the option is for.
- **Counting the clusters left unwritten in §5's line.** See §5.
- **picocli's mutually exclusive options for `--deliverable` and `--invocation`.** Its refusal is picocli's words, not a line of the jar's kept in the report; ADR-439 §1 refuses an id's form in a line of its own, exit 2, and so does §3.
- **Listing such folders in the window in this record.** The list, its rows' words with no invocation to date them, the choice and the confirmation ADR-439 §7 asks all change; it is a record of its own (*What this does not decide*).

## Consequences

- **A deliverable folder no kept report names can be published**, by its path or its generation run's id, whether its generation step is finished or not.
- **The window does not offer it**; the command line does.
- **A deliverable not finished can reach Confluence and the website**, only on the operator's naming its folder, and with a line saying so.
- **`README.md`**'s commands and its publish paragraphs say what `--deliverable` does and refuses; its Earlier deliverables paragraph says a folder no run's report names is published from the command line. **`CONTEXT.md`**'s Publish entry says a publish may name a deliverable folder. **`docs/architecture.md`**'s CLI surface and §1.6's terminus say so.
- ADR-393, ADR-439, ADR-479 and ADR-333 carry a note at their heads pointing here.

## Known limits

- **The marker's working directory is not compared** (§1). A folder another working directory drew is published with this working directory's Confluence values and to its website, and §5's line is not said of it, this ledger listing no such run.
- **A page of a cluster with no synthesis doc says what was true as it was drawn.** In a folder whose run no `vespera run` reaches again, ADR-174's *"Running the same command again carries the writing on."* will not come true.
- **A tree with no marker is refused**, though its renderings stand.
- **A folder of another working directory lies outside this working directory's lock.** The Confluence publish holds every body to its digest before its first request (`Publisher.unlikeItsList`) and reads each body again as it sends its page; a run of that other working directory drawing the folder again in between could send a body unlike the list it was checked against.
- **How Windows hands the jar a quoted path ending in `\` is unmeasured.** Typed as `--deliverable "E:\…\6ea5…\"`, the `\"` may be read by the argument splitting as a quote kept in the value, and what follows run into it. Such a value is refused as no path (§3), `"` being among the characters `Path.of` refuses on Windows, or as no folder there; no test of the jar's launch on Windows holds which. Typing the path without its last `\`, or the run's id alone, avoids it.
- **The website's delivery writes as it goes** (ADR-333 §7): a source not at its size and digest stops it after the files before it are written, as for any publish. *Nothing sent on a refusal* holds of Confluence and of §3 and §4.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.pipeline.PublishNamesADeliverableFolderTest.aDrawnFolderNoReportCopyNamesIsDeliveredByItsPath` | §1, §2: a folder under `deliverable` and one elsewhere, no copy naming either, each delivered for the run its marker names, not the last run's, with no line of §5 for a finished run or one the ledger does not list |
| `…aDrawnFolderNoReportCopyNamesIsDeliveredToTheWebsite` | §1, §2: named by its id, no copy kept, the real website plugin refreshes the working directory's `website/` from the folder's rendering, byte for byte |
| `…aRunIdIsLookedForInTheDeliverableFolderAndThenAtTheRootNamed` | §1: an id under `deliverable` though a root is named, and an id at the root named whose marker names it |
| `…aDeliverableWhoseWritingIsNotFinishedIsSentWithALineSayingSo` | §5: a run whose generation step is not recorded finished, and that no kept copy names, is delivered, §5's line said once on standard output before the destination's own |
| `…aDrawingThatDidNotFinishIsRefusedAndNothingIsSent` | §4: `drawing.txt` saying `drawing`, ADR-333 §11's line whole, the publisher not asked, exit 1 |
| `…aPageListOfAnEarlierFormatIsRefusedNamingItAndNothingIsSent` | §2: a page list of format 2 refused in `PageList`'s line naming the format, no request reaching the site, exit 1 |
| `…aBodyNotAtItsDigestIsRefusedAndNothingIsSent` | §2: a body not at the digest its list names refused in the publish's line, no request reaching the site, exit 1 |
| `…aDeliverableAndAnInvocationNamedTogetherAreRefused` | §3: the line whole, exit 2, nothing asked |
| `…aFolderNotThereOrHoldingNoMarkerIsRefused` | §3: a path that is not there, and a folder holding a rendering and no marker, each the line whole, exit 1 |
| `…aValueThatIsNoPathIsRefusedAsTyped` | §3: `a\u0000b`, which `Path.of` refuses on every platform, refused in the line whole with the value as typed, exit 1, nothing else on standard error, the publisher not asked |
| `…aRunIdStandingNowhereIsRefused` | §3: an id found nowhere, with no root named and with one named whose marker names another run, each the line whole |
| `…aFolderHoldingNoRenderingOfADestinationIsRefusedForIt` | §4: a bare publish of a folder holding no `confluence/`, the line whole, exit 1 |
| `engine.pipeline.TheControlPanelAccountsForEveryArgumentOfTheJarsCommandsTest.everyOptionAndPositionalArgumentOfTheCommandTreeIsInTheControlPanelsTableOnce`, standing | §7: `publish deliverable` is in `ChildCommand.ARGUMENTS` once `--deliverable` is in the model |

`confluence.SiteThatTakesNoRequest`, of the test tree, is the publisher the two tests that must see no request reach the site use: the real `Publisher`, its values set, over a site in memory that writes down every request and answers `403`.

## What this does not decide

- **The window's listing of deliverable folders no kept copy names**: a row for each such folder under `deliverable`, marked as such, chosen to start `publish --deliverable <folder>`, with ADR-439 §7's confirmation. It changes `EarlierDeliverable`'s rows and words, ADR-479 §6's rule that a row is listed only where its copy says its run is finished, and Publish's choice and command; it is left to a record of its own, owed by [#1024](https://github.com/algernon28/vespera/issues/1024).
- **A count of the clusters left unwritten in §5's line.**
- **Naming a folder for `vespera run` or `vespera label`.**

## What the implementation owes

- **`VesperaCommand.Publish`**: the option `--deliverable`, `paramLabel` `<folder or run>`, its description saying it delivers the rendering in that folder as it stands, named by its path or by its run's id, in place of the last `vespera run`'s; cleared in `forgetPreviousInvocation`; §3's first refusal after the destinations' names and before the invocation's form, the others before `publishStarts`, each through `refuse`, a value `Path.of` refuses (`InvalidPathException`) caught and refused in §3's line with the value as typed; each destination through §4 and then `deliverRendering` with the marker's generation run; §5's line through `OperatorLines.info` after the line naming the report and before the first destination, read from `ledger.runs().listed()` and `finishedSteps()`; the class javadoc and the command's description.
- **`DeliverableRoot`**: a public `Optional<String> generationRunOf(Path tree)`, the generation run the tree's marker names, read by `markerOf`, so the marker's rule stays in one class.
- **`ChildCommand.ARGUMENTS`**: §7's row.
- Nothing else: `Publisher`, `PageList`, `WebsiteDelivery`, `EarlierDeliverable`, `Cockpit`, `ControlPanelState` and `InvocationReport` are unchanged.
