package io.algernon.vespera.ui;

/**
 * What takes one look at the working directory for the window (ADR-467 §11): given what the window asks, it reads and
 * gives the snapshot. The window's own is {@link Looking}; a test gives the window one that wraps it.
 */
@FunctionalInterface
interface Reader {

    /** The snapshot of one look at what {@code asked} names. */
    Snapshot read(Snapshot.Asked asked) throws InterruptedException;
}
