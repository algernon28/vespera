# ADR-488 — The unit run's heap is two gigabytes, and its test context cache holds eight

- **Date**: 2026-12-12
- **Status**: accepted on 2026-12-12.
- **Release**: patch
- **Settles**: how much heap the unit run's one forked JVM has, and how many Spring test contexts it keeps for reuse ([#1021](https://github.com/algernon28/vespera/issues/1021)).
- **Keeps**: [ADR-357](0357-the-unit-runs-http-client-selector-managers-run-on-platform-threads.md) and [ADR-386](0386-the-tests-java-runs-in-english-as-used-in-the-united-states-on-every-machine.md) whole: surefire's `argLine` keeps what each put there. Failsafe's `argLine` is unchanged. Every line of `src/main`. No run id moves.
- **Rests on**: the whole unit run, run on Linux with Java 26 and G1 at capped heaps (a megabyte or gigabyte of memory here is a power of 1024, as `-Xmx2g` counts it, ADR-371), with GC logs and heap dumps of the fork; the strongly reachable set of each dump computed with every soft, weak and phantom reference cleared; Spring Framework 7.0's `ContextCacheUtils`, which reads `spring.test.context.cache.maxSize` through `SpringProperties`.

## Context

Surefire's fork set no heap, so it took the JVM's default, a quarter of the machine's memory: 4 GB on a 16 GB machine, less on a smaller one. Whether the run passed depended on how much memory the machine had.

### Measured

- **What the fork holds strongly is small but for the contexts.** Between the control panel's tests the strongly reachable set was 110 to 170 MB, and inside a test that opens several windows it rose to about 450 MB for that test alone; one cockpit and four stages outlived their tests, together a few kilobytes. Once the whole-job tests started, it grew with Spring's test context cache: Spring keeps up to 32 contexts by default, the run builds more than 32 distinct ones, and the cache stayed full, with 32 `AnnotationConfigApplicationContext`s, 33 Hikari pools, about 200 threads and 116 JDK HTTP clients reachable. Each context's bean factory keeps the class-file metadata of every configuration class it parsed, about 690,000 `ClassFileMethodMetadata` across the 32. When a 1 GB fork ran out of heap after 1,198 tests, the 32 cached contexts were two thirds of what was strongly reachable, about 20 MB each.
- **The rest of the heap fills with soft caches.** JavaFX's software pipeline keeps its effect images in an `ImagePool` of soft references, and the AspectJ weaver keeps the classes it read in a soft map. Both grow until the heap is full and are cleared before the JVM runs out, so the occupancy after a full collection, about 1.8 GB of a 2 GB fork, says nothing of what the run needs.
- **By heap and cache bound**, the whole run:

| Heap | Contexts cached | Result | Contexts built | Wall time |
| --- | --- | --- | --- | --- |
| 2 GB | 32, the default | passes | 126 | 880 s |
| 1 GB | 32, the default | out of heap after 1,198 tests, in the whole-job tests | — | — |
| 1 GB | 8 | passes | 131 | 869 s |
| 512 MB | 8 | out of heap after 392 tests, in a control panel test with several windows open | — | — |

The time to build all the contexts the run builds was 33 to 34 seconds either way.

## Decision

### §1. Spring's test support keeps at most eight contexts

`src/test/resources/spring.properties` sets `spring.test.context.cache.maxSize=8`. Spring reads it from the class path's root in every test JVM, surefire's, failsafe's or an IDE's. The run builds five contexts more than under the default, and the cache's share of the heap falls from about 640 MB to about 160 MB.

### §2. Surefire's fork has a 2 GB heap on every machine

Surefire's `argLine` carries `-Xmx2g`. The whole run passes in 1 GB under §1, so 2 GB is twice what it needs, and the soft caches fill the rest. It is the same heap on Linux CI, on the NTFS job's Windows runner and on a developer's machine, so whether a run passes no longer depends on the machine's memory.

## Alternatives rejected

- **Only raise the heap, or leave it to the machine.** The cache is full from the whole-job tests on, so a larger heap moves the ceiling without bounding what fills it, and the next tests that add contexts reach it again.
- **Fewer than eight contexts.** Not measured; eight already brings the cache's share below the control panel tests' own peak, which no cache bound changes.
- **Close each context after its class, `@DirtiesContext` everywhere.** It builds a context for every class that names one, where the bounded cache builds five more than the default.

## Consequences

- **The run fits 1 GB with one gigabyte to spare**, and a machine with less than 8 GB of memory, whose default would have been below 2 GB, gets 2 GB.
- **A machine with more than 8 GB of memory, CI's 16 GB runners among them, gives the fork less heap than before**, 2 GB where its default was about 4 GB; the margin there rests on the whole run measured passing in 1 GB.
- **A test class whose configuration is new builds a context and may evict one**; the run then rebuilds the evicted one where a later class names it. Measured, that is five builds and a few seconds.

## What this does not decide

- **What can exhaust a 4 GB fork under the default cache.** Not reproduced: under the default cache a 2 GB fork passed, and no dump of a fork's strongly reachable set came to more than about 1.25 GB, as a heap dump counts it, with every reference at eight bytes.
- **The failsafe fork's heap.** Its integration tests are few and build few contexts.

## Tests

- `TheUnitRunsHeapIsStatedAndItsContextCacheBoundedTest.theUnitRunsForkIsStartedWithATwoGigabyteHeap`: surefire's `argLine` sets the heap once, at `-Xmx2g` (§2).
- `TheUnitRunsHeapIsStatedAndItsContextCacheBoundedTest.theContextCacheKeepsAtMostEightContexts`: Spring's test support, in the running JVM, keeps at most eight contexts, fewer than its default (§1).
