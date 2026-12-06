package io.algernon.vespera.ui;

import java.io.IOException;
import java.nio.file.Path;

/**
 * The main class of {@link PrintingJars#detaching()}: a child whose output a process outside its descendants holds open
 * (ADR-456 section 7). Started as the jar is, with the command's arguments, it starts a copy of itself, the parent, on
 * its own standard output and error; the parent starts a third, the holder, on the same streams, prints
 * {@link #HOLDER} and the holder's pid, and ends. The holder, whose parent is gone, is no descendant of the child, and
 * sleeps holding the child's output open until it is killed. Once the parent has ended the child prints
 * {@link #ITS_LAST_LINE} and sleeps until it is killed.
 *
 * <p>It names no other class, since its jar holds it alone.
 */
public final class ADetachingChildForTests {

    /** The child's last line, printed once the holder is no descendant of it. */
    public static final String ITS_LAST_LINE = "The child runs, its output held open by a process it no longer has.";

    /** What the parent prints before the holder's pid. */
    public static final String HOLDER = "holder ";

    private static final String PARENT_MODE = "parent";

    private static final String HOLDER_MODE = "holder";

    /** Longer than any test waits; the test kills the processes long before. */
    private static final long SLEEP_MILLIS = 600_000L;

    private ADetachingChildForTests() {
    }

    public static void main(String[] args) throws Exception {
        String mode = args.length == 1 && (PARENT_MODE.equals(args[0]) || HOLDER_MODE.equals(args[0])) ? args[0] : "";
        switch (mode) {
            case PARENT_MODE -> {
                Process holder = onTheSameStreams(HOLDER_MODE);
                System.out.println(HOLDER + holder.pid());
                System.out.flush();
                System.exit(0);
            }
            case HOLDER_MODE -> Thread.sleep(SLEEP_MILLIS);
            default -> {
                onTheSameStreams(PARENT_MODE).waitFor();
                System.out.println(ITS_LAST_LINE);
                System.out.flush();
                Thread.sleep(SLEEP_MILLIS);
            }
        }
    }

    /** A copy of this class in a JVM of its own, in {@code mode}, writing to this process's standard output and error. */
    private static Process onTheSameStreams(String mode) throws IOException {
        String java = ProcessHandle.current().info().command()
                .orElseGet(() -> Path.of(System.getProperty("java.home"), "bin", "java").toString());
        return new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                ADetachingChildForTests.class.getName(), mode)
                .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();
    }
}
