package io.algernon.vespera.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The main class of the jar {@code PublishChecksTheConfluenceValuesBeforeTheTokenTest} starts as a publish to Confluence
 * (ADR-487 §3). It reads {@code confluenceEmail} in the {@code profile.yaml} of the folder its {@code --db-dir=} names,
 * as the jar reads the email there as it starts, prints nothing and exits: {@link #AS_EXPECTED} where the file states
 * {@link #EMAIL_TYPED} and the environment holds {@link ATokenCheckingChildForTests#TOKEN} as {@code
 * VESPERA_CONFLUENCE_TOKEN} and {@code VESPERA_STARTED_BY=control-panel}; {@link #NO_EMAIL} where the file states no
 * email; {@link #NOT_AS_EXPECTED} otherwise. It is the jar's main class alone: the one name it takes of another class,
 * the token, is a constant the compiler writes into it.
 */
public final class AnEmailCheckingChildForTests {

    /** The email the test types in the dialog, synthetic. */
    public static final String EMAIL_TYPED = "operator@example.com";

    public static final int AS_EXPECTED = 0;

    public static final int NOT_AS_EXPECTED = 1;

    public static final int NO_EMAIL = 6;

    private AnEmailCheckingChildForTests() {
    }

    public static void main(String[] args) throws IOException {
        String email = null;
        for (String argument : args) {
            if (argument.startsWith("--db-dir=")) {
                email = emailIn(Path.of(argument.substring("--db-dir=".length())).resolve("profile.yaml"));
            }
        }
        if (email == null) {
            System.exit(NO_EMAIL);
        }
        if (EMAIL_TYPED.equals(email)
                && ATokenCheckingChildForTests.TOKEN.equals(System.getenv("VESPERA_CONFLUENCE_TOKEN"))
                && "control-panel".equals(System.getenv("VESPERA_STARTED_BY"))) {
            System.exit(AS_EXPECTED);
        }
        System.exit(NOT_AS_EXPECTED);
    }

    /** The value of {@code confluenceEmail} the file states, read off its double-quoted scalar; null where none. */
    private static String emailIn(Path profile) throws IOException {
        if (!Files.isRegularFile(profile)) {
            return null;
        }
        List<String> lines = Files.readAllLines(profile, StandardCharsets.UTF_8);
        boolean inTheKey = false;
        for (String line : lines) {
            if (!line.startsWith(" ")) {
                inTheKey = line.equals("confluenceEmail:");
            } else if (inTheKey && line.startsWith("  value: \"") && line.endsWith("\"")) {
                return line.substring("  value: \"".length(), line.length() - 1);
            }
        }
        return null;
    }
}
