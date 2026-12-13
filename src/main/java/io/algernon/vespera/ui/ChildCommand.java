package io.algernon.vespera.ui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The command line, environment and current directory of the child the control panel starts (ADR-278 §1, ADR-285 §5):
 * only the jar's {@code run}, {@code label} and {@code publish} commands (ADR-308 §6), after both encoding flags, with
 * absolute paths and {@code CI=1}, then the options of the command line the operator set in the window (ADR-344 §4). A
 * child inherits the operator's environment less the eight variables that name the working directory (ADR-340 §6, kept
 * by ADR-345 §1), so that the folder passed is the folder the jar opens. A publish's child is also given {@code
 * VESPERA_STARTED_BY=control-panel} and inherits no {@code VESPERA_CONFLUENCE_} variable of the window's: the token
 * typed, where a publish to Confluence is given one by {@link #withConfluenceToken}, is the one it is given, in its
 * environment alone (ADR-359 §3).
 */
public final class ChildCommand {

    /** The form of an invocation's id, as the jar reads it (ADR-439 §1). */
    static final Pattern INVOCATION_ID = Pattern.compile("^[0-9]{8}T[0-9]{6}Z(-[0-9]+)?$");

    /** The refusal of an id outside that form (ADR-439 §7). */
    static final String INVOCATION_REFUSED = "an invocation outside the form of an invocation's id was named";

    /** One option or positional argument of picocli's model of the jar's commands, and how the control panel sets it (ADR-336 §2). */
    public record Argument(String command, String name, String control, String reason) {
    }

    /** Every option and positional argument of {@code vespera} and of each of its commands, each once (ADR-336 §2). */
    public static final List<Argument> ARGUMENTS = List.of(
            new Argument("vespera", "help", "",
                    "Never passed (ADR-278 §1): it boots the context and takes the working directory's lock, and prints"
                            + " nothing the control panel reads."),
            new Argument("vespera", "version", "",
                    "Never passed (ADR-278 §1): it boots the context, takes the lock and prints no version."),
            new Argument("run", "<root>", "vespera.corpus-root", "The corpus root field, made absolute."),
            new Argument("run", "db-dir", "vespera.working-dir",
                    "The working directory field, made absolute; also the child's current directory, and given as the"
                            + " system property vespera.working-dir too (ADR-436 §6). Where the field is empty, the"
                            + " folder a source names is passed, and where none does, no child is started (ADR-436 §4)."),
            new Argument("label", "auto", "label-auto",
                    "Passed by Auto Label; Save my labels passes none."),
            new Argument("label", "<file>", "",
                    "Never passed: the window sets the labels in the Folders section, by folder (ADR-334 §6), in"
                            + " the working directory's label file, which label reads where no file is named; the"
                            + " command line keeps it (ADR-377)."),
            new Argument("label", "db-dir", "vespera.working-dir", "As for run."),
            new Argument("publish", "to", "publish-to",
                    "The boxes beside Publish, one for each destination drawn; never a launch value."),
            new Argument("publish", "invocation", "earlier-deliverables",
                    "The row chosen in Earlier deliverables that a kept report names (ADR-439 §7)."),
            new Argument("publish", "deliverable", "earlier-deliverables",
                    "The row chosen in Earlier deliverables that no kept report names, by its folder, absolute"
                            + " (ADR-486)."),
            new Argument("publish", "db-dir", "vespera.working-dir", "As for run; Publish stands in the action row."),
            new Argument("serve", "db-dir", "",
                    "Never passed: the window starts no vespera serve, a reader's server being a command the operator"
                            + " starts and ends."));

    /**
     * The destinations the control panel offers, which {@code publish --to} names, in the order the boxes are offered: a
     * closed list of the control panel's own, which names no class of the jar but {@code DockerEngine} (ADR-390 §4; ADR-285 §3, ADR-333 §6). A test holds it
     * to the names of the plugins compiled into the jar.
     */
    public static final List<String> DESTINATIONS = List.copyOf(destinationLists().keySet());

    /** The file of each destination's rendering that says it is drawn, beside {@link #DESTINATIONS}, whose order it fixes. */
    static final Map<String, String> DESTINATION_LISTS = destinationLists();

    private static Map<String, String> destinationLists() {
        Map<String, String> lists = new LinkedHashMap<>();
        lists.put("confluence", "pages.json");
        lists.put("retrieval", "records.jsonl");
        lists.put("website", "files.json");
        return Collections.unmodifiableMap(lists);
    }

    /** The variable by which a publish's child knows the control panel started it (ADR-359 §3); named as text (ADR-285 §3). */
    private static final String STARTED_BY_VARIABLE = "VESPERA_STARTED_BY";

    /** What every variable a publish's child does not inherit begins with, in any case (ADR-359 §3). */
    private static final String CONFLUENCE_PREFIX = "VESPERA_CONFLUENCE_";

    /** The one such variable the child is given, where a token is typed (ADR-359 §3). */
    private static final String CONFLUENCE_TOKEN_VARIABLE = "VESPERA_CONFLUENCE_TOKEN";

    private static final List<String> NAMING_THE_WORKING_DIRECTORY = List.of("VESPERA_WORKINGDIR",
            "VESPERA_WORKING_DIR", "vespera_workingdir", "vespera_working_dir", "DBDIR", "DB_DIR", "dbdir", "db_dir");

    /**
     * One option of the command line the window passes (ADR-344 §4): the jar's property, the commands it is passed
     * to, among {@code run}, {@code label} and {@code label --auto}, and why it is among the four.
     */
    public record Option(String property, List<String> commands, String reason) {
    }

    /** The four presets the window offers, in the order they are passed (ADR-344 §4). */
    public static final List<Option> OPTIONS = List.of(
            new Option("vespera.progress-interval", List.of("run", "label", "label --auto"),
                    "How often the report and its page are rewritten; no run's identity holds it."),
            new Option("vespera.containers.wait-at-most", List.of("run", "label --auto"),
                    "How long the jar waits for Docling and Ollama to answer; no run's identity holds it."),
            new Option("vespera.models.pull", List.of("run"),
                    "Whether a model Ollama does not serve is pulled; no run's identity holds it."),
            new Option("vespera.models.pull-stalled-at-most", List.of("run"),
                    "How long a pull may stall before it is given up; no run's identity holds it."));

    /**
     * What is not offered, each by its property and why (ADR-344 §4): the window passes none of them, and the control
     * panel's test holds that no option of {@link #OPTIONS} is among them.
     */
    public static final Map<String, String> NOT_OFFERED = Map.of(
            "vespera.relevance.sample.bands",
            "It enters the scoring run's identity where it is not its default, and ADR-330 refuses a value of that kind"
                    + " passed from a file named for a machine.",
            "vespera.relevance.sample.per-band", "As vespera.relevance.sample.bands.",
            "vespera.corpus-root-lock-folder",
            "The window reads the corpus-root lock in the folder VESPERA_CORPUS_ROOT_LOCK_FOLDER names (ADR-279), and a"
                    + " folder passed to the child alone would hide its lock from the window.");

    private final Path java;
    private final Path jar;
    private final LaunchValues values;
    private final List<String> arguments;
    private final Map<String, String> passed;
    private final String commandName;
    private final List<String> command;
    private final Path directory;
    private final Map<String, String> environment;

    /** The token typed for this publish, held for the one child's environment alone and never shown (ADR-359 §3). */
    private final String confluenceToken;

    private ChildCommand(Path java, Path jar, LaunchValues values, Path workingDirectory, List<String> arguments,
            String commandName, Map<String, String> passed) {
        this(java, jar, values, workingDirectory, arguments, commandName, passed, null);
    }

    private ChildCommand(Path java, Path jar, LaunchValues values, Path workingDirectory, List<String> arguments,
            String commandName, Map<String, String> passed, String confluenceToken) {
        this.java = java;
        this.jar = jar;
        this.values = values;
        this.arguments = List.copyOf(arguments);
        this.commandName = commandName;
        this.passed = Map.copyOf(passed);
        this.confluenceToken = confluenceToken;
        this.environment = childEnvironment(values, commandName, confluenceToken);
        this.directory = workingDirectory.toAbsolutePath();
        // the folder is given as the system property too, which no line of a file beside the jar stands over (ADR-436 §6)
        List<String> line = new ArrayList<>(List.of(
                java.toString(), "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-Dvespera.working-dir=" + directory, "-jar", jar.toAbsolutePath().toString()));
        line.addAll(arguments);
        line.add("--db-dir=" + directory);
        for (Option option : OPTIONS) {
            if (option.commands().contains(commandName) && this.passed.containsKey(option.property())) {
                line.add("--" + option.property() + "=" + this.passed.get(option.property()));
            }
        }
        this.command = List.copyOf(line);
    }

    /** @throws IllegalArgumentException with {@link LaunchValues#refusalToRun()}'s line where there is one (ADR-292 §7) */
    public static ChildCommand run(Path java, Path jar, LaunchValues values) {
        values.refusalToRun().ifPresent(line -> {
            throw new IllegalArgumentException(line);
        });
        return new ChildCommand(java, jar, values, Path.of(values.workingDirectory()),
                List.of("run", Path.of(values.corpusRoot()).toAbsolutePath().toString()), "run", Map.of());
    }

    /** @throws IllegalArgumentException with {@link LaunchValues#refusalToLabel()}'s line where there is one (ADR-292 §7) */
    public static ChildCommand label(Path java, Path jar, boolean auto, LaunchValues values) {
        values.refusalToLabel().ifPresent(line -> {
            throw new IllegalArgumentException(line);
        });
        return new ChildCommand(java, jar, values, Path.of(values.workingDirectory()),
                auto ? List.of("label", "--auto") : List.of("label"), auto ? "label --auto" : "label", Map.of());
    }

    /**
     * {@code publish --to <destinations>}, joined by commas in the order given (ADR-333 §6, ADR-345 §4).
     *
     * @throws IllegalArgumentException with {@link LaunchValues#refusalToLabel()}'s line where there is one: a publish,
     *     as a label, needs the working directory alone; or with a line of its own where {@code destinations} is empty
     *     or names one outside {@link #DESTINATIONS}
     */
    static ChildCommand publish(Path java, Path jar, LaunchValues values, List<String> destinations) {
        return publish(java, jar, values, destinations, null);
    }

    /**
     * {@code publish --invocation <id> --to <destinations>} where {@code invocation} is given, {@code --to} staying
     * the last of the command's own arguments, before {@code --db-dir}; the same as the four-argument form where it is
     * null or empty (ADR-439 §7).
     *
     * @throws IllegalArgumentException as the four-argument form does, or with {@value #INVOCATION_REFUSED} where
     *     {@code invocation} is not of an invocation's id's form
     */
    public static ChildCommand publish(Path java, Path jar, LaunchValues values, List<String> destinations,
            String invocation) {
        checked(values, destinations);
        boolean named = invocation != null && !invocation.isEmpty();
        if (named && !INVOCATION_ID.matcher(invocation).matches()) {
            throw new IllegalArgumentException(INVOCATION_REFUSED);
        }
        return new ChildCommand(java, jar, values, Path.of(values.workingDirectory()),
                named ? List.of("publish", "--invocation", invocation, "--to", String.join(",", destinations))
                        : List.of("publish", "--to", String.join(",", destinations)),
                "publish", Map.of());
    }

    /**
     * {@code publish --deliverable <folder> --to <destinations>}, the folder absolute and normalised, {@code --to}
     * staying the last of the command's own arguments (ADR-486).
     *
     * @throws IllegalArgumentException as {@link #publish} does for the values and destinations, or with a line of its
     *     own where {@code folder} is null
     */
    public static ChildCommand publishDeliverable(Path java, Path jar, LaunchValues values, List<String> destinations,
            Path folder) {
        if (folder == null) {
            throw new IllegalArgumentException("no deliverable folder was named");
        }
        checked(values, destinations);
        return new ChildCommand(java, jar, values, Path.of(values.workingDirectory()),
                List.of("publish", "--deliverable", folder.toAbsolutePath().normalize().toString(), "--to",
                        String.join(",", destinations)),
                "publish", Map.of());
    }

    private static void checked(LaunchValues values, List<String> destinations) {
        values.refusalToLabel().ifPresent(line -> {
            throw new IllegalArgumentException(line);
        });
        if (destinations.isEmpty()) {
            throw new IllegalArgumentException("no destination is ticked");
        }
        if (!DESTINATIONS.containsAll(destinations)) {
            throw new IllegalArgumentException("a destination outside the ones the control panel offers was named");
        }
    }

    /**
     * The same command with each of {@code presets} that {@link #OPTIONS} lists for it added as
     * {@code --<property>=<value>} after the command's own arguments, in the table's order; a property not in the table,
     * or not listed for this command, is not passed (ADR-344 §4).
     */
    public ChildCommand withOptions(Map<String, String> presets) {
        return new ChildCommand(java, jar, values, directory, arguments, commandName, presets, confluenceToken);
    }

    /**
     * The same publish given {@code token} as {@code VESPERA_CONFLUENCE_TOKEN} in its environment, where its
     * destinations include {@code confluence} (ADR-359 §3); any other command is returned unchanged. The token is in no
     * argument and not in {@link #shown()}.
     */
    public ChildCommand withConfluenceToken(String token) {
        boolean toConfluence = commandName.equals("publish")
                && Arrays.asList(arguments.getLast().split(",")).contains("confluence");
        if (!toConfluence) {
            return this;
        }
        return new ChildCommand(java, jar, values, directory, arguments, commandName, passed, token);
    }

    /** {@code vespera} and the arguments after {@code -jar <jar>}, one holding a space in double quotes (ADR-344 §4). */
    public String shown() {
        List<String> after = command.subList(command.indexOf("-jar") + 2, command.size());
        StringBuilder line = new StringBuilder("vespera");
        for (String argument : after) {
            line.append(' ').append(argument.contains(" ") ? "\"" + argument + "\"" : argument);
        }
        return line.toString();
    }

    public List<String> command() {
        return command;
    }

    /**
     * What is added to the child's environment: {@code CI=1} and the launch values' five (ADR-292 §4); for a publish,
     * {@code VESPERA_STARTED_BY=control-panel}, and the token typed where one was given (ADR-359 §3).
     */
    public Map<String, String> environment() {
        return environment;
    }

    private static Map<String, String> childEnvironment(LaunchValues values, String commandName, String token) {
        Map<String, String> added = new LinkedHashMap<>();
        added.put("CI", "1");
        added.putAll(values.toChildEnvironment());
        if (commandName.equals("publish")) {
            added.put(STARTED_BY_VARIABLE, "control-panel");
            if (token != null) {
                added.put(CONFLUENCE_TOKEN_VARIABLE, token);
            }
        }
        return Collections.unmodifiableMap(added);
    }

    public Path directory() {
        return directory;
    }

    /**
     * The child's whole environment where the control panel's is {@code inherited}: it less the eight, {@link
     * #environment()} over it (ADR-340 §6); for a publish, also less every variable whose name, in any case, begins with
     * {@code VESPERA_CONFLUENCE_} (ADR-359 §3), the token typed being the one such variable it is given.
     */
    public Map<String, String> environmentFrom(Map<String, String> inherited) {
        Map<String, String> whole = new LinkedHashMap<>(inherited);
        NAMING_THE_WORKING_DIRECTORY.forEach(whole::remove);
        if (commandName.equals("publish")) {
            whole.keySet().removeIf(name -> name.toUpperCase(Locale.ROOT).startsWith(CONFLUENCE_PREFIX));
        }
        whole.putAll(environment());
        return whole;
    }

    public ProcessBuilder processBuilder() {
        ProcessBuilder builder = new ProcessBuilder(command);
        Map<String, String> whole = environmentFrom(new LinkedHashMap<>(builder.environment()));
        builder.environment().clear();
        builder.environment().putAll(whole);
        builder.directory(directory.toFile());
        return builder;
    }
}
