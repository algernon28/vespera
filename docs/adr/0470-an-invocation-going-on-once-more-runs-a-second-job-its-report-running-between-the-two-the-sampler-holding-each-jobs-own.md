# ADR-470 — An invocation going on once more runs a second job, its report running between the two, the sampler holding each job's own

- **Date**: 2026-12-08
- **Status**: accepted on 2026-12-08.
- **Release**: patch
- **Decided**: under the operator's delegation, on [#989](https://github.com/algernon28/vespera/issues/989): that going on once more (ADR-461 §3.5) is a second job of the one invocation (§1); that `report.json`, its copy and `report.html` say the invocation is running between the two jobs, the first job's last write ending nothing where the invocation goes on once more (§2); that the second job continues the invocation running, and an invocation that has ended is never taken up again (§3); that where the second job cannot be started the invocation ends `failed` with exit code 1 (§4); and that everything `JobSampler` holds, reads, counts, samples, warns of, starts and freezes is the job's, a step the first job finished being, for the second, a step finished before its job began (§5).
- **Settles**: [#989](https://github.com/algernon28/vespera/issues/989); ADR-461's *What this does not decide*, *"Whether going on once more, §3.5, is a second job or a flow of the one job"* (§1).
- **Amends**: [ADR-265](0265-vespera-run-rewrites-a-progress-page-in-the-working-directory-while-it-runs.md) §2, *"Once more when the job ends, from `afterJob` … the last write marks it ended"*: the last write of the invocation's last job marks it ended; the first job's last write, where the invocation goes on once more, is a running one (§2). [ADR-461](0461-an-invocation-computes-each-value-it-is-not-given-and-stops-only-where-one-cannot-be-computed.md)'s *What this does not decide*, its first bullet: settled (§1). [ADR-268](0268-the-progress-page-shows-what-the-stage-that-removes-occurrences-has-removed-and-draws-to-the-data-viz-method.md) §1 and §2, [ADR-269](0269-the-progress-page-is-four-tabs-draws-a-hover-over-each-chart-and-lists-the-runs-the-working-directory-holds.md) §5, [ADR-382](0382-each-stage-has-a-chart-of-its-own-in-two-rows-frozen-once-it-finishes-and-kept-under-its-run-beside-the-report.md) §4 to §7, [ADR-418](0418-every-stages-chart-is-written-empty-as-the-job-of-vespera-run-begins-and-frozen-only-within-its-invocation.md) §1 to §3, [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §4 to §6 and [ADR-438](0438-a-steps-chart-is-kept-under-its-run-as-it-freezes-and-an-invocation-finding-the-step-finished-earlier-draws-it.md) §2: what each says the sampler holds, reads, counts, samples, warns of, starts or freezes *in the invocation*, *in this invocation* or *in its invocation* is the job's, and a step *finished in an earlier invocation* is a step its job finds finished under the run it reaches as the job begins (§5). Each carries a note at its head.
- **Keeps**: [ADR-362](0362-an-invocations-report-is-one-json-file-drawn-as-static-html-through-a-mustache-template-and-no-command-opens-anything.md) §3, the `invocation` object's fields and values, `outcome` and `exitCode` `null` while running, and the format; §4, one copy an invocation, named by its id. [ADR-364](0364-the-output-panel-is-copyable-text-of-the-whole-output-from-a-file-of-its-own-and-every-text-of-the-window-is-copyable.md) §3, the output file begun once, with the id the report mints. ADR-461 §3.5, going on once more from embedding scoring, computing nothing again, and no third time; and its Consequences, *"An invocation that goes on once more from embedding scoring empties the steps' charts as it goes on (ADR-432); a step finished before draws its kept chart"*. ADR-265 §4, a write that fails fails nothing. ADR-438 §1, a step's chart kept under its run as it freezes.

## Context

**Going on once more.** Where the relevance report writes a floor that is not the one the scoring run was minted under, the steps after it do nothing in that job, and the invocation goes on once more from embedding scoring (ADR-461 §3.5). `VesperaCommand.Run` starts the job; where the execution did not end unsuccessful and its context carries the mark `ComputedValues.goOnOnceMore` wrote, it starts the job a second time with the job parameter `onceMore`, and the census, reading that parameter, walks nothing and hands the job the walk the first job made. The steps before embedding scoring go through finished under runs already recorded (ADR-115); embedding scoring arrives at a scoring run minted under the floor written, and every step after it at runs minted under that one. ADR-461 left open whether this is a second job or a flow of the one job.

**What the report says between the two jobs.** `JobSampler.afterJob` makes the job's last reading and hands it to the report as the last, and the report marks the invocation `ended` on it, its `outcome` the job's, `completed`, and its exit code 0. The second job's `beforeJob` then takes the ended invocation up again under its id, start and output file, clearing its end, outcome and exit code. For the time between the two, `report.json`, its copy and `report.html` say the invocation has ended, completed, with exit code 0, while it runs. Three sentences are false over that time:

- ADR-265 §2: *"the last write marks it ended under the same lock, so no write of the running page can land over the last one"*: writes of the running invocation land over a write that marked it ended.
- `InvocationReportFile.Invocation.hasEnded`, *"Whether the invocation's last write was made"*: a report whose `state` is `ended` is not the invocation's last write.
- The window's status line, shown while the report says the invocation runs and hidden once it says it has ended (`InvocationsStatusLine.shows`), hides and shows again.

**Where the second job cannot be started.** `VesperaCommand.Run` ends the report with `runEnds(1)` where `JobOperator.start` throws. Between the two jobs that finds the invocation ended `completed`, and `runEnds` keeps an outcome already written, so the report says `completed` with exit code 1.

**What the sampler holds.** `JobSampler` is one bean of the process and listens to each job from `beforeJob` to `afterJob`. As each job begins it forgets what it held: the samples and the charts kept in memory, the verdicts counted at the start, the runs reading made at the start, and whether a runs reading or a chart's write was warned of; and it writes each step's chart empty (ADR-418 §1, ADR-432 §4). Its javadoc, and the records it implements, say each of these *in the invocation*: a failed runs reading *"logged once in the invocation"* (ADR-269 §5), each chart *"of this invocation"*, *"a frozen chart is not written again in its invocation"* (ADR-382 §6, ADR-418 §2), and a step finished *"in an earlier invocation"* read off the runs reading made as the job began (ADR-432 §5, ADR-438 §2). Every invocation but one going on once more runs one job, so the two have been one.

**What the second job reaches.** From embedding scoring on, the second job reaches runs the first did not: a chart frozen in the first job under the old scoring run is of a run the invocation does not arrive at. Before embedding scoring it reaches the runs the first job reached, and the runs reading made as the second job begins lists the steps the first job finished under them. For a step that records its completion under a run, the first job wrote, as the step's chart froze, a copy under that run, `charts/<run id>/chart-step-<step>.json` (ADR-438 §1).

## Decision

### 1. Going on once more is a second job of the one invocation

**The invocation that goes on once more starts the job a second time**, with the job parameter `onceMore`, as `VesperaCommand.Run` does. The two jobs are one invocation: one id, one start, one copy of the report and one output file (ADR-362 §4, ADR-364 §3), one closing line after the second, and one exit code. What the report holds of the invocation, the `invocation` object, its refusals, closing line, next value and counts, is the invocation's; what it holds of the job, its steps, legs, charts, runs, faults and what the step removing occurrences removed, is the reading of the job in hand (§5).

### 2. Between the two jobs, the invocation runs

**The first job's last reading, where the invocation goes on once more, ends nothing.** The invocation goes on once more where the job's execution did not end unsuccessful and its context carries the mark of ADR-461 §3.5: the test `VesperaCommand.Run` makes to start the second job, made in one place and asked by both. At `afterJob` of such a job the sampler makes the job's last reading as at the end of any job, its scheduled writes stopped, each step's state as the job left it and each chart sampled and frozen as a job's last reading samples and freezes it, and hands it to the report as a running write: `state` `running`, `outcome`, `exitCode` and `ended` `null`, `writtenAt` the instant of the write. `report.json`, its copy and `report.html` are written so.

**The invocation is marked ended only by the last write of its last job, or by `runEnds`.** ADR-265 §2's sentence holds of the invocation as written: its last write marks it ended under the lock, and no write of the running invocation lands over it. A job whose execution ended unsuccessful ends the invocation as any job does, whatever mark its context carries: no second job is started.

### 3. The second job continues the invocation; an ended invocation is not taken up again

**The second job's first reading finds the invocation running and continues it**, under its id, its start, its copy and its output file; nothing is minted or begun again. **An invocation whose report says it has ended stays ended**: a job that starts after it, whatever its parameters, begins a new invocation, with an id of its own, as a job started with no command begun does. The report reads no job parameter: the path by which a job going on once more took an ended invocation up again goes.

### 4. Where the second job cannot be started, the invocation ends `failed`

**Where the start of the second job throws, `runEnds(1)` ends the running invocation**: `state` `ended`, `outcome` `failed`, `exitCode` 1, `ended` the instant of that write, `closing` `null`, and the steps, legs and charts as the first job's last reading left them. Where the second job ran and ended unsuccessful, its own last write ended the invocation `failed`, or `stopped`, as any job's does, and `runEnds(1)` keeps that outcome.

### 5. What the sampler holds is the job's

**Everything `JobSampler` holds is the job's, and is forgotten as each job begins, the second job of an invocation going on once more among them**: the samples behind the charts and each chart held in memory, every chart's file written empty at the job's first reading, the verdicts counted at the start, the runs reading made as the job begins and the one made as it ends, and whether a failed runs reading and a chart that could not be written were warned of. So:

- **A chart is started once and frozen once in its job**, and a frozen chart is not written again in its job: the second job writes it empty and draws it again (ADR-418 §1, §2), as ADR-461's Consequences have it.
- **A step finished in an earlier invocation is, for the sampler, a step its job finds finished under the run it reaches, in the runs reading made as the job begins.** For the second job, a step the first job finished under a run the second reaches again is such a step: it freezes holding the chart the first job kept under that run (ADR-438 §2), and that chart is not written over.
- **A failed runs reading and a chart that could not be written are each warned of once in the job**, so at most twice in an invocation that goes on once more.
- **A kind's count before the job, and what the step removing occurrences removed, are counted from the job's start** (ADR-268 §2, ADR-382 §5).

The records amended say *invocation* of these; in an invocation of one job the two are the same, and nothing they decide of it moves. `JobSampler`'s javadoc and comments say *job* where they mean the job, and the method that reads the start's runs reading is named for the job, not for an earlier invocation.

### 6. Run ids

No class of `corpus`, `extraction`, `similarity`, `embedding` or `synthesis` changes, and `pipeline` is in no stage's version (ADR-222): no run id moves.

## Consequences

- **The window's status line stays shown from the first job's start to the second's end**, and the ending panel is not drawn until the invocation has ended. A script reading `report.json` between the two jobs reads an invocation running, with no exit code.
- **Between the two jobs `report.json` holds the first job's last reading**: every step as the first job left it, the steps after the relevance report finished having done nothing. The second job's first reading gives every step `not started` again, and the steps before embedding scoring go through finished.
- **The invocation that cannot start its second job reads `failed`, exit code 1**, where it read `completed`, exit code 1.
- **A step the first job finished draws, in the second, the chart the first kept under its run**, marked finished before the job began. Where the first job could not write that chart under its run, a failed write it warned of, the second job's chart of the step says *finished in an earlier invocation*; the words are not changed for that case.
- **The census's chart is drawn again by the second job**, which walks nothing: it holds what the census of the second job did, as each chart holds its job's.

## Alternatives refused

- **The interim ended state accepted, and ADR-265 §2 amended to say so.** A reader of `report.json` could not tell an invocation that ended from one that will go on; the window's status line and ending panel would show an ending that is not one.
- **The sampler never ending the invocation, `runEnds` alone ending it.** Every invocation's report would change, not only one going on once more: the job's last write would no longer be the invocation's, and the report of a job driven without its command, as every listener test drives it, would never end.
- **What the sampler holds kept for the invocation.** From embedding scoring on the second job reaches runs the first did not, so a chart frozen under the first job's run would stay frozen over a step running under another; and with the first job's runs reading, a step the first job finished would freeze again, holding the second job's sample, and be written over the chart the first kept under its run.
- **Going on once more as a flow of the one job.** Its steps would run twice in one job execution, each step's execution read by its name, and the sampler, the report's steps and the census's hand-over would need a rule for a step's second execution; the second job needs none.

## Tests

| Method | What it holds |
| --- | --- |
| `engine.pipeline.TheReportOfAnInvocationThatGoesOnOnceMoreTest.betweenItsTwoJobsTheInvocationIsRunning` | §2: a first job that ended completed and carries the once-more mark leaves `report.json` and its copy saying `running`, with no outcome, exit code or end, and the invocation ends `completed`, exit code 0, after its second job |
| `…aFirstJobThatFailedEndsTheInvocationThoughItCarriesTheMark` | §2: a first job that failed, carrying the mark, ends the invocation `failed`, exit code 1 |
| `…anInvocationThatHasEndedIsNotTakenUpAgain` | §3: a job started with `onceMore` after the invocation's report says it has ended begins an invocation of its own, under another id, its output begun a second time |
| `…whereTheSecondJobCannotBeStartedTheInvocationEndsFailed` | §4: `vespera run` whose first job goes on once more and whose second cannot be started ends its report `failed`, exit code 1 |
| `…aStepTheFirstJobFinishedIsDrawnByTheSecondFromTheChartItKept` | §5: the extraction finished by the first job freezes in the second holding the chart the first kept under its run, marked finished before the job, and the chart kept is left as the first job wrote it |

`engine.pipeline.InvocationReportTest.aJobThatGoesOnOnceMoreIsTheSameInvocation` is amended: its first job carries the once-more mark, as a first job that goes on once more does (§3).

Not held by a test: that a failed runs reading and a chart that could not be written are each warned of once a job (§5), which the sampler does already and this record does not change.

## What this does not decide

- **Whether `ProgressCharts`' words *finished in an earlier invocation* say something else for a step the first job of the same invocation finished**, which they say only where that job could not keep the step's chart under its run.

## What the implementation owes

- **`ComputedValues`**: one test of whether a job's execution goes on once more, its status not unsuccessful and its context carrying the mark, asked by `VesperaCommand.Run` and by `JobSampler` (§2).
- **`JobSampler.afterJob`**: where that test holds, the job's last reading is made as now and handed to the report as a running one, so that `InvocationReport.job` neither ends the invocation nor takes the job's outcome (§2).
- **`InvocationReport.jobStarts`**: no `onceMore` path; a job starting finds the invocation running and continues it, or finds it ended and begins a new one; `JobSampler.beforeJob` no longer reads the `onceMore` parameter for it (§3). The class javadoc's sentence on an ended invocation taken up again goes.
- **`JobSampler`'s javadoc and comments**: *job* where they say *invocation* of what it holds (§5): at least the runs reading's warning, the charts and their warning held, the frozen chart not written again, and `finishedInAnEarlierInvocation`, renamed for the job.
- Each test above green, and `InvocationReportTest` as amended.
