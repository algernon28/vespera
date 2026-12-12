package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The command line the control panel starts the jar with (ADR-278 §1, landed by ADR-285 §5): {@code run}, {@code
 * label} or {@code publish} (ADR-308 §6) only, after the two encoding flags, every path absolute, {@code CI=1}, and the working directory as the
 * child's current directory.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("562")
@Link(name = "ADR-285", url = Adr.THE_CONTROL_PANEL_IS_A_SECOND_JAR_LINKING_NO_CLASS_OF_THE_JAR, type = "adr")
@Link(name = "ADR-278", url = Adr.THE_CONTROL_PANEL_STARTS_THE_JAR_AS_ITS_CHILD_AND_STOPS_ONLY_ITS_OWN, type = "adr")
@Link(name = "ADR-308", url = Adr.VESPERA_PUBLISHES_THE_CONFLUENCE_RENDERING_TO_THE_OPERATORS_SITE, type = "adr")
class ChildCommandTest {

    /** The JVM, as #567 will find it: absolute, and passed as given. */
    private static final Path JAVA = Path.of(ProcessHandle.current().info().command()
            .orElseGet(() -> Path.of(System.getProperty("java.home"), "bin", "java").toString()));

    /** Relative on purpose, so that each must be made absolute. */
    private static final Path JAR = Path.of("vespera.jar");

    private static final Path CORPUS_ROOT = Path.of("corpus");

    private static final Path WORKING_DIRECTORY = Path.of("work");

    /** The launch values naming the corpus root and the working directory, and nothing else. */
    private static final LaunchValues THE_TWO = new LaunchValues(CORPUS_ROOT.toString(),
            WORKING_DIRECTORY.toString(), "", "", "", "", "", "");

    /** Every launch value named, a last seed folder among them. */
    private static final String LAST_SEED_FOLDER = "seeds-last-confirmed";

    private static final LaunchValues EVERY_VALUE = new LaunchValues(CORPUS_ROOT.toString(),
            WORKING_DIRECTORY.toString(), "out", "image:v1", "http://docling", "http://ollama", "a-writing-model:14b",
            LAST_SEED_FOLDER);

    /** The working directory as the system property every child is given beside {@code --db-dir} (ADR-436 §6). */
    private static final String WORKING_DIR_PROPERTY = "-Dvespera.working-dir=" + absolute(WORKING_DIRECTORY);

    private static final List<String> BEFORE_THE_COMMAND = List.of(
            JAVA.toString(), "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", WORKING_DIR_PROPERTY, "-jar",
            absolute(JAR));

    private static final String DB_DIR = "--db-dir=" + absolute(WORKING_DIRECTORY);

    /** The variable a publish's child reads the token from (ADR-308 §3), spelt as the jar spells it. */
    private static final String TOKEN_VARIABLE = "VESPERA_CONFLUENCE_TOKEN";

    /** The variable by which the control panel tells a publish's child it started it, and its one value (ADR-359 §3). */
    private static final String STARTED_BY_VARIABLE = "VESPERA_STARTED_BY";

    private static final String THE_CONTROL_PANEL = "control-panel";

    /** A token as the operator types it, synthetic. */
    private static final String TOKEN = "TOKEN-typed-5e4d3c2b-not-a-real-one";

    @Test
    @Story("The control panel starts the jar as shipped")
    @DisplayName("Run is the jar's run command, after both encoding flags, with the corpus root and the working directory absolute")
    void runIsTheJarsRunCommandWithBothEncodingFlagsAndAbsolutePaths() {
        claim("the command line is the JVM, the two encoding flags, -jar and the jar, then run, the corpus root and"
                        + " --db-dir naming the working directory, every path absolute, in that order",
                () -> assertThat(ChildCommand.run(JAVA, JAR, THE_TWO).command())
                        .containsExactlyElementsOf(with("run", absolute(CORPUS_ROOT), DB_DIR)));
    }

    /**
     * Every child is given {@code --db-dir}, which the jar reads only as {@code application.yaml}'s fallback for
     * {@code vespera.working-dir}: a spelling of that key in the environment it inherits comes before it, and the jar then
     * refuses the start, the folder opened not being the one given (ADR-340 §6, which ADR-345 §1 keeps in the window). So
     * the child inherits the control panel's environment less the four spellings of {@code vespera.working-dir} and the
     * four of {@code db-dir}.
     */
    @Test
    @Story("The control panel passes its launch values to the jar")
    @DisplayName("The child inherits no variable naming the working directory or db-dir, so the folder it is given is the one it opens")
    @Link(name = "ADR-340", url = Adr.THE_CONTROL_PANEL_IS_A_HOME_PAGE_WITH_ITS_VALUES_IN_A_DRAWER_AND_A_FOLDER_NOT_WALKED, type = "adr")
    @Link(name = "ADR-345", url = Adr.THE_COCKPIT_REPLACES_THE_BROWSER_CONTROL_PANEL_AND_ITS_TREE_WRITES_THE_FOLDERS_NOT_WALKED, type = "adr")
    @Link(name = "ADR-292", url = Adr.THE_CONTROL_PANEL_REMEMBERS_ITS_LAUNCH_VALUES, type = "adr")
    void theChildInheritsNoVariableNamingTheWorkingDirectory() {
        List<String> theEight = List.of("VESPERA_WORKINGDIR", "VESPERA_WORKING_DIR", "vespera_workingdir",
                "vespera_working_dir", "DBDIR", "DB_DIR", "dbdir", "db_dir");
        Map<String, String> theControlPanels = new HashMap<>();
        for (String name : theEight) {
            theControlPanels.put(name, "D:\\another\\work\\folder");
        }
        theControlPanels.put("PATH", "the-path");
        theControlPanels.put("CI", "0");
        Map<String, String> expected = new HashMap<>(EVERY_VALUE.toChildEnvironment());
        expected.put("CI", "1");
        expected.put("PATH", "the-path");
        Map<String, String> expectedOfAPublish = new HashMap<>(expected);
        expectedOfAPublish.put(STARTED_BY_VARIABLE, THE_CONTROL_PANEL);
        for (ChildCommand command : List.of(ChildCommand.run(JAVA, JAR, EVERY_VALUE),
                ChildCommand.label(JAVA, JAR, false, EVERY_VALUE),
                ChildCommand.publish(JAVA, JAR, EVERY_VALUE, List.of(ChildCommand.DESTINATIONS.getFirst())))) {
            String which = command.command().get(BEFORE_THE_COMMAND.size());
            boolean publish = which.equals("publish");
            claim(which + "'s environment, over a control panel's carrying all eight, is that environment less the eight,"
                            + " with CI=1 and the launch values' five added"
                            + (publish ? ", and the variable telling the child the control panel started it" : ""),
                    () -> assertThat(command.environmentFrom(theControlPanels))
                            .isEqualTo(publish ? expectedOfAPublish : expected));
            claim("what it adds names none of the eight",
                    () -> assertThat(command.environment()).doesNotContainKeys(theEight.toArray(String[]::new)));
            claim("and its process builder's environment is the one over the control panel's own, none of the eight in it",
                    () -> assertThat(command.processBuilder().environment())
                            .isEqualTo(command.environmentFrom(System.getenv()))
                            .doesNotContainKeys(theEight.toArray(String[]::new)));
        }
    }

    /**
     * The token typed as Publish starts a publish to Confluence goes to that child's environment and nowhere else of
     * the command (ADR-359 §3): not an argument of its command line, which another process of the machine can read, and
     * not the line the window shows.
     */
    @Test
    @Story("The control panel passes the API token to its child alone")
    @DisplayName("The token typed goes into a Confluence publish's environment, over one inherited, and into no argument of its command line and not the line shown; a run, a label and a publish to the website alone are unchanged by it")
    @Link(name = "ADR-359", url = Adr.THE_PUBLISH_READS_ITS_CONFLUENCE_VALUES_FROM_THE_PROFILE_AND_THE_CONTROL_PANEL_PASSES_THE_TOKEN, type = "adr")
    void aPublishToConfluenceCarriesTheTokenTypedInItsEnvironmentAlone() {
        ChildCommand publish = ChildCommand.publish(JAVA, JAR, EVERY_VALUE, List.of("confluence", "website"));
        ChildCommand given = publish.withConfluenceToken(TOKEN);
        Map<String, String> inheritingAnother = new HashMap<>(Map.of(TOKEN_VARIABLE, "a-token-the-shell-exported"));

        claim("what the control panel adds to the publish's environment is what it added before, and the token",
                () -> {
                    Map<String, String> expected = new HashMap<>(publish.environment());
                    expected.put(TOKEN_VARIABLE, TOKEN);
                    assertThat(given.environment()).isEqualTo(expected);
                });
        claim("put over a token the window inherited, and carried by the process builder",
                () -> {
                    assertThat(given.environmentFrom(inheritingAnother)).containsEntry(TOKEN_VARIABLE, TOKEN);
                    assertThat(given.processBuilder().environment()).containsEntry(TOKEN_VARIABLE, TOKEN);
                });
        claim("and no argument of its command line, and not the line the window shows, holds it, the command line being"
                        + " the publish's as before",
                () -> {
                    assertThat(given.command()).isEqualTo(publish.command()).noneMatch(argument -> argument.contains(TOKEN));
                    assertThat(given.shown()).doesNotContain(TOKEN);
                    assertThat(String.valueOf(given)).doesNotContain(TOKEN);
                });
        claim("a publish given no token has none in what the control panel adds",
                () -> assertThat(publish.environment()).doesNotContainKey(TOKEN_VARIABLE));
        claim("and a run, a label and a publish to the website alone are given no token by it",
                () -> assertThat(List.of(ChildCommand.run(JAVA, JAR, EVERY_VALUE),
                                ChildCommand.label(JAVA, JAR, false, EVERY_VALUE),
                                ChildCommand.publish(JAVA, JAR, EVERY_VALUE, List.of("website"))))
                        .allSatisfy(command -> assertThat(command.withConfluenceToken(TOKEN).environment())
                                .isEqualTo(command.environment())
                                .doesNotContainKey(TOKEN_VARIABLE)));
    }

    /**
     * In the window, the Profile window is the one source of a publish's four plain values, and the token typed the one
     * token (ADR-359 §3): a publish's child inherits no variable whose name, in any case, begins with {@code
     * VESPERA_CONFLUENCE_}, as it inherits none of the eight naming the working directory (ADR-340 §6).
     */
    @Test
    @Story("The control panel passes the API token to its child alone")
    @DisplayName("A publish's child inherits none of the window's Confluence variables, in either case, and holds the token typed alone, every other variable inherited")
    @Link(name = "ADR-359", url = Adr.THE_PUBLISH_READS_ITS_CONFLUENCE_VALUES_FROM_THE_PROFILE_AND_THE_CONTROL_PANEL_PASSES_THE_TOKEN, type = "adr")
    @Link(name = "ADR-340", url = Adr.THE_CONTROL_PANEL_IS_A_HOME_PAGE_WITH_ITS_VALUES_IN_A_DRAWER_AND_A_FOLDER_NOT_WALKED, type = "adr")
    void aPublishsChildInheritsNoConfluenceVariableButTheTokenTyped() {
        Map<String, String> theWindows = new HashMap<>();
        theWindows.put("VESPERA_CONFLUENCE_SPACE_KEY", "OLDSPACE");
        theWindows.put(TOKEN_VARIABLE, "stale");
        theWindows.put("VESPERA_CONFLUENCE_BASE_URL", "https://old-site.example");
        theWindows.put("VESPERA_CONFLUENCE_EMAIL", "old@example.org");
        theWindows.put("vespera_confluence_folder_id", "9009");
        theWindows.put("PATH", "the-path");
        ChildCommand publish = ChildCommand.publish(JAVA, JAR, EVERY_VALUE, List.of("confluence"));
        ChildCommand typed = publish.withConfluenceToken(TOKEN);

        claim("given no token, the publish's environment over the window's holds no variable beginning with"
                        + " VESPERA_CONFLUENCE_, in any case",
                () -> assertThat(publish.environmentFrom(theWindows).keySet())
                        .noneMatch(name -> name.toUpperCase(java.util.Locale.ROOT).startsWith("VESPERA_CONFLUENCE_")));
        claim("given the token typed, it holds that token alone of them: not OLDSPACE, not the stale token, not the"
                        + " window's site, email or folder",
                () -> assertThat(typed.environmentFrom(theWindows).entrySet().stream()
                                .filter(entry -> entry.getKey().toUpperCase(java.util.Locale.ROOT)
                                        .startsWith("VESPERA_CONFLUENCE_"))
                                .toList())
                        .containsExactly(Map.entry(TOKEN_VARIABLE, TOKEN)));
        claim("every other variable the window holds is inherited as before",
                () -> assertThat(typed.environmentFrom(theWindows)).containsEntry("PATH", "the-path")
                        .containsAllEntriesOf(publish.environment()));
        claim("and its process builder's environment is the one over the control panel's own",
                () -> assertThat(typed.processBuilder().environment())
                        .isEqualTo(typed.environmentFrom(System.getenv())));
    }

    /**
     * A path written on the working directory's line of a file beside the jar stands over {@code --db-dir}, which Spring
     * reads only through that line; a system property stands over the file. So every child is given the folder it is
     * passed as the system property {@code vespera.working-dir} too, and the folder chosen is the one it opens
     * (ADR-436 §6).
     */
    @Test
    @Story("The control panel passes its launch values to the jar")
    @DisplayName("Every child is given the working directory it is passed as a system property too, before -jar")
    @Issue("905")
    @Link(name = "ADR-436", url = Adr.NOTHING_USES_A_WORKING_DIRECTORY_NOTHING_NAMES, type = "adr")
    void everyChildIsGivenTheFolderItPassesAsTheSystemPropertyToo() {
        for (ChildCommand command : List.of(ChildCommand.run(JAVA, JAR, EVERY_VALUE),
                ChildCommand.label(JAVA, JAR, false, EVERY_VALUE),
                ChildCommand.publish(JAVA, JAR, EVERY_VALUE, List.of(ChildCommand.DESTINATIONS.getFirst())))) {
            List<String> line = command.command();
            String which = line.get(BEFORE_THE_COMMAND.size());
            claim(which + "'s command line carries -Dvespera.working-dir naming the working directory once, after the"
                            + " two encoding flags and right before -jar, and --db-dir naming the same folder",
                    () -> {
                        assertThat(line.stream().filter(each -> each.startsWith("-Dvespera.working-dir="))
                                .toList()).containsExactly(WORKING_DIR_PROPERTY);
                        assertThat(line.subList(0, line.indexOf("-jar") + 1)).containsExactly(JAVA.toString(),
                                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", WORKING_DIR_PROPERTY, "-jar");
                        assertThat(line).contains(DB_DIR);
                    });
        }
    }

    @Test
    @Story("The control panel starts the jar as shipped")
    @DisplayName("Only the run, label, publish and publish-a-deliverable-folder command lines can be built")
    void onlyRunLabelAndPublishCanBeBuilt() {
        List<String> factories = Arrays.stream(ChildCommand.class.getMethods())
                .filter(method -> Modifier.isStatic(method.getModifiers()))
                .filter(method -> method.getReturnType() == ChildCommand.class)
                .map(Method::getName)
                .sorted()
                .toList();

        claim("no command line is built by a public constructor",
                () -> assertThat(ChildCommand.class.getConstructors()).isEmpty());
        claim("and the only ways to build one are label, publish, publishDeliverable (ADR-486 §6) and run",
                () -> assertThat(factories).containsExactly("label", "publish", "publishDeliverable", "run"));
    }

    private static List<String> with(String... after) {
        List<String> command = new ArrayList<>(BEFORE_THE_COMMAND);
        command.addAll(List.of(after));
        return command;
    }

    private static String absolute(Path path) {
        return path.toAbsolutePath().toString();
    }
}
