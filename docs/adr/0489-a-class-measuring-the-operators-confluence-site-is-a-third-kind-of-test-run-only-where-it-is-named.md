# ADR-489 — A class measuring the operator's Confluence site is a third kind of test, run only where it is named

- **Date**: 2026-12-13
- **Status**: accepted on 2026-12-13.
- **Release**: patch
- **Decided**: by the operator on [#1025](https://github.com/algernon28/vespera/issues/1025), offered a class that measures how their own Confluence site answers either as an eighth integration test or as a kind of its own: a kind of its own, neither a unit test nor one of ADR-368 §3's integration tests, run only where it is named.
- **Settles**: what kind of test a class is that sends requests to the operator's own Confluence site to measure how the site answers, how it is named, tagged and run, what it asserts, and whether ADR-368 counts it ([#1025](https://github.com/algernon28/vespera/issues/1025)).
- **Amends**: [ADR-368](0368-the-test-suite-holds-at-most-seven-hundred-tests-and-seven-integration-tests.md) §3, *"There are no others"*: besides the unit tests and the seven integration tests, a class of this record's kind may stand, and it is not an integration test (§1, §4). It carries a note at its head.
- **Keeps**: [ADR-368](0368-the-test-suite-holds-at-most-seven-hundred-tests-and-seven-integration-tests.md) §1, as ADR-369 amends it, and §3's seven integration tests, which stay seven; [ADR-320](0320-a-publish-sends-each-page-whole-its-files-before-its-body-before-it-creates-the-next-and-says-how-far-it-has-got.md) §6, CI running no test tagged `confluence`; [ADR-052](0052-the-test-report-is-written-for-a-reader-outside-the-project.md)'s conventions; [ADR-480](0480-a-publish-takes-an-earlier-tree-only-where-its-root-page-is-titled-as-the-tree-and-leaves-any-other-as-it-stands.md) whole. No class under `src/main` changes; no run id moves.

## Context

#1025 asks how a Confluence Cloud site answers a title differing from a page's only by letter case: whether a create and a rename to it are refused, and whether a search by title answers the page. ADR-480 leaves that unmeasured. The answer is the site's, not Vespera's code's: no stub can give it, and no agent reaches a Confluence site (`docs/research/confluence-loading.md`, Scope and method). The operator measures it on their own site, as they measured that note's §5 rows 1 to 8, here with a JUnit class in the test tree that reads the variables a publish on the command line reads.

ADR-368 §3 knows two kinds of test: the unit tests surefire runs, and the seven integration tests, named `*IT`, that failsafe runs after them. Such a class is neither. It holds no decision of Vespera's code, so it is no unit test; and run in either phase it would send requests to whatever site the `VESPERA_CONFLUENCE_*` variables name, on any machine where a publish's variables are set.

## Decision

### §1. A third kind of test

A class under `src/test/java` that sends requests to the operator's own Confluence site to measure how the site answers is neither a unit test nor an integration test. It is a third kind, and this record is its rule.

### §2. Its name and its tag

Its name ends in neither `Test` nor `IT`, and matches none of the names surefire or failsafe take by default (`Test*`, `*Test`, `*Tests`, `*TestCase`, `IT*`, `*IT`, `*ITCase`), so neither surefire's includes nor failsafe's take it. It is tagged `confluence`, as the publish's integration test is, so a run excluding that tag, as CI's does (ADR-320 §6), excludes it even where it is named.

### §3. Run only where it is named

Neither the unit run nor `verify` runs it. The operator runs it by naming it, with surefire's `-Dtest`, the publish's variables set in the shell. Where a variable it needs is unset it is skipped before any request is sent, so a run that names it on a machine without them sends nothing.

### §4. Not counted

It is not one of ADR-368 §3's integration tests, and `AGENTS.md`'s list of them does not name it. Its methods do not count toward ADR-368 §1's reference of 700 methods annotated as tests: the claims check leaves out a source file whose name ends in neither `Test` nor `IT`, matches none of the names surefire or failsafe take by default (`Test*`, `*Test`, `*Tests`, `*TestCase`, `IT*`, `*IT`, `*ITCase`), and which is tagged `confluence`.

### §5. What it asserts

Nothing about the answers it measures: it prints them, in the shape the research note's table takes, to be pasted there. It asserts that every page it made is moved to the trash, or fails naming the page it cannot know to be. A request it needs that is answered outside what it measures, a status of the account, its permission or the site's own failure, stops it, since nothing is then measured.

### §6. The first

`ATitleDifferingOnlyByCaseOnTheSite`, in `io.algernon.vespera.publish.confluence`, which measures #1025's four questions, is the first class of this kind.

## Alternatives rejected

- **An eighth integration test, named `*IT`.** `verify` would then send requests to the site wherever a publish's variables are set, and ADR-368 §3's seven would be eight for a class that holds nothing of Vespera's code.

## Consequences

- **`verify` sends nothing to a Confluence site**, wherever a publish's variables are set; only a run naming such a class does.
- **Its answers are evidence for a record, not a claim the build holds.** A site that answers differently on another day fails nothing; the research note dates what it pastes.
- **The build compiles it with the rest of the test tree**, so a change to a type it uses breaks the build as any test would.

## What this does not decide

- **What a site's answers to #1025 decide.** A decision on titles differing only by case rests on the rows once they are pasted in the research note, and is a record of its own.
- **A class measuring anything other than a Confluence site.** None is written; this record speaks for the operator's Confluence site alone.

## Tests

- `docs/check-claims.mjs`'s claim of the suite's size leaves out a class of this kind, by `measuresTheOperatorsSite` in `docs/check-claims-lib.mjs`; `src/test/docs/check-claims.test.mjs` holds the reading on fixtures: a file named neither `Test` nor `IT` nor any other name surefire or failsafe takes by default, and tagged `confluence`, is left out, and one named `*IT` tagged `confluence`, one named `*Test`, one named `*Tests` and one named `Test*`, each tagged `confluence`, and one of neither name untagged are not (§2, §4).
- `docs/check-claims.mjs`'s claim of the integration tests still holds `AGENTS.md`'s seven against the `*IT` classes on disk, which this kind is not among (§2, §4).
- `ATitleDifferingOnlyByCaseOnTheSite` itself is skipped, every request unsent, where a variable it needs is unset (§3); it asserts that the pages it made are moved to the trash (§5).
