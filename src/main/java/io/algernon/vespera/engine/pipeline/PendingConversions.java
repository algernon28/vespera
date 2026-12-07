package io.algernon.vespera.engine.pipeline;

import io.algernon.vespera.engine.extraction.DoclingCallTimeoutException;
import io.algernon.vespera.engine.extraction.DoclingConnectionLostException;
import io.algernon.vespera.engine.extraction.DoclingResponse;
import io.algernon.vespera.engine.ledger.OccurrenceId;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * The seam between the width {@link ConversionDispatch} dispatches ahead of and the one occurrence at
 * a time {@link ExtractionItemProcessor} is actually handed (ADR-140).
 *
 * <p>{@link #none()} is what a caller gets when nothing dispatches ahead of it: direct construction of
 * {@link ExtractionItemProcessor}, exactly as {@code ExtractionItemProcessorTest} does, is the one path
 * this class exists to leave completely unchanged -- every {@link #take} against it reports nothing
 * pending, and the processor falls back to placing the call itself, synchronously, as it always has.
 */
class PendingConversions {

    private final Map<Long, Entry> pending = new ConcurrentHashMap<>();

    /** The occurrences whose file could not be read by the reader, each with the cause the file system gave. */
    private final Map<Long, String> couldNotBeRead = new ConcurrentHashMap<>();

    /** Guards {@link #answered}, and is what {@link #take} waits on while it reads ahead (ADR-466). */
    private final Object answeredLock = new Object();

    /** How many dispatched calls have been answered, however they ended; moves only under {@link #answeredLock}. */
    private long answered;

    /** What {@link #take} runs to read and dispatch while it waits; {@code null} where nothing reads ahead. */
    private volatile Runnable readWhileWaiting;

    /** An instance that never holds anything dispatched, so every {@link #take} finds nothing pending. */
    static PendingConversions none() {
        return new PendingConversions();
    }

    /**
     * Registers what {@link #take} runs, on the thread that calls it, each time it waits on a call not yet
     * answered, to read and dispatch more (ADR-466 section 1); {@code null} withdraws it. An instance that
     * is given none reads nothing, as {@link #none()} does.
     */
    void readWhileWaitingWith(Runnable readOnce) {
        this.readWhileWaiting = readOnce;
    }

    /**
     * Wakes a {@link #take} that waits: a dispatched call has been answered, with an answer, a failure or a
     * cancellation. Called by the worker's future once it is complete, and does nothing else (ADR-466
     * section 1).
     */
    private void callAnswered() {
        synchronized (answeredLock) {
            answered++;
            answeredLock.notifyAll();
        }
    }

    /**
     * What a worker's call runs once it is complete: bound to this instance itself, so that a worker never
     * calls through the step-scoped proxy the reader holds, which has no step context on a worker thread
     * (ADR-140 section 3). Asked for on the step thread, at each dispatch.
     */
    Runnable answeredSignal() {
        return this::callAnswered;
    }

    /** How many occurrences are held dispatched and not taken, those filed as could not be read among them. */
    int held() {
        return pending.size() + couldNotBeRead.size();
    }

    /** How many held calls are not yet answered: a call on a worker, running or queued; a cache hit is complete. */
    int unanswered() {
        int count = 0;
        for (Entry entry : pending.values()) {
            if (!entry.future().isDone()) {
                count++;
            }
        }
        return count;
    }

    /** Whether any answer held and not taken is a call that lost its connection (ADR-466 section 3). */
    boolean holdsALostConnection() {
        for (Entry entry : pending.values()) {
            Future<DoclingResponse> future = entry.future();
            if (future.isDone() && !future.isCancelled()) {
                try {
                    future.get();
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof DoclingConnectionLostException) {
                        return true;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return false;
    }

    /**
     * Files {@code future} as the eventual answer for {@code occurrenceId}, dispatched ahead of it.
     * {@code onResolved} runs on whichever thread calls {@link #take}, never on the worker that
     * completed {@code future} -- it is the write half of a cache hit or miss the reader already
     * decided on its own thread (ADR-140 section 3), placed once the answer is in hand. {@code
     * contentHash} is the key the reader looked the cache up under, which {@link #keyOf} hands to the
     * processor so that it records that value and hashes no file a second time (ADR-206 section 2).
     */
    void dispatch(
            OccurrenceId occurrenceId,
            String contentHash,
            Future<DoclingResponse> future,
            Consumer<DoclingResponse> onResolved) {
        pending.put(occurrenceId.value(), new Entry(future, onResolved, false, contentHash));
    }

    /**
     * Files {@code response}, which the extraction cache already held, as the answer for {@code
     * occurrenceId}: complete at once, and told apart by {@link #answeredFromCache}, because an answer
     * read from the cache says nothing about whether the converter answers now (ADR-184 section 4).
     * {@code contentHash} is the key the cache was read under, filed as for {@link #dispatch}.
     */
    void dispatchCached(OccurrenceId occurrenceId, String contentHash, DoclingResponse response) {
        pending.put(
                occurrenceId.value(),
                new Entry(CompletableFuture.completedFuture(response), cached -> { }, true, contentHash));
    }

    /**
     * Files {@code occurrenceId} as one whose file could not be read when the reader hashed it, with what
     * the file system reported (ADR-210 section 5). No call is dispatched for it and nothing is written;
     * {@link #takeCouldNotBeRead} hands the cause to the processor on the occurrence's turn, before it
     * hashes anything, so the drain's order is unchanged (ADR-140 section 2).
     */
    void dispatchCouldNotBeRead(OccurrenceId occurrenceId, String cause) {
        couldNotBeRead.put(occurrenceId.value(), cause);
    }

    /**
     * What the file system reported when the reader could not read {@code occurrenceId}'s file, removed from
     * what is held, or empty where the reader filed no such thing.
     */
    Optional<String> takeCouldNotBeRead(OccurrenceId occurrenceId) {
        return Optional.ofNullable(couldNotBeRead.remove(occurrenceId.value()));
    }

    /**
     * The key the reader looked the cache up under for {@code occurrenceId}, empty where nothing is held
     * for it. Read before {@link #take}, which removes the entry.
     */
    Optional<String> keyOf(OccurrenceId occurrenceId) {
        return Optional.ofNullable(pending.get(occurrenceId.value())).map(Entry::contentHash);
    }

    /** Whether the answer held for {@code occurrenceId} came from the cache. False if nothing is held. */
    boolean answeredFromCache(OccurrenceId occurrenceId) {
        Entry entry = pending.get(occurrenceId.value());
        return entry != null && entry.fromCache();
    }

    /**
     * Returns once every call dispatched and not yet taken has finished, however it ended, and takes
     * none of them (ADR-184 section 2): each stays held and is taken in read order afterwards. It covers
     * every entry in the map, so the current chunk's untaken occurrences as well as the read-ahead
     * window's. It reads ahead nothing, unlike {@link #take}: it relies on nothing being dispatched
     * meanwhile, which holds because only the step thread dispatches, inside {@code read()} and inside
     * {@code take()} while it waits (ADR-466 section 5), and it is this thread that waits here, outside
     * {@code take}.
     */
    void awaitAllDispatched() {
        for (Entry entry : pending.values()) {
            try {
                entry.future().get();
            } catch (ExecutionException | CancellationException ended) {
                // Ended unanswered or abandoned; that is an answer for take() to unwrap, not for here.
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while awaiting the dispatched conversions", e);
            }
        }
    }

    /**
     * The response dispatched ahead for {@code occurrenceId}, blocking until the worker converting it
     * hands one back -- empty if nothing was dispatched for it, which the caller reads as "place the
     * call yourself." Runs the dispatching reader's own {@code onResolved} callback on this thread once
     * the answer arrives.
     *
     * <p>While the call is not yet answered, this thread reads and dispatches through the hook {@link
     * #readWhileWaitingWith} registered, and waits until any dispatched call is answered, without polling
     * (ADR-466 section 1). The entry waited on stays held until it has been taken.
     *
     * @throws DoclingCallTimeoutException if that is how the dispatched call ended, unwrapped so it
     *     reads exactly as it would have from a direct, synchronous call to {@code convert}
     * @throws RuntimeException whatever else the dispatched call threw, unwrapped for the same reason:
     *     the processor tells a rejected call and a lost connection apart by type (ADR-175), and a text
     *     converted in parts whose whole read failed ({@code CouldNotBeReadException}, ADR-210) arrives as
     *     that, from here, as it would from a direct call
     */
    Optional<DoclingResponse> take(OccurrenceId occurrenceId) {
        Entry entry = pending.get(occurrenceId.value());
        if (entry == null) {
            return Optional.empty();
        }
        try {
            readWhileWaitingOn(entry.future());
            pending.remove(occurrenceId.value());
            DoclingResponse response = entry.future().get();
            entry.onResolved().accept(response);
            return Optional.of(response);
        } catch (ExecutionException e) {
            switch (e.getCause()) {
                case DoclingCallTimeoutException timedOut -> throw timedOut;
                case RuntimeException runtime -> throw runtime;
                case Error error -> throw error;
                case null, default -> throw new IllegalStateException(
                        "the conversion dispatched ahead for occurrence " + occurrenceId.value() + " failed",
                        e.getCause());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "interrupted while awaiting the conversion dispatched ahead for occurrence "
                            + occurrenceId.value(),
                    e);
        }
    }

    /**
     * Returns once {@code future} is answered, reading ahead each time any call is answered. The count of
     * answered calls is read before the future is looked at, and the wait lasts only while it is
     * unchanged, so an answer arriving between the look and the wait is not missed.
     */
    private void readWhileWaitingOn(Future<DoclingResponse> future) {
        Runnable readOnce = readWhileWaiting;
        if (readOnce == null) {
            return;
        }
        while (true) {
            long seen;
            synchronized (answeredLock) {
                seen = answered;
            }
            if (future.isDone()) {
                return;
            }
            readOnce.run();
            if (future.isDone()) {
                return;
            }
            synchronized (answeredLock) {
                try {
                    while (answered == seen) {
                        answeredLock.wait();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("interrupted while awaiting a dispatched conversion", e);
                }
            }
        }
    }

    /**
     * Drops what was dispatched ahead for {@code occurrenceId} and cancels its call, for an occurrence
     * the reader dispatched and the step ended without taking (ADR-176). Nothing was written for it: a
     * response is written only in {@link #take}. A {@link #take} for it afterwards finds nothing
     * pending, where the entry left in place would be waited on for a call that will never run.
     */
    void abandon(OccurrenceId occurrenceId) {
        couldNotBeRead.remove(occurrenceId.value());
        Entry entry = pending.remove(occurrenceId.value());
        if (entry != null) {
            entry.future().cancel(true);
        }
    }

    /** One dispatched answer, and what to do with it -- on the taking thread -- once it arrives. */
    private record Entry(
            Future<DoclingResponse> future,
            Consumer<DoclingResponse> onResolved,
            boolean fromCache,
            String contentHash) {}
}
