package io.algernon.vespera.ui;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * How a snapshot reaches the toolkit's thread (ADR-467 §6, §7): through an {@link AtomicReference} and one pending
 * flag. A snapshot offered where none is pending is posted once through the toolkit's {@link Executor}; one offered while
 * one is pending takes its place and posts nothing, so never more than one post is pending whatever the reader's pace
 * and the toolkit's, and the toolkit draws the latest snapshot offered. A snapshot that takes another's place takes its
 * output's text first ({@link Snapshot.Output#then}). A snapshot whose act is not the window's latest is dropped as it
 * comes to be drawn, drawing nothing, and its output's text is put before that of the next snapshot offered (§7).
 */
final class Handover {

    private final Executor toolkit;
    private final LongSupplier act;
    private final Consumer<Snapshot> draw;
    /** The snapshot offered and not drawn yet; a snapshot dropped stays here, to give its output's text to the next. */
    private final AtomicReference<Snapshot> latest = new AtomicReference<>();
    private final AtomicBoolean pending = new AtomicBoolean();
    private volatile boolean stopped;

    /**
     * {@code toolkit} runs what is posted on the toolkit's thread, {@code act} says the window's latest act and
     * {@code draw} draws a snapshot there.
     */
    Handover(Executor toolkit, LongSupplier act, Consumer<Snapshot> draw) {
        this.toolkit = toolkit;
        this.act = act;
        this.draw = draw;
    }

    /** Offers {@code read} for drawing: posts it once, or takes the place of the snapshot pending, with its output's text after that snapshot's. */
    void offer(Snapshot read) {
        if (stopped) {
            return;
        }
        Snapshot before;
        Snapshot merged;
        do {
            before = latest.get();
            merged = before == null ? read : read.withOutput(before.output().then(read.output()));
        } while (!latest.compareAndSet(before, merged));
        if (pending.compareAndSet(false, true)) {
            toolkit.execute(this::drawTheLatest);
        }
    }

    /** Drops whatever is pending, and whatever is offered after. */
    void stop() {
        stopped = true;
        latest.set(null);
    }

    private void drawTheLatest() {
        pending.set(false);
        if (stopped) {
            return;
        }
        Snapshot taken = latest.get();
        if (taken == null) {
            return;
        }
        if (taken.act() != act.getAsLong()) {
            // read before the operator's latest act: drawn by nothing, its output's text kept for the next
            return;
        }
        if (latest.compareAndSet(taken, null)) {
            draw.accept(taken);
        }
    }
}
