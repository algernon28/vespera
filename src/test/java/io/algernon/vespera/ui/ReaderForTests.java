package io.algernon.vespera.ui;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The window's reader (ADR-468 §11) as a test gives it: {@link Looking} over the window's state, wrapped so that the
 * test can hold the next look until it lets it go, or do something as the next look begins, and know which thread took
 * that look. A look not armed reads at once.
 */
final class ReaderForTests implements Reader {

    private final Reader real;
    private final AtomicReference<Runnable> atTheNextLook = new AtomicReference<>();
    private final CountDownLatch begun = new CountDownLatch(1);
    private final CountDownLatch letGo = new CountDownLatch(1);
    private volatile boolean holding;
    private volatile Thread tookIt;

    /** A reader that reads as the window's own reads, over {@code state}. */
    ReaderForTests(ControlPanelState state) {
        this.real = new Looking(state);
    }

    @Override
    public Snapshot read(Snapshot.Asked asked) throws InterruptedException {
        Runnable doing = atTheNextLook.getAndSet(null);
        if (doing != null) {
            tookIt = Thread.currentThread();
            doing.run();
            begun.countDown();
            if (holding) {
                letGo.await();
            }
        }
        return real.read(asked);
    }

    /** Holds the next look, whichever thread takes it, until {@link #letGo()}. */
    void holdTheNextLook() {
        holding = true;
        atTheNextLook.set(() -> { });
    }

    /** Does {@code doing} as the next look begins, on the thread that takes it, before the look reads anything. */
    void atTheNextLook(Runnable doing) {
        atTheNextLook.set(doing);
    }

    /** Whether the look armed has begun within {@code bound}. */
    boolean begunWithin(Duration bound) throws InterruptedException {
        return begun.await(bound.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Lets the look held go on; a look not held is not changed. */
    void letGo() {
        letGo.countDown();
    }

    /** The thread that took the look armed; null before it begins. */
    Thread tookIt() {
        return tookIt;
    }
}
