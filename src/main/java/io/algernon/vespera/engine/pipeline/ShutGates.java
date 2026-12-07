package io.algernon.vespera.engine.pipeline;

import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.infrastructure.item.ExecutionContext;

/**
 * The steps of this invocation that ended at a shut gate (ADR-265 section 3): having done nothing for want of
 * a value, their own or one an earlier step's gate required. The job's sampler and the invocation report read it to tell such a step
 * from one that finished. It decides nothing: the gates are where they are, and each calls {@link #record}
 * after it has decided.
 *
 * <p>Backed by the job execution's own {@link ExecutionContext}, as {@link InvocationRuns} is.
 */
final class ShutGates {

    /** Namespaced so these keys cannot collide with anything else a step writes into the context. */
    private static final String KEY_PREFIX = "vespera.shut-gate.";

    private final ExecutionContext executionContext;

    ShutGates(ExecutionContext executionContext) {
        this.executionContext = executionContext;
    }

    /** The record of the job that the step running under {@code chunkContext} belongs to. */
    static ShutGates in(ChunkContext chunkContext) {
        return new ShutGates(
                chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext());
    }

    /** Records that {@code step} ended at a shut gate that no profile value's absence shut. */
    void record(String step) {
        record(step, null);
    }

    /**
     * Records that {@code step} ended at a shut gate, and the profile value whose absence shut it, or {@code null}
     * where no absent value did (ADR-362 section 3).
     */
    void record(String step, String key) {
        executionContext.putString(KEY_PREFIX + step, key == null ? "" : key);
    }

    /** The profile value whose absence shut {@code step}'s gate, where it recorded one. */
    java.util.Optional<String> keyOf(String step) {
        String recorded = executionContext.containsKey(KEY_PREFIX + step) ? executionContext.getString(KEY_PREFIX + step) : "";
        return recorded.isEmpty() || recorded.equals(step) ? java.util.Optional.empty() : java.util.Optional.of(recorded);
    }

    /**
     * Why an invocation stopped where a value it needs could not be computed (ADR-455 section 6): the closing line,
     * in plain words, and what {@code next-invocation.properties} holds beside it.
     */
    record Stop(String line, NextInvocationFile.Contents next) {}

    private static final String STOP_PREFIX = "vespera.stop.";

    /**
     * Records that {@code step} ended at a shut gate for want of {@code key}, or of no key where it is {@code null},
     * and that the invocation stops there with {@code stop}.
     */
    void record(String step, String key, Stop stop) {
        record(step, key);
        if (stop != null) {
            executionContext.putString(STOP_PREFIX + "line." + step, stop.line());
            executionContext.putString(STOP_PREFIX + "invocation." + step, stop.next().invocation().name());
            executionContext.putString(STOP_PREFIX + "wants." + step, String.join(" ", stop.next().wants()));
            executionContext.putString(STOP_PREFIX + "answer." + step, Boolean.toString(stop.next().answer()));
            executionContext.putString(STOP_PREFIX + "arrangement." + step, stop.next().arrangement().orElse(""));
        }
    }

    /** The stop the first step in job order that stopped the invocation recorded, where one did. */
    java.util.Optional<Stop> firstStop() {
        for (String step : InvocationReport.STEPS_IN_JOB_ORDER) {
            if (executionContext.containsKey(STOP_PREFIX + "line." + step)) {
                String wants = executionContext.getString(STOP_PREFIX + "wants." + step);
                String arrangement = executionContext.getString(STOP_PREFIX + "arrangement." + step);
                return java.util.Optional.of(new Stop(
                        executionContext.getString(STOP_PREFIX + "line." + step),
                        new NextInvocationFile.Contents(
                                NextInvocationFile.Invocation.valueOf(
                                        executionContext.getString(STOP_PREFIX + "invocation." + step)),
                                wants.isEmpty() ? java.util.List.of() : java.util.List.of(wants.split(" ")),
                                Boolean.parseBoolean(executionContext.getString(STOP_PREFIX + "answer." + step)),
                                arrangement.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(arrangement))));
            }
        }
        return java.util.Optional.empty();
    }

    /** Whether {@code step} recorded that it ended at a shut gate. */
    boolean shutAt(String step) {
        return executionContext.containsKey(KEY_PREFIX + step);
    }
}
