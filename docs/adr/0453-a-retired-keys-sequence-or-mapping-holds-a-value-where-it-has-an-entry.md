# ADR-453 — A retired key's sequence or mapping holds a value where it has an entry

- **Date**: 2026-12-06
- **Status**: accepted on 2026-12-06.
- **Release**: patch
- **Decided**: on [#949](https://github.com/algernon28/vespera/issues/949), as the issue sets it out: that a retired key whose `value` is a sequence or a mapping with an entry holds a value and is named in the line, and that the shape of one retired key's `value` never keeps the other from being named. This record's own, under the delegation ADR-392 records for what holds a value: that an empty sequence or mapping, `[]` or `{}`, is unset and passes silently, and that any entry, whatever it holds, makes a sequence or a mapping hold a value (§1); and the tests.
- **Amends**: [ADR-392](0392-vespera-finds-no-translation-sets-the-translation-step-its-verdict-its-report-and-its-two-profile-keys-go.md) §4, *"A retired key holds a value where its `value` is neither null nor blank"* and *"A retired key unset passes silently: absent, `null`, a `value` null or blank, whatever its provenance or measurement say"*: those words judge a `value` written as one scalar; a `value` that is a sequence or a mapping holds a value where it has an entry, and is unset where it has none (§1).
- **Keeps**: ADR-392 §4's line, its words, the order it names the keys in, *it is* and *they are*, written once for each file in a process; the load passing over both retired keys whatever they hold, every other key read as it was; the next save leaving both out; and the control panel admitting a retired key's block without a row. [ADR-120](0120-a-profile-values-type-is-its-keys-and-an-unreadable-value-is-a-third-state-beside-unset.md): any other name the profile does not have still fails the load. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`.
- **Settles**: [#949](https://github.com/algernon28/vespera/issues/949).

## Context

ADR-392 §4 has a `profile.yaml` naming `translationSimilarityFloor` or `preferredLanguages` load as though it did not name them, and, where one of them holds a value, says so in one line at WARN the first time the process loads the file. *Holds a value* was written for the values an earlier version wrote there: the floor a decimal in quotes, the languages one string, `it, en`. No version of Vespera wrote a sequence or a mapping under either key's `value`, but a hand edit can:

```yaml
preferredLanguages:
  value: [it, en]
```

The load passes over such a key, whatever shape its `value` takes. The line did not: it judged each `value` by its text, a sequence or a mapping has none, and the one failure dropped the line for both keys, so that a floor holding `"0.93"` beside such languages went unnamed (#949, found gating #947). *Neither null nor blank* says nothing of a sequence or a mapping with no entry.

## Decision

### 1. What holds a value

A retired key holds a value, or is unset, by its `value` alone, whatever its provenance or measurement say:

| The key's `value` | |
| --- | --- |
| absent, `null`, or a string that is empty or blank | unset, as ADR-392 §4 has it |
| one scalar neither null nor blank: a string, a number, `true` or `false` | holds a value, as ADR-392 §4 has it |
| a scalar YAML calls a number and Jackson cannot read as one, `.nan`, `.inf` or `-.inf`, alone or as an entry | a scalar neither null nor blank, so holds a value |
| a sequence or a mapping with at least one entry, whatever the entries hold, `null` and blank ones included | holds a value |
| an empty sequence, `[]`, or an empty mapping, `{}` | unset |

**An empty sequence or mapping is unset** because the line tells the operator that something written under a retired key is ignored and will be gone after the next save; `[]` and `{}` hold nothing to be lost, as a blank string holds nothing, and *a retired key unset passes silently*.

### 2. Each key is judged alone

The two retired keys are judged one at a time, and **no shape of one key's `value` keeps the other from being named**: a sequence, a mapping, a scalar or nothing, under either key, leaves the line naming exactly the keys §1 has holding a value, in ADR-392 §4's order and words. Judging a `value` fails for no shape YAML gives it.

### 3. The modules, and run ids

**In the engine**: `ProfileStore` alone. No stage's version names `profile` (ADR-274 §5), and no class of `pipeline` or of a stage's module changes, so **no run id moves**.

## Alternatives refused

- **An empty sequence or mapping holding a value**, §4's *neither null nor blank* taken to the letter. The line would tell the operator that `[]` is ignored and will be dropped, when nothing written there is lost.
- **A sequence or mapping holding a value only where one of its entries does**, judged entry by entry down to the scalars. It reads into a shape no version of Vespera wrote, for a difference only a hand edit makes; an entry is something the operator wrote there, even a blank one, and naming it costs one line, once for each file in a process.
- **Refusing the load of a retired key whose `value` is a sequence or a mapping.** ADR-392 §4 has a retired key load as though the file did not hold it, whatever it holds; a profile that loads today would stop loading.

## Consequences

- **A retired key holding `[it, en]`, or a mapping, is named in the line**, and the other key is named beside it where it holds a value of any shape.
- **`value: []` and `value: {}` say nothing**, as `value: null` and `value: "  "` say nothing.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.profile.TheRetiredKeysTest.aRetiredKeyHoldingASequenceWithAnEntryIsNamed` | §1: `preferredLanguages` whose `value` is `[it, en]`, the floor unset beside it: the line names the languages preferred alone |
| `engine.profile.TheRetiredKeysTest.aRetiredKeyHoldingAMappingWithAnEntryIsNamed` | §1: `translationSimilarityFloor` whose `value` is a mapping of two entries, the languages absent: the line names the floor alone |
| `engine.profile.TheRetiredKeysTest.aKeyHoldingASequenceIsNamedBesideTheOtherHoldingAScalar` | §1, §2: the floor holding `"0.93"` and the languages a sequence written as a block: the one line names both, in ADR-392 §4's order |
| `engine.profile.TheRetiredKeysTest.anEmptySequenceIsUnsetAndTheOtherKeyIsStillNamed` | §1, §2: the floor's `value` `[]` beside the languages holding `it, en`: the line names the languages preferred alone |
| `engine.profile.TheRetiredKeysTest.anEmptyMappingIsUnsetAndTheOtherKeyIsStillNamed` | §1, §2: the floor's `value` `{}` beside the languages holding `it, en`: the line names the languages preferred alone |
| `engine.profile.TheRetiredKeysTest.aNumberJacksonCannotReadIsNamedBesideTheOtherKey` | §1, §2: the floor's `value` `.inf` beside the languages holding `it, en`: the one line names both, in ADR-392 §4's order |
| `engine.profile.TheRetiredKeysTest.aSequenceOfANumberJacksonCannotReadIsNamedBesideTheOtherKey` | §1, §2: the floor's `value` `[.nan]` beside the languages holding `it, en`: the one line names both, in ADR-392 §4's order |
