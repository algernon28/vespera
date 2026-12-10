package io.algernon.vespera.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The window's {@link Reader} (ADR-469 §5): holds a {@link LookRules} and an output file's reading (§9), reads what the
 * plan of each look says, carries the rest from its last snapshot and builds the next. Every file system call the
 * window's tick once made on the toolkit's thread is made here, on the reader's: the sizes of {@code vespera.db} and its
 * write-ahead log, the holder lines, {@code profile.yaml} for the models in force, the renderings drawn, the folders'
 * statuses, the list's write once a folder New&hellip; added is there ({@link WorkingDirectories#keepWhatWasMade},
 * ADR-393 §4), the report, the step charts, {@code next-invocation.properties}, the effective values, the rows of the
 * list of working directories, the working directory's files and the output file.
 */
final class Looking implements Reader {

    private final ControlPanelState state;
    private final LookRules rules = new LookRules();
    private final OutputFile outputFile = new OutputFile(file -> FileChannel.open(file, StandardOpenOption.READ));
    private Snapshot last;
    private long look;
    private Optional<ControlPanelState.Watched> watchedBefore = Optional.empty();

    Looking(ControlPanelState state) {
        this.state = state;
    }

    /** What {@code report.json} held as read at one look: the report where it is that JSON, or the words of a format not known. */
    private record Top(Optional<InvocationReportFile.Report> report, Optional<String> notKnown) {
    }

    @Override
    public synchronized Snapshot read(Snapshot.Asked asked) {
        look++;
        Optional<Path> folder = asked.workingDirectory();
        // the look at the child comes before the holder lines are read: a child the look finds ended has exited, so no
        // line of its pid is the window's own (ADR-476 §3)
        ControlPanelState.Look child = state.look();
        ControlPanelState.HolderLook holders = state.lookAtTheHolders(folder, asked.corpusRoot());
        LookRules.Plan plan = rules.next(asked, child, holders);
        boolean first = last == null;
        Snapshot before = first ? Snapshot.empty(asked.act(), 0) : last;

        // the list's file is written once a folder New... added is there (ADR-393 §4), by the reader's thread
        state.workingDirectories().keepWhatWasMade();
        Optional<Long> databaseBytes = databaseSize(folder);

        // profile.yaml is read at each look for the models in force, and is the files' where they are read
        Optional<String> profile = Optional.empty();
        String profileProblem = "";
        try {
            profile = WorkingFolders.read(folder, ProfileEdit.FILE_NAME);
        } catch (IOException | RuntimeException unreadable) {
            profileProblem = String.valueOf(unreadable.getMessage());
        }
        DockerControl.Models models = modelsInForce(profile);
        List<String> renderings = state.destinationsDrawn(folder, asked.deliverableRoot());
        Snapshot.Statuses statuses = statuses(asked);

        Snapshot.WorkingFiles files = before.files();
        Snapshot.Written written = before.written();
        if (plan.readsTheFiles()) {
            files = parsed(profile, profileProblem, folder);
        }
        Snapshot.CorpusFolders corpusFolders = before.corpusFolders();
        if (plan.readsTheCorpusFolders()) {
            corpusFolders = listCorpusFolders(asked.corpusRoot(), InclusionsTree.listedIn(files.stated()));
        }
        if (!plan.readsTheCorpusFolders()) {
            corpusFolders = listTheFoldersOpened(asked, corpusFolders);
        }
        if (plan.readsTheFiles() || plan.readsTheRows()) {
            written = new Snapshot.Written(look, WorkingFolders.writtenReports(folder));
        }
        Snapshot.Effective effective = before.effective();
        if (first || plan.readsTheFiles() || plan.readsTheRows()) {
            effective = new Snapshot.Effective(look, state.effectiveValues(folder));
        }
        Snapshot.Next next = before.next();
        if (plan.readsTheNextInvocation()) {
            next = new Snapshot.Next(look, readNext(folder));
        }
        Snapshot.Rows rows = before.rows();
        if (first || plan.readsTheRows()) {
            rows = new Snapshot.Rows(look, readRows());
        } else {
            rows = carryTheRows(rows);
        }
        Snapshot.Charts charts = before.charts();
        if (plan.readsTheFiles() || plan.readsTheReport()) {
            charts = new Snapshot.Charts(look, readStepCharts(folder));
        }

        // report.json, once, for the report and for the ending
        Top top = null;
        if (folder.isPresent() && (plan.readsTheEnding() || plan.readsTheReport() && plan.watched().isPresent())) {
            top = readTop(folder.get());
        }
        Snapshot.EndingReading ending = before.ending();
        LookRules.EndingCall call = rules.endingCall();
        if (call.changed() || first) {
            Optional<EndingPanel.Said> said = Optional.empty();
            boolean logsThere = false;
            if (call.kind() == Snapshot.EndingReading.Kind.READ && folder.isPresent()) {
                Optional<InvocationReportFile.Report> report = top == null ? Optional.empty() : top.report();
                if (call.own() != null) {
                    Optional<InvocationReportFile.Report> own = child.child().flatMap(watched -> report.filter(each ->
                            each.invocation() != null && each.invocation().pid() == watched.pid()
                                    && !each.invocation().started()
                                            .isBefore(watched.notBefore().truncatedTo(ChronoUnit.MILLIS))));
                    said = Optional.of(EndingPanel.ofTheChild(call.own(), own, call.noticedAt(), ZoneId.systemDefault()));
                } else {
                    try {
                        said = report.flatMap(each -> EndingPanel.ofAnEarlier(each, ZoneId.systemDefault()));
                    } catch (RuntimeException unreadable) {
                        // a report that cannot be drawn is no panel
                        said = Optional.empty();
                    }
                }
                logsThere = Files.isDirectory(folder.get().resolve("logs"));
            }
            ending = new Snapshot.EndingReading(look, call.kind(),
                    call.kind() == Snapshot.EndingReading.Kind.NONE_IS_CHOSEN || folder.isEmpty() ? Optional.empty()
                            : Optional.of(folder.get().toAbsolutePath().normalize().toString()),
                    said, logsThere);
        }

        if (!plan.watched().equals(watchedBefore)) {
            // another invocation is watched: the output file read is no longer its
            outputFile.reset();
        }
        watchedBefore = plan.watched();
        Snapshot.ReportReading report = before.report();
        if (plan.watched().isEmpty()) {
            report = Snapshot.ReportReading.NONE;
        }
        Snapshot.Output output = Snapshot.Output.NONE;
        if (plan.readsTheReport() && plan.watched().isPresent() && top != null) {
            report = reading(top, plan.watched().get(), child.ending(), plan.ownChild());
            if (report.accepted().isPresent() && outputFile.file().isEmpty()) {
                Optional<Path> named = OutputFile.named(folder.get(), report.accepted().get().invocation().id());
                if (named.isPresent()) {
                    output = outputFile.load(named.get());
                }
            }
        }
        if (output.file().isEmpty() && outputFile.file().isPresent()) {
            output = outputFile.grown();
        }

        Snapshot read = new Snapshot(look, asked.act(), asked, child, holders, databaseBytes, models, List.copyOf(renderings),
                statuses, plan.watched(), plan.ownChild(), report, charts, files, corpusFolders, written, next, effective, rows,
                ending, output);
        last = read;
        return read;
    }

    /**
     * The report read of {@code who}, accepted only where it is that invocation's: its pid is {@code who}'s and it says it
     * started no earlier than {@code who} was (ADR-362 §8).
     */
    private Snapshot.ReportReading reading(Top top, ControlPanelState.Watched who, Optional<Ending> ending,
            boolean ownChild) {
        boolean childEnded = ownChild && ending.isPresent();
        Optional<Ending> endingOfItsChild = ownChild ? ending : Optional.empty();
        if (top.notKnown().isPresent()) {
            return new Snapshot.ReportReading(look, Optional.empty(), childEnded, endingOfItsChild, top.notKnown());
        }
        Optional<InvocationReportFile.Report> accepted = top.report().filter(report ->
                report.invocation().pid() == who.pid()
                        && !report.invocation().started().isBefore(who.notBefore().truncatedTo(ChronoUnit.MILLIS)));
        return new Snapshot.ReportReading(look, accepted, childEnded, endingOfItsChild, Optional.empty());
    }

    /** The working directory's {@code report.json}, empty where it is not there, cannot be read, is not that JSON or is of a format not read. */
    private static Top readTop(Path folder) {
        try {
            Path file = folder.resolve(InvocationReportFile.FILE_NAME);
            if (!Files.isRegularFile(file)) {
                return new Top(Optional.empty(), Optional.empty());
            }
            InvocationReportFile.Report report = InvocationReportFile.read(Files.readString(file, StandardCharsets.UTF_8));
            return new Top(isThatJson(report) ? Optional.of(report) : Optional.empty(), Optional.empty());
        } catch (InvocationReportFile.FormatNotKnownException notKnown) {
            return new Top(Optional.empty(), Optional.of(notKnown.getMessage()));
        } catch (IOException | IllegalArgumentException | UncheckedIOException unreadable) {
            return new Top(Optional.empty(), Optional.empty());
        }
    }

    /**
     * Whether {@code report}, read as of the format, is that JSON as far as the window draws it (ADR-362 §8): an
     * invocation with its start and its last write, every step named and every fault typed.
     */
    private static boolean isThatJson(InvocationReportFile.Report report) {
        return report.invocation() != null
                && report.invocation().started() != null
                && report.invocation().writtenAt() != null
                && (report.steps() == null || report.steps().stream().allMatch(each -> each != null && each.name() != null))
                && (report.faults() == null || report.faults().stream().allMatch(each -> each != null && each.type() != null));
    }

    /**
     * The files of the working directory, parsed: what {@code ProfileEdit.read} states of {@code profile.yaml}, what
     * {@code ProfileRepair.analyse} finds of a file not in the form, the folders not relevant, and the problem that kept
     * either file from being read or parsed (ADR-469 §2).
     */
    private Snapshot.WorkingFiles parsed(Optional<String> profile, String profileProblem, Optional<Path> folder) {
        Map<ProfileKey, ProfileEdit.Stated> stated = Map.of();
        Optional<ProfileRepair.Analysis> notInForm = Optional.empty();
        String problem = profileProblem;
        if (problem.isEmpty() && profile.isPresent()) {
            try {
                notInForm = ProfileRepair.analyse(profile.get());
                if (notInForm.isEmpty()) {
                    stated = ProfileEdit.read(profile.get());
                }
            } catch (IllegalArgumentException unreadable) {
                problem = String.valueOf(unreadable.getMessage());
            }
        }
        Optional<String> notRelevant = Optional.empty();
        String notRelevantProblem = "";
        List<String> notRelevantFolders = List.of();
        try {
            notRelevant = WorkingFolders.read(folder, NotRelevantFolders.FILE_NAME);
            notRelevantFolders = NotRelevantFolders.read(notRelevant);
        } catch (IOException | RuntimeException unreadable) {
            notRelevantProblem = String.valueOf(unreadable.getMessage());
        }
        return new Snapshot.WorkingFiles(look, profile, problem, stated, notInForm, notRelevant, notRelevantProblem,
                notRelevantFolders);
    }

    /**
     * The corpus root's folders as the Folders section's tree draws them: its first level and each folder along the path
     * of a folder {@code notWalked} lists, sorted as the tree sorts them (ADR-469 §2).
     */
    private Snapshot.CorpusFolders listCorpusFolders(Optional<Path> corpusRoot, List<String> notWalked) {
        Map<String, List<String>> subfolders = new LinkedHashMap<>();
        if (corpusRoot.isEmpty() || !Files.isDirectory(corpusRoot.get())) {
            return new Snapshot.CorpusFolders(look, corpusRoot, false, subfolders, 0);
        }
        subfolders.put("", InclusionsTree.subfoldersOf(corpusRoot.get()));
        for (String listed : notWalked) {
            String[] elements = listed.split("/");
            String at = "";
            Path path = corpusRoot.get();
            for (int i = 0; i < elements.length - 1; i++) {
                String name = InclusionsTree.matching(subfolders.get(at), elements[i]);
                if (name == null) {
                    break;
                }
                at = at.isEmpty() ? name : at + "/" + name;
                path = path.resolve(name);
                if (!subfolders.containsKey(at)) {
                    subfolders.put(at, InclusionsTree.subfoldersOf(path));
                }
            }
        }
        return new Snapshot.CorpusFolders(look, corpusRoot, true, subfolders, 0);
    }

    private Snapshot.Statuses statuses(Snapshot.Asked asked) {
        FolderStatus corpus = FolderStatus.of(asked.corpusRootText(), false);
        FolderStatus working = FolderStatus.of(asked.workingDirectoryText(), false);
        return new Snapshot.Statuses(corpus, working, corpus.words(),
                LaunchField.statusWordsOf(state, "vespera.working-dir", true, asked.workingDirectoryText()),
                FolderStatus.of(asked.deliverableRoot(), true).words());
    }

    /** The models in force: the working directory's {@code profile.yaml}'s, else the sources' (ADR-430 §3). */
    private DockerControl.Models modelsInForce(Optional<String> profile) {
        String embedding = "";
        String generative = "";
        if (profile.isPresent()) {
            try {
                Map<ProfileKey, ProfileEdit.Stated> stated = ProfileEdit.read(profile.get());
                embedding = statedModel(stated.get(ProfileKey.EMBEDDING_MODEL));
                generative = statedModel(stated.get(ProfileKey.GENERATION_MODEL));
            } catch (RuntimeException unreadable) {
                // a file that cannot be read names no model: the sources' do
            }
        }
        StartingValues.Sources sources = state.sources();
        if (embedding.isEmpty()) {
            embedding = StartingValues.of("spring.ai.ollama.embedding.options.model", sources).value().strip();
        }
        if (generative.isEmpty()) {
            generative = StartingValues.of("spring.ai.ollama.chat.options.model", sources).value().strip();
        }
        return new DockerControl.Models(embedding, generative);
    }

    private static String statedModel(ProfileEdit.Stated stated) {
        return stated == null || stated.value() == null ? "" : stated.value().strip();
    }

    private static Optional<NextInvocation> readNext(Optional<Path> folder) {
        if (folder.isEmpty()) {
            return Optional.empty();
        }
        try {
            return NextInvocation.read(folder.get());
        } catch (IOException | IllegalArgumentException unreadable) {
            return Optional.empty();
        }
    }

    /**
     * The rows of the folders the list holds: those {@code held} has are carried, the others read, the unlisted dropped;
     * {@code held} itself where nothing was read or dropped (ADR-471 §1).
     */
    private Snapshot.Rows carryTheRows(Snapshot.Rows held) {
        Map<Path, WorkingDirectoryRow> rows = new LinkedHashMap<>();
        boolean changed = false;
        List<Path> listed = state.workingDirectories().rows();
        for (Path folder : listed) {
            WorkingDirectoryRow carried = held.rows().get(folder);
            if (carried == null) {
                carried = WorkingDirectoryRow.read(folder, ZoneId.systemDefault());
                changed = true;
            }
            rows.put(folder, carried);
        }
        if (held.rows().size() != rows.size() && !changed) {
            changed = !rows.keySet().containsAll(held.rows().keySet()) || held.rows().size() > rows.size();
        }
        return changed ? new Snapshot.Rows(look, rows) : held;
    }

    /**
     * Lists each folder {@code asked} says the operator opened that {@code listing} does not hold, where the listing is the
     * one the tree was drawn from (ADR-471 §2); {@code listing} itself where none was listed.
     */
    private Snapshot.CorpusFolders listTheFoldersOpened(Snapshot.Asked asked, Snapshot.CorpusFolders listing) {
        if (asked.opened().folders().isEmpty() || asked.opened().listing() != listing.read() || !listing.isFolder()
                || listing.corpusRoot().isEmpty()) {
            return listing;
        }
        Map<String, List<String>> subfolders = new LinkedHashMap<>(listing.subfolders());
        boolean gained = false;
        for (String opened : asked.opened().folders()) {
            if (subfolders.containsKey(opened)) {
                continue;
            }
            Path path = listing.corpusRoot().get();
            for (String name : opened.split("/")) {
                path = path.resolve(name);
            }
            subfolders.put(opened, InclusionsTree.subfoldersOf(path));
            gained = true;
        }
        return gained ? new Snapshot.CorpusFolders(listing.read(), listing.corpusRoot(), true, subfolders, look) : listing;
    }

    /** Every listed folder's row, read again (ADR-393 §5). */
    private Map<Path, WorkingDirectoryRow> readRows() {
        Map<Path, WorkingDirectoryRow> rows = new LinkedHashMap<>();
        for (Path folder : state.workingDirectories().rows()) {
            rows.put(folder, WorkingDirectoryRow.read(folder, ZoneId.systemDefault()));
        }
        return rows;
    }

    /**
     * The fifteen files the jar keeps the steps' charts in, at the top of the working directory (ADR-432 §4). A file not
     * there, not readable, not that JSON, of another format or naming another step leaves its chart out, and nothing is
     * said.
     */
    private static Map<String, StepChartFile.Chart> readStepCharts(Optional<Path> folder) {
        Map<String, StepChartFile.Chart> kept = new HashMap<>();
        if (folder.isPresent()) {
            for (Legs.Leg leg : Legs.ALL) {
                for (String step : leg.steps()) {
                    try {
                        Path file = folder.get().resolve(StepChartFile.nameOf(step));
                        if (Files.isRegularFile(file)) {
                            StepChartFile.read(step, Files.readString(file, StandardCharsets.UTF_8))
                                    .ifPresent(chart -> kept.put(step, chart));
                        }
                    } catch (IOException | RuntimeException unreadable) {
                        // drawn empty under its title
                    }
                }
            }
        }
        return kept;
    }

    /**
     * The sum of the database file and its write-ahead log in the working directory, each read by a file system call and
     * never opened (ADR-382 §3); none where neither is there.
     */
    private static Optional<Long> databaseSize(Optional<Path> folder) {
        long bytes = 0;
        boolean found = false;
        if (folder.isPresent()) {
            for (String name : List.of("vespera.db", "vespera.db-wal")) {
                try {
                    bytes += Files.size(folder.get().resolve(name));
                    found = true;
                } catch (IOException | RuntimeException absent) {
                    // the log is there only while the database is open
                }
            }
        }
        return found ? Optional.of(bytes) : Optional.empty();
    }
}
