package io.algernon.vespera.engine.extraction;

import io.algernon.vespera.engine.corpus.DetectedFormat;
import io.algernon.vespera.engine.corpus.DetectedSubtype;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.springframework.web.client.ResourceAccessException;

/**
 * A {@link DoclingExtractor} whose conversions answer on cue, for a test about what stage 2's reader asks the
 * converter while the step waits on one slow conversion (ADR-466).
 *
 * <p>A conversion of a file it is told to {@linkplain #hold hold} does not answer until the test {@linkplain #letGo
 * lets it go}, or until {@code heldAtMost} has passed, so that a test run against a reader that never lets the step
 * stop waiting fails instead of hanging. Every other conversion answers at once: converted, or refused where it is
 * told to {@linkplain #refuseEveryCallNotHeld refuse}. A held file can be told to {@linkplain
 * #holdAndThenLoseTheConnection lose its connection} when let go. Files are known by their names, which the tests
 * keep distinct.
 *
 * <p>The cache answers for the files it is told to {@linkplain #answerFromTheCache answer from the cache}, known by
 * their content hash, and misses for every other. {@link #lookedUp()} lists every hash asked of it, one for each
 * occurrence the reader dispatched, in that order, because the reader asks the cache once for each on its own thread
 * before anything else (ADR-140 section 3). {@link #remembered()} lists what a caller asked it to keep, which is how a
 * test claims what was kept.
 *
 * <p>{@link #started()} lists the conversions placed, by file name, in the order they began, and {@link #ended()}
 * counts those that answered or failed. A test waits on both through methods that are woken as they change; nothing
 * here sleeps.
 *
 * <p>Lives in this package for the reason {@link ScriptedExtractor} gives: the constructor it extends is
 * package-private.
 */
public final class CuedExtractor extends DoclingExtractor {

    /** The status a refused call carries; which status it is does not matter to the tests. */
    public static final int REFUSED = 422;

    private static final DoclingResponse CONVERTED =
            new DoclingResponse(ConversionStatus.SUCCESS, List.of(), 0d, null, "{}");

    private final Duration heldAtMost;

    private final Set<String> held = ConcurrentHashMap.newKeySet();

    private final Set<String> losingTheConnection = ConcurrentHashMap.newKeySet();

    private final Set<String> inTheCache = ConcurrentHashMap.newKeySet();

    private final Map<String, CountDownLatch> cues = new ConcurrentHashMap<>();

    /** Guarded by this: the conversions begun, by file name, in the order they began. */
    private final List<String> started = new ArrayList<>();

    /** Guarded by this: the held conversions begun and not yet let go, oldest first. */
    private final List<String> waitingForTheirCue = new ArrayList<>();

    /** Guarded by this: the conversions that answered or failed, by file name. */
    private final List<String> ended = new ArrayList<>();

    /** Guarded by this. */
    private final List<String> lookedUp = new ArrayList<>();

    /** Guarded by this. */
    private final List<String> remembered = new ArrayList<>();

    private volatile boolean holdingEveryCall;

    private volatile boolean refusingTheRest;

    private volatile boolean letGoForGood;

    /** A converter that holds nothing yet, a held call answering by itself once {@code heldAtMost} has passed. */
    public CuedExtractor(Duration heldAtMost) {
        super(null, null);
        this.heldAtMost = heldAtMost;
    }

    /** Holds the conversion of {@code file} until it is let go. */
    public void hold(Path file) {
        held.add(file.getFileName().toString());
    }

    /** Holds every conversion until it is let go. */
    public void holdEveryCall() {
        holdingEveryCall = true;
    }

    /** Holds the conversion of {@code file} until it is let go, and then fails it as a lost connection. */
    public void holdAndThenLoseTheConnection(Path file) {
        hold(file);
        losingTheConnection.add(file.getFileName().toString());
    }

    /** Answers {@code file} from the cache, so that no conversion of it is placed. */
    public void answerFromTheCache(Path file) {
        inTheCache.add(contentHashFor(file));
    }

    /** Refuses at once every conversion it does not hold, with {@link #REFUSED} and the file's name as the body. */
    public void refuseEveryCallNotHeld() {
        refusingTheRest = true;
    }

    /** Lets the held conversion of {@code file} answer, now if it has begun, or at once when it begins. */
    public void letGo(Path file) {
        cueFor(file.getFileName().toString()).countDown();
    }

    /**
     * Lets go the held conversion that began first of those not yet let go, other than {@code file}'s, waiting up to
     * {@code atMost} for one to have begun. Returns its file name, or empty where none began in time.
     */
    public Optional<String> letGoTheOldestHeldOtherThan(Path file, Duration atMost) throws InterruptedException {
        String except = file.getFileName().toString();
        String chosen;
        synchronized (this) {
            long deadline = System.nanoTime() + atMost.toNanos();
            while ((chosen = waitingForTheirCue.stream().filter(name -> !name.equals(except)).findFirst().orElse(null))
                    == null) {
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    return Optional.empty();
                }
                TimeUnit.NANOSECONDS.timedWait(this, left);
            }
            waitingForTheirCue.remove(chosen);
        }
        cueFor(chosen).countDown();
        return Optional.of(chosen);
    }

    /** Lets every held conversion answer, and every conversion begun from now on answer at once. */
    public void letGoEverything() {
        letGoForGood = true;
        cues.values().forEach(CountDownLatch::countDown);
    }

    /** Whether {@code count} conversions have answered or failed, waiting up to {@code atMost}. */
    public synchronized boolean endedWithin(int count, Duration atMost) throws InterruptedException {
        long deadline = System.nanoTime() + atMost.toNanos();
        while (ended.size() < count) {
            long left = deadline - System.nanoTime();
            if (left <= 0) {
                return false;
            }
            TimeUnit.NANOSECONDS.timedWait(this, left);
        }
        return true;
    }

    /** How many conversions have answered or failed. */
    public synchronized int ended() {
        return ended.size();
    }

    /** Whether the conversion of {@code file} has answered or failed. */
    public synchronized boolean hasEnded(Path file) {
        return ended.contains(file.getFileName().toString());
    }

    /** The file names of the conversions begun, in the order they began. */
    public synchronized List<String> started() {
        return List.copyOf(started);
    }

    /** The content hashes the cache was asked about, one for each occurrence dispatched, in that order. */
    public synchronized List<String> lookedUp() {
        return List.copyOf(lookedUp);
    }

    /** The content hashes a caller asked this converter to keep an answer for, in that order. */
    public synchronized List<String> remembered() {
        return List.copyOf(remembered);
    }

    @Override
    public Optional<DoclingResponse> cached(String contentHash, ExtractorIdentity extractorIdentity) {
        synchronized (this) {
            lookedUp.add(contentHash);
        }
        return inTheCache.contains(contentHash) ? Optional.of(CONVERTED) : Optional.empty();
    }

    @Override
    public synchronized void remember(String contentHash, ExtractorIdentity extractorIdentity, DoclingResponse response) {
        remembered.add(contentHash);
    }

    @Override
    public DoclingResponse convertUncached(Path file, DetectedFormat format, DetectedSubtype subtype) {
        String name = file.getFileName().toString();
        boolean holding = !letGoForGood && (holdingEveryCall || held.contains(name));
        synchronized (this) {
            started.add(name);
            if (holding) {
                waitingForTheirCue.add(name);
            }
            notifyAll();
        }
        try {
            if (holding) {
                cueFor(name).await(heldAtMost.toNanos(), TimeUnit.NANOSECONDS);
                synchronized (this) {
                    waitingForTheirCue.remove(name);
                }
                if (losingTheConnection.contains(name)) {
                    throw new DoclingConnectionLostException(file, new ResourceAccessException("connection reset"));
                }
                return CONVERTED;
            }
            if (refusingTheRest) {
                throw new DoclingCallRejectedException(file, REFUSED, name);
            }
            return CONVERTED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while held: " + name, e);
        } finally {
            synchronized (this) {
                ended.add(name);
                notifyAll();
            }
        }
    }

    private CountDownLatch cueFor(String name) {
        CountDownLatch cue = cues.computeIfAbsent(name, n -> new CountDownLatch(1));
        if (letGoForGood) {
            cue.countDown();
        }
        return cue;
    }
}
