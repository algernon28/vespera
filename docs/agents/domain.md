# Domain Docs

How the engineering skills should consume this repo's domain documentation when exploring the codebase.

**Layout: single-context.** One `CONTEXT.md` at the repo root, one `docs/adr/` for decisions.

## Before exploring, read these

- **`CONTEXT.md`** at the repo root: Vespera's glossary — the project's own vocabulary.
- **`docs/adr/`**: read ADRs that touch the area you're about to work in.

If any of these files don't exist, **proceed silently**. Don't flag their absence; don't suggest creating them upfront. The `/domain-modeling` skill (reached via `/grill-with-docs` and `/improve-codebase-architecture`) creates them lazily when terms or decisions actually get resolved.

## File structure

```
/
├── CONTEXT.md
├── docs/adr/
│   ├── 0001-....md
│   └── 0002-....md
└── src/
```

To switch to multi-context later, add a root `CONTEXT-MAP.md` pointing at one `CONTEXT.md` per context under `src/<context>/`, each with its own `src/<context>/docs/adr/` for context-scoped decisions; the root `docs/adr/` then holds system-wide decisions only.

## Use the glossary's vocabulary

When your output names a domain concept (in an issue title, a refactor proposal, a hypothesis, a test name), use the term as defined in `CONTEXT.md`. Don't drift to synonyms the glossary explicitly avoids — each entry lists them under `_Avoid_`, and they are there because the project rejected them.

If the concept you need isn't in the glossary yet, that's a signal: either you're inventing language the project doesn't use (reconsider) or there's a real gap (note it for `/domain-modeling`).

## Flag ADR conflicts

If your output contradicts an existing ADR, surface it explicitly rather than silently overriding:

> _Contradicts ADR-0007 (event-sourced orders), but worth reopening because…_

## A record names its release bump

From ADR-444 on, a record's head carries `- **Release**: major`, `minor` or `patch` after its Status, chosen by ADR-431 §1's table for what the record decides; one that changes nothing an operator installs is `patch`. Every push to `main` is released, its version raised from the previous `v` tag by the greatest bump merged since it, so a record without the line is refused by `src/test/docs/release.test.mjs`. No one writes a version anywhere: the build's is git's, through `.mvn/extensions.xml`, and a Maven build needs the whole history, `git fetch --unshallow` in a shallow clone.

**Every record merged since the last `v` tag must carry the line, whatever its number.** `node docs/release.mjs next`, which the release workflow runs, reads every record merged since the tag and stops on the first without the line, so one merged without it fails every release until it gains one. `release.test.mjs` holds the same set, the records the index holds in the working tree and not at the last tag HEAD reaches, so the build fails first; it needs the whole history and the tags, as the build does. When the workflow's *Compute the version* step fails with `ADR-NNN names no release on a "- **Release**:" line`:

1. Add `- **Release**: major`, `minor` or `patch` after that record's Status, by ADR-431 §1's table, in a pull request of its own.
2. Before pushing, check that `node docs/release.mjs next` prints the version with that commit made: it reads the records at `HEAD`, not the working tree.
3. Once it is merged, the push to `main` runs the release again, and the version is raised from the last tag by every record merged since it, the jar attached to the release's page.
