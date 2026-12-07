# ADR-464 — A retired key written with no value beneath it is judged as its value

- **Date**: 2026-12-07
- **Status**: accepted on 2026-12-07.
- **Release**: patch
- **Decided**: on [#967](https://github.com/algernon28/vespera/issues/967), its second option, *Warn*, as its resolution comment records: that a retired key written flat, its value directly under its name with no `value` beneath it, is named in ADR-392 §4's line where it holds a value, judged by [ADR-453](0453-a-retired-keys-sequence-or-mapping-holds-a-value-where-it-has-an-entry.md) §1's rules as though it stood under `value`, the other key still judged as before. This record's own: that a mapping written flat is one naming none of `value`, `provenance` and `measurement` among its entries, a mapping naming any of the three being the form a key takes (§1); and the tests.
- **Amends**: [ADR-392](0392-vespera-finds-no-translation-sets-the-translation-step-its-verdict-its-report-and-its-two-profile-keys-go.md) §4, *"A retired key holds a value where its `value` is neither null nor blank"*, read with ADR-453 §1: a retired key written flat holds a value, or is unset, by what is written directly under its name, judged as its `value` would be (§1). ADR-453 §1, *"A retired key holds a value, or is unset, by its `value` alone"*: so it is where the key is written in the form a key takes; written flat, what stands in place of the block is judged as the `value` (§1). Neither record is edited; this one is read with them.
- **Keeps**: ADR-392 §4's line, its words, the order it names the keys in, *it is* and *they are*, written once for each file in a process; the load passing over both retired keys whatever they hold and however they are written, every other key read as it was; the next save leaving both out; the control panel admitting a retired key's block without a row. ADR-453 §1's table, row for row, and §2, each key judged alone. [ADR-120](0120-a-profile-values-type-is-its-keys-and-an-unreadable-value-is-a-third-state-beside-unset.md): any other name the profile does not have still fails the load. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.
- **Settles**: [#967](https://github.com/algernon28/vespera/issues/967).

## Context

ADR-392 §4 accepts a retired key *"in the form a key takes (ADR-061), with `value`, `provenance` and `measurement` beneath it"*, and ADR-453 §1 judges such a key by its `value`. Neither says anything of a retired key written flat, its value directly after its name:

```yaml
translationSimilarityFloor: 0.93
preferredLanguages: [it, en]
```

No version of Vespera wrote either key so; a hand edit can. The load passes over such a key, as over any retired key. The line did not name it: a retired key was judged only where a mapping stood under its name, and a mapping was judged by its `value` alone, so a scalar or a sequence under the name, or a mapping of the operator's own entries, read as unset. A value written by hand was then dropped at the next save without a word, where the same value written beneath `value` was named.

## Decision

### 1. A retired key written flat is judged as its value

What stands directly under a retired key's name is one of two things:

| Under the retired key's name | |
| --- | --- |
| a mapping that names `value`, `provenance` or `measurement` among its entries | **the form a key takes**: the key holds a value, or is unset, by its `value` alone, as ADR-453 §1 has it; a `value` absent is unset, whatever the other entries hold |
| nothing, `null`, a scalar, a sequence, or a mapping that names none of `value`, `provenance` and `measurement` | **written flat**: judged by ADR-453 §1's table as though it were the key's `value` |

So, written flat: `translationSimilarityFloor: 0.93`, `preferredLanguages: it, en`, `preferredLanguages: [it, en]` and a mapping of one floor for each language hold a value and are named; nothing after the colon, `null`, a blank string, `[]` and `{}` are unset and pass silently; `.nan` and `.inf` hold a value, as ADR-453 §1 has them.

**The three names decide it** because they are what the form a key takes holds beneath a key, and no value either retired key held was written with one of them as an entry; a mapping naming any of them is a key's block, judged as ADR-453 §1 judges it, and a mapping naming none is the operator's own, which a key's block never is.

### 2. Each key is judged alone

ADR-453 §2 stands for both forms: a retired key written flat and the other written beneath `value`, or both flat, leave the line naming exactly the keys §1 has holding a value, in ADR-392 §4's order and words. Judging what is written fails for no shape YAML gives it.

### 3. The modules, and run ids

**In the engine**: `ProfileStore` alone. No stage's version names `profile` (ADR-274 §5), and no class of `pipeline` or of a stage's module changes, so **no run id moves**.

## Alternatives refused

- **Leaving a flat key silent**, as not in the form a key takes. A value the operator wrote by hand would be dropped at the next save with nothing said, where the same value beneath `value` is named; the line exists so that nothing written under a retired key goes unsaid.
- **Refusing the load of a flat key as a misshapen profile (ADR-120).** ADR-392 §4 has a retired key load as though the file did not hold it; a profile naming a key Vespera no longer reads would stop loading over a value nothing reads.
- **Every mapping without `value` judged flat**, a mapping holding `provenance` alone among them. ADR-453 §1 has a `value` absent unset whatever the provenance or measurement say; a block that kept its provenance and lost its value holds nothing to be lost, and would be named.

## Consequences

- **`translationSimilarityFloor: 0.93`, `preferredLanguages: [it, en]` and a mapping of the operator's own entries under a retired key are named in the line**, beside the other key where it holds a value, written flat or beneath `value`.
- **A flat key holding nothing says nothing**, as a `value` holding nothing says nothing.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.profile.TheRetiredKeysTest.aRetiredKeyWrittenFlatAsAScalarIsNamedBesideTheOther` | §1, §2: the floor written `0.93` directly after its name, the languages holding `it, en` beneath `value`: the one line names both, in ADR-392 §4's order |
| `engine.profile.TheRetiredKeysTest.aRetiredKeyWrittenFlatAsASequenceIsNamedBesideTheOther` | §1, §2: the floor holding `"0.93"` beneath `value`, the languages written `[it, en]` directly after their name: the one line names both, in ADR-392 §4's order |
| `engine.profile.TheRetiredKeysTest.aRetiredKeyWrittenFlatAsAMappingIsNamedBesideTheOther` | §1, §2: the floor written as a mapping of two floors naming none of the three names, the languages holding `it, en` beneath `value`: the one line names both, in ADR-392 §4's order |
| `engine.profile.TheRetiredKeysTest.aRetiredKeyWrittenFlatAsAnEmptySequenceIsUnsetAndTheOtherIsStillNamed` | §1, §2: the floor written `[]` directly after its name, the languages holding `it, en` beneath `value`: the line names the languages preferred alone |
| `engine.profile.TheRetiredKeysTest.aRetiredKeysBlockHoldingAProvenanceAndNoValueIsUnset` | §1, §2: the floor's block holding `provenance` and no `value`, the languages holding `it, en` beneath `value`: the form a key takes, its `value` absent, so the line names the languages preferred alone |
| `engine.profile.TheRetiredKeysTest.aRetiredKeysBlockHoldingAMeasurementAndNoValueIsUnset` | §1, §2: the floor's block holding `measurement` and no `value`, the languages holding `it, en` beneath `value`: the form a key takes, its `value` absent, so the line names the languages preferred alone |

ADR-392 §4's and ADR-453's tests stand as they are: each writes a retired key in the form a key takes, with `value` beneath it, judged as before.
