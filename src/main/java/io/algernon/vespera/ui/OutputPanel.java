package io.algernon.vespera.ui;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Pattern;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Region;

/**
 * What the output panel shows (ADR-364 sections 1 and 7): the watched child's held lines, each once, until a report the
 * window accepts names an output file that is there; then that file's last lines, its text replacing the panel's once,
 * and from then on the whole lines it gains. The panel is a {@link TextArea}, not editable and wrapping no line, whose
 * view follows new lines only while it is at the bottom and nothing in it is selected.
 *
 * <p>From a press of <i>Start Docker</i> or a kept <i>Shut down Docker</i> until the next child is watched or the next
 * press, it holds that press's lines alone: emptied at the press, each line told appended at the next tick, from
 * whatever thread it is told on, and neither the child's held lines nor an output file shown (ADR-437 §4, amending
 * ADR-364 §7).
 *
 * <p>Whatever its source, it holds at most {@link Child#HELD_LINES} lines, the last ones, under one head line saying
 * how many of the source are not shown (ADR-456 §1 to §4); a first load of an output file reads its last lines alone.
 * Its button, <i>Open the output file</i>, hands the file shown to the system (ADR-456 §5).
 */
final class OutputPanel {

    /**
     * The form of an invocation id, ADR-362 section 3's, read as the jar's {@code InvocationOutput} reads it; written
     * here because the control panel links no class of the jar but {@code DockerEngine} (ADR-390 §4; ADR-285). An id of any other form names no file.
     */
    private static final Pattern ID = Pattern.compile("\\d{8}T\\d{6}Z(?:-[1-9]\\d*)?");

    /** The bound: the child's held lines' own (ADR-456 §1). */
    private static final int BOUND = Child.HELD_LINES;

    /** What a head line says after its count, for a child's held lines and an output file (ADR-364 §7). */
    private static final String HEAD_OF_A_FILE = " lines are not shown here; the output file and logs/vespera.log hold them\n";

    /** What a press's head line says after its count: a press is logged on the console alone (ADR-456 §1). */
    private static final String HEAD_OF_A_PRESS = " lines are not shown here\n";

    private static final int BLOCK = 64 * 1024;

    private final TextArea area;
    private final Button openTheFile;
    private final Consumer<URI> handToTheSystem;
    private final Consumer<String> say;
    private final Opening opening;
    private long shown;
    private boolean childsLines;
    private Path file;
    private long read;
    private final ByteArrayOutputStream partial = new ByteArrayOutputStream();
    /** Whether the panel shows a press's lines (ADR-437 §4). */
    private boolean showsAPress;
    /** Which press the lines told belong to; a line told by an earlier press is dropped. */
    private volatile long press;
    /** Lines told, each with the id of the press that told it; one of a press no longer shown is dropped as it is taken. */
    private final ConcurrentLinkedQueue<Told> notShownYet = new ConcurrentLinkedQueue<>();
    /** The lines of this press already appended, on the toolkit's thread, at most the bound of them. */
    private final Deque<String> shownOfThePress = new ArrayDeque<>();
    /** How many lines of the source are not in the text, and how long the head line saying so is (0 where none). */
    private long notShown;
    private int headLength;
    /** How many lines the text holds beneath its head line. */
    private long bodyLines;
    private String headWords = HEAD_OF_A_FILE;

    OutputPanel(TextArea area) {
        this(area, null, address -> {
        }, line -> {
        });
    }

    /**
     * A panel drawing <i>Open the output file</i> on {@code openTheFile} (ADR-456 §5): disabled until an output file
     * is shown, it hands that file's address to {@code handToTheSystem} and says what went wrong through {@code say}.
     */
    OutputPanel(TextArea area, Button openTheFile, Consumer<URI> handToTheSystem, Consumer<String> say) {
        this(area, openTheFile, handToTheSystem, say, file -> FileChannel.open(file, StandardOpenOption.READ));
    }

    /** How the panel opens the output file for reading; a seam, so that a refused open can be tried (ADR-456 §2). */
    @FunctionalInterface
    interface Opening {
        FileChannel open(Path file) throws IOException;
    }

    /** As the four-argument form, opening the output file through {@code opening}. */
    OutputPanel(TextArea area, Button openTheFile, Consumer<URI> handToTheSystem, Consumer<String> say,
            Opening opening) {
        this.opening = opening;
        this.area = area;
        this.openTheFile = openTheFile;
        this.handToTheSystem = handToTheSystem;
        this.say = say;
        area.setEditable(false);
        area.setWrapText(false);
        if (!area.getStyleClass().contains("output")) {
            area.getStyleClass().add("output");
        }
        if (openTheFile != null) {
            openTheFile.setDisable(true);
            openTheFile.setOnAction(event -> openTheOutputFile());
        }
    }

    /** A new child is watched: the panel empties and shows its lines from the first. */
    void showsTheChild() {
        reset(true);
    }

    /** An invocation the window did not start is watched: the panel empties and shows nothing until its file is found. */
    void showsNoChild() {
        reset(false);
    }

    /**
     * A press of <i>Start Docker</i>, or a <i>Shut down Docker</i> answered to go on, on the toolkit's thread: the panel
     * empties and holds that press's lines alone until the next child or press (ADR-437 §4, §5).
     *
     * @return the press: where its lines are told, safe to call from any thread, each appended at the next tick; it
     *         carries the press's id, so its last line is taken through it by {@link #endsOnTheLineOfThePress}
     */
    Press showsAPress() {
        reset(false);
        showsAPress = true;
        headWords = HEAD_OF_A_PRESS;
        return new Press(++press);
    }

    /** A line and the press that told it. */
    private record Told(long press, String line) {
    }

    /** One press's lines; told from any thread, dropped once another child or press has taken the panel. */
    final class Press implements Consumer<String> {
        private final long id;

        private Press(long id) {
            this.id = id;
        }

        @Override
        public void accept(String line) {
            // queued with its id, and dropped as it is taken where its press is no longer shown: a check here and an
            // add after it would let a line in that a reset between the two should have dropped. A line of a press
            // already replaced is dropped here too, so that none waits in the queue while a child is shown
            if (press == id) {
                notShownYet.add(new Told(id, line));
            }
        }
    }

    /**
     * The press has returned, on the toolkit's thread: its {@code line}, where it has one and no line told reads the
     * same, is appended last (ADR-437 §4). Nothing is appended unless {@code press} is still the one shown: where
     * another child or press has taken the panel, this press's lines are not put into its lines.
     */
    void endsOnTheLineOfThePress(Press press, String line) {
        if (!showsAPress || press.id != this.press) {
            return;
        }
        appendTheLinesTold();
        if (line != null && !line.isEmpty() && !shownOfThePress.contains(line)) {
            remember(line);
            change(line + "\n", 0);
        }
    }

    private void remember(String line) {
        shownOfThePress.addLast(line);
        if (shownOfThePress.size() > BOUND) {
            shownOfThePress.removeFirst();
        }
    }

    private void appendTheLinesTold() {
        StringBuilder text = new StringBuilder();
        for (Told told = notShownYet.poll(); told != null; told = notShownYet.poll()) {
            if (told.press() != press) {
                continue;
            }
            remember(told.line());
            text.append(told.line()).append('\n');
        }
        change(text.toString(), 0);
    }

    private void reset(boolean child) {
        showsAPress = false;
        press++;
        notShownYet.clear();
        shownOfThePress.clear();
        area.clear();
        shown = 0;
        childsLines = child;
        file = null;
        read = 0;
        partial.reset();
        notShown = 0;
        headLength = 0;
        bodyLines = 0;
        headWords = HEAD_OF_A_FILE;
        if (openTheFile != null) {
            openTheFile.setDisable(true);
        }
    }

    /** Whether the panel shows an output file. */
    boolean showsAFile() {
        return file != null;
    }

    /** One tick of the window's clock: the file's new whole lines, or the child's lines not shown yet. */
    void tick(Supplier<Child.Held> held) {
        if (showsAPress) {
            appendTheLinesTold();
            return;
        }
        if (file != null) {
            change(gained(), 0);
            return;
        }
        if (!childsLines) {
            return;
        }
        Child.Held now = held.get();
        if (now.count() <= shown) {
            return;
        }
        long firstHeld = now.count() - now.lines().size() + 1;
        long unseen = 0;
        int from;
        if (shown + 1 < firstHeld) {
            unseen = firstHeld - 1 - shown;
            from = 0;
        } else {
            from = (int) (shown + 1 - firstHeld);
        }
        StringBuilder text = new StringBuilder();
        for (String line : now.lines().subList(from, now.lines().size())) {
            text.append(line).append('\n');
        }
        shown = now.count();
        change(text.toString(), unseen);
    }

    /**
     * The accepted report names {@code id}: where it is of the id's form and its file is there, the panel's text is
     * replaced by the file's last lines, once, and {@code letGo} lets the child's held lines go. The file is read
     * backwards from its end and is never held whole (ADR-456 §2).
     */
    void fileNamedBy(Path workingDirectory, String id, Runnable letGo) {
        if (showsAPress || file != null || id == null || !ID.matcher(id).matches()) {
            return;
        }
        Path named = workingDirectory.resolve("logs").resolve("output-" + id + ".log");
        if (!Files.isRegularFile(named)) {
            return;
        }
        read = 0;
        partial.reset();
        Optional<String> loaded = firstLoad(named);
        if (loaded.isEmpty()) {
            // refused or unreadable: no file is shown and the next reading that names it tries again (ADR-456 §2)
            read = 0;
            partial.reset();
            return;
        }
        file = named;
        String last = loaded.get();
        notShown = notShownByTheFirstLoad;
        bodyLines = lineEnds(last);
        String head = notShown > 0 ? head(notShown) : "";
        headLength = head.length();
        area.setText(head + last);
        area.positionCaret(area.getLength());
        area.setScrollTop(Double.MAX_VALUE);
        if (openTheFile != null) {
            openTheFile.setDisable(false);
        }
        letGo.run();
    }

    /** How many lines lay before the last ones the first load read. */
    private long notShownByTheFirstLoad;

    /**
     * The file's last {@link #BOUND} whole lines, read backwards from its end a block at a time until
     * {@code BOUND + 1} line ends are found or its start is reached; the lines before them are counted a block at a
     * time and let go. A last line not yet ended waits in {@link #partial}, and the next read begins at the end read.
     */
    private Optional<String> firstLoad(Path named) {
        notShownByTheFirstLoad = 0;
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
                        if (++ends == BOUND + 1) {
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
                return Optional.of("");
            }
            byte[] tail = new byte[(int) (size - endOfWhole)];
            fill(channel, endOfWhole, tail, tail.length);
            partial.write(tail);
            byte[] kept = new byte[(int) (endOfWhole - keepFrom)];
            fill(channel, keepFrom, kept, kept.length);
            long before = 0;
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
            notShownByTheFirstLoad = before;
            return Optional.of(new String(kept, StandardCharsets.UTF_8).replace("\r\n", "\n"));
        } catch (IOException | RuntimeException unreadable) {
            partial.reset();
            read = 0;
            return Optional.empty();
        }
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

    /** The whole lines the file has gained since the last read, decoded as UTF-8; a line not yet ended waits. */
    private String gained() {
        try (InputStream in = Channels.newInputStream(opening.open(file))) {
            in.skipNBytes(read);
            byte[] more = in.readAllBytes();
            read += more.length;
            partial.write(more);
        } catch (IOException | RuntimeException unreadable) {
            return "";
        }
        byte[] all = partial.toByteArray();
        int end = all.length;
        while (end > 0 && all[end - 1] != '\n') {
            end--;
        }
        String whole = new String(all, 0, end, StandardCharsets.UTF_8).replace("\r\n", "\n");
        partial.reset();
        partial.write(all, end, all.length - end);
        return whole;
    }

    /** <i>Open the output file</i> pressed (ADR-456 §5): the file shown is handed to the system, read and copied nowhere. */
    private void openTheOutputFile() {
        Path shownFile = file;
        if (shownFile == null) {
            return;
        }
        if (!Files.isRegularFile(shownFile)) {
            say.accept("the output file could not be opened: " + shownFile + " is not there");
            return;
        }
        try {
            handToTheSystem.accept(shownFile.toUri());
        } catch (RuntimeException failed) {
            say.accept("the output file could not be opened: "
                    + (failed.getMessage() == null ? failed.getClass().getSimpleName() : failed.getMessage()));
        }
    }

    private String head(long count) {
        return count + headWords;
    }

    private static long lineEnds(String text) {
        long ends = 0;
        for (int at = text.indexOf('\n'); at >= 0; at = text.indexOf('\n', at + 1)) {
            ends++;
        }
        return ends;
    }

    /** The index just after the {@code n}th line end of {@code text} from {@code from}. */
    private static int after(String text, int from, long n) {
        int at = from - 1;
        for (long i = 0; i < n; i++) {
            at = text.indexOf('\n', at + 1);
        }
        return at + 1;
    }

    /**
     * Appends {@code text}, whole lines, of which {@code unseen} lines before it were never given, as one change of
     * the text with the lines past the bound taken from the head and the head line written (ADR-456 §1 to §4): the view
     * follows the bottom only where it is there and nothing is selected (ADR-364 section 1); otherwise the selection
     * and the view are moved back by what the change took from the head.
     */
    private void change(String text, long unseen) {
        if (text.isEmpty() && unseen == 0) {
            return;
        }
        long lines = lineEnds(text);
        long dropped = unseen;
        if (lines > BOUND) {
            long skip = lines - BOUND;
            text = text.substring(after(text, 0, skip));
            dropped += skip;
            lines = BOUND;
        }
        long total = bodyLines + lines;
        int excess = (int) Math.max(0, total - BOUND);
        long newNotShown = notShown + dropped + excess;
        boolean follow = area.getLength() == 0 || (area.getSelection().getLength() == 0 && atTheBottom());
        int anchor = area.getAnchor();
        int caret = area.getCaretPosition();
        double top = area.getScrollTop();
        double oneLine = oneLinesHeight();
        int oldHead = headLength;
        area.appendText(text);
        int removed = 0;
        if (newNotShown != notShown) {
            if (excess > 0) {
                removed = after(area.getText(), oldHead, excess) - oldHead;
            }
            String head = head(newNotShown);
            area.replaceText(0, oldHead + removed, head);
            headLength = head.length();
        }
        notShown = newNotShown;
        bodyLines = Math.min(total, BOUND);
        if (follow) {
            area.positionCaret(area.getLength());
            // laid out first, so that the skin knows the new text's height and the greatest scroll is the new end
            laidOut();
            area.setScrollTop(Double.MAX_VALUE);
            return;
        }
        area.selectRange(moved(anchor, oldHead, removed), moved(caret, oldHead, removed));
        laidOut();
        // the lines taken, less one where a head line appears where there was none, and plus one where it goes (ADR-456 §3)
        int netTaken = excess - (headLength > 0 ? 1 : 0) + (oldHead > 0 ? 1 : 0);
        area.setScrollTop(Math.max(0, top - netTaken * oneLine));
    }

    /**
     * Lays the text out, and then its scroll pane, which a layout of the text alone leaves at the height it had: without
     * the second, a scroll set after the first change of a panel standing empty is held to the old height, 0, and the
     * view, no longer at the bottom, stops following (ADR-364 section 1).
     */
    private void laidOut() {
        area.applyCss();
        area.layout();
        if (area.lookup(".scroll-pane") instanceof ScrollPane scroll) {
            scroll.requestLayout();
            scroll.layout();
        }
    }

    /** Where {@code position} of the text before a change stands after it: back by the characters the change took. */
    private int moved(int position, int oldHead, int removed) {
        if (position < oldHead) {
            return Math.min(position, headLength);
        }
        if (position < oldHead + removed) {
            return headLength;
        }
        return position - oldHead - removed + headLength;
    }

    /** One line's height as the panel lays its text out now: its text's height over its lines; 0 where it lays out none. */
    private double oneLinesHeight() {
        if (!(area.lookup(".scroll-pane") instanceof ScrollPane scroll) || !(scroll.getContent() instanceof Region content)) {
            return 0;
        }
        long lines = bodyLines + (headLength > 0 ? 1 : 0);
        return content.getHeight() / Math.max(1, lines);
    }

    /** Whether the view stands within one line's height of its greatest scroll. */
    private boolean atTheBottom() {
        if (!(area.lookup(".scroll-pane") instanceof ScrollPane scroll) || !(scroll.getContent() instanceof Region content)) {
            return true;
        }
        double greatest = content.getHeight() - scroll.getViewportBounds().getHeight();
        double oneLine = area.getFont().getSize() * 1.5;
        return greatest <= 0 || area.getScrollTop() >= greatest - oneLine;
    }
}
