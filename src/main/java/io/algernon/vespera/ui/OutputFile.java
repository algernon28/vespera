package io.algernon.vespera.ui;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The reading of an invocation's output file (ADR-456 §2, as ADR-468 §9 moves it): its first load, which reads the file
 * backwards from its end and keeps the last {@link Child#HELD_LINES} whole lines, counting the lines before them, and each
 * growth after it, the whole lines the file has gained, a line not yet ended waiting for the next. It has no JavaFX type
 * and gives each reading as a {@link Snapshot.Output}: the reader reads through it, and the panel, driven without a
 * reader, reads through it at its tick. The file is opened through {@link OutputPanel.Opening}, a seam, so that a refused
 * open can be tried.
 */
final class OutputFile {

    /**
     * The form of an invocation id, ADR-362 section 3's, read as the jar's {@code InvocationOutput} reads it; written
     * here because the control panel links no class of the jar but {@code DockerEngine} (ADR-390 §4; ADR-285). An id of
     * any other form names no file.
     */
    private static final Pattern ID = Pattern.compile("\\d{8}T\\d{6}Z(?:-[1-9]\\d*)?");

    private static final int BLOCK = 64 * 1024;

    private final OutputPanel.Opening opening;
    private Path file;
    private long read;
    private final ByteArrayOutputStream partial = new ByteArrayOutputStream();

    OutputFile(OutputPanel.Opening opening) {
        this.opening = opening;
    }

    /** The output file {@code id} names in {@code workingDirectory}'s {@code logs}, empty where {@code id} is of no form or the file is not there. */
    static Optional<Path> named(Path workingDirectory, String id) {
        if (id == null || !ID.matcher(id).matches()) {
            return Optional.empty();
        }
        Path named = workingDirectory.resolve("logs").resolve("output-" + id + ".log");
        return Files.isRegularFile(named) ? Optional.of(named) : Optional.empty();
    }

    /** The file read now, empty before a first load has succeeded. */
    Optional<Path> file() {
        return Optional.ofNullable(file);
    }

    /** Forgets the file: the next load is of another. */
    void reset() {
        file = null;
        read = 0;
        partial.reset();
    }

    /**
     * The first load of {@code named}: its last whole lines, and how many lines lay before them. A load that fails gives
     * {@link Snapshot.Output#NONE} and leaves no file read, so that the next that names it tries again (ADR-456 §2).
     */
    Snapshot.Output load(Path named) {
        reset();
        long before = 0;
        String last;
        try (FileChannel channel = opening.open(named)) {
            long size = channel.size();
            byte[] block = new byte[BLOCK];
            long position = size;
            long endOfWhole = -1;
            long keepFrom = 0;
            int ends = 0;
            boolean found = false;
            while (position > 0 && !found) {
                int length = (int) Math.min(block.length, position);
                position -= length;
                fill(channel, position, block, length);
                for (int i = length - 1; i >= 0; i--) {
                    if (block[i] == '\n') {
                        if (endOfWhole < 0) {
                            endOfWhole = position + i + 1;
                        }
                        if (++ends == Child.HELD_LINES + 1) {
                            keepFrom = position + i + 1;
                            found = true;
                            break;
                        }
                    }
                }
            }
            read = size;
            if (endOfWhole < 0) {
                byte[] all = new byte[(int) size];
                fill(channel, 0, all, all.length);
                partial.write(all);
                last = "";
            } else {
                byte[] tail = new byte[(int) (size - endOfWhole)];
                fill(channel, endOfWhole, tail, tail.length);
                partial.write(tail);
                byte[] kept = new byte[(int) (endOfWhole - keepFrom)];
                fill(channel, keepFrom, kept, kept.length);
                for (long at = 0; at < keepFrom; ) {
                    int length = (int) Math.min(block.length, keepFrom - at);
                    fill(channel, at, block, length);
                    for (int i = 0; i < length; i++) {
                        if (block[i] == '\n') {
                            before++;
                        }
                    }
                    at += length;
                }
                last = new String(kept, StandardCharsets.UTF_8).replace("\r\n", "\n");
            }
        } catch (IOException | RuntimeException unreadable) {
            reset();
            return Snapshot.Output.NONE;
        }
        file = named;
        return new Snapshot.Output(Optional.of(named), true, last, before);
    }

    /** The whole lines the file has gained since the last reading, decoded as UTF-8; a line not yet ended waits. None where no file is read. */
    Snapshot.Output grown() {
        if (file == null) {
            return Snapshot.Output.NONE;
        }
        try (InputStream in = Channels.newInputStream(opening.open(file))) {
            in.skipNBytes(read);
            byte[] more = in.readAllBytes();
            read += more.length;
            partial.write(more);
        } catch (IOException | RuntimeException unreadable) {
            return new Snapshot.Output(Optional.of(file), false, "", 0);
        }
        byte[] all = partial.toByteArray();
        int end = all.length;
        while (end > 0 && all[end - 1] != '\n') {
            end--;
        }
        String whole = new String(all, 0, end, StandardCharsets.UTF_8).replace("\r\n", "\n");
        partial.reset();
        partial.write(all, end, all.length - end);
        return new Snapshot.Output(Optional.of(file), false, whole, 0);
    }

    private static void fill(FileChannel channel, long from, byte[] into, int length) throws IOException {
        ByteBuffer buffer = ByteBuffer.wrap(into, 0, length);
        long at = from;
        while (buffer.hasRemaining()) {
            int got = channel.read(buffer, at);
            if (got < 0) {
                throw new IOException("the file is shorter than it was");
            }
            at += got;
        }
    }
}
