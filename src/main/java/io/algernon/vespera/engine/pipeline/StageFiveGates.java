package io.algernon.vespera.engine.pipeline;

import java.util.Optional;

/**
 * Stage 5's gate preamble as one seam (ADR-132): the gates a step consults before it does any work,
 * asked in the ledger's fixed order, answering either open — with the values an open step goes on to
 * use — or shut, with the one sentence that explains which gate stopped it.
 *
 * <p><b>One interface, seven call sites.</b> Each of stage 5's tasklets used to ask {@link
 * EmbeddingModelGate}, {@link SeedGate} and {@link UsableSeedGate} one at a time and word its own shut
 * reasons. The reasons are the same four facts everywhere — no model named, no finished seed walk, no
 * usable seed, a seed file that could not be opened — and seven copies of a sentence is seven chances
 * for one of them to say something the others do not. This is the module those seven now cross: a
 * caller names the gates its step needs, and the answer is a {@link Preamble} it logs without composing
 * a word.
 *
 * <p><b>The gates keep their own logic and their own identity.</b> {@link SeedGate} still chains
 * {@link RedundancyGate}, because stage 4's floor is a condition of stage 5's ancestry rather than a
 * fourth value this module asks for, and {@code SeedGateTest} and {@code EmbeddingModelGateTest} pin
 * those gates directly. This module composes them; it does not replace them. {@link ArrangementGate}
 * is not one of the three at all — it approves a named arrangement, which is a different kind of
 * question from whether a profile value is set.
 *
 * <p><b>Two call shapes, because stage 5 has two step shapes.</b> A scoring-half step, the labelling
 * report among them, consults all three gates and so asks both seed-usability questions; the
 * seed/corpus comparison runs before the model gate by design (ADR-086, ADR-092) and consults the seed
 * walk and both seed-usability questions. Each entry point asks its gates in the same order and shares
 * the one reason vocabulary, so the shapes differ in which gates they name and in nothing else.
 *
 * <p>The labelling report once had a shape of its own, {@code modelAndSeedWalk}, which asked neither
 * seed-usability question and left the report to shut on finding no scores. Finding that out meant
 * resolving the scoring run, which minted it behind ADR-083's gate, the seed measurement run with it,
 * and behind ADR-155's gate as well (#309). ADR-160 withdrew that entry point, and {@code
 * modelAndSeedWalk} is now only the first half of {@code modelSeedWalkUsable}.
 *
 * <p><b>A fourth reason, asked right after the usable-seed question (ADR-155 section 3).</b> A seed
 * file that would not open while seed extraction's step was unfinished this invocation is a different
 * fact from no seed having produced text, and it shuts the same steps the usable-seed gate does, in
 * the same vocabulary.
 */
final class StageFiveGates {

    private StageFiveGates() {}

    /**
     * The three gates a scoring-half step consults: a model named (ADR-084), a finished seed walk
     * (ADR-064), and a seed that produced text (ADR-083), in that order — and, ADR-155's addition, a
     * seed file that would not open.
     *
     * <p>The model asked about is the one {@link StageRuns#embeddingModelNamed()} answers: the profile's,
     * else the configured default (ADR-298), until the scoring run is minted, and the name that run was minted under from then on, so a model
     * cleared from the profile part-way through an invocation shuts no step of a run already started
     * (ADR-228 section 2, ADR-117).
     */
    static Preamble modelSeedWalkUsable(String subject, StageRuns model, SeedGate seeds, UsableSeedGate usable) {
        Preamble open = modelAndSeedWalk(subject, model, seeds);
        if (!open.isOpen()) {
            return open;
        }
        if (!usable.anySeedUsable()) {
            return shut(subject, Gate.USABLE_SEED, Optional.of("seedFolder"));
        }
        if (usable.seedFileCouldNotOpen()) {
            return shut(subject, Gate.SEED_FILE_COULD_NOT_OPEN, Optional.of("seedFolder"));
        }
        return open;
    }

    /**
     * The first two of {@link #modelSeedWalkUsable}'s gates: a model named and a finished seed walk.
     *
     * <p>No step calls this on its own any longer (ADR-160). The labelling report did, and so never
     * asked either seed-usability question, which let it mint a scoring run behind ADR-083's gate and
     * ADR-155's (#309).
     */
    private static Preamble modelAndSeedWalk(String subject, StageRuns model, SeedGate seeds) {
        Optional<String> modelName = model.embeddingModelNamed();
        if (modelName.isEmpty()) {
            return shut(subject, Gate.EMBEDDING_MODEL, Optional.of("embeddingModel"));
        }
        Optional<SeedGate.SeedWalk> seedWalk = seeds.seedWalk();
        if (seedWalk.isEmpty()) {
            return shut(subject, Gate.SEED_WALK, seeds.valueWhoseAbsenceShuts());
        }
        return new Preamble(modelName, seedWalk, Optional.empty(), Optional.empty(), Optional.empty());
    }

    /**
     * The two gates the seed/corpus comparison consults: a finished seed walk and a usable seed — and,
     * ADR-155's addition, a seed file that would not open. It runs before the model gate — the
     * comparison reads stored {@code extraction_metric} columns and needs no model (ADR-086,
     * ADR-092) — so it never names one.
     */
    static Preamble seedWalkAndUsable(String subject, SeedGate seeds, UsableSeedGate usable) {
        Optional<SeedGate.SeedWalk> seedWalk = seeds.seedWalk();
        if (seedWalk.isEmpty()) {
            return shut(subject, Gate.SEED_WALK, seeds.valueWhoseAbsenceShuts());
        }
        if (!usable.anySeedUsable()) {
            return shut(subject, Gate.USABLE_SEED, Optional.of("seedFolder"));
        }
        if (usable.seedFileCouldNotOpen()) {
            return shut(subject, Gate.SEED_FILE_COULD_NOT_OPEN, Optional.of("seedFolder"));
        }
        return new Preamble(Optional.empty(), seedWalk, Optional.empty(), Optional.empty(), Optional.empty());
    }

    /** One gate, and the clause its own line has always said it shuts with. */
    private enum Gate {
        /** No embedding model named in the profile or in configuration (ADR-084, ADR-298). */
        EMBEDDING_MODEL("no embedding model is named"),
        /**
         * No seed folder named, stage 4's floor unset, or the seed folder's walk unfinished (ADR-064,
         * ADR-080, ADR-089) — the three causes {@link SeedGate} answers as one.
         */
        SEED_WALK("no seed folder is named, or stage 4's gate is shut, or the seed walk has not finished"),
        /** A seed folder whose documents produced no text, or none outside their page headers and footers (ADR-083, ADR-232). */
        USABLE_SEED("no seed document produced any text outside its page headers and footers"),
        /** A seed file that would not open when seed extraction read it (ADR-155). */
        SEED_FILE_COULD_NOT_OPEN("a seed file could not be opened");

        private final String reason;

        Gate(String reason) {
            this.reason = reason;
        }

        String reason() {
            return reason;
        }
    }

    private static Preamble shut(String subject, Gate gate, Optional<String> key) {
        return new Preamble(
                Optional.empty(),
                Optional.empty(),
                Optional.of(subject + " is gated: " + gate.reason() + "."),
                key,
                Optional.ofNullable(stopOf(gate, key)));
    }

    /**
     * Where the invocation stops for {@code gate}, in plain words (ADR-461 section 6), or {@code null} where it stops
     * at stage 4, whose own step says why.
     */
    private static ShutGates.Stop stopOf(Gate gate, Optional<String> key) {
        return switch (gate) {
            case EMBEDDING_MODEL -> NextAction.embeddingModelWanted();
            case SEED_WALK -> key.filter("boilerplateDocumentFrequencyFloor"::equals).isPresent()
                    ? null
                    : NextAction.seedFolderWanted();
            case USABLE_SEED -> NextAction.seedGaveNoText();
            case SEED_FILE_COULD_NOT_OPEN -> NextAction.seedFileCouldNotOpen();
        };
    }

    /**
     * What a step's preamble answered: the model name and finished seed walk it asked for where their
     * gates are open, and — where one is shut — the sentence that explains it, the profile value whose
     * absence shut it, where one did (ADR-362 section 3), and where the invocation stops in plain words (ADR-461
     * section 6). It is open exactly when it carries no shut sentence.
     */
    record Preamble(
            Optional<String> modelName,
            Optional<SeedGate.SeedWalk> seedWalk,
            Optional<String> shutSentence,
            Optional<String> key,
            Optional<ShutGates.Stop> stop) {

        /** Whether every gate the step named was open. */
        boolean isOpen() {
            return shutSentence.isEmpty();
        }
    }
}
