package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.deliverable.Drawing;
import io.algernon.vespera.engine.deliverable.Plugin;
import io.algernon.vespera.engine.ledger.Ledger;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.WalkId;
import io.algernon.vespera.publish.confluence.Publisher;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import picocli.CommandLine;

/**
 * Each refusal of a publish names its real reason (ADR-479 §5): where the last {@code vespera run} reached a generation
 * run whose step is not recorded finished, though its renderings are drawn, each destination is refused as a
 * deliverable not finished, and not as one the run did not reach; where it reached a finished one holding no rendering of
 * a destination, as that deliverable holding none; and where no copy of a {@code run}'s report is kept and only an
 * unfinished deliverable holds a rendering, as no finished deliverable holding one.
 *
 * <p>One publish is one {@code VesperaCommand.Publish} over a ledger the test writes, its destinations scripted to
 * deliver nothing and write down what they were asked, standard error captured. No site and no folder is touched.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Epic("Operation")
@Feature("The publish")
@Issue("1011")
@Link(name = "ADR-479", url = Adr.A_CLUSTER_TURNED_DOWN_ONCE_IS_ASKED_ONCE_MORE_IN_THE_SAME_INVOCATION, type = "adr")
class PublishSaysTheDeliverableIsNotFinishedTest {

    private static final String CONFLUENCE = "confluence";

    private static final String WEBSITE = "website";

    /** What every line refusing a deliverable not finished says after the destination it names. */
    private static final String NOT_FINISHED = ": the deliverable the last vespera run reached is not finished. Run"
            + " vespera run, whose last line says what is left unwritten and why, and publish again once its deliverable"
            + " is finished.";

    /** What every line refusing for want of a rendering ends with. */
    private static final String RUN_TO_THE_DELIVERABLE = " Run vespera run to the deliverable, and publish again.";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TempDir
    Path workingDirectory;

    /** How one publish ended: its exit, what its destinations were asked and the lines it wrote on standard error. */
    private record Ended(int exit, List<String> asked, List<String> lines) {}

    @Test
    @Story("A publish says why it sends nothing")
    @DisplayName("Where the last run's deliverable is not finished, a bare publish and each destination named are refused as not finished")
    void eachDestinationIsRefusedWhereTheLastRunsDeliverableIsNotFinished() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        WalkId walk = ledger.walks().startWalk(workingDirectory.resolve("corpus"));
        RunId unfinished = ledger.runs().startRun(StageModules.GENERATION.stage(), "test", "a group turned down once",
                walk, List.of());
        renderingsDrawnIn(unfinished, CONFLUENCE, WEBSITE);
        copy("20261209T084626Z", unfinished);

        Ended bare = publish(ledger, List.of(destination(CONFLUENCE, new ArrayList<>())));
        Ended named = publish(ledger, null, "--to", WEBSITE + "," + CONFLUENCE);

        claim("the bare publish is refused with exit 1, nothing asked, in one line saying the deliverable the last run"
                        + " reached is not finished and what to do, and not that the run did not reach it",
                () -> assertThat(List.of(bare.exit(), bare.asked().size(), bare.lines()))
                        .containsExactly(CommandLine.ExitCode.SOFTWARE, 0,
                                List.of("vespera publish sent nothing" + NOT_FINISHED)));
        claim("and a publish naming two destinations refuses each in its own line, website's then confluence's, nothing"
                        + " asked, exit 1, though both renderings are drawn",
                () -> assertThat(List.of(named.exit(), named.asked().size(), named.lines()))
                        .containsExactly(CommandLine.ExitCode.SOFTWARE, 0, List.of(
                                "vespera publish sent nothing to " + WEBSITE + NOT_FINISHED,
                                "vespera publish sent nothing to " + CONFLUENCE + NOT_FINISHED)));
    }

    @Test
    @Story("A publish says why it sends nothing")
    @DisplayName("Where the last run's finished deliverable holds no Confluence pages, the refusal names that deliverable, though an earlier one holds some")
    void aFinishedDeliverableHoldingNoRenderingOfADestinationIsRefusedNamingThatDeliverable() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        WalkId walk = ledger.walks().startWalk(workingDirectory.resolve("corpus"));
        RunId earlier = finished(ledger, walk, "an earlier floor");
        renderingsDrawnIn(earlier, CONFLUENCE);
        RunId last = finished(ledger, walk, "the last floor");
        renderingsDrawnIn(last, WEBSITE);
        copy("20261208T080000Z", earlier);
        copy("20261209T080000Z", last);

        Ended bare = publish(ledger, List.of(destination(CONFLUENCE, new ArrayList<>())));

        claim("the bare publish is refused with exit 1, nothing asked, in one line saying the deliverable the last run"
                        + " reached holds no Confluence rendering, not that none is drawn in the working folder",
                () -> assertThat(List.of(bare.exit(), bare.asked().size(), bare.lines()))
                        .containsExactly(CommandLine.ExitCode.SOFTWARE, 0, List.of("vespera publish sent nothing: the"
                                + " deliverable the last vespera run reached holds no Confluence rendering."
                                + RUN_TO_THE_DELIVERABLE)));
    }

    @Test
    @Story("A publish says why it sends nothing")
    @DisplayName("With no run's report kept and only an unfinished deliverable drawn, no finished deliverable is said to hold the rendering")
    void withNoRunsReportKeptOnlyAFinishedDeliverableIsSaidToHoldARendering() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        WalkId walk = ledger.walks().startWalk(workingDirectory.resolve("corpus"));
        RunId unfinished = ledger.runs().startRun(StageModules.GENERATION.stage(), "test", "a group turned down once",
                walk, List.of());
        renderingsDrawnIn(unfinished, CONFLUENCE, WEBSITE);

        Ended bare = publish(ledger, List.of(destination(CONFLUENCE, new ArrayList<>())));
        Ended named = publish(ledger, null, "--to", WEBSITE);

        claim("the bare publish is refused with exit 1, nothing asked, in one line saying no finished deliverable of"
                        + " the working folder holds a Confluence rendering, though an unfinished one does",
                () -> assertThat(List.of(bare.exit(), bare.asked().size(), bare.lines()))
                        .containsExactly(CommandLine.ExitCode.SOFTWARE, 0, List.of("vespera publish sent nothing: no"
                                + " finished deliverable of this working directory holds a Confluence rendering."
                                + RUN_TO_THE_DELIVERABLE)));
        claim("and a publish to the website names it in the same words",
                () -> assertThat(List.of(named.exit(), named.asked().size(), named.lines()))
                        .containsExactly(CommandLine.ExitCode.SOFTWARE, 0, List.of("vespera publish sent nothing to "
                                + WEBSITE + ": no finished deliverable of this working directory holds a " + WEBSITE
                                + " rendering." + RUN_TO_THE_DELIVERABLE)));
    }

    /**
     * One publish over {@code ledger}, standard error captured: bare, through {@code bare}'s one destination where it
     * is given, else through the two scripted destinations with {@code arguments}.
     */
    private Ended publish(Ledger ledger, List<Plugin> bare, String... arguments) {
        List<String> asked = new ArrayList<>();
        List<Plugin> plugins = bare != null ? bare : List.of(destination(CONFLUENCE, asked), destination(WEBSITE, asked));
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream before = System.err;
        int exit;
        try (PrintStream captured = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            System.setErr(captured);
            exit = new CommandLine(new VesperaCommand.Publish(ledger, plugins, workingDirectory, "")).execute(arguments);
        } finally {
            System.setErr(before);
        }
        List<String> lines = errors.toString(StandardCharsets.UTF_8).strip().lines().map(String::strip)
                .filter(line -> !line.isEmpty()).toList();
        return new Ended(exit, List.copyOf(asked), lines);
    }

    /** A destination named {@code name} that delivers, writing down as {@code <name> <generation run>} what it was asked. */
    private static Plugin destination(String name, List<String> asked) {
        return new Plugin() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public String listName() {
                return listOf(name);
            }

            @Override
            public Drawing drawing(DrawingContext context) {
                throw new UnsupportedOperationException("a publish draws nothing");
            }

            @Override
            public Delivery deliver(Path rendering, String generationRun, Path workingDirectory, Consumer<String> out) {
                asked.add(name + " " + generationRun);
                return new Delivery(true, name + " delivered");
            }
        };
    }

    private static String listOf(String name) {
        return CONFLUENCE.equals(name) ? Publisher.PAGE_LIST_FILE_NAME : "files.json";
    }

    /** A generation run whose generation step is recorded finished. */
    private static RunId finished(Ledger ledger, WalkId walk, String config) {
        RunId run = ledger.runs().startRun(StageModules.GENERATION.stage(), "test", config, walk, List.of());
        ledger.runs().finishStep(run, StepNames.GENERATION);
        return run;
    }

    /** For each of {@code plugins}, its folder in {@code run}'s tree with its list and a {@code drawing.txt} saying drawn. */
    private void renderingsDrawnIn(RunId run, String... plugins) throws IOException {
        Path tree = workingDirectory.resolve("deliverable").resolve(run.value());
        for (String plugin : plugins) {
            Path folder = Files.createDirectories(tree.resolve(plugin));
            Files.writeString(folder.resolve(listOf(plugin)), "{}");
            Files.writeString(folder.resolve(Plugin.DRAWING_STATE_FILE_NAME), Plugin.DRAWN + "\n");
        }
    }

    /** The copy {@code logs/report-<id>.json} of an ended {@code vespera run} that arrived at {@code generation}. */
    private void copy(String id, RunId generation) throws IOException {
        String report = "{\"format\":" + InvocationReport.FORMAT + ",\"invocation\":{\"id\":\"" + id
                + "\",\"pid\":4242,\"command\":\"run\",\"outcome\":\"completed\"},\"arrivedAt\":[{\"stage\":\""
                + StageModules.ARRANGEMENT.stage() + "\",\"run\":\"arrangement-of-" + id + "\"},{\"stage\":\""
                + StageModules.GENERATION.stage() + "\",\"run\":\"" + generation.value() + "\"}]}";
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Files.writeString(logs.resolve("report-" + id + ".json"), report, StandardCharsets.UTF_8);
    }
}
