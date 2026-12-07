# ADR-463 — A compiler warning fails the build, and every lint is on but four

- **Date**: 2026-12-07
- **Status**: accepted on 2026-12-07.
- **Release**: patch
- **Decided**: by the operator on 2026-12-07: that a compiler warning in `src/main` or `src/test` fails the build (§1); and that `dangling-doc-comments` stays off until a change that already re-mints `embedding` removes `RelevanceScoring`'s orphaned doc comment, and is turned on in that change (§3). This record's own, under the operator's delegation and from what was measured: which other lints are off and why, and that `processing` is on (§2); how a warning met is answered, and when a single site may be marked in place of being changed (§4); and the test.
- **Rests on**: [ADR-046](0046-the-pom-carries-what-a-recorded-decision-requires.md), *"The pom carries what a recorded decision requires"*: the compiler's configuration this record adds to `pom.xml` is required by this record, and by nothing else.
- **Read with**:
  - [ADR-216](0216-nothing-ships-that-no-decision-requires-and-nothing-calls-a-javadoc-states-its-own-contract-and-agents-md-carries-no-history.md) §2, the `maven-compiler-plugin` block it took out of the pom, which named only annotation processors. The block this record adds names none, so §2's removal stands, and `docs/architecture.md`'s list of what left the pom stays true. Its §1, the ride-along rule, and §7, a javadoc correction made in the change that notices it only where that change already re-mints the module: §3 is that rule applied to `embedding`.
  - [ADR-058](0058-a-stages-implementation-version-is-the-last-commit-touching-its-module.md) and [ADR-226](0226-the-eight-rules-in-pipeline-live-in-extraction-embedding-synthesis-and-profile-and-no-stages-version-names-pipeline.md), with [ADR-274](0274-the-deliverable-is-html-with-a-verified-copy-of-every-survivor-it-lists-and-its-rendering-keys-no-run.md) §5: a module's version is the last commit touching it, and no stage's version names `pipeline`, for §5's run ids.
  - [ADR-342](0342-the-control-panel-is-a-javafx-window-inside-the-vespera-jar-opened-by-the-jar-started-with-no-argument-and-its-loopback-server-and-pages-are-gone.md) §2, the jar's manifest entry `Enable-Native-Access: ALL-UNNAMED`, and [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §1, `DisplayPresence`'s native calls and surefire's and failsafe's `--enable-native-access=ALL-UNNAMED`: the permission §4's one marked site rests on.

## Context

**A warning failed nothing.** `maven-compiler-plugin` compiled with the parent's defaults (ADR-216 §2), so what the compiler warned of was printed among a build's lines, or summed up in a note, and the build went on. A warning was met only when someone happened to read those lines: four deprecated or unchecked calls in the test tree, and a deprecated call in `ProfileStore`, were each found that way, long after they were written, and changed on their own.

**What was measured**, on the tree of this record's change with `main` merged into it as of [ADR-462](0462-a-caption-opens-over-the-control-it-explains-enabled-or-disabled.md) ([#970](https://github.com/algernon28/vespera/issues/970)): `javac -Xlint:all`, on the build's own command line, over `src/main` and `src/test`, once the `dangling-doc-comments` warnings in `pipeline` and the tests and the `restricted` warnings in `DisplayPresence` were answered, as *What `-Xlint:all` found besides* below has it. The counts are that tree's, and move with every test written since; the kinds are what §2 decides on.

| Lint | `src/main` | `src/test` | What it warns of |
| --- | --- | --- | --- |
| `processing` | 0 | 0 | Nothing: no warning, in either tree, and none with `-proc:full` either |
| `serial` | 40 | 1 | 38 serializable classes, throwables, with no `serialVersionUID`, and 3 exceptions each with a non-transient instance field declared with a type that is not serializable |
| `classfile` | 19 | 0 | A dependency's class files naming Kotlin's annotations, which are not on the class path |
| `try` | 8 | 251 | 259 in all, of the three kinds below: 242 fixtures' `close()` that may throw `InterruptedException`, `WindowForTests` 238 of them, `OpenWindow` 3 and `ClosesThenAnswers` 1; 16 resources never named in their block; 1 early `close()` |
| `dangling-doc-comments` | 1 | 0 | The doc comment of a deleted method in `embedding`, `RelevanceScoring`, standing above `scoresFor`'s own |

**The `try` warnings are of three kinds**:

- **A resource whose `close()` may throw `InterruptedException`**, most of them: each a use of a test fixture whose `AutoCloseable.close()` is declared to throw `Exception`, `WindowForTests`, `EveryBarOfTheStepsCarriesItsPercentTest`'s `OpenWindow` and `StageTwoWaitsForAConverterStillStartingTest`'s `ClosesThenAnswers`; each test that opens a window adds one;
- **A resource never named in the body of its `try`**, held for the block's span:
  - locks: `ContainerLock`s in `ContainerStarter`, and `FileLock`s in `AnEarlierVersionsLockRefusesAStartTest`, `ContainerStartTest`, `DockerShutDownTest`, `MachineLockTest` and `TheNvidiaToolkitIsInstalledAsRootTest`;
  - and others: a directory listing in `CorpusRootCheck`, a stream in `ExtractionItemProcessor`, a server in `ServeCommand`, a stream in `ShippedConfigurationTest` and a socket in `ConfigurationFilesTaskletTest`;
- **An explicit call to `close()` on a resource of a `try`**: in `ConfigurationFilesTaskletTest`.

**What `-Xlint:all` found besides**, and this record's change answers:

- **doc comments on the wrong declaration** (`dangling-doc-comments`): in `pipeline`, in `ArrangementTasklet`, `SeedGate` and `VesperaCommand`; in tests, two of them a class's comment standing under its annotations; each moved onto its own declaration. **One was stale**, in `ARunOverAnEarlierWalkIsNotArrivedAtAgainInvocationTest`, for a declaration that is gone, and was removed;
- **restricted methods called** (`restricted`): `DisplayPresence`'s two native questions, the Windows window station's and macOS's, which call `Linker.nativeLinker()` and its downcalls.

**What a change under `embedding` costs.** A module's version is the last commit touching it (ADR-058, `.mvn/scripts/implementation-versions.groovy`), and `StageModules` names `embedding` in seed measurement, embedding scoring, arrangement and generation. A commit that removes `RelevanceScoring`'s orphaned comment and nothing else re-mints those four runs, an arrangement to approve again and every cluster's generation call among them. `pipeline` is named by no stage (ADR-226, ADR-274 §5).

## Decision

### 1. A compiler warning fails the build

**`pom.xml` configures `maven-compiler-plugin`** with `showWarnings` and `failOnWarning` set to `true` and the compiler argument `-Xlint:all,-serial,-classfile,-try,-dangling-doc-comments`, appended to the parent's arguments. The configuration is the plugin's own, not an execution's, so it holds for `compile` and `testCompile` alike: **a warning in `src/main` or in `src/test` fails the build**, each printed with its file and line.

**The same rule holds wherever the build runs**, on the operator's machine and in CI: a build that passes locally passes the compile in CI, and a warning fails both.

**A comment above the block in `pom.xml` says what this section and §2 say**: that a warning fails the build in both trees, and why each of the four lints is off.

### 2. Every lint is on but four

| Lint | Why it is off |
| --- | --- |
| `serial` | No exception of the tree is serialized; a `serialVersionUID` on each of 38 classes, and `transient` or a serializable type on 3 exceptions' fields, would be written for a use that does not exist. |
| `classfile` | No code here can change a dependency's class files, and putting Kotlin's annotations on the class path to quiet it is a dependency no decision requires (ADR-046). |
| `try` | Of its three kinds: most are the fixtures' `close()` signatures, which this record does not change; the resources never named, locks, a listing, streams, a server and a socket, are held for the block's span on purpose, the block being the hold; the early `close()` is a test closing a resource before its block ends, which the test means to do. |
| `dangling-doc-comments` | Off until §3's change, and on from it. |

**Every other lint is on**: `deprecation`, `removal`, `unchecked`, `rawtypes`, `restricted` and the rest, and **`processing`**: it warns of nothing here, and this section turns off only lints that warn. **So is any lint a later JDK adds to `all`**: a JDK that brings one fails the build where the tree trips it, until the warning is answered as §4 has it or a later record turns the lint off.

### 3. `dangling-doc-comments`: decided now, carried out later

Every misplaced doc comment the lint found in `pipeline` and in the tests is moved onto its own declaration, and the one stale comment, in `ARunOverAnEarlierWalkIsNotArrivedAtAgainInvocationTest`, is removed, in this record's change: `pipeline` is named by no stage, and a test by no run. **The one in `RelevanceScoring` waits.** Its removal alone would re-mint seed measurement, embedding scoring, arrangement and generation, and under ADR-216 §1 and §7 a comment's correction is never the only reason for a re-mint.

**The next change that re-mints `embedding` for its own reasons**, in its own commit:

- removes `RelevanceScoring`'s doc comment of the deleted method, *"The survivors `runId` scored below `floor`"*, which stands above `scoresFor`'s own;
- drops `-dangling-doc-comments` from §1's argument, and the words of it from the comment above the block;
- changes this record's test to hold three lints off, and finds no other dangling comment written in the meantime, the lint being on from that commit.

### 4. A warning met is answered at its site

- **A warning is answered by changing the code that draws it**: a deprecated call by its replacement, an unchecked conversion by its type, a doc comment by moving it onto its declaration or removing it.
- **A single site may be marked `@SuppressWarnings` in place of a change only where a recorded decision already permits what the warning names**, on the narrowest declaration that holds it, its javadoc naming the permission. **`DisplayPresence`'s two native questions are the one such site** at this record: their `restricted` calls are permitted by the jar's `Enable-Native-Access: ALL-UNNAMED` (ADR-342 §2) and by the tests' `--enable-native-access=ALL-UNNAMED` (ADR-362 §1), so each method is marked `@SuppressWarnings("restricted")` and says so.
- **A lint is turned off for the whole build only by a later record**, as §2's four are by this one.

### 5. The modules, and run ids

**Changed**: `pom.xml`; in `io.algernon.vespera.engine.pipeline`, `ArrangementTasklet`, `SeedGate` and `VesperaCommand` (doc comments) and `DisplayPresence` (§4); five tests. No stage's version names `pipeline` (ADR-226), the pom is no module's path, and a test is no module's, so **no run id moves**. `@SuppressWarnings` is kept in no class file, and a doc comment reaches none, so the jar's classes do as they did.

### 6. Release

**`patch`** (ADR-444 §2): nothing an operator installs changes what it does; the rule binds whoever builds the jar.

## Alternatives refused

- **Printing every warning and failing on none.** That was the tree before this record: a warning printed among a build's lines is read when someone happens to read them.
- **Failing on warnings in `src/main` alone.** The deprecated and unchecked calls found late were in the test tree, and a test that calls a deprecated method breaks on the upgrade that removes it as surely as the jar does.
- **Turning `processing` off.** It warns of nothing here, so turning it off would silence no warning, and §2 turns off only lints that warn.
- **Removing `RelevanceScoring`'s orphaned comment now**, so the lint is on from the first. Four runs re-minted, an arrangement approved again and every cluster's generation call made again, for a comment (ADR-216 §1).
- **Keeping `dangling-doc-comments` on and marking `RelevanceScoring` `@SuppressWarnings`.** The mark is an edit to `embedding` too, and costs the same re-mint.
- **`@SuppressWarnings("try")` at each site.** A mark on every use of three fixtures, one more with each test that opens a window, and on each held resource, for a lint that warns here of nothing the tree gets wrong.
- **Narrowing the three fixtures' `close()` to throw no `InterruptedException`**, which would take the most numerous kind away. A change to `WindowForTests` and two other fixtures, and to every test that closes one, outside what this record decides; it may be made on its own, and the lint still stays off for the resources never named and the early `close()` (§2).
- **Adding Kotlin's annotations to the class path to quiet `classfile`.** A dependency no decision requires, to silence a warning about another's class files.
- **A `serialVersionUID` on every exception.** Nothing serializes one.
- **The rule in CI alone.** A build that passed on the operator's machine would fail in CI, and a warning would be met after it was pushed, not when it was written.

## Consequences

- **A deprecated, unchecked or raw-typed call fails the build where it is written**, and so does a doc comment put on the wrong declaration once §3's change lands.
- **An upgrade that deprecates an API the tree calls fails the build until the call is changed**, in the same change as the upgrade. A JDK that adds a lint to `all` does the same where the tree trips it.
- **The four lints of §2 are silent**, so a real case of any of them, a serialized exception or a resource meant to be named, is met as it was before this record: by reading the code.
- `docs/architecture.md`'s table of the stack gains a row for compiler warnings, citing ADR-046 and this record.

## What this does not decide

- **Static analysis beyond the compiler's lints**: Error Prone, SpotBugs, Checkstyle or any other.
- **Javadoc's own lint** (`-Xdoclint`), and the `javadoc` tool's warnings: the build runs neither.
- **What the next change to `embedding` is**: only what it carries besides its own reason (§3).
- **Whether the fixtures' `close()` is narrowed** (Alternatives refused).

## Tests

| Method | What it holds |
| --- | --- |
| `ACompilerWarningFailsTheBuildTest.theCompilerFailsOnAnyWarningWithEveryLintOnButFour` | §1 and §2, read from `pom.xml` as written: `maven-compiler-plugin` is configured once among the build's plugins, at the plugin's level and in no execution; `showWarnings` and `failOnWarning` are `true`; its one `-Xlint` argument is `all` less exactly `serial`, `classfile`, `try` and `dangling-doc-comments`, `processing` staying on, appended to the parent's arguments; and it names no annotation processor, so ADR-216 §2's removal stands |

That the compiler fails on a warning is the compiler's, and every compile of the tree holds it: the tree compiles with no warning only while §4 is kept.

## What the implementation owes

- Nothing beyond what this record's change already holds: §1's block in `pom.xml`, its argument and its comment saying why each of the four lints is off; §3's doc comments moved or removed in `pipeline` and the tests, §4's two marks on `DisplayPresence`, and the test above passing.
- **The next change that re-mints `embedding`** owes §3.
