package io.algernon.vespera.engine.pipeline;

import java.lang.ref.WeakReference;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.core.step.StepExecution;

/**
 * What embedding scoring has embedded, in characters (ADR-467 section 2): the letters and digits of every occurrence it
 * has finished in this invocation, plus the current occurrence's characters times the chunks of it embedded, over the
 * chunks it was cut into, rounded down, over the total of every corpus survivor and usable seed.
 *
 * <p>Single-threaded in what it is told, and readable from another thread, as {@link StageProgress} is (ADR-459
 * section 1): a measure made on a thread a step execution is bound to is known to that step execution itself, held
 * weakly, the latest made replacing an earlier. {@link #reachedBy} takes no lock the step's thread waits on and logs
 * nothing, and reads its count and total off one instance.
 */
final class CharactersEmbedded {

    private record Known(WeakReference<StepExecution> execution, CharactersEmbedded measure) {}

    private static final CopyOnWriteArrayList<Known> KNOWN = new CopyOnWriteArrayList<>();

    private final long total;

    private long finished;
    private long characters;
    private int chunks;
    private int embedded;

    /** Whether a chunk has been embedded or an occurrence finished in this invocation. */
    private volatile boolean held;

    private volatile long done;

    private CharactersEmbedded(long total) {
        this.total = total;
        becomeKnown();
    }

    /** A measure over {@code total} characters, known to the step execution bound to the current thread, if any. */
    static CharactersEmbedded over(long total) {
        return new CharactersEmbedded(total);
    }

    private void becomeKnown() {
        StepContext context = StepSynchronizationManager.getContext();
        if (context == null) {
            return;
        }
        StepExecution execution = context.getStepExecution();
        KNOWN.removeIf(known -> known.execution().get() == null || known.execution().get() == execution);
        KNOWN.add(new Known(new WeakReference<>(execution), this));
    }

    /** The occurrence about to be embedded: its characters, and the chunks it was cut into. */
    void occurrenceChunked(long occurrenceCharacters, int occurrenceChunks) {
        characters = occurrenceCharacters;
        chunks = occurrenceChunks;
        embedded = 0;
    }

    /** One more chunk of the current occurrence is embedded (a chunk split as refused is one chunk). */
    void chunkEmbedded() {
        embedded++;
        publish();
    }

    /** The current occurrence's chunks are embedded: its characters are added whole. */
    void occurrenceFinished() {
        finished += characters;
        characters = 0;
        chunks = 0;
        embedded = 0;
        publish();
    }

    private void publish() {
        long partial = chunks <= 0 ? 0 : characters * Math.min(embedded, chunks) / chunks;
        done = finished + partial;
        held = true;
    }

    /**
     * What the latest measure made under {@code execution} has reached; null before its first chunk embedded or
     * occurrence finished, or where none was made on a thread the execution was bound to.
     */
    static StageProgress.Reached reachedBy(StepExecution execution) {
        for (Known known : KNOWN) {
            if (known.execution().get() == execution) {
                CharactersEmbedded measure = known.measure();
                if (!measure.held) {
                    return null;
                }
                return new StageProgress.Reached(measure.done, measure.total);
            }
        }
        return null;
    }
}
