package io.algernon.vespera.ui;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * What the control panel holds while its window is open (ADR-302 §2, ADR-342): the launch values, the sources the
 * window's fields start from (ADR-344 §3), the one child it started and how that child ended. The window reads and
 * changes it only through this class, and the checks that stand before an invocation starts (ADR-302 §2's lines,
 * ADR-331 §6's two among them) are made here, so that Run, Save my labels, Auto Label and Publish
 * start a child by the same checks. Every write of a working directory's file goes through {@link #write}, one at a
 * time with every start (ADR-295 §1). As the control panel's process ends, {@link #endWithTheControlPanel} ends the
 * child with it (ADR-307 §1). It also holds the answers the containers last gave ({@link #lastCheck}).
 *
 * <p>The class holds no connection to {@code vespera.db} (ADR-278 §3) and writes no file but the launch values'
 * (ADR-292 §2), as an invocation starts.
 */
final class ControlPanelState {

    /** What an invocation starts: {@code run}, {@code label}, {@code label --auto}, or {@code publish} (ADR-308 §6). */
    enum Start {
        RUN("Run", "run"), LABEL("Label", "label"), LABEL_AUTO("Label", "label --auto"), PUBLISH("Publish", "publish");

        private final String name;
        private final String command;

        Start(String name, String command) {
            this.name = name;
            this.command = command;
        }
    }

    private static final Duration ENDING_BOUND = Duration.ofSeconds(10);

    /** How long the control panel's end waits to see the child it killed, and the child's descendants, end (ADR-307 §1). */
    static final Duration END_BOUND = Duration.ofSeconds(2);

    private final ChildRuntime runtime;
    private final Path launchValuesFile;
    private final Path corpusRootLockFolder;
    private final String userName;
    private final DockerControl docker;
    private final WorkingDirectoryWrite writer;
    private final List<String> launchLines = new ArrayList<>();
    private final List<String> workingDirectoryLines = new ArrayList<>();
    /** Where a line the list gives after the window is built goes, as it is given; null until the window sets it. */
    private volatile java.util.function.Consumer<String> workingDirectoryLineSink;
    private WorkingDirectories workingDirectories;

    private volatile StartingValues.Sources sources = StartingValues.Sources.none();
    private volatile Optional<WorkingDirectoryDefault> workingDirectoryDefault =
            WorkingDirectoryDefault.of(Path.of(""), Map.of(), Map.of());
    /** The line saying a {@code .vespera} folder was added to the list as the window opened, and that folder (ADR-436 §7). */
    private volatile Optional<String> dotVesperaLine = Optional.empty();
    private volatile Optional<Path> dotVesperaAdded = Optional.empty();
    private volatile LaunchValues values;
    private volatile Optional<DockerCheck> lastCheck = Optional.empty();
    private Child child;
    private String childCommand = "";
    private Instant childStartInstant = Instant.EPOCH;
    private Ending ending;
    private boolean controlPanelEnds;

    /** A state that runs no Docker command: {@link DockerControl#NONE} (ADR-390 §4). */
    ControlPanelState(ChildRuntime runtime, Path launchValuesFile, Path corpusRootLockFolder, String userName) {
        this(runtime, launchValuesFile, corpusRootLockFolder, userName, DockerControl.NONE);
    }

    ControlPanelState(ChildRuntime runtime, Path launchValuesFile, Path corpusRootLockFolder, String userName,
            DockerControl docker) {
        this.docker = docker;
        this.runtime = runtime;
        this.launchValuesFile = launchValuesFile;
        this.corpusRootLockFolder = corpusRootLockFolder;
        this.userName = userName;
        this.writer = new WorkingDirectoryWrite(this::childRuns, userName);
        this.values = LaunchValues.load(launchValuesFile, userName, launchLines::add);
    }

    /**
     * <i>Start Docker</i>'s start for the launch values held now: {@code .wslconfig}, the engine and the containers on
     * this machine (ADR-430 §5). Nothing is started as the window opens.
     */
    DockerControl.Said startDocker() {
        return startDocker(values);
    }

    /** Start Docker's start for {@code asked}, the values the window's fields hold as it is pressed (ADR-430 §5). */
    DockerControl.Said startDocker(LaunchValues asked) {
        return startDocker(asked, line -> {
        });
    }

    /** As the one-argument form, telling {@code told} each line the start logs, on the thread that runs it (ADR-437 §7). */
    DockerControl.Said startDocker(LaunchValues asked, java.util.function.Consumer<String> told) {
        return docker.start(asked, told);
    }

    /** What a start's refusal says of the graphics card, empty where it is no refusal for the card (ADR-445 §5). */
    java.util.Optional<DockerControl.CardRefused> cardRefused(String refusal) {
        return docker.cardRefused(refusal);
    }

    /** Installs NVIDIA's toolkit, telling {@code told} each line it logs; {@code sudoPassword} is cleared by it (ADR-445 §6, §8). */
    DockerControl.Said installTheNvidiaToolkit(char[] sudoPassword, java.util.function.Consumer<String> told) {
        return docker.installTheNvidiaToolkit(sudoPassword, told);
    }

    /** What Docker says of its nvidia runtime and the cards, for {@code asked}, starting nothing (ADR-445 §5). */
    DockerControl.CardCheck graphicsCard(LaunchValues asked) {
        return docker.graphicsCard(asked);
    }

    /** Checks the daemon, the containers and {@code models}, for the launch values held now, and starts nothing (ADR-430 §3). */
    DockerCheck checkDocker(DockerControl.Models models) {
        return checkDocker(values, models);
    }

    /** Checks for {@code asked}, the values the window's fields hold as the check begins (ADR-430 §3). */
    DockerCheck checkDocker(LaunchValues asked, DockerControl.Models models) {
        return docker.check(asked, models);
    }

    /** Downloads {@code model} into the Ollama the launch values held now name, telling {@code told} as it goes (ADR-430 §7). */
    DockerControl.Download downloadModel(String model, java.time.Duration stalledAtMost,
            java.util.function.Consumer<DockerControl.Downloaded> told) {
        return downloadModel(values, model, stalledAtMost, told);
    }

    /** Downloads {@code model} into the Ollama {@code asked} names, the values the window's fields hold as it begins (ADR-430 §7). */
    DockerControl.Download downloadModel(LaunchValues asked, String model, java.time.Duration stalledAtMost,
            java.util.function.Consumer<DockerControl.Downloaded> told) {
        return docker.download(asked, model, stalledAtMost, told);
    }

    /** Stops the containers and then the engine (ADR-390 §3); the child is stopped by the caller, first. */
    DockerControl.Said shutDownDocker() {
        return shutDownDocker(line -> {
        });
    }

    /** As {@link #shutDownDocker()}, telling {@code told} each line of the two stops and what each printed (ADR-437 §7). */
    DockerControl.Said shutDownDocker(java.util.function.Consumer<String> told) {
        return docker.shutDown(told);
    }

    /** Stops the containers alone, for the launch values held now, as the window closes (ADR-390 §5). */
    DockerControl.Said stopTheContainers() {
        return docker.stopTheContainers(values);
    }

    /** Whether the operator chose the dark theme, kept beside the launch values in a folder of the user's own; light where none was kept there or it cannot be read. */
    boolean darkChosen() {
        try {
            Path folder = launchValuesFile.toAbsolutePath().getParent();
            Path file = folder.resolve("theme");
            return LaunchValues.refusalOfFolder(folder, userName).isEmpty() && Files.exists(file) && "dark".equals(Files.readString(file, java.nio.charset.StandardCharsets.UTF_8).strip());
        } catch (IOException | RuntimeException unreadable) {
            return false;
        }
    }

    /** Keeps the theme chosen, only in a folder of the user's own that already exists; the window keeps it for the session where it cannot. */
    void keepDark(boolean dark) {
        try {
            Path folder = launchValuesFile.toAbsolutePath().getParent();
            if (Files.isDirectory(folder) && LaunchValues.refusalOfFolder(folder, userName).isEmpty()) {
                Files.writeString(folder.resolve("theme"), dark ? "dark" : "light", java.nio.charset.StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException unwritten) {
            // the theme is a convenience
        }
    }

    /** The launch values as held: what the launch values file said as the control panel started, then what each start kept. */
    LaunchValues values() {
        return values;
    }

    /** What the window's fields start from: the launch values file, the environment, {@code .env} and {@code application.yaml} (ADR-344 §3). */
    StartingValues.Sources sources() {
        return new StartingValues.Sources(launchValuesByProperty(values), sources.environment(), sources.dotEnv(),
                sources.applicationYaml());
    }

    /** The lines of ADR-397 §5, for the window's log as it opens. */
    private List<String> besideTheJarLines = List.of();

    /** Hands the state the lines that say which file beside the jar differs from the jar's own (ADR-397 §5). */
    void useBesideTheJarLines(List<String> lines) {
        this.besideTheJarLines = List.copyOf(lines);
    }

    List<String> besideTheJarLines() {
        return besideTheJarLines;
    }

    /** Hands the state what the environment, {@code .env} and {@code application.yaml} say; the launch values are its own. */
    void useSources(StartingValues.Sources read) {
        this.sources = read;
    }

    /**
     * Hands the state the folder a source names for the working directory (ADR-436 §2, amending ADR-340 §6), empty
     * where none does, which {@code ControlPanel.open()} resolves once from its JVM. A state given none holds none: no
     * folder is taken from the current directory.
     */
    void useWorkingDirectoryDefault(Optional<WorkingDirectoryDefault> resolved) {
        this.workingDirectoryDefault = resolved;
    }

    /** The folder an empty working directory field stands for (ADR-345 §1), empty where no source names one. */
    Optional<WorkingDirectoryDefault> workingDirectoryDefault() {
        return workingDirectoryDefault;
    }

    /** The file whose presence says a {@code .vespera} folder was looked for, beside the launch values (ADR-436 §7). */
    static final String DOT_VESPERA_LOOKED_FOR = "dot-vespera-looked-for";

    /**
     * As the window opens, once (ADR-436 §7): where the file saying so is not beside the launch values, looks at
     * {@code .vespera} under {@code currentDirectory}, and where it holds a {@code vespera.db} adds it to the list
     * file, first, listed once, and gives the line saying so. Then writes the file, whether or not a folder was added,
     * where the folder is the user's own; where it cannot be written the next opening looks again.
     */
    synchronized Optional<String> listTheDotVesperaFolderOnce(Path currentDirectory) {
        Path listFile = WorkingDirectoryList.besides(launchValuesFile);
        Path marker = listFile.resolveSibling(DOT_VESPERA_LOOKED_FOR);
        if (Files.exists(marker)) {
            return Optional.empty();
        }
        Path dotVespera = currentDirectory.toAbsolutePath().normalize().resolve(".vespera");
        Optional<String> said = Optional.empty();
        if (LaunchValues.refusalOfFolder(marker.getParent(), userName).isEmpty()
                && Files.isRegularFile(dotVespera.resolve("vespera.db"))) {
            List<Path> listed = new ArrayList<>();
            listed.add(dotVespera);
            for (Path each : WorkingDirectoryList.load(listFile, userName, workingDirectoryLines::add).folders()) {
                if (!namesTheSameFolder(each.toString(), dotVespera.toString())) {
                    listed.add(each);
                }
            }
            WorkingDirectoryList.store(listFile, userName, listed, workingDirectoryLines::add);
            dotVesperaAdded = Optional.of(dotVespera);
            said = Optional.of(dotVespera + " is added to the list of working directories: Vespera used it where"
                    + " nothing named a working directory, and no longer does so on its own");
        }
        WorkingDirectoryList.markLooked(marker, userName);
        dotVesperaLine = said;
        return said;
    }

    /** The line of {@link #listTheDotVesperaFolderOnce}, empty where nothing was added. */
    Optional<String> dotVesperaLine() {
        return dotVesperaLine;
    }

    /** The {@code .vespera} folder added as this window opened, chosen where no other row is (ADR-436 §7). */
    Optional<Path> dotVesperaAdded() {
        return dotVesperaAdded;
    }

    private static Map<String, String> launchValuesByProperty(LaunchValues held) {
        Map<String, String> byProperty = new HashMap<>();
        byProperty.put("vespera.corpus-root", held.corpusRoot());
        byProperty.put("vespera.working-dir", held.workingDirectory());
        byProperty.put("vespera.deliverable-root", held.deliverableRoot());
        byProperty.put("vespera.docling.image", held.doclingImage());
        byProperty.put("vespera.docling.base-url", held.doclingBaseUrl());
        byProperty.put("spring.ai.ollama.base-url", held.ollamaBaseUrl());
        byProperty.put("vespera.label.model", held.labelModel());
        return byProperty;
    }

    /**
     * Whether any destination's rendering is drawn where the fields say the tree lies (ADR-308 §6, ADR-333 §6,
     * ADR-345 §4).
     */
    boolean aRenderingIsDrawn(Optional<Path> workingDirectory, String deliverableRoot) {
        return !destinationsDrawn(workingDirectory, deliverableRoot).isEmpty();
    }

    /**
     * The destinations, of {@link ChildCommand#DESTINATIONS} and in its order, whose rendering's list is found at the
     * top of the tree the output folder names, or of a generation run's folder under the working directory's
     * {@code deliverable/} where it names none (ADR-334 §1). Read from the files alone, as the control panel links no
     * class of the jar (ADR-285).
     */
    List<String> destinationsDrawn(Optional<Path> workingDirectory, String deliverableRoot) {
        return ChildCommand.DESTINATIONS.stream().filter(each -> isDrawn(each, workingDirectory, deliverableRoot))
                .toList();
    }

    private static boolean isDrawn(String destination, Optional<Path> workingDirectory, String deliverableRoot) {
        String list = ChildCommand.DESTINATION_LISTS.get(destination);
        try {
            if (deliverableRoot != null && !deliverableRoot.isBlank()
                    && !namesTheDefaultFolder(workingDirectory, deliverableRoot)) {
                return Files.isRegularFile(Path.of(deliverableRoot.stripTrailing()).resolve(destination).resolve(list));
            }
            if (workingDirectory.isEmpty()) {
                return false;
            }
            Path trees = workingDirectory.get().resolve("deliverable");
            if (!Files.isDirectory(trees)) {
                return false;
            }
            try (Stream<Path> runs = Files.list(trees)) {
                return runs.anyMatch(tree -> Files.isRegularFile(tree.resolve(destination).resolve(list)));
            }
        } catch (IOException | RuntimeException unreadable) {
            return false;
        }
    }

    /**
     * Whether the output folder named is the working directory's {@code deliverable} folder, which is read as no folder
     * named (ADR-334 §1): the trees lie in a folder of their own for each run there.
     */
    private static boolean namesTheDefaultFolder(Optional<Path> workingDirectory, String deliverableRoot) {
        if (workingDirectory.isEmpty()) {
            return false;
        }
        try {
            Path theDefault = workingDirectory.get().toAbsolutePath().normalize().resolve("deliverable");
            return namesTheSameFolder(deliverableRoot, theDefault.toString());
        } catch (RuntimeException cannotBeHeld) {
            return false;
        }
    }

    /** Whether the two name the same folder, compared by their real paths where they exist, as ADR-276 §2 compares. */
    static boolean namesTheSameFolder(String typed, String theDefault) {
        try {
            Path one = Path.of(typed.stripTrailing()).toAbsolutePath().normalize();
            Path other = Path.of(theDefault).toAbsolutePath().normalize();
            if (Files.exists(one) && Files.exists(other)) {
                return Files.isSameFile(one, other);
            }
            return one.toString().equalsIgnoreCase(other.toString())
                    && (File.separatorChar == '\\' || one.toString().equals(other.toString()));
        } catch (IOException | RuntimeException cannotBeHeld) {
            return false;
        }
    }

    void hold(LaunchValues replacement) {
        this.values = replacement;
    }

    /** The check that last came back, empty before the first (ADR-440 §8). */
    Optional<DockerCheck> lastCheck() {
        return lastCheck;
    }

    /** Keeps each check that comes back (ADR-440 §8). */
    void keepCheck(DockerCheck found) {
        this.lastCheck = Optional.of(found);
    }

    /**
     * The working directories the window lists (ADR-393 §4), read from the file beside the launch values as first asked,
     * once the sources' folder is resolved and the launch values are held.
     */
    synchronized WorkingDirectories workingDirectories() {
        if (workingDirectories == null) {
            Optional<Path> theDefault = workingDirectoryDefault
                    .map(each -> pathOf(each.folder()).orElse(Path.of(each.folder())));
            workingDirectories = new WorkingDirectories(WorkingDirectoryList.besides(launchValuesFile), userName,
                    theDefault, values.workingDirectory(), line -> {
                        synchronized (workingDirectoryLines) {
                            workingDirectoryLines.add(line);
                        }
                        java.util.function.Consumer<String> sink = workingDirectoryLineSink;
                        if (sink != null) {
                            sink.accept(line);
                        }
                    });
        }
        return workingDirectories;
    }

    /** The lines the list of working directories gave as it was read or written, for the window's standard error. */
    synchronized List<String> workingDirectoryLines() {
        synchronized (workingDirectoryLines) {
            return List.copyOf(workingDirectoryLines);
        }
    }

    /** From now on each line the list of working directories gives, as it is read or written, goes to {@code sink} as it is given. */
    void sendWorkingDirectoryLinesTo(java.util.function.Consumer<String> sink) {
        this.workingDirectoryLineSink = sink;
    }

    /** The lines the launch values' file gave as it was loaded. */
    List<String> launchLines() {
        return List.copyOf(launchLines);
    }

    /**
     * Writes {@code fileName} as {@link WorkingDirectoryWrite#write} does, under this object's monitor, which
     * {@link #start} holds too: no child is started while a write of the control panel's holds the working-directory
     * lock, which its own holder line does not show as held (ADR-295 §1, ADR-306 §1).
     */
    synchronized Optional<String> write(Path workingDirectory, String fileName,
            Function<Optional<String>, String> change) {
        return writer.write(workingDirectory, fileName, change);
    }

    /** As {@link #write(Path, String, Function)}, for one action writing several files under one hold of the lock. */
    synchronized Optional<String> write(Path workingDirectory, List<WorkingDirectoryWrite.Change> changes) {
        return writer.write(workingDirectory, changes);
    }

    /**
     * What the jar last said it would use where the profile names nothing, read at each request that shows it
     * (ADR-330 §1); empty where no working directory is held or the file is absent or cannot be read.
     */
    Optional<EffectiveValues> effectiveValues(Optional<Path> workingDirectory) {
        return EffectiveValues.read(workingDirectory, runtime.jar());
    }

    /** {@code text} as a path, empty where the system refuses it: a value it refuses names no folder (ADR-331 §6). */
    static Optional<Path> pathOf(String text) {
        try {
            return Optional.of(Path.of(text));
        } catch (InvalidPathException refused) {
            return Optional.empty();
        }
    }

    /** The line a lock gives for the working directory held and for the corpus root held, each empty where it is held by nobody. */
    record Holders(Optional<String> workingDirectory, Optional<String> corpusRoot) {
        boolean any() {
            return workingDirectory.isPresent() || corpusRoot.isPresent();
        }
    }

    /**
     * What one look at the holder lines found (ADR-469 §4): the holders {@link #holders} gives and the invocation of
     * another process {@link #watchedHolder} gives, both from one reading of each lock file.
     */
    record HolderLook(Holders holders, Optional<Watched> foreign) {
    }

    /** Who holds the working directory and the corpus root named here, which the caller reads from what it is about to use. */
    Holders holders(Optional<Path> workingDirectory, Optional<Path> corpusRoot) {
        return lookAtTheHolders(workingDirectory, corpusRoot).holders();
    }

    /**
     * Reads the working directory's holder line and the corpus root's, each once, and gives what {@link #holders} and
     * {@link #watchedHolder} give from those readings (ADR-469 §4).
     */
    HolderLook lookAtTheHolders(Optional<Path> workingDirectory, Optional<Path> corpusRoot) {
        Optional<String> working = Optional.empty();
        Optional<Watched> foreign = Optional.empty();
        if (workingDirectory.isPresent()) {
            try {
                HolderReading reading = HolderReading.read(workingDirectory.get().resolve(WorkingDirectoryWrite.LOCK_FILE_NAME));
                long own = ProcessHandle.current().pid();
                boolean ownLine = reading.line().map(line -> line.pid() == own).orElse(false);
                working = reading.held() && !ownLine ? reading.text() : Optional.empty();
                foreign = reading.line().filter(line -> reading.held() && line.pid() != own)
                        .map(line -> new Watched(line.pid(), line.started().minusSeconds(1)));
            } catch (IOException | RuntimeException unreadable) {
                working = Optional.empty();
                foreign = Optional.empty();
            }
        }
        Optional<String> root = corpusRoot
                .flatMap(corpus -> held(CorpusRootLockFile.in(corpusRootLockFolder, corpus)));
        return new HolderLook(new Holders(working, root), foreign);
    }

    private static Optional<Path> folderOf(String named) {
        return named == null || named.isBlank() ? Optional.empty() : pathOf(named.stripTrailing());
    }

    private static Optional<String> held(Path lockFile) {
        try {
            HolderReading reading = HolderReading.read(lockFile);
            return reading.held() ? reading.text() : Optional.empty();
        } catch (IOException | RuntimeException unreadable) {
            return Optional.empty();
        }
    }

    synchronized boolean childRuns() {
        return child != null && ending().isEmpty();
    }

    /**
     * How the child ended, once it has; empty while it runs and where none was started. It waits for nothing: an
     * ending is reported only once the process has exited and its output has been read to the end (ADR-456 §6).
     */
    synchronized Optional<Ending> ending() {
        if (child != null && ending == null) {
            ending = child.endingNow().orElse(null);
        }
        return Optional.ofNullable(ending);
    }

    /**
     * The invocation the window watches (ADR-362 §8): its pid is the child's and its report is the child's only where it
     * says it started no earlier than {@code notBefore}, the instant taken before the process was started.
     */
    record Watched(long pid, Instant notBefore) {
    }

    /** The child this object started, empty where none was. */
    synchronized Optional<Watched> watchedChild() {
        return child == null ? Optional.empty() : Optional.of(new Watched(child.pid(), childStartInstant));
    }

    /**
     * The invocation another process runs in {@code workingDirectory}, from its holder line (ADR-278 §4), watched where
     * the line is held and is not the control panel's own; its report is its own where it started no earlier than the
     * line's {@code started} less a second, the line giving it to the second only.
     */
    Optional<Watched> watchedHolder(Optional<Path> workingDirectory) {
        return lookAtTheHolders(workingDirectory, Optional.empty()).foreign();
    }

    /**
     * One look at the child (ADR-469 §4, ADR-278 §5): how it ended, whether one was started, the child watched, its
     * command and its held lines, taken at once inside the monitor.
     */
    record Look(Optional<Ending> ending, boolean started, Optional<Watched> child, String command, Child.Held held) {

        /** Whether the child runs: one was started and no ending is found. */
        boolean runs() {
            return ending.isEmpty() && started;
        }
    }

    /** The look at the child that every rule of a drawing is taken from (ADR-469 §4). */
    synchronized Look look() {
        return new Look(ending(), child != null, watchedChild(), childCommand, held());
    }

    synchronized boolean childWasStarted() {
        return child != null;
    }

    synchronized String childCommand() {
        return childCommand;
    }

    /** The child's held lines and their count, none where there is no child (ADR-364 section 7). */
    synchronized Child.Held held() {
        return child == null ? new Child.Held(0, List.of()) : child.held();
    }

    /** Lets the child's held lines go, once the output file is shown. */
    synchronized void letGo() {
        if (child != null) {
            child.letGo();
        }
    }

    synchronized List<String> tail() {
        return child == null ? List.of() : child.tail();
    }

    /**
     * Stops the child it started, once it runs; returns when the child is gone and has been seen to end, or
     * {@link #ENDING_BOUND} has passed. The child is taken inside the monitor; it is killed and waited for outside it,
     * so that a look at the child taken meanwhile waits for nothing (ADR-456 §7).
     */
    void stop() throws InterruptedException {
        Child taken;
        synchronized (this) {
            if (child == null || ending().isPresent()) {
                return;
            }
            taken = child;
        }
        taken.stop();
        Optional<Ending> found = taken.waitForEnding(ENDING_BOUND);
        synchronized (this) {
            if (ending == null && child == taken) {
                ending = found.orElse(null);
            }
        }
    }

    /**
     * Kills the child it started, with its descendants, as the control panel's process ends, and waits up to
     * {@link #END_BOUND} to see them end; no child is started after it (ADR-307 §1). A child that has ended already is
     * left as it is. The state is marked ending and the child taken inside the monitor; the kill and the wait are made
     * outside it (ADR-456 §7, amending ADR-307 §3).
     */
    void endWithTheControlPanel() throws InterruptedException {
        Child taken = null;
        synchronized (this) {
            controlPanelEnds = true;
            if (child != null && ending().isEmpty()) {
                taken = child;
            }
        }
        if (taken != null) {
            taken.endWithin(END_BOUND);
        }
    }

    /**
     * Starts the invocation as ADR-302 §2 does, or gives the line that refuses it: no working directory chosen
     * (ADR-436 §4), the launch values' own refusal, a
     * folder the system cannot hold or a working directory that is no folder (ADR-331 §6), then the control panel's
     * own child, {@code vespera.lock}, the corpus-root lock. The file of launch values is
     * stored as it starts (ADR-292 §2); a line it gives is returned in {@code stored}.
     *
     * @return the refusal, empty where the child was started
     */
    synchronized Optional<String> start(Start kind, List<String> stored) {
        LaunchValues held = values;
        return start(kind, new Plan(held, held, Map.of()), stored);
    }

    /**
     * What the window starts an invocation with (ADR-344 §3, §4, ADR-345 §4): the values passed to the child, the values
     * kept in the launch values file as it starts, the presets passed as options of the command line, and the
     * destinations ticked, which only a publish passes, the invocation chosen in Earlier deliverables, empty where none is
     * (ADR-439 §7), and the folder of a row no kept report names, null where none (ADR-486). No label file is among them (ADR-377 §10).
     */
    record Plan(LaunchValues toPass, LaunchValues toKeep, Map<String, String> presets, List<String> destinations,
            String invocation, Path folder) {

        Plan {
            destinations = List.copyOf(destinations);
            invocation = invocation == null ? "" : invocation;
        }

        /** A plan naming no deliverable folder (ADR-486). */
        Plan(LaunchValues toPass, LaunchValues toKeep, Map<String, String> presets, List<String> destinations,
                String invocation) {
            this(toPass, toKeep, presets, destinations, invocation, null);
        }

        /** A plan naming no invocation (ADR-439 §7). */
        Plan(LaunchValues toPass, LaunchValues toKeep, Map<String, String> presets, List<String> destinations) {
            this(toPass, toKeep, presets, destinations, "");
        }

        /** A plan ticking no destination, as every start but a publish has. */
        Plan(LaunchValues toPass, LaunchValues toKeep, Map<String, String> presets) {
            this(toPass, toKeep, presets, List.of());
        }
    }

    /** The command {@code kind} starts with {@code plan}, or the refusal of its values (ADR-292 §7); the window shows its line. */
    static ChildCommand commandOf(ChildRuntime runtime, Start kind, Plan plan) {
        LaunchValues now = plan.toPass();
        ChildCommand command = switch (kind) {
            case RUN -> ChildCommand.run(runtime.java(), runtime.jar(), now);
            case LABEL -> ChildCommand.label(runtime.java(), runtime.jar(), false, now);
            case LABEL_AUTO -> ChildCommand.label(runtime.java(), runtime.jar(), true, now);
            case PUBLISH -> plan.folder() != null
                    ? ChildCommand.publishDeliverable(runtime.java(), runtime.jar(), now, plan.destinations(),
                            plan.folder())
                    : ChildCommand.publish(runtime.java(), runtime.jar(), now, plan.destinations(), plan.invocation());
        };
        return command.withOptions(plan.presets());
    }

    ChildRuntime runtime() {
        return runtime;
    }

    /** As {@link #start(Start, List)}, with the values, presets and label file of {@code plan}. */
    synchronized Optional<String> start(Start kind, Plan plan, List<String> stored) {
        return start(kind, plan, Optional.empty(), stored);
    }

    /**
     * As {@link #start(Start, Plan, List)}, giving the child {@code confluenceToken} where one is typed, in its
     * environment alone (ADR-359 §3). The token is held on this call's stack and nowhere else: not in {@code plan},
     * not in the launch values, not in {@link #childCommand()}.
     */
    synchronized Optional<String> start(Start kind, Plan plan, Optional<String> confluenceToken, List<String> stored) {
        if (controlPanelEnds) {
            return Optional.of(kind.name + " is not started: the control panel is ending");
        }
        LaunchValues held = plan.toKeep();
        LaunchValues now = plan.toPass();
        if (now.workingDirectory() == null || now.workingDirectory().isBlank()) {
            return Optional.of(kind.name + " is not started: no working directory is chosen");
        }
        Optional<String> refusal = kind == Start.RUN ? now.refusalToRun() : now.refusalToLabel();
        if (refusal.isPresent()) {
            return refusal;
        }
        for (String[] field : new String[][] {{now.corpusRoot(), "the corpus root"},
                {now.workingDirectory(), "the working directory"}, {now.deliverableRoot(), "the output folder"}}) {
            if (field[0] != null && !field[0].isBlank() && pathOf(field[0].stripTrailing()).isEmpty()) {
                return Optional.of(kind.name + " is not started: " + field[1] + " is no path this system can hold");
            }
        }
        if (now.workingDirectory() != null && !now.workingDirectory().isBlank()
                && !Files.isDirectory(Path.of(now.workingDirectory().stripTrailing()))) {
            return Optional.of(kind.name + " is not started: the working directory " + now.workingDirectory()
                    + " is no folder that is there");
        }
        if (childRuns()) {
            return Optional.of(kind.name + " is not started while the invocation the control panel started runs");
        }
        Holders holders = holders(folderOf(now.workingDirectory()), folderOf(now.corpusRoot()));
        if (holders.workingDirectory().isPresent()) {
            return Optional.of(kind.name + " is not started: the working directory " + now.workingDirectory()
                    + " is held by another Vespera invocation (" + holders.workingDirectory().get() + ")");
        }
        if (holders.corpusRoot().isPresent()) {
            return Optional.of(kind.name + " is not started: the corpus root " + now.corpusRoot()
                    + " is held by another Vespera invocation (" + holders.corpusRoot().get() + ")");
        }
        ChildCommand command;
        try {
            command = commandOf(runtime, kind, plan);
            if (confluenceToken.isPresent()) {
                command = command.withConfluenceToken(confluenceToken.get());
            }
        } catch (RuntimeException notBuilt) {
            return Optional.of(kind.name + " is not started: " + (notBuilt.getMessage() == null
                    ? notBuilt.getClass().getSimpleName() : notBuilt.getMessage()));
        }
        // the values kept, so that a value left as a source started it is passed and never stored (ADR-344 §3)
        this.values = held;
        held.store(launchValuesFile, userName, stored::add);
        try {
            Instant before = Instant.now();
            ProcessBuilder builder = command.processBuilder();
            giveTheLockFolder(builder.environment(), corpusRootLockFolder);
            child = Child.start(builder);
            childStartInstant = before;
        } catch (IOException | RuntimeException notStarted) {
            return Optional.of(kind.name + " is not started: " + (notStarted.getMessage() == null
                    ? notStarted.getClass().getSimpleName() : notStarted.getMessage()));
        }
        childCommand = kind.command;
        ending = null;
        // the folder it started in moves to the top of the list of working directories (ADR-393 §4)
        if (now.workingDirectory() != null && !now.workingDirectory().isBlank()) {
            pathOf(now.workingDirectory().stripTrailing())
                    .ifPresent(folder -> workingDirectories().started(folder.toAbsolutePath().normalize()));
        }
        return Optional.empty();
    }

    /**
     * Names the folder of the locks in a child's environment, absolute (ADR-395 §2): the variable inherited in any case
     * of its letters is removed first, as ADR-359 §3 removes the Confluence variables, since on Windows a second
     * spelling reaches the child beside the first and the child's own read of the variable would take either.
     */
    static void giveTheLockFolder(java.util.Map<String, String> environment, Path folder) {
        environment.keySet().removeIf(name -> name.equalsIgnoreCase(ControlPanel.CORPUS_ROOT_LOCK_FOLDER_VARIABLE));
        environment.put(ControlPanel.CORPUS_ROOT_LOCK_FOLDER_VARIABLE, folder.toAbsolutePath().toString());
    }
}
