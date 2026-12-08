package io.algernon.vespera.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The two folders the cockpit's fields name as they name them now, and what the working directory holds (ADR-344 §3).
 * Each is read when asked, so a part drawn before the fields are filled still reads what they say later. The files of
 * the working directory are read by the window's reader (ADR-469 §10): while a snapshot is drawn, and for the two files
 * the reader reads, {@link #readFile} gives what that snapshot holds, and {@link #writtenReports} and
 * {@link #effectiveValues} what it read; otherwise the file is read where it is asked for, as an act of the operator's.
 */
final class WorkingFolders {

    private final Supplier<Optional<Path>> workingDirectory;
    private final Supplier<Optional<Path>> corpusRoot;

    /** What the snapshot last drawn read, and the working directory it read it for; none before the first. */
    private volatile Snapshot drawn;

    WorkingFolders(Supplier<Optional<Path>> workingDirectory, Supplier<Optional<Path>> corpusRoot) {
        this.workingDirectory = workingDirectory;
        this.corpusRoot = corpusRoot;
    }

    /** The working directory the field names; where it is empty, the folder a source names (ADR-345 §1, ADR-436 §2), and none where none does. */
    Optional<Path> workingDirectory() {
        return workingDirectory.get();
    }

    /** The corpus root the field names. */
    Optional<Path> corpusRoot() {
        return corpusRoot.get();
    }

    /** From now on what {@code snapshot} read stands for what the working directory holds, until another is given. */
    void drawing(Snapshot snapshot) {
        this.drawn = snapshot;
    }

    /** Whether the snapshot drawn was read for the working directory the field names now. */
    private Snapshot readForThisFolder() {
        Snapshot read = drawn;
        if (read == null) {
            return null;
        }
        Optional<Path> now = workingDirectory();
        Optional<Path> then = read.asked().workingDirectory();
        return now.isPresent() && then.isPresent() && now.get().toAbsolutePath().normalize()
                .equals(then.get().toAbsolutePath().normalize()) ? read : null;
    }

    /** The text of {@code name}, a file of the working directory, or none where there is no such regular file. */
    Optional<String> readFile(String name) throws IOException {
        Snapshot read = readForThisFolder();
        if (read != null && read.files().read() > 0) {
            if (name.equals(ProfileEdit.FILE_NAME)) {
                return held(read.files().profile(), read.files().profileProblem());
            }
            if (name.equals(NotRelevantFolders.FILE_NAME)) {
                return held(read.files().notRelevant(), read.files().notRelevantProblem());
            }
        }
        return read(workingDirectory(), name);
    }

    private static Optional<String> held(Optional<String> text, String problem) throws IOException {
        if (!problem.isEmpty()) {
            throw new IOException(problem);
        }
        return text;
    }

    /** The text of {@code name} in {@code folder}, none where there is none or no such regular file. */
    static Optional<String> read(Optional<Path> folder, String name) throws IOException {
        if (folder.isEmpty() || !Files.isRegularFile(folder.get().resolve(name))) {
            return Optional.empty();
        }
        return Optional.of(Files.readString(folder.get().resolve(name), StandardCharsets.UTF_8));
    }

    /**
     * Which of the reports, by name, the working directory holds now: a report is held where its JSON is, which the
     * window draws it from (ADR-362 §10).
     */
    Map<String, Boolean> writtenReports() {
        Snapshot read = readForThisFolder();
        if (read != null && read.written().read() > 0) {
            return read.written().reports();
        }
        return writtenReports(workingDirectory());
    }

    /** Which of the reports {@code folder} holds. */
    static Map<String, Boolean> writtenReports(Optional<Path> folder) {
        Map<String, Boolean> written = new HashMap<>();
        for (String report : Reports.ALL) {
            written.put(report, folder.isPresent()
                    && Files.isRegularFile(folder.get().resolve(Reports.jsonOf(report))));
        }
        return written;
    }

    /** What the jar last said it would use, as the snapshot drawn read it, else read from {@code state} (ADR-330 §1). */
    Optional<EffectiveValues> effectiveValues(ControlPanelState state) {
        Snapshot read = readForThisFolder();
        if (read != null && read.effective().read() > 0) {
            return read.effective().values();
        }
        return state.effectiveValues(workingDirectory());
    }
}
