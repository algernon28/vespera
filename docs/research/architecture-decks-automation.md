# Keeping the architecture deck, the executive briefing and the architecture PNG in line with the tree

Research record for [#954](https://github.com/algernon28/vespera/issues/954): can `docs/Vespera-architecture.pptx`, `docs/Vespera-executive-briefing.pptx` and `docs/vespera_architecture.png` follow the architecture by a build or a workflow rather than by hand? It compares the issue's four options against its five constraints. Every claim is labelled with how it was found. Section 8 is a non-binding recommendation, and section 9 lists what the operator decides.

## Scope and method

- **MEASURED** means produced on 2026-12-14 by throwaway probes kept outside the repository and not committed. The tools were LibreOffice 24.2.7.2 headless, python-pptx 1.0.2, pptxgenjs 4.0.1, Node 22.23.5, poppler's `pdftoppm`, ImageMagick and git. The decks were measured as they stood at four commits: `745069f6` (18 November, the first time they were tracked), `add7db69` ([#948](https://github.com/algernon28/vespera/pull/948)), `b2de8cfc` ([#951](https://github.com/algernon28/vespera/pull/951), the same bytes as at `bad7c44`, the base of this record) and `bad7c44` itself. The tree's facts were read at whichever commit a row names.
- **SOURCE** means read off a file or page that owns the claim, linked where it is outside the repository.
- **NOT MEASURED** means not measured. **No PowerPoint was available.** The only PowerPoint rendering in the tree is `docs/vespera_architecture.png`, slide 4 of the architecture deck, so every comparison with PowerPoint here is against that one slide.
- The executive briefing is cited by slide number, shape name, version and count, and its prose is not reproduced.

---

## 1. What the three files are

**Both decks were generated, and their generator is not in the repository** (MEASURED). Each `docProps/core.xml` has `dc:subject` `PptxGenJS Presentation` and a creation time of 14 November 2026: 23:20Z for the architecture deck, 16:27Z for the briefing. No commit in the repository's history mentions pptxgenjs.

| | Architecture deck | Executive briefing |
| --- | --- | --- |
| Slides | 24 | 17 |
| Shapes, groups opened | 1,198 | 1,267 |
| Pictures | 129, 124 media parts of 1.5 MB | 93 |
| Slides with speaker notes | 24 | 15 |
| Charts | 1, the lines-of-Java bars on slide 23 | 0 |
| Last written by | a script. `docProps/app.xml` still says 23 slides and `core.xml` still says modified 14 November | PowerPoint, revision 17, `TotalTime` 1,037, last modified 4 December |
| Fonts | theme heading font Georgia, body font Arial | the same |

**Slide 4 exists three times** (MEASURED):

1. As vector shapes in the architecture deck.
2. As `docs/vespera_architecture.png`, 1,920 × 978 px, rendered by PowerPoint without the footer ([#951](https://github.com/algernon28/vespera/pull/951)).
3. As `ppt/media/image58.png` on the briefing's slide 17, a separate raster of 2,960 × 1,200 px that shows the diagram without its title.

Of the tracked text files, only `.gitignore` names any of the three, and it names them only to ignore PowerPoint's lock files.

**History** (SOURCE: `git log`): the files were added in `745069f6` (18 November), untracked in `7f5d53f8` (19 November), and tracked again by #948 and #951 (6 December).

## 2. Which facts follow the tree, and which drifted

**The probe** (MEASURED) is a Node script with no dependency. It reads each slide's XML in `presentation.xml`'s order, using a zip reader over `node:zlib`. It derives each fact from the tree and compares the two. It makes 66 comparisons in about 90 ms.

| Fact | Where the decks state it | Derived from | At `bad7c44` |
| --- | --- | --- | --- |
| Module count and names | Architecture deck: slides 1–3 ("twelve"), the grids on slides 3 and 8, "N OF 13" on slides 9–21, and the speaker note on slide 21 | the `@ApplicationModule` ids in the `package-info.java` files under `engine` and `publish` (12) | agrees |
| Job step count | Architecture deck: slides 3 and 20 ("fifteen"). Briefing: speaker note on slide 2 | the `.start(...)`/`.next(...)` chain in `VesperaJobConfiguration` (15) | agrees |
| Declared dependency exceptions | Architecture deck, slide 8 | each module's `allowedDependencies` other than `ledger`, with `pipeline` left out | agrees |
| Stack versions | Architecture deck: slide 5, 8 rows. Briefing: slides 14–16, 9 rows | `pom.xml` (`java.version`, the parent, `spring-ai.version`, `spring-modulith.version`, `picocli.version`, `javafx.version`) and `compose.yaml`'s image tags | agrees for every row the files name |
| Models | Architecture deck, slide 5 | the two `model:` keys in `src/main/beside-the-jar/application.yaml` | agrees |
| Verdicts in the stage table | Architecture deck, slide 7 | the constants of `VerdictKind` | agrees |
| Paths and sections on "Source:" lines | Architecture deck, slides 3–8, 22 and 24 | whether each named file or `docs/architecture.md` section exists | **disagrees**: slide 5 cites `src/main/resources/application.yaml`, which has not existed since the file moved under `src/main/beside-the-jar/` on 15 November |
| ADR count, commits, lines of Java, "as of" date | Architecture deck, slide 23, and its chart | the files under `docs/adr`, `git rev-list --count`, and `wc -l` over `src/main` and `src/test` | **disagrees**: 442 against 479 files, 798 against 855 commits, 86k/134k against 91k/151k, and 5 December against 13 December |

**Three rows cannot be derived from a file:**

- Spring Batch 6.0.5 and SQLite 3.53.2 (briefing, slide 14) come from Boot's managed versions. `./mvnw dependency:list` resolves them as `spring-batch-core 6.0.5` and `sqlite-jdbc 3.53.2.1`, but only with network or a warmed cache. An offline build with a cold cache could not resolve them.
- LibreOffice 7.1.8 (briefing, slide 16) is in no file: `docker/docling-serve/Containerfile` names the packages, not their versions.

**The derivation reproduces the hand-counted figures, and the figures were stale on the day they were written** (MEASURED). At `add7db69`, the chart's 86 and 134 equal the derived thousands of lines. The deck's 442 records and 798 commits, against 443 and 807 at that commit, were taken earlier the same day: at the end of 5 December, main held 443 records and 806 commits.

### Replaying the deck of 18 November against main, day by day (MEASURED)

| Day, main's last commit | What the probe reports, leaving out slide 23 and the cited paths |
| --- | --- |
| 14 November, `c03a4f1b` | The probe could not run: `application.yaml` was not yet under `beside-the-jar`. A moved file stops the check loudly rather than silently. |
| 15 November, `63f4229c` | Red: "sixteen" steps on slides 3 and 19, and `translation-of` in the stage table, which is no longer a verdict ([ADR-392](../adr/0392-vespera-finds-no-translation-sets-the-translation-step-its-verdict-its-report-and-its-two-profile-keys-go.md)). |
| 20 November, `c1013b39` | All of the above, and also: "eleven" modules on slides 1–3, `retrieval` missing from both grids, slide 8's exceptions, and "OF 12" on all 12 component slides ([ADR-434](../adr/0434-the-profiles-outputs-choose-what-stage-6b-draws-and-a-retrieval-plugin-draws-records-and-vectors-into-a-jsonl-file.md)). |
| 21 November to 5 December | The same. |

A check like this would have gone red on 15 November, three days before the deck was first committed. The deck was stale when it arrived.

### What the fact check does not catch (MEASURED)

**Of the six drifted claims the issue lists, the fact check catches three:** eleven modules, sixteen steps, and translation detection.

**The other three are prose:**

- "sidecars", the word [ADR-433](../adr/0433-docling-and-ollama-are-containers-where-vespera-runs-them-and-never-sidecars-and-the-earlier-names-are-still-honoured.md) retired;
- seed partitions;
- one command per working directory.

A list of words (`sidecar`, `seed taxonomy`, `translation`, `seed partition`) flags the first two on slides 3, 4, 5 and 7 of the deck of 18 November. The third is not a word at all.

**Such a list conflicts with a recorded decision** (SOURCE). `CONTEXT.md`'s `_Avoid_` lists already carry *sidecar*, *seed partition* and *taxonomy*. But [ADR-122](../adr/0122-the-vocabulary-binds-our-names-not-the-prose-rendered-for-an-outside-reader.md) says those lists bind names of ours and not prose for "anyone else handed an artifact rather than the repository", and that "nothing enforces this mechanically, and that is chosen rather than deferred". Both decks are handed to readers outside the repository.

**Speaker notes carry facts too** (MEASURED): "twelve" in the architecture deck's note on slide 21, and "quindici" in the briefing's note on slide 2. A check can read them without writing them.

## 3. Can shapes be addressed for template plus data? (MEASURED)

**Most shape names are pptxgenjs's positional `Text N`, not names of meaning.** On every slide, the title, subtitle and source line are all named `Text 0`, three to a slide, and are told apart only by placeholder index (100, 102, …).

**About a quarter of the fact-bearing shapes share their name.** In the architecture deck, 241 shapes carry a fact (a module name, count, version, date or source line). 173 have a name unique on their slide and 68 share it. Besides the `Text 0` placeholders, the shared names fall wherever #948 added `retrieval`, which carries a neighbour's name, as a copied shape would:

- slide 3: `Text 29` is both `website` and `retrieval`;
- slide 8: `Text 22` is both `website` and `retrieval`;
- slides 9–21: in each component slide's small grid, `retrieval` shares its name with `confluence`.

In the briefing, 10 of the 14 version and date shapes are all named `name`.

**Every fact can be replaced by matching its text.** All 94 fact occurrences in the architecture deck, and all 13 in the briefing, lie inside a single text run, so replacing a run's text works. But 36 of the 94 sit inside a sentence, for example a slide's subtitle. Filling them in from data edits prose.

**Whether each tool keeps the deck intact:**

| Tool | Result |
| --- | --- |
| python-pptx | Round trips preserve both decks: no part's content changes (243 of 243, 148 of 148). Changing two figures on slide 23 changes one part. The output's content is deterministic but its bytes are not: the zip entries carry the save time, so two round trips give different SHA-1s. |
| pptxgenjs 4.0.1 (option 1) | `objectName` gives shapes names of meaning. Two runs of one generator differ in `docProps/core.xml`, where creation and modification are set to the current time, and in the zip dates. |
| LibreOffice, as a writer | A `.pptx` → `.pptx` round trip of the architecture deck rewrote 115 parts, added 89 and removed 128, and cut the file from 1.62 MB to 0.82 MB. LibreOffice can render the decks; it cannot be the tool that writes them. |

## 4. What a rewrite costs in git (MEASURED)

Each row packs the two versions together with `git pack-objects --window=250` and reads, from `verify-pack`, how many bytes the delta takes.

| Change | Parts whose content changed | Bytes stored for it |
| --- | --- | --- |
| python-pptx round trip of the architecture deck | 0 (all 243 re-dated) | 7,460 |
| python-pptx, two figures on slide 23 | 1 | 9,726 |
| python-pptx round trip of the briefing | 0 | 4,758 |
| #951's save of the architecture deck: slide 4's source line, with slide parts renumbered | 20 | 15,286 |
| #948's update of the architecture deck, by script | 110, plus 4 added | 135,071 |
| #948's briefing: the author's PowerPoint sessions up to 4 December, then #948's scripted edits | 127, plus 11 added and 16 removed | 1,500,892 |
| The PNG, `745069f6` → `b2de8cfc` | — | 142,134: no delta, the whole file |

The repository's pack is 36.6 MiB. Main's first-parent history has 123 commits from 15 November to 13 December: 30 days, 20 of them with a commit; 4.1 a calendar day, 6.2 a day with a commit.

**A writer would put the volatile counts in on every push.** Slide 23's counts change with every push. Rewriting them each time costs about 10 KB × 4.1 a day, about 15 MB a year (22 MB at the rate of days with a commit).

**"Only at a release" is no cheaper.** [ADR-444](../adr/0444-the-release-version-is-computed-from-git-and-the-records-merged-since-the-last-tag-and-every-push-to-main-is-released.md) makes every push to `main` a release, so updating only at a release still means updating on every push.

**The large diffs come from PowerPoint.** The briefing's PowerPoint sessions cost 1.5 MB; a scripted edit costs about 10 KB.

**A writer in CI could conflict with a person's edit.** A `.pptx` cannot be merged. If a workflow commits to a deck while a person is editing it in PowerPoint, one side's edits have to be made again (NOT MEASURED; this follows from the format). The briefing was last edited by hand on 4 December.

## 5. What LibreOffice renders

**Speed** (MEASURED, on this machine): LibreOffice headless renders the architecture deck to PDF in 5.1 s (24 pages) and the briefing in 4.1 s (17 pages). `pdftoppm` turns every page into PNG in 1 s. At contact-sheet scale, every slide of both decks shows all its content.

**Fonts** (MEASURED):

- Arial falls back to Liberation Sans, which has the same metrics and is installed.
- Georgia falls back to DejaVu Serif by default. The title of slide 4 is 1,168 px wide in that font, against 1,030 px in PowerPoint's PNG.
- With Gelasio, a Georgia-metric font under the OFL from Google Fonts, aliased to Georgia in a private fontconfig, the title is about 1,028 px wide.

**Slide 4 against PowerPoint's PNG** (MEASURED). The LibreOffice render was cropped to 1,920 × 978 px. A pixel counts as different when it differs by more than 25% grey from every pixel within one pixel of it in the other image.

| Georgia replaced by | Pixels that differ |
| --- | --- |
| DejaVu Serif | 0.80% |
| Gelasio | 0.33% |

**What still differs with Gelasio:**

- **"Byte reduction" wraps onto two lines in LibreOffice and stays on one in PowerPoint.** The text is 56.008 pt wide in Liberation Sans Bold at 8 pt, and the box is 56.160 pt wide with no insets. That leaves 0.15 pt of slack, 0.27% of the box.
- The letter-spaced capitals of the section headers.
- The spacing of the ledger's line.

**So LibreOffice can only approximate PowerPoint's text fit.** A fit or overflow check run in LibreOffice would disagree with PowerPoint wherever the slack is a fraction of a percent. On the one slide with a PowerPoint rendering to compare, it disagrees once.

**LibreOffice's rendering is deterministic** (MEASURED). Two renders gave PNGs identical to the byte (the PDFs differ by their timestamps). A PNG rendered in CI would therefore not change while slide 4 does not.

**GitHub's runner has none of the tools** (SOURCE). The [Ubuntu 24.04 runner image's software list](https://github.com/actions/runner-images/blob/main/images/ubuntu/Ubuntu2404-Readme.md) (image 20261129.29.1) lists neither LibreOffice nor poppler-utils. A render in CI would install them, and Gelasio, on every run. How long that takes is NOT MEASURED.

**NOT MEASURED:**

- any other slide against PowerPoint;
- what PowerPoint does to a deck that python-pptx has edited;
- whether a PowerPoint save keeps shape names, offsets and picture bytes unchanged.

## 6. A stale PNG can be detected without a renderer (MEASURED)

**How the probe works:**

- It computes a fingerprint of slide 4: for each shape in order, its name, offset, extent and text, plus the bytes of every picture the slide references.
- It writes the fingerprint into the PNG as a `tEXt` chunk, `vespera-slide-4`. This adds 92 bytes to the file, and no pixel changes.
- It then checks the chunk against the deck as it stands.

| Deck checked against the stamped PNG | Result |
| --- | --- |
| The deck at `bad7c44` | PASS |
| The deck at `add7db69`, whose slide 4 had a different source line | FAIL |
| A python-pptx round trip | PASS |
| One text edit on slide 4 | FAIL |
| An edit on slide 23 only | PASS |

**The fingerprint flags a change to the footer, which the PNG leaves out.** That is a false positive, though one that is easy to read.

**NOT MEASURED:**

- whether a PowerPoint save keeps the fingerprint;
- whether PowerPoint keeps a `tEXt` chunk in a PNG placed inside a deck, which is what the briefing's slide 17 would need.

## 7. The options against the constraints

| | 1. Generate the deck | 2. Template plus data | 3. Detect, do not write | 4. Generate the factual slides, check the rest |
| --- | --- | --- | --- | --- |
| **Rendering** | Slides are laid out by coordinates, and nothing checks that text fits without a renderer, which can only approximate PowerPoint (§5) | A longer value, "thirteen" for "twelve", can overflow, and CI cannot say whether it fits at the margin (§5) | Nothing is laid out, so nothing is rendered | As 1 for the generated slides |
| **Binary diffs** | Every part may be rewritten. Bytes differ between runs (§3) | About 10 KB per update (§4). Writing the volatile counts on each push: about 15 MB a year (22 MB at the rate of days with a commit) | None: nothing is written | As 1 and 2 together |
| **Trigger** | Has to be chosen | Has to be chosen | None needed: it runs where `docs/check-claims.mjs` runs, on every pull request and push and daily, and a change matters exactly when it changes a checked fact | Has to be chosen for the writer, none for the check |
| **Hand edits** | The 24 speaker notes, 11,418 characters, and 17,060 characters of slide text move into code. A later PowerPoint edit, as in #951, is lost at the next generation. The briefing cannot be generated at all | Writes into files people edit in PowerPoint, so a commit made in CI conflicts with them (§4). 36 of the facts sit inside prose (§3) | Touches nothing | Generated slides have to be merged into a hand-made deck. python-pptx 1.0.2 has no API to copy a slide from one presentation into another (SOURCE: its API; NOT MEASURED beyond that) |
| **The PNG** | Needs a renderer in CI (§5) | Needs a renderer in CI (§5) | The fingerprint check (§6), or no PNG check | Needs a renderer in CI (§5) |
| **What exists today** | No generator: the one used on 14 November is not in the repository | The approach #948 used, by hand | The §2 probe: 66 comparisons, no dependency | — |
| **Drift it would have caught in November** | All drift on the generated slides, once someone re-runs the generator | Only the facts that are filled in from data | 3 of the 6 claims, on the day each went stale (§2) | As 2, plus 3's checks |

## 8. Recommendation (non-binding)

**Option 3.** Add a check beside `docs/check-claims.mjs` that reads both decks and fails when a fact they state no longer holds in the tree. It writes nothing; a person updates the slides.

**Where the evidence comes from:**

- **Measured:** the probe catches module, job step, exception and verdict drift on the day it happened (§2's replay), and the stale cited path at bad7c44; version drift was not exercised. It runs in 90 ms, with no dependency. It needs no renderer and writes no binary file.
- **Measured:** every writer either churns about 10 KB per push in a file that cannot be merged, or rewrites prose and speaker notes a person wrote. The briefing is edited in PowerPoint and cannot take a writer at all.
- **Measured:** LibreOffice renders the decks closely, but not exactly as PowerPoint does: 0.33% of pixels on slide 4 with Gelasio, and one line breaks differently. So no option can verify text fit in CI.
- **Inferred:** catching drift on the day it happens is what was missing. The deck was stale when it was committed and stayed stale for three weeks.

**What the check covers:**

1. **Which facts:**
   - module ids and their count, and the component count (modules plus the control panel);
   - the job step count;
   - the declared exceptions;
   - the verdicts in the stage table;
   - the versions that `pom.xml`, `compose.yaml` and `src/main/beside-the-jar/application.yaml` state;
   - the paths and `docs/architecture.md` sections named on "Source:" lines.

   It reads them in slide text and speaker notes, in both decks, and writes neither.
2. **Where it runs:** in `.github/workflows/claims.yml`, which has no paths filter and a daily schedule. `docs.yml` runs only on changes under `docs/**`, so it would miss a module added under `src/`. That is the same reason `claims.yml` exists. It would have tests under `src/test/docs/`, as `check-claims.test.mjs` does.
3. **The PNG:** the PNG keeps being rendered by PowerPoint, and whoever renders it stamps it with slide 4's fingerprint (§6). The check fails when slide 4 changes and the stamp does not.
4. **Slide 23's volatile figures and dates:** not compared for equality, because they would be red on every push (§2).

**Why not the other options.** Options 2 and 4 write into binary files that people edit, whose shapes cannot be addressed by name (§3), and whose fit CI cannot check (§5). Option 1 moves prose and speaker notes into code, excludes the briefing, and needs a renderer both to check fit and to make the PNG.

**This record writes no code and no ADR.** Several of the choices below are the operator's, and the check is a script plus a workflow step, which `spec-implementer` writes once an ADR states it.

## 9. What the operator decides

1. **Whether to check at all:** option 3, or keep updating the decks by hand with no check.
2. **Fail or warn, and for which deck.** *Recommended:* the architecture deck fails, as `AGENTS.md`'s claims do, so the change that falsifies a fact also updates the deck. #948 shows that can be done with python-pptx. The briefing only warns, because its author edits it in PowerPoint and a version bump should not block a pull request on a slide written in Italian.
3. **Slide 23's counts and the "as of" dates.** The options are:
   - drop them;
   - keep them and warn when the date is more than N days old;
   - accept that they are stale from the day they are written (§2).

   *Recommended:* keep them and warn after 30 days.
4. **A list of retired words in the decks** (sidecar, seed partition, taxonomy, translation). It would catch 2 of the 3 prose drifts, but it would enforce vocabulary on outside-facing prose. ADR-122 chose not to do that. Adopting the list needs a record that reads it as a list of retired claims rather than as vocabulary, or amends ADR-122. *Recommended:* no list.
5. **The PNG.** The options are:
   - a fingerprint stamp, with PowerPoint keeping the rendering (§6);
   - a LibreOffice rendering in CI with Gelasio installed: 0.33% of pixels differ and "Byte reduction" wraps (§5);
   - no check.

   *Recommended:* the stamp. The briefing's slide 17 is a fourth copy of slide 4, which the stamp does not cover unless PowerPoint keeps the chunk (NOT MEASURED).
6. **The three versions that no file states:** Spring Batch, SQLite and LibreOffice on the briefing's slides 14 and 16 (§2). Check the first two through Maven's resolution, which needs the network in CI, or leave all three unchecked.
7. **Whether the pptxgenjs generator of 14 November still exists.** If it does and is tracked, option 1 or 4 costs less than §7 says. It would still meet the hand-edit and rendering rows.
8. **The ADR.** Once 1–6 are chosen, an ADR records the check and the tests that hold it. That record decides what counts as an architectural change by listing the facts checked, so no separate trigger has to be defined.

## Sources

- The repository at `bad7c44`, `b2de8cfc`, `add7db69` and `745069f6`, and main's first-parent history from 14 November to 13 December 2026.
- [ADR-122](../adr/0122-the-vocabulary-binds-our-names-not-the-prose-rendered-for-an-outside-reader.md), [ADR-392](../adr/0392-vespera-finds-no-translation-sets-the-translation-step-its-verdict-its-report-and-its-two-profile-keys-go.md), [ADR-433](../adr/0433-docling-and-ollama-are-containers-where-vespera-runs-them-and-never-sidecars-and-the-earlier-names-are-still-honoured.md), [ADR-434](../adr/0434-the-profiles-outputs-choose-what-stage-6b-draws-and-a-retrieval-plugin-draws-records-and-vectors-into-a-jsonl-file.md), [ADR-444](../adr/0444-the-release-version-is-computed-from-git-and-the-records-merged-since-the-last-tag-and-every-push-to-main-is-released.md).
- [actions/runner-images, Ubuntu 24.04 readme](https://github.com/actions/runner-images/blob/main/images/ubuntu/Ubuntu2404-Readme.md), image 20261129.29.1.
- Gelasio, Google Fonts, served from `fonts.gstatic.com` (v14).
