# ADR-466 — Stage 2 keeps its workers fed while it waits on a slow conversion, up to 512 occurrences dispatched and not taken

- **Date**: 2026-12-07
- **Status**: accepted on 2026-12-07.
- **Release**: patch
- **Decided**: on [#960](https://github.com/algernon28/vespera/issues/960), its second direction, dispatching outside `read()`, made by the thread the step runs on while it waits rather than by a reader thread of its own, with a bound of 512 occurrences dispatched and not taken. This record's own: that reading while waiting only tops the workers up (§2), that it reads nothing while an answer that lost its connection waits to be taken (§3), what it does at a file it cannot hash and at an archive that has gone (§7), and the tests.
- **Amends**: [ADR-176](0176-stage-2-reads-ahead-across-chunks-so-the-converter-is-never-left-idle-between-them.md) §2, where `PendingConversions.take` is *"not changed"*: it reads and dispatches while it waits (§1). §3, *"What is dispatched and not yet taken is at most one chunk … plus the `LOOKAHEAD` ids in the window: 32 responses at most"*: it is at most 512, and the calls unanswered among them at once stay at most a chunk and the window (§2, §4). Its Consequences, *"Nothing more is dispatched until the next chunk's reads begin, because dispatch happens only in `read()`"*, *"Past that the window is full and nothing more is dispatched"*, *"A stop loses up to 16 more conversions"* and *"Up to 32 calls can be dispatched when it stops"* (§5, §6). [ADR-181](0181-a-stopped-stage-2-resumes-from-what-its-committed-chunks-recorded-and-redoes-only-the-rest.md)'s Consequences, *"those at most 16 go back to Docling"*, as ADR-176 amended them: up to 512 do (§6). [ADR-184](0184-five-failures-in-a-row-stop-stage-2-only-when-the-converter-then-fails-a-control-conversion.md) §7's second constraint, *"Calls are dispatched only by the step thread, inside `read()`"*: inside `read()`, and inside `take()` while it waits (§5); and §1's second bullet, *"up to 32 dispatched calls … can fail together"*: up to 512 answers taken one after another can be failures, of which at most 32 were calls unanswered at once (§6). [ADR-210](0210-a-file-that-cannot-be-read-is-marked-and-the-step-goes-on-and-a-corpus-root-that-can-no-longer-be-listed-stops-it.md) §3's table, the reader's row, *"stop, from `read()`"*: from `read()`, or from `take()` while it waits (§7); and §4's accepted cost, two copies converted twice where both are dispatched before either answer is stored, *"up to a chunk and sixteen more ahead"*: up to 512 ahead (Consequences). None of these records is edited; this one is read with them.
- **Keeps**: [ADR-140](0140-stage-2-converts-eight-file-occurrences-at-a-time-and-consecutive-means-consecutive-on-the-drain.md) §1's width of 8, §2's "consecutive" meaning consecutive on the drain, and §3's serial write path, with a worker that runs the Docling call and nothing else. ADR-176 §1's `LOOKAHEAD` of 16 and `read()`'s rule, its §4 and §5. ADR-181 §1 and §2. ADR-184 §2, and §7's first and third constraints. [ADR-175](0175-a-file-that-fails-is-marked-and-skipped-and-only-a-sidecar-that-stays-gone-stops-stage-2.md) §2, a lost connection's second call placed by the processor on the step thread. ADR-210 §2 and §5. [ADR-220](0220-no-class-holds-every-occurrence-of-a-run-stage-2s-resume-the-census-stage-4b-and-stage-5e-read-a-page-at-a-time-or-ask-by-key-and-what-is-still-held-says-why.md) §9, stage 2's windows held to a constant. [ADR-222](0222-a-stages-version-names-pipeline-only-while-pipeline-holds-a-rule-that-shapes-its-output.md), no stage's version naming `pipeline`. `CHUNK_SIZE` of 16.
- **Settles**: [#960](https://github.com/algernon28/vespera/issues/960).

**One word here is Spring Batch's, not the project's**, as in ADR-176: a *chunk* is the 16 occurrences stage 2 reads, processes and writes in one transaction, not a piece of a text the **Chunk cache** stores.

## Context

### What was measured

On 2026-12-06, thread dumps of the jar taken while stage 2 converted found:

- the step thread parked in `PendingConversions.take`, under `ExtractionItemProcessor`, waiting for the next occurrence in read order;
- all eight `stage-2-conversion-*` workers in `DoclingClient.convert` at 17:50:22, and one at 17:51:34, the other seven idle;
- Docling converting one `.docx` full of WMF pictures on one CPU core, the GPU at 9 to 14%. No occurrence finished from 17:50:37 to 17:52; then nine finished within 2 s.

### Why

`ConversionDispatch` dispatches only in `read()`, keeping `LOOKAHEAD` = 16 occurrences dispatched beyond the one it returns (ADR-176 §1), and Spring Batch reads a whole chunk of 16 before it processes any of it. So what is dispatched and not taken is at most 32. Once a slow conversion is the one the processor waits on, nothing more is read: the workers finish the 31 behind it and idle until it answers, or until `DOCLING_SERVE_MAX_SYNC_WAIT`, 600 s, fails it.

At about 2 s a conversion, seven workers idle for the 90 s of that one conversion forgo about 90 × 7 / 2 ≈ 315 conversions.

## Decision

### 1. While `take` waits, the step thread reads and dispatches

When `PendingConversions.take` is asked for an occurrence whose call is dispatched and not yet answered, the thread asking, which is the step's own and the only one that reads, dispatches or touches the ledger (ADR-140 §3), reads from `ConversionDispatch`'s delegate and dispatches, then waits. Each time any dispatched call is answered, with an answer, a failure or a cancellation, it is woken: it returns if the call it waits on is answered, and otherwise reads and dispatches again and waits again. This record calls that **reading while waiting**.

- **No polling and no timed sleep.** The wait ends when a call is answered, and a call answered between the check and the wait is not missed.
- **No new thread, and no worker that needs a connection.** A worker still runs the Docling call and nothing else. A call answered only wakes the step thread; no worker and no completion callback reads, dispatches or touches the ledger. Every lookup a dispatch needs, the format, the hash, the extraction cache and the path, stays on the step thread, inside the chunk's transaction, on the connection that thread already holds, so the deadlock `ConversionDispatch`'s javadoc describes for a pool of one stays impossible.
- **Each occurrence read is dispatched exactly as `read()` dispatches one**: an answer the extraction cache holds is filed complete, a miss goes to a worker, an occurrence with no detected format is not dispatched, and a file that cannot be hashed is §7's. It joins the one first-in, first-out read-ahead `read()` keeps, behind what is already there.
- **What `take` hands back is unchanged.** It returns, or throws, what the call it waits on brought, exactly as before.
- **`take` reads nothing** where the answer is already in hand, where nothing was dispatched for the occurrence, or once the reader is closed. `PendingConversions.none()`, which no reader dispatches into, reads nothing.

### 2. It reads only for a free worker, and only up to the bound

Reading while waiting reads one occurrence at a time, while all of these hold:

- the delegate has not ended;
- **fewer than `CONVERSION_CONCURRENCY`, 8, dispatched calls are unanswered.** A call is one placed on a worker, running or queued for one. An answer read from the cache, an occurrence filed as one that could not be read and an occurrence with no detected format are no call;
- **fewer than `MOST_DISPATCHED_AND_NOT_TAKEN`, 512, occurrences are dispatched and not taken**: those `PendingConversions` holds, answered from the cache or filed as could not be read among them, the one `take` waits on included;
- the read-ahead holds fewer than 512, which bounds the occurrences with no detected format, which hold nothing in `PendingConversions`;
- no answer held and not taken lost its connection (§3).

So it tops the workers up to 8 unanswered calls and never past them. The calls unanswered at once stay at most what `read()` leaves, a chunk and the window, 32, as before. Answers read from the cache need no worker, so a run of them is read on until the bound.

### 3. Nothing is read while an answer that lost its connection waits to be taken

A call whose connection was lost is placed once more by the processor itself, on the step thread, after Docling is waited for, one occurrence at a time and outside `take` (ADR-175 §2). While any answer dispatched and not taken is such a loss, reading while waiting reads nothing. Without this rule a Docling that restarts would fail at once every call placed while it is down, each failure would wake the step thread to dispatch more, and up to 512 occurrences would reach the drain as lost connections, each placed again alone, where 32 did. Once the processor has taken every such answer, the next wait reads again. A timeout and a failure the converter answered with do not stop it: a timeout takes the call's whole time, and a failure is an answer.

### 4. The bound is 512, a constant beside `LOOKAHEAD`

`static final int MOST_DISPATCHED_AND_NOT_TAKEN = 512;` in `ExtractionJobConfiguration`, package-private beside `LOOKAHEAD`: a code default and not a profile value, for ADR-140 §1's reason, since it says what the machine carries and nothing about the corpus.

- **Why 512.** The stall in Context forgoes about 315 conversions. 512 covers it with more than half again to spare, and is a whole number of chunks, 32. A smaller bound leaves workers idle on that stall; a larger one holds more answers and loses more at a stop (§6) for stalls longer than the one measured.
- **What it holds.** Up to 512 answers on the heap, each a `DoclingResponse` carrying the converter's JSON as one `String`, its pictures inside it as base64 (ADR-150). Where it was 32.
- **What that costs is not measured on the archive's answers**, which no agent reads. The test tree's synthetic answers about one text are 12,049 to 53,738 bytes of JSON. 512 of the largest are 26.2 MB held as a `String` of one byte a character, and 52.5 MB where any character needs two. An answer that carries pictures is larger by about four thirds of their encoded bytes, and the bound counts answers, not bytes.

### 5. `read()` keeps the window, and reading while waiting adds beyond it

`read()` keeps ADR-176 §1's rule: while the read-ahead holds no more than `LOOKAHEAD` and the delegate has not ended, it reads and dispatches one more, then hands over the oldest. Where reading while waiting grew the read-ahead past `LOOKAHEAD`, `read()` reads nothing and hands over from it, in order, until it is down to `LOOKAHEAD` again. So `LOOKAHEAD` is what `read()` keeps dispatched beyond the occurrence it returns, and reading while waiting adds beyond it, up to the bound.

ADR-184 §7's second constraint becomes: **calls are dispatched only by the step thread, inside `read()` and inside `take()` while it waits.** No worker and no completion callback dispatches a call; an answered call wakes the step thread and does no more.

### 6. What ADR-140, ADR-184 and ADR-181 rest on still holds

- **Order and both streaks (ADR-140 §2, ADR-184 §1).** What `read()` reads and what reading while waiting reads go into one queue, in the delegate's order; `read()` hands it over in that order, and the processor takes it in that order. Two occurrences are in a row when the processor takes the second directly after the first, as before. A Docling that dies fails its unanswered calls, at most 32, as a block. A call placed after that fails at once, and where it fails as a timeout or as a failure the converter answered with, reading goes on (§3), so the failures the drain meets back to back can number up to 512, each where the delegate put it. The breaker, the timeout streak and ADR-184's control conversion count them as they come, and act at the fifth as before.
- **ADR-184 §2's wait.** `PendingConversions.awaitAllDispatched` waits and reads nothing. It runs on the step thread, inside the processor and outside `take`, so nothing is dispatched while it waits, and what it waits for is what was dispatched, of which at most 32 calls are unanswered (§2). Everything read while waiting is filed in `PendingConversions`, which is ADR-184 §7's first constraint, and neither count moves off the step thread, which is its third.
- **The resume (ADR-181).** An answer is written to the extraction cache only when `take` takes it, and an occurrence's metric and verdict only in its chunk. `close()` drops the whole read-ahead, every occurrence read while waiting among them, cancelling each call and removing its entry (ADR-176 §5). A stopped stage 2 finds its place in the ledger (ADR-181 §2), and `update()` still only delegates: the position the delegate saves may be up to 512 past the last occurrence processed, and nothing reads it. **The cost: a stop discards up to 512 answers in hand, which the next invocation converts again**, where it was 32.

### 7. A file that cannot be hashed, and an archive that has gone

Reading while waiting dispatches as `read()` does, so where it cannot hash a file it asks whether the corpus root can still be listed (ADR-210 §2):

- **If it can**, the occurrence is filed in `PendingConversions` as one that could not be read, with what the file system reported, no call is dispatched for it, and reading goes on. The processor gives it `extraction-failed` on its own turn (ADR-210 §5).
- **If it cannot**, ADR-210's `ArchiveGoneException` leaves `take`, and the processor, which catches only what a call brought about its occurrence, lets it through. The step stops on ADR-210 §2's terms: its message, the closing line's advice to reconnect the archive, the open chunk rolled back, nothing removed. The occurrence `take` was waiting on is not marked and its answer is not stored: nothing of stage 2 records a failure of processing against an occurrence, only a skip, and this exception is not one stage 2 skips. The stop does not wait for that occurrence's call either.

The stop comes from `take`, inside the processor, where ADR-210 §3 has it come from `read()`; the processor's own row of that table already stops from there.

### 8. The modules, and run ids

`ConversionDispatch`, `PendingConversions` and `ExtractionJobConfiguration`, all `pipeline`'s. What each occurrence's call is, the answer it is judged on and the order it is judged in do not change, so `pipeline` gains no rule that shapes a stage's output, no stage's version names `pipeline` (ADR-222), and **no run id moves**. No class is added to `pipeline`; a type nested in one of those three is not a class `PipelineHoldsOnlyTheRulesOnRecordTest` lists.

## Alternatives refused

- **A wider `LOOKAHEAD`** (#960's first direction). Every `read()` would keep up to 512 calls dispatched whether anything waits or not, so the workers' queue, and ADR-184 §2's wait before a control conversion, would hold up to 528 unanswered calls, sixty-six waves of the call's time; and it shrinks the stall rather than ending it.
- **A reader thread of its own** (#960's second direction as written). A dispatch needs the format, the hash and the extraction cache from the ledger. The step thread holds the one connection inside the chunk's transaction, so on a pool of one that thread would wait for it for ever; on a wider pool it would read outside the chunk's transaction, which ADR-140 §3 keeps every lookup of stage 2 inside.
- **Taking out of order** (#960's third). ADR-140 §2's streaks are defined over the order the drain takes in.
- **A path of its own for slow formats** (#960's fourth). It needs a rule for what is slow, known before converting; WMF pictures inside a `.docx` are not seen by stage 1's detection.
- **Filling to the bound at once, with no width rule.** Up to 512 calls would queue on the workers, the wait before a control conversion would grow with them, and nothing would be converted sooner.
- **At a file that cannot be hashed, stopping and leaving it to the processor.** The file would be hashed twice, and an archive that has gone found later than the first failure that can see it, which ADR-210 §1 asks at.

## Consequences

- **Seven workers no longer idle behind one slow conversion**, until 512 occurrences are dispatched and not taken or the delegate ends. On Context's figures, about 315 conversions are done during the 90 s, and once the slow one answers the processor takes the answers already in hand. The throughput after the change is not measured in this record.
- **The heap holds up to 512 answers**, §4.
- **A stop costs up to 512 conversions**, §6.
- **Two copies of one content left unhashed by stage 1**, both cache misses, are converted twice where both are dispatched before either answer is stored (ADR-210 §4): now when they are within 512 of each other in read order, where it was 32.
- **ADR-220 §9's windows** stay held to a constant, 512.
- **`CONTEXT.md` needs no new term.** Reading while waiting is a mechanism of the reader, named in code only.
- **The javadoc that states the old rule changes with the code**: `ConversionDispatch`'s class javadoc (*"Nothing more is dispatched until the next chunk's reads begin, since this class dispatches only in `read()`"* and *"at most one chunk and the window"*), its read-ahead field, `update()` and `close()`; `PendingConversions.awaitAllDispatched`'s (*"only the step thread dispatches, inside `read()`"*) and `take`'s; and in `ExtractionJobConfiguration`, `LOOKAHEAD`'s (*"at most a chunk plus this many"*) and `extractionConversionDispatch`'s (*"nothing holds more than a chunk and that window ahead"*).

## Tests

`ConversionDispatchFeedsWhileWaitingTest` drives `ConversionDispatch.read`, `PendingConversions.take` and `close` directly, on the test's thread as the step's, over the real ledger with stage 1 run first, as `ConversionDispatchTest` does, and over `CuedExtractor`, a converter whose calls for the files named are held until the test lets them go, answering the rest at once, from its cache where told. A second thread of the test lets calls go and reads what the step thread has done; it touches no connection. Where a claim is about what was not read, it is read once the step thread is waiting again with no answer due to wake it, or, for §3, once it has been woken and is waiting again.

| Method | What it holds |
| --- | --- |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.theOtherWorkersGoOnConvertingWhileOneConversionIsHeld` | §1, §2, §6: with the first occurrence's call held, the converter answers the 511 after it, more than the 32 read when nothing waits; then every occurrence is taken once, in the order listed, and none is converted twice |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.readsNoFurtherThanTheBoundOfOccurrencesDispatchedAndNotTaken` | §2, §4: with every occurrence but the held one answered from the cache, 512 are read while the step waits, and not one more |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.readsWhileWaitingOnlyForAWorkerThatIsFree` | §2: every call held, nothing is read while eight calls are unanswered; after 25 of the 31 behind the held one are answered, one more is read, and one more for the next |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.failuresMetWhileWaitingReachTheStepOneAfterAnotherInTheOrderListed` | §6, ADR-140 §2: every call after the held one refused, the 511 refusals are met by the step in the order listed, each about its own occurrence |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.closingDropsEveryOccurrenceReadWhileWaitingAndKeepsNoneOfItsAnswers` | §6, ADR-181: after the held one is taken and the reader closed, nothing is pending for any of the 496 read ahead, and the extraction cache was asked to keep the held one's answer alone |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.waitingForEveryDispatchedConversionReadsNothingMore` | §6, ADR-184 §2: `awaitAllDispatched` reads nothing while it waits, though seven workers are free |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.aFileThatCannotBeHashedWhileWaitingIsFiledAsNotReadAndTheReadingGoesOn` | §7: a file gone after stage 1 is met while waiting, filed as could not be read with `NoSuchFileException`, never sent, and every occurrence after it is converted while the first is still held |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.anArchiveGoneWhileWaitingStopsTheStepAndBlamesNoOccurrence` | §7: the corpus root moved away while waiting, `take` throws `ArchiveGoneException` naming the root, while the call it waited on is still held, and nothing is stored |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.nothingIsReadWhileAnAnswerThatLostItsConnectionWaitsToBeTaken` | §3: an answer that lost its connection, held and not taken, stops reading though a worker is free; once it is taken, the next wait reads to the end of the listing |
| `engine.pipeline.ConversionDispatchFeedsWhileWaitingTest.anAnswerWakesTheStepThroughTheStepScopedPendingConversionsItIsBuiltWith` | §1, ADR-140 §3: through the step-scoped proxy `ExtractionJobConfiguration`'s `extractionPendingConversions` is, with a step bound to the test's thread alone, the held call let go while the step waits on it wakes the step with its answer |

`anAnswerWakesTheStepThroughTheStepScopedPendingConversionsItIsBuiltWith` is the one test handed the shipped bean rather than a `PendingConversions` of its own. A worker's thread has no step bound, so a call that signals its answer through the proxy fails on the worker, and the step waits for a wake that never comes: the stage hung so before this test was written. Its second thread interrupts a wait no answer ended within 20 s, so that fault fails the test instead of hanging it.

`waitingForEveryDispatchedConversionReadsNothingMore` holds a rule ADR-184 §2 already had, which reading while waiting must not undo: it fails against an `awaitAllDispatched` that reads as `take` now does.

No test holds §1's last bullet, that `take` reads nothing once the reader is closed: Spring Batch closes the reader only after the step's last item, and no `take` follows.

`ConversionDispatchTest`'s two tests and `PendingConversionsTest` stand as they are: what `read()` hands over and in what order, what `close()` drops, and what a failed call reaches the step as, are unchanged.
