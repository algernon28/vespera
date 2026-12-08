package io.algernon.vespera.ui;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * The clock of the window's reader (ADR-469 §1): one platform daemon thread, {@link #THREAD}, that takes one look, the
 * next begun {@link #EVERY} after the last ended, so a slow look delays the next and two never overlap; {@link #now}
 * asks for a look at once; {@link #stop} ends the thread, a look under way finishing and its snapshot drawn by nothing.
 * Built as {@link CheckClock} is.
 */
final class ReadingClock {

    private static final System.Logger log = System.getLogger(ReadingClock.class.getName());

    /** How long after a look ended the next begins. */
    static final Duration EVERY = Duration.ofSeconds(1);

    /** The thread's name. */
    static final String THREAD = "the control panel reads the working directory";

    private final Supplier<Snapshot.Asked> asked;
    private final Reader reader;
    private final Handover handover;
    private final Object lock = new Object();
    private boolean askedAtOnce;
    private boolean stopped;
    private boolean started;

    /** {@code asked} gives what the next look is asked, {@code reader} takes it and {@code handover} carries what it read to the toolkit. */
    ReadingClock(Supplier<Snapshot.Asked> asked, Reader reader, Handover handover) {
        this.asked = asked;
        this.reader = reader;
        this.handover = handover;
    }

    /** Starts the thread; the first look follows {@link #EVERY} after, the window having read its first as it opened. */
    void start() {
        synchronized (lock) {
            if (started || stopped) {
                return;
            }
            started = true;
        }
        Thread.ofPlatform().daemon().name(THREAD).start(this::loop);
    }

    /** Asks for a look at once, and the next regular one {@link #EVERY} after it. */
    void now() {
        synchronized (lock) {
            askedAtOnce = true;
            lock.notifyAll();
        }
    }

    /** Stops the thread; a look under way ends, its snapshot drawn by nothing, and none follows. */
    void stop() {
        synchronized (lock) {
            stopped = true;
            lock.notifyAll();
        }
        handover.stop();
    }

    private void loop() {
        while (true) {
            try {
                synchronized (lock) {
                    long deadline = System.nanoTime() + EVERY.toNanos();
                    while (!stopped && !askedAtOnce) {
                        long left = deadline - System.nanoTime();
                        if (left <= 0) {
                            break;
                        }
                        lock.wait(left / 1_000_000, (int) (left % 1_000_000));
                    }
                    if (stopped) {
                        return;
                    }
                    askedAtOnce = false;
                }
                Snapshot read = reader.read(asked.get());
                boolean over;
                synchronized (lock) {
                    over = stopped;
                }
                if (!over) {
                    handover.offer(read);
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException failed) {
                // a look that fails is taken again at the next
                log.log(System.Logger.Level.WARNING, "a look at the working directory failed: " + failed);
            } catch (Throwable failed) {
                // not a look that can be taken again: said before the thread ends
                log.log(System.Logger.Level.ERROR, "the control panel's reading ended: " + failed);
                throw failed;
            }
        }
    }
}
