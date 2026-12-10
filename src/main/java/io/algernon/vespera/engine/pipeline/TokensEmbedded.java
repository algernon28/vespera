package io.algernon.vespera.engine.pipeline;

import java.lang.ref.WeakReference;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.core.step.StepExecution;

/**
 * The tokens the embedding runtime reported for what embedding scoring has embedded in this invocation (ADR-478): the
 * sum of each chunk's {@code prompt_eval_count}, the pieces of a chunk split per ADR-144 included. The runtime is the
 * only tokenizer (ADR-091), so nothing here estimates: it holds nothing until the first positive count.
 *
 * <p>Known to the bound step execution as {@link CharactersEmbedded} is, the latest made replacing an earlier;
 * {@link #reachedBy} takes no lock and logs nothing.
 */
final class TokensEmbedded {

    private record Known(WeakReference<StepExecution> execution, TokensEmbedded measure) {}

    private static final CopyOnWriteArrayList<Known> KNOWN = new CopyOnWriteArrayList<>();

    private long sum;

    /** Whether a positive count has been reported in this invocation. */
    private volatile boolean held;

    private volatile long done;

    private TokensEmbedded() {
        StepContext context = StepSynchronizationManager.getContext();
        if (context == null) {
            return;
        }
        StepExecution execution = context.getStepExecution();
        KNOWN.removeIf(known -> known.execution().get() == null || known.execution().get() == execution);
        KNOWN.add(new Known(new WeakReference<>(execution), this));
    }

    /** A measure holding nothing, known to the step execution bound to the current thread, if any. */
    static TokensEmbedded counting() {
        return new TokensEmbedded();
    }

    /** The tokens the runtime reported for one more chunk; a count of 0 or less changes nothing. */
    void reported(long tokens) {
        if (tokens <= 0) {
            return;
        }
        sum += tokens;
        done = sum;
        held = true;
    }

    /** The tokens the latest measure made under {@code execution} holds; null before the first positive count. */
    static Long reachedBy(StepExecution execution) {
        for (Known known : KNOWN) {
            if (known.execution().get() == execution) {
                TokensEmbedded measure = known.measure();
                return measure.held ? measure.done : null;
            }
        }
        return null;
    }
}
