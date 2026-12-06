package io.algernon.vespera.engine.pipeline;

import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.core.step.StepExecution;

/**
 * A loop's progress line, on the cadence ADR-093 fixed and ADR-192 section 8 capped. Over a known total T,
 * one INFO line every {@code max(1, min(5% of T, max(1,000, 1% of T rounded up)))} items: ADR-093's 5% or
 * 1,000, whichever comes first, up to a total of 100,000, and every 1% of the total above it, so that no
 * counter over a known total writes more than 100 lines. A 50,000-document stage reports 50 times, a
 * 200-document stage every ten.
 *
 * <p>A loop whose total is not known before it starts is a running counter ({@link #running}), which
 * states {@code N so far} at each count that is a multiple of {@code max(1,000, 10^(floor(log10 N) - 1))}:
 * every 1,000 below 100,000, then every 10,000, and so on. The census's running line has the same cadence,
 * implemented again in {@code corpus}, which may not depend on this class (ADR-192 section 6).
 *
 * <p>One instance per pass, held by whatever runs that pass, and single-threaded like the steps that
 * use it: Spring Batch runs these steps on the thread that launched them, and no progress counter is
 * shared across two of them.
 *
 * <p>ADR-459: its count is readable from another thread, and a counter made on a thread a step execution is
 * bound to is known to that step execution by its label, the latest made of a label replacing an earlier one,
 * so that {@code JobSampler} reads the count at each reading, whether or not the counter has said a line. It
 * is known to the step execution object itself (never its name or id), held weakly, so nothing outlives the
 * step execution and nothing of an earlier job is read for a later one. The registry takes no lock a step's
 * thread waits on, and logs nothing.
 */
final class StageProgress {

    /** ADR-093's ceiling on the gap between two lines, whatever the total up to 100,000 (ADR-192 section 8). */
    static final long REPORT_EVERY_ITEMS = 1_000L;

    /** ADR-093's other bound: 5% of the total, which is what wins on any corpus under 20,000. */
    static final int REPORT_EVERY_PERCENT = 5;

    private static final Logger log = LoggerFactory.getLogger(StageProgress.class);

    /** The label of a stage's progress line: its stage, and in brackets lowercase words. */
    static final String LABEL_SHAPE = "Stage [0-9][a-z]? \\([a-z0-9, -]+\\)";

    /** The whole text of a counter's line (ADR-198), which {@code JobSampler} admits. */
    static final Pattern COUNTER_LINE =
            Pattern.compile(LABEL_SHAPE + ": [0-9,]+( of [0-9,]+ \\([0-9]+%\\)| so far)");

    private final String stage;
    private final boolean running;
    private final long total;
    private final long reportInterval;

    private volatile long done;
    private long reportedAt;

    /** One step execution's counters by label, held weakly by the step execution (ADR-459). */
    private record Known(WeakReference<StepExecution> execution, Map<String, StageProgress> byLabel) {}

    private static final CopyOnWriteArrayList<Known> KNOWN = new CopyOnWriteArrayList<>();

    private StageProgress(String stage, boolean running, long total) {
        this.stage = stage;
        this.running = running;
        this.total = total;
        this.reportInterval = running ? 0L : intervalFor(total);
        becomeKnown();
    }

    /** Makes this counter known to the step execution bound to the current thread, if any (ADR-459 section 1). */
    private void becomeKnown() {
        StepContext context = StepSynchronizationManager.getContext();
        if (context == null) {
            return;
        }
        StepExecution execution = context.getStepExecution();
        KNOWN.removeIf(known -> known.execution().get() == null);
        for (Known known : KNOWN) {
            if (known.execution().get() == execution) {
                known.byLabel().put(stage, this);
                return;
            }
        }
        Map<String, StageProgress> byLabel = new ConcurrentHashMap<>();
        byLabel.put(stage, this);
        KNOWN.add(new Known(new WeakReference<>(execution), byLabel));
    }

    /**
     * The latest counter of {@code label} made under {@code execution} (the object itself, ADR-459), or null where
     * none was made on a thread it was bound to.
     */
    private static StageProgress knownTo(StepExecution execution, String label) {
        for (Known known : KNOWN) {
            if (known.execution().get() == execution) {
                return known.byLabel().get(label);
            }
        }
        return null;
    }

    /** A count and the total it counts to (null for a running counter), both read off one counter. */
    record Reached(long count, Long total) {}

    /**
     * What the latest counter of {@code label} under {@code execution} has reached, its count and total read off one
     * instance; null before its first item.
     */
    static Reached reachedBy(StepExecution execution, String label) {
        StageProgress counter = knownTo(execution, label);
        if (counter == null) {
            return null;
        }
        long reached = counter.done;
        return reached <= 0 ? null : new Reached(reached, counter.running ? null : counter.total);
    }

    /**
     * A counter over {@code total} items for the named loop — {@code stage} is the label an operator
     * reads: the stage's name and, after a comma, the unit counted. Every label but 6a's and 6b's names the
     * stage as its own lines do; those two are new wording, since those steps' own lines read {@code the
     * arrangement step ...} and {@code The generation step finished under ...} (ADR-192 section 4).
     */
    static StageProgress over(String stage, long total) {
        return new StageProgress(stage, false, total);
    }

    /** A counter over a loop with no total before it starts; it writes {@code <label>: N so far}. */
    static StageProgress running(String label) {
        return new StageProgress(label, true, 0L);
    }

    /**
     * Counts one item as done, and logs the progress line when this one crossed the cadence. Called
     * once per item, after the item is finished rather than before: a line saying 40% is done means 40%
     * is done.
     */
    void itemDone() {
        long reached = done + 1;
        done = reached;
        if (running) {
            if (done >= REPORT_EVERY_ITEMS && done % runningStep(done) == 0) {
                log.info("{}: {} so far", stage, count(done));
            }
            return;
        }
        if (done - reportedAt < reportInterval) {
            return;
        }
        reportedAt = done;
        log.info(
                "{}: {} of {} ({}%)",
                stage, count(done), count(total), total == 0 ? 100 : done * 100 / total);
    }

    /**
     * ADR-192 section 8: {@code max(1, min(floor(5T/100), max(1,000, ceil(T/100))))}. Up to 100,000 the
     * 1,000 is what bounds a large total and the 5% what bounds a small one; above it 1% is smaller than
     * 5% and larger than 1,000. Never zero — a total under 20 has a 5% that rounds to nothing, and a stage
     * is not asked to log a line per item because of it.
     */
    private static long intervalFor(long total) {
        long fivePercent = total * REPORT_EVERY_PERCENT / 100;
        long onePercentRoundedUp = (total + 99) / 100;
        return Math.max(1L, Math.min(fivePercent, Math.max(REPORT_EVERY_ITEMS, onePercentRoundedUp)));
    }

    /** A tenth of the power of ten at or below {@code reached}, and never less than 1,000. */
    private static long runningStep(long reached) {
        long powerOfTen = 1L;
        while (powerOfTen * 10 <= reached) {
            powerOfTen *= 10;
        }
        return Math.max(REPORT_EVERY_ITEMS, powerOfTen / 10);
    }

    /** Grouped, because six digits of occurrence count are read at a glance and 143203 is not. */
    private static String count(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }
}
