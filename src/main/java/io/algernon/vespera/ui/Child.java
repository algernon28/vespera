package io.algernon.vespera.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The one process the control panel started (ADR-278 §3, §5, §6; ADR-285 §5): its standard error merged into its
 * standard output, read to the end by one thread into a tail of the last {@value #TAIL_LINES} lines kept in memory
 * only; stopped by killing its descendants first and then it, by Stop or as the control panel ends (ADR-307); and said
 * to have ended as {@link HowItEnded} decides.
 * It is built only by starting a process builder, and it is the only class that ends a process.
 */
public final class Child {

    public static final int TAIL_LINES = 200;

    /** How many lines read are held for the output panel at most until it lets them go (ADR-364 section 7). */
    public static final int HELD_LINES = 10_000;

    /** The lines held, the last of {@code lines} being line {@code count} of every line read since the start. */
    public record Held(long count, List<String> lines) {
        public Held {
            lines = List.copyOf(lines);
        }
    }

    public static final String STOP_CONFIRMATION =
            "Stopping loses the work done since the running step's last commit, and the next vespera run continues"
                    + " from there.";

    private final Process process;
    private final Deque<String> tail = new ArrayDeque<>();
    private final Deque<String> held = new ArrayDeque<>();
    private long count;
    private boolean letGo;
    private final Thread reader;
    private final AtomicBoolean stoppedByItsOwnStop = new AtomicBoolean();

    private Child(Process process) {
        this.process = process;
        this.reader = Thread.ofPlatform().daemon().name("child-output-" + process.pid()).unstarted(this::drain);
    }

    /** Starts the process with standard error merged into standard output and begins reading it. */
    public static Child start(ProcessBuilder builder) throws IOException {
        builder.redirectErrorStream(true);
        Child child = new Child(builder.start());
        child.reader.start();
        return child;
    }

    public long pid() {
        return process.pid();
    }

    /** A snapshot of the last {@value #TAIL_LINES} lines, in the order written. */
    public List<String> tail() {
        synchronized (tail) {
            return List.copyOf(tail);
        }
    }

    /** Every line read since the start that is still held, and how many have been read (ADR-364 section 7). */
    public Held held() {
        synchronized (tail) {
            return new Held(count, List.copyOf(held));
        }
    }

    /** Lets the held lines go, and holds no line read after: the panel shows the output file from now on. */
    public void letGo() {
        synchronized (tail) {
            letGo = true;
            held.clear();
        }
    }

    /** Kills the descendants, then the child, and returns once all are gone; records that this was a Stop. */
    public void stop() throws InterruptedException {
        stoppedByItsOwnStop.set(true);
        List<ProcessHandle> descendants = kill();
        process.waitFor();
        for (ProcessHandle descendant : descendants) {
            try {
                descendant.onExit().get();
            } catch (ExecutionException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /**
     * Kills the descendants, then the child, as {@link #stop} does but not as a Stop, and waits for all of them to end
     * within the bound (ADR-307 §1): the kills are made before any wait, so the bound decides only how long this waits
     * to see them end.
     *
     * @return whether every one of them was seen to end within the bound
     */
    public boolean endWithin(Duration bound) throws InterruptedException {
        long deadline = System.nanoTime() + bound.toNanos();
        List<ProcessHandle> descendants = kill();
        if (!process.waitFor(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS)) {
            return false;
        }
        for (ProcessHandle descendant : descendants) {
            try {
                descendant.onExit().get(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
            } catch (TimeoutException notInTime) {
                return false;
            } catch (ExecutionException e) {
                throw new IllegalStateException(e);
            }
        }
        return true;
    }

    /** Kills the descendants the child has now, then the child, waiting for none of them; returns the descendants. */
    private List<ProcessHandle> kill() {
        List<ProcessHandle> descendants = process.descendants().toList();
        descendants.forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
        return descendants;
    }

    /** Empty when the child has not ended, with its output read to the end, within the bound. */
    public Optional<Ending> waitForEnding(Duration bound) throws InterruptedException {
        long deadline = System.nanoTime() + bound.toNanos();
        if (!process.waitFor(bound.toNanos(), TimeUnit.NANOSECONDS)) {
            return Optional.empty();
        }
        reader.join(Math.max(1, Duration.ofNanos(deadline - System.nanoTime()).toMillis()));
        return endingNow();
    }

    /**
     * The ending without any wait (ADR-456 §6): empty while the process is alive or its reading thread has not read
     * the output to the end, otherwise the ending as {@link #waitForEnding} gives it.
     */
    public Optional<Ending> endingNow() {
        if (process.isAlive() || reader.isAlive()) {
            return Optional.empty();
        }
        int exitCode = process.exitValue();
        Optional<String> lastLine = tail().reversed().stream().filter(line -> !line.isBlank() && !line.startsWith("Report: ")).findFirst();
        return Optional.of(new Ending(HowItEnded.of(stoppedByItsOwnStop.get(), exitCode), exitCode, lastLine));
    }

    private void drain() {
        try (BufferedReader lines = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = lines.readLine()) != null) {
                synchronized (tail) {
                    tail.addLast(line);
                    if (tail.size() > TAIL_LINES) {
                        tail.removeFirst();
                    }
                    count++;
                    if (!letGo) {
                        held.addLast(line);
                        if (held.size() > HELD_LINES) {
                            held.removeFirst();
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
