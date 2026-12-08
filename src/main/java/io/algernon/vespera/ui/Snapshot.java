package io.algernon.vespera.ui;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One look of the window's reader, immutable (ADR-469 §2): the number of the look, what it was asked (§3), the look at
 * the child and the holder lines (§4), and what the reader read of the working directory. Every part but the output's text
 * is the state as last read, carried from look to look; a part read again carries the number of the look that read it,
 * and the drawing draws it again only where that number is not the one it drew. The output's text is what this look read,
 * the one part a snapshot passed over gives to the next (§6). It names the window's one reading and nothing the tree
 * ledger is (ADR-122).
 *
 * @param look the number of the look, from 1
 * @param act the number of the operator's latest act when the look was asked (§7)
 * @param asked what the look was asked
 * @param child the look at the child
 * @param holders the look at the holder lines
 * @param databaseBytes the sum of the sizes of {@code vespera.db} and its write-ahead log, none where neither is there
 * @param models the models in force
 * @param renderings the destinations whose rendering is drawn
 * @param statuses the folders' statuses
 * @param watched the invocation watched, none where none is
 * @param ownChild whether the invocation watched is the window's own child
 * @param report the last report of the invocation watched that was accepted (ADR-362 §8)
 * @param charts the step charts
 * @param files the working directory's files, parsed
 * @param corpusFolders the corpus root's folders as the Folders section's tree draws them
 * @param written the reports the working directory holds
 * @param next {@code next-invocation.properties}
 * @param effective the effective values
 * @param rows the rows of the list of working directories
 * @param ending the ending panel's reading (ADR-417 §2, ADR-460)
 * @param output the output's text read this look
 */
record Snapshot(long look, long act, Asked asked, ControlPanelState.Look child, ControlPanelState.HolderLook holders,
        Optional<Long> databaseBytes, DockerControl.Models models, List<String> renderings, Statuses statuses,
        Optional<ControlPanelState.Watched> watched, boolean ownChild, ReportReading report, Charts charts,
        WorkingFiles files, CorpusFolders corpusFolders, Written written, Next next, Effective effective, Rows rows, EndingReading ending,
        Output output) {

    /**
     * What the toolkit's thread asks the reader to read (ADR-469 §3), taken from the window's fields as they stand.
     *
     * @param act the act's number (§7)
     * @param workingDirectory the working directory as a path
     * @param corpusRoot the corpus root as a path
     * @param corpusRootText the corpus root as its field holds it
     * @param workingDirectoryText the working directory as its field holds it
     * @param deliverableRoot the deliverable root as its field holds it
     * @param intervalSeconds the progress interval Command options holds
     * @param filesAsked how many times the working directory's files have been asked again since the window opened (§10)
     * @param choices how many times a working directory has been chosen since the window opened, however each ended (§3, §8)
     * @param opened the folders opened in the Folders section's tree that its listing did not hold (ADR-471 §2)
     */
    record Asked(long act, Optional<Path> workingDirectory, Optional<Path> corpusRoot, String corpusRootText,
            String workingDirectoryText, String deliverableRoot, int intervalSeconds, long filesAsked, long choices,
            Opened opened) {
    }

    /**
     * The folders the operator opened in the Folders section's tree whose subfolders the listing did not hold (ADR-471
     * §2): the number of the corpus root's listing the tree was drawn from, and the folders waiting, each by its path from
     * the corpus root with {@code /} between its names, in the order they were opened.
     */
    record Opened(long listing, List<String> folders) {

        Opened {
            folders = List.copyOf(folders);
        }

        static final Opened NONE = new Opened(0, List.of());
    }

    /** The statuses of the folders as the Preflight section and the fields show them (ADR-469 §2). */
    record Statuses(FolderStatus corpusRoot, FolderStatus workingDirectory, String corpusRootField,
            String workingDirectoryField, String deliverableRootField) {

        static final Statuses NONE = new Statuses(new FolderStatus("not-chosen", "Not chosen"),
                new FolderStatus("not-chosen", "Not chosen"), "", "", "");
    }

    /**
     * The last report of the invocation watched read, as of the look that read it: the report where it is that
     * invocation's and that JSON, whether the window's own child had ended as it was read, how it ended, and the line of a
     * report of a format not known.
     */
    record ReportReading(long read, Optional<InvocationReportFile.Report> accepted, boolean childEnded,
            Optional<Ending> endingOfItsChild, Optional<String> notKnown) {

        static final ReportReading NONE = new ReportReading(0, Optional.empty(), false, Optional.empty(),
                Optional.empty());
    }

    /** The step charts the working directory's files hold, by step (ADR-432 §4). */
    record Charts(long read, Map<String, StepChartFile.Chart> kept) {

        Charts {
            kept = Collections.unmodifiableMap(kept);
        }

        static final Charts NONE = new Charts(0, Map.of());
    }

    /**
     * The working directory's files, parsed by the reader (ADR-469 §2): {@code profile.yaml}'s text, what
     * {@code ProfileEdit.read} states of it, what {@code ProfileRepair.analyse} finds of a file not in the form, and the
     * problem of reading or of parsing that kept it from being read; and the folders not relevant as
     * {@code NotRelevantFolders.read} lists them, with the problem that kept that file from being read. {@code stated} is
     * empty where there is a problem or where {@code notInForm} is present.
     */
    record WorkingFiles(long read, Optional<String> profile, String profileProblem,
            Map<ProfileKey, ProfileEdit.Stated> stated, Optional<ProfileRepair.Analysis> notInForm,
            Optional<String> notRelevant, String notRelevantProblem, List<String> notRelevantFolders) {

        WorkingFiles {
            stated = Collections.unmodifiableMap(stated);
            notRelevantFolders = Collections.unmodifiableList(notRelevantFolders);
        }

        static final WorkingFiles NONE = new WorkingFiles(0, Optional.empty(), "", Map.of(), Optional.empty(),
                Optional.empty(), "", List.of());
    }

    /**
     * The corpus root's folders as the Folders section's tree draws them (ADR-469 §2): {@code subfolders} is keyed by a
     * folder's path from the corpus root with {@code /} between its names, {@code ""} for the corpus root, each the names of
     * its subfolders sorted as the tree sorts them; it holds the corpus root and each folder along the path of a folder not
     * walked, and each folder opened that the reader listed after (ADR-471 §2); {@code opened} is the number of the look
     * that last listed one, 0 where none.
     */
    record CorpusFolders(long read, Optional<Path> corpusRoot, boolean isFolder, Map<String, List<String>> subfolders,
            long opened) {

        CorpusFolders {
            subfolders = Collections.unmodifiableMap(subfolders);
        }

        static final CorpusFolders NONE = new CorpusFolders(0, Optional.empty(), false, Map.of(), 0);
    }

    /** Which of the reports the working directory holds (ADR-362 §10). */
    record Written(long read, Map<String, Boolean> reports) {

        Written {
            reports = Collections.unmodifiableMap(reports);
        }

        static final Written NONE = new Written(0, Map.of());
    }

    /** {@code next-invocation.properties}, none where it is not there or cannot be read (ADR-404). */
    record Next(long read, Optional<NextInvocation> next) {

        static final Next NONE = new Next(0, Optional.empty());
    }

    /** What the jar last said it would use (ADR-330 §1). */
    record Effective(long read, Optional<EffectiveValues> values) {

        static final Effective NONE = new Effective(0, Optional.empty());
    }

    /** What each listed folder's row said (ADR-393 §5). */
    record Rows(long read, Map<Path, WorkingDirectoryRow> rows) {

        Rows {
            rows = Collections.unmodifiableMap(rows);
        }

        static final Rows NONE = new Rows(0, Map.of());
    }

    /**
     * What the ending panel shows, decided whole by the reader (ADR-469 §2): that no working directory is chosen, that the
     * panel is cleared for the working directory {@code folder} held or run in, or the ending read for {@code folder} as
     * {@code said}, built on the reader's thread, empty where nothing was read; {@code logsThere} whether
     * {@code <folder>/logs} is a folder. {@code read} is the number of the look at which what it says last changed.
     */
    record EndingReading(long read, Kind kind, Optional<String> folder, Optional<EndingPanel.Said> said,
            boolean logsThere) {

        /** What the panel shows. */
        enum Kind { NONE_IS_CHOSEN, CLEARED, READ }

        static final EndingReading NONE = new EndingReading(0, Kind.NONE_IS_CHOSEN, Optional.empty(), Optional.empty(),
                false);
    }

    /**
     * The output's text this look read (ADR-469 §2, §6): the file it was read from, whether it is the file's first
     * load, the text, and how many of the file's lines it does not hold.
     */
    record Output(Optional<Path> file, boolean firstLoad, String text, long notShown) {

        /** No file and no text. */
        static final Output NONE = new Output(Optional.empty(), false, "", 0);

        /**
         * This text followed by {@code later}, where both are of the same file and the later is no first load: the counts
         * of the lines not held are added, and where the text holds more than {@link Child#HELD_LINES} lines, those
         * before the last ones are taken from its head and counted with those not held (ADR-469 §6). Otherwise the later
         * alone: the earlier lines were of a source the panel no longer shows.
         */
        Output then(Output later) {
            if (file.isEmpty() || later.file.isEmpty() || !file.equals(later.file) || later.firstLoad) {
                return later;
            }
            String joined = text + later.text;
            long notHeld = notShown + later.notShown;
            long lines = lineEnds(joined);
            if (lines > Child.HELD_LINES) {
                long skip = lines - Child.HELD_LINES;
                joined = joined.substring(after(joined, skip));
                notHeld += skip;
            }
            return new Output(file, firstLoad, joined, notHeld);
        }

        private static long lineEnds(String text) {
            long ends = 0;
            for (int at = text.indexOf('\n'); at >= 0; at = text.indexOf('\n', at + 1)) {
                ends++;
            }
            return ends;
        }

        /** The index just after the {@code n}th line end of {@code text}. */
        private static int after(String text, long n) {
            int at = -1;
            for (long i = 0; i < n; i++) {
                at = text.indexOf('\n', at + 1);
            }
            return at + 1;
        }
    }

    /** A snapshot of {@code act} and {@code look} that read nothing: what the drawing compares the first snapshot with. */
    static Snapshot empty(long act, long look) {
        return new Snapshot(look, act,
                new Asked(act, Optional.empty(), Optional.empty(), "", "", "", 1, 0, 0, Opened.NONE),
                new ControlPanelState.Look(Optional.empty(), false, Optional.empty(), "", new Child.Held(0, List.of())),
                new ControlPanelState.HolderLook(new ControlPanelState.Holders(Optional.empty(), Optional.empty()),
                        Optional.empty()),
                Optional.empty(), new DockerControl.Models("", ""), List.of(), Statuses.NONE, Optional.empty(), false,
                ReportReading.NONE, Charts.NONE, WorkingFiles.NONE, CorpusFolders.NONE, Written.NONE, Next.NONE, Effective.NONE, Rows.NONE,
                EndingReading.NONE, Output.NONE);
    }

    /** This snapshot with {@code replacing} as its output. */
    Snapshot withOutput(Output replacing) {
        return new Snapshot(look, act, asked, child, holders, databaseBytes, models, renderings, statuses, watched,
                ownChild, report, charts, files, corpusFolders, written, next, effective, rows, ending, replacing);
    }
}
