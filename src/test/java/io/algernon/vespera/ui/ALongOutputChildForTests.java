package io.algernon.vespera.ui;

/**
 * The main class of {@link PrintingJars#printingAHundredThousandLines()}: it prints {@code line 1} to
 * {@code line <LINES>} on standard output, far more than a pipe holds, and ends with exit code 0, whatever arguments the
 * command gives it.
 */
public final class ALongOutputChildForTests {

    /** How many lines it prints. */
    public static final int LINES = 100_000;

    private ALongOutputChildForTests() {
    }

    public static void main(String[] args) {
        for (int line = 1; line <= LINES; line++) {
            System.out.println("line " + line);
        }
        System.out.flush();
    }
}
