# ADR-452 — *Shut down Docker* is off while the check finds the Docker daemon down

- **Date**: 2026-12-05
- **Status**: accepted on 2026-12-05.
- **Release**: patch
- **Decided**: by the operator on 2026-12-05, having pressed *Shut down Docker* with Docker already shut down and read *"Docker was not shut down: wsl -u root --exec docker compose -p vespera stop exited 1: Cannot connect to the Docker daemon at unix:///var/run/docker.sock. Is the docker daemon running?. The Docker engine was not stopped."*: that the button is greyed out where Docker is already off (§1). This record's own: that *off* is the last check's daemon row reading *KO*, and nothing else of the check (§1); that the button stays on before the first check and where the daemon is not asked (§1); that its caption and the shut-down itself are unchanged (§2); and the test.
- **Amends**: [ADR-390](0390-vespera-uses-docker-engine-alone-the-control-panel-starts-it-as-it-opens-and-a-button-stops-the-sidecars-then-the-engine.md) §5, *"It is enabled whether or not a child runs, and disabled only while a shut-down it started runs"*: it is disabled too while the window's last check found the Docker daemon *KO* (§1). [ADR-430](0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md) §5, *"Shut down Docker is as ADR-390 §5 has it: its question, the child stopped first, disabled only while its own shut-down runs"*: as §1 has it. Both carry a note at their heads.
- **Keeps**: ADR-390 §3, the shut-down's two steps, no engine check before it, and step 1's refusal leaving both as they were; its §5's question, the child stopped first, and *"Why the child is stopped first, and the button not disabled"* while a child runs; its §6's lines. ADR-430 §3, what the check asks and that it starts nothing; its §4, when it is done; its §8, *Shut down Docker*'s caption. [ADR-437](0437-start-dockers-and-shut-down-dockers-lines-are-shown-in-the-output-panel-as-each-is-logged.md): the shut-down's lines in the output panel.

## Context

**What the operator met.** With Docker already shut down, by the button or otherwise, *Shut down Docker* stays enabled. Pressed and gone on with, the shut-down runs ADR-390 §3's step 1, `docker compose -p vespera stop`, which exits 1 on a daemon that does not answer; step 1's refusal stops nothing, and the window shows *"Docker was not shut down: … Cannot connect to the Docker daemon … The Docker engine was not stopped."* Each further press shows the same line. The button offers a shut-down there is nothing to shut down for, and its line reads as a failure.

**What the window already knows.** ADR-430 §3's check asks the daemon every 5 s, and at once after a shut-down has returned (ADR-430 §4), without starting it, and shows its row *OK*, *KO*, or a dash where it is not asked, Docling and Ollama both being on another machine. *Start Docker* is already enabled and disabled by that row (ADR-430 §5).

## Decision

### 1. The button is off while the last check found the daemon *KO*

***Shut down Docker* is disabled while a shut-down it started runs, as before, and while the window's last check found the Docker daemon *KO*.** Otherwise it is enabled:

- **Before the first check has come back**, nothing being known of the daemon, it is enabled, as ADR-390 §5 has it.
- **Where the daemon row is a dash**, not asked because Docling and Ollama are both on another machine, it is enabled: the check knows nothing of this machine's engine, which the shut-down stops.
- **Where the daemon is *OK***, whatever the containers' and the models' rows read, it is enabled.
- **While a child runs**, the rule is the same: the child does not disable it (ADR-390 §5).

The check after the shut-down has returned, done at once (ADR-430 §4), finds the daemon *KO* where the shut-down stopped it, and the button goes off with it; a start of Docker, by *Start Docker* or by an invocation, brings the daemon back, and the next check turns it on again.

### 2. Nothing else changes

**The shut-down is unchanged**: still no engine check before it (ADR-390 §3). A press made before the check has seen the daemon go down, within its 5 s, still runs step 1 and shows its refusal's line, as ADR-390 §6 has it. **Its caption is unchanged** (ADR-430 §8): it says what the button does, and the daemon's row in the header says why it is off.

### 3. The modules, and run ids

**In `io.algernon.vespera.ui`**: `Cockpit` alone. No module of the jar changes, so **no run id moves**.

## Alternatives refused

- **A press with the daemon down answered *"Docker is not running: nothing to shut down"***, the button left on. The operator asked for the button greyed out; and telling a daemon down from step 1's other refusals would need the engine check ADR-390 §3 refuses before a shut-down.
- **A caption of its own while it is off**, as Run's says what holds it. Run is held by many things in an order; this button by one, which the daemon's row already shows beside it.
- **Off before the first check**, as *Start Docker* is. *Start Docker* has nothing to do until the check says what is down; a shut-down is wanted most when Docker is up, and the check comes within seconds.

## Consequences

- **With Docker off, *Shut down Docker* is greyed out** within a check of the daemon going down, and comes back on within a check of it answering again.

## Known limits

- **Between the daemon going down and the next check**, at most 5 s, the button is still on, and a press shows step 1's refusal (§2).

## Tests

| Method | What it holds |
| --- | --- |
| `ui.TheShutDownDockerButtonTest.itIsOffWhileTheCheckFindsTheDaemonDownAndWhileItsShutDownRuns` | §1: the first check held, the button on; the daemon *KO*, off; the daemon *OK* with Docling and Ollama *KO*, on; Docling and Ollama both on another machine, the daemon a dash, on; the daemon *OK*, pressed and gone on with, off while its shut-down runs, then on again |

ADR-430's tests that press *Shut down Docker* (`ui.TheStartDockerButtonTest.itIsOffWhileEverythingHereAnswersWhileItRunsWhileAnInvocationRunsAndForServicesOnAnotherMachine`, `ui.TheWindowChecksAndStartsNothingAsItOpensTest.itChecksAgainEveryFiveSecondsAndAtOnceAfterAStartAShutDownAndAnInvocationEnding`, `ui.RunAndAutoLabelWaitForDoclingAndOllamaTest.runsCaptionSaysItWaitsForTheFirstCheckAndForAStartOrAShutDown`) and ADR-437's (`ui.StartDockerAndShutDownDockerShowWhatTheyDoInTheOutputPanelTest`) have the check answer the daemon *OK* at the press, so the button is on; what each holds is unchanged.

## What the implementation owes

- `Cockpit.showEnablement`: *Shut down Docker* disabled while its shut-down runs or the last check's daemon reads *KO*. Its javadoc cites this record.
- The test above passing, and the tests named under it passing as amended.
