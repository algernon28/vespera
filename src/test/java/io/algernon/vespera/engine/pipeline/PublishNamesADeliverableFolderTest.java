package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.deliverable.DeliverableRoot;
import io.algernon.vespera.engine.deliverable.Plugin;
import io.algernon.vespera.engine.ledger.Ledger;
import io.algernon.vespera.engine.ledger.RunId;
import io.algernon.vespera.engine.ledger.WalkId;
import io.algernon.vespera.publish.confluence.ConfluencePlugin;
import io.algernon.vespera.publish.confluence.Publisher;
import io.algernon.vespera.publish.confluence.SiteThatTakesNoRequest;
import io.algernon.vespera.publish.website.WebsitePlugin;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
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
 * {@code vespera publish --deliverable <folder or generation run>} delivers the rendering in the folder named as it
 * stands, though no copy of a {@code vespera run}'s report in {@code logs} names its generation run (ADR-484 §1, §2):
 * the generation run handed to each destination is the one the folder's marker names; a value of a run id's form is
 * looked for in {@code <working directory>/deliverable} and then at the deliverable root named, and any other is a
 * path. Whether it is delivered is decided by the rendering's own files and not by the ledger: a deliverable whose
 * generation step is not recorded finished is sent, with one line saying so (§5); a drawing that did not finish, a page
 * list of an earlier format and a body not at its digest are refused, nothing sent (§2). It is refused beside {@code
 * --invocation}, and where the folder is not there, holds no marker naming its run, or holds no rendering of a
 * destination, each in a line of its own (§3, §4).
 *
 * <p>A destination is a publisher that sends nothing and writes down the run it was asked for, or, where nothing must
 * be sent, the real publisher over a site that writes down every request and takes none; the website is the real
 * plugin, refreshing the working directory's {@code website/}. Nothing reaches a site.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Epic("Operation")
@Feature("The publish")
@Issue("1015")
@Link(name = "ADR-484", url = Adr.A_PUBLISH_MAY_NAME_A_DELIVERABLE_FOLDER, type = "adr")
class PublishNamesADeliverableFolderTest {

    /** The copy of the last {@code vespera run}'s report, the one a publish naming no folder reads. */
    private static final String LAST = "20261209T084626Z";

    /** A generation run no row of the ledger names, as of a folder drawn by another working directory's run. */
    private static final String A_RUN_THE_LEDGER_DOES_NOT_NAME = "ab".repeat(32);

    /** The website's destination, by its plugin's name. */
    private static final String WEBSITE = "website";

    /** What every refusal of a folder named ends with (ADR-484 §3, §4). */
    private static final String NAME_ANOTHER = " Name another, or publish without --deliverable.";

    /** ADR-333 §11's refusal of a rendering whose drawing did not finish, which stands for a folder named. */
    private static final String THE_DRAWING_DID_NOT_FINISH = "vespera publish sent nothing to confluence: the last"
            + " drawing of its rendering did not finish. Run vespera run to draw it again, and publish again.";

    /** The page list's format this publish reads, and the one before it (ADR-378 §4). */
    private static final int THE_FORMAT = 3;

    private static final int THE_EARLIER_FORMAT = 2;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TempDir
    Path workingDirectory;

    @TempDir
    Path elsewhere;

    /** A publisher that sends nothing, writing down which generation run it was asked to publish. */
    private static final class Recording extends Publisher {
        final List<String> asked = new ArrayList<>();

        Recording() {
            super("", "", "", "");
        }

        @Override
        public Outcome publish(Path confluence, String generationRun, Path workingDirectory, Consumer<String> out) {
            asked.add(generationRun);
            return new Outcome(true, "published");
        }
    }

    /** How one publish ended: its exit, and the lines it wrote on standard output and on standard error. */
    private record Ended(int exit, List<String> out, List<String> err) {

        /** Standard output but the line naming the report, which every publish writes first. */
        List<String> outButTheReportLine() {
            return out.stream().filter(line -> !line.startsWith("Report: ")).toList();
        }
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A drawn deliverable folder no run's report names is published by its path, in the working folder's deliverable folder or anywhere else, with the run its marker names")
    void aDrawnFolderNoReportCopyNamesIsDeliveredByItsPath() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        WalkId walk = ledger.walks().startWalk(workingDirectory.resolve("corpus"));
        RunId last = finished(ledger, walk, "the last floor");
        drawnConfluence(unnamedTreeOf(last.value()), last.value());
        copyOfTheLastRun(last);
        RunId unnamed = finished(ledger, walk, "an earlier floor no kept report names");
        Path inTheDeliverableFolder = drawnConfluence(unnamedTreeOf(unnamed.value()), unnamed.value());
        Path anywhere = drawnConfluence(elsewhere.resolve("kept by hand"), A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Recording publisher = new Recording();

        Ended first = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", inTheDeliverableFolder.toString());
        Ended second = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", anywhere.toString());

        claim("each publish ended delivered, writing nothing on standard error, and the publisher was asked for the run"
                        + " each folder's marker names, the folder in the working folder's deliverable folder first and"
                        + " the one elsewhere second, never for the run the last run reached",
                () -> assertThat(List.of(first.exit(), first.err(), second.exit(), second.err(), publisher.asked))
                        .containsExactly(CommandLine.ExitCode.OK, List.of(), CommandLine.ExitCode.OK, List.of(),
                                List.of(unnamed.value(), A_RUN_THE_LEDGER_DOES_NOT_NAME)));
        claim("and a deliverable whose writing is finished is published with no line saying it is not, its one line on"
                        + " standard output the publisher's own",
                () -> assertThat(List.of(first.outButTheReportLine(), second.outButTheReportLine()))
                        .containsExactly(List.of("published"), List.of("published")));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A drawn deliverable folder no run's report names, named by its run, refreshes the website from its website rendering")
    void aDrawnFolderNoReportCopyNamesIsDeliveredToTheWebsite() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        byte[] page = "<!doctype html><title>kept</title><p>A page of the folder named.</p>\n"
                .getBytes(StandardCharsets.UTF_8);
        Path tree = marked(unnamedTreeOf(A_RUN_THE_LEDGER_DOES_NOT_NAME), A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Path website = Files.createDirectories(tree.resolve(WEBSITE));
        Files.write(website.resolve("index.html"), page);
        Files.writeString(website.resolve("files.json"), "{\"files\":[{\"path\":\"index.html\",\"source\":\"index.html\","
                + "\"size\":" + page.length + ",\"sha256\":\"" + sha256(page) + "\",\"kind\":\"page\"}]}",
                StandardCharsets.UTF_8);
        Files.writeString(website.resolve(Plugin.DRAWING_STATE_FILE_NAME), Plugin.DRAWN + "\n");
        List<Plugin> plugins = List.of(new ConfluencePlugin(new Recording()), new WebsitePlugin());

        Ended ended = publish(new VesperaCommand.Publish(ledger, plugins, workingDirectory, ""),
                "--deliverable", A_RUN_THE_LEDGER_DOES_NOT_NAME, "--to", WEBSITE);
        Path published = workingDirectory.resolve(DeliverableRoot.WEBSITE_FOLDER_NAME).resolve("index.html");

        claim("the publish ended delivered with nothing on standard error, and the working folder's website holds the"
                        + " folder's page, byte for byte",
                () -> assertThat(List.of(ended.exit(), ended.err(), Files.isRegularFile(published)
                        ? HexFormat.of().formatHex(Files.readAllBytes(published)) : "no page"))
                        .containsExactly(CommandLine.ExitCode.OK, List.of(), HexFormat.of().formatHex(page)));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A run named by its id is looked for in the working folder's deliverable folder, and then at the deliverable root named")
    void aRunIdIsLookedForInTheDeliverableFolderAndThenAtTheRootNamed() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        WalkId walk = ledger.walks().startWalk(workingDirectory.resolve("corpus"));
        RunId inTheDeliverableFolder = finished(ledger, walk, "a floor drawn in the deliverable folder");
        RunId atTheRootNamed = finished(ledger, walk, "a floor drawn at the root named");
        Path root = elsewhere.resolve("output named now");
        drawnConfluence(unnamedTreeOf(inTheDeliverableFolder.value()), inTheDeliverableFolder.value());
        drawnConfluence(root, atTheRootNamed.value());
        Recording publisher = new Recording();

        Ended first = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, root.toString()),
                "--deliverable", inTheDeliverableFolder.value());
        Ended second = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, root.toString()),
                "--deliverable", atTheRootNamed.value());

        claim("both publishes ended delivered, the publisher asked first for the run drawn in the deliverable folder,"
                        + " though another root is named, and then for the run drawn at the root named",
                () -> assertThat(List.of(first.exit(), second.exit(), publisher.asked))
                        .containsExactly(CommandLine.ExitCode.OK, CommandLine.ExitCode.OK,
                                List.of(inTheDeliverableFolder.value(), atTheRootNamed.value())));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A deliverable whose writing is not finished is published when its folder is named, one line before the destination saying so")
    void aDeliverableWhoseWritingIsNotFinishedIsSentWithALineSayingSo() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        WalkId walk = ledger.walks().startWalk(workingDirectory.resolve("corpus"));
        RunId unfinished = ledger.runs().startRun(StageModules.GENERATION.stage(), "test", "a group left unwritten",
                walk, List.of());
        Path tree = drawnConfluence(unnamedTreeOf(unfinished.value()), unfinished.value());
        Recording publisher = new Recording();

        Ended ended = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", unfinished.value());

        claim("the publish ended delivered, nothing on standard error, the publisher asked for the unfinished run",
                () -> assertThat(List.of(ended.exit(), ended.err(), publisher.asked))
                        .containsExactly(CommandLine.ExitCode.OK, List.of(), List.of(unfinished.value())));
        claim("and standard output says once, before the destination's own line, that the deliverable at the folder is"
                        + " not finished and is sent as it was drawn",
                () -> assertThat(ended.outButTheReportLine()).containsExactly(
                        "The deliverable at " + tree.toAbsolutePath().normalize() + " is not finished: it is sent as it"
                                + " was drawn, each group left unwritten saying so on its page.",
                        "published"));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A folder named whose Confluence drawing did not finish is refused in the line naming the destination, and the publisher is not asked")
    void aDrawingThatDidNotFinishIsRefusedAndNothingIsSent() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        Path tree = drawnConfluence(elsewhere.resolve("half drawn"), A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Files.writeString(tree.resolve(Publisher.RENDERING_FOLDER).resolve(Plugin.DRAWING_STATE_FILE_NAME), "drawing\n");
        Recording publisher = new Recording();

        Ended ended = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", tree.toString());

        claim("the publish ended 1, the publisher not asked, in the one line refusing a drawing that did not finish",
                () -> assertThat(List.of(ended.exit(), publisher.asked, ended.err()))
                        .containsExactly(CommandLine.ExitCode.SOFTWARE, List.of(),
                                List.of(THE_DRAWING_DID_NOT_FINISH)));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A folder named whose page list is of an earlier format is refused naming that format, and no request reaches the site")
    void aPageListOfAnEarlierFormatIsRefusedNamingItAndNothingIsSent() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        Path tree = marked(elsewhere.resolve("of an earlier format"), A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Path confluence = pageListAndBody(tree, THE_EARLIER_FORMAT, null);
        List<String> requests = Collections.synchronizedList(new ArrayList<>());

        Ended ended = publish(new VesperaCommand.Publish(ledger,
                SiteThatTakesNoRequest.publisherWritingEachRequestInto(requests), workingDirectory, ""),
                "--deliverable", tree.toString());

        claim("the publish ended 1 in one line saying the page list is of format " + THE_EARLIER_FORMAT + " and this"
                        + " publish reads format " + THE_FORMAT + ", and the site was sent no request",
                () -> assertThat(List.of(ended.exit(), ended.err(), requests)).containsExactly(
                        CommandLine.ExitCode.SOFTWARE,
                        List.of("vespera publish sent nothing: the page list "
                                + confluence.resolve(Publisher.PAGE_LIST_FILE_NAME) + " cannot be published, as it is of"
                                + " format " + THE_EARLIER_FORMAT + ", and this publish reads format " + THE_FORMAT
                                + ". Run vespera run to draw the deliverable again, and publish again."),
                        List.of()));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A folder named whose page body is not the one its page list names is refused, and no request reaches the site")
    void aBodyNotAtItsDigestIsRefusedAndNothingIsSent() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        Path tree = marked(elsewhere.resolve("a body changed"), A_RUN_THE_LEDGER_DOES_NOT_NAME);
        pageListAndBody(tree, THE_FORMAT, "0".repeat(64));
        List<String> requests = Collections.synchronizedList(new ArrayList<>());

        Ended ended = publish(new VesperaCommand.Publish(ledger,
                SiteThatTakesNoRequest.publisherWritingEachRequestInto(requests), workingDirectory, ""),
                "--deliverable", tree.toString());

        claim("the publish ended 1 in one line saying the root page's body is not the one the page list names, and the"
                        + " site was sent no request",
                () -> assertThat(List.of(ended.exit(), ended.err(), requests)).containsExactly(
                        CommandLine.ExitCode.SOFTWARE,
                        List.of("vespera publish sent nothing: the body of the page en:root is not the one the page"
                                + " list names. Run vespera run to draw the deliverable again, and publish again."),
                        List.of()));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A folder and an earlier run named together are refused as a usage error, before anything is read")
    void aDeliverableAndAnInvocationNamedTogetherAreRefused() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        Path tree = drawnConfluence(elsewhere.resolve("kept by hand"), A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Recording publisher = new Recording();

        Ended ended = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", tree.toString(), "--invocation", LAST);

        claim("the publish ended 2, the publisher not asked, in the one line saying it takes one of the two",
                () -> assertThat(List.of(ended.exit(), publisher.asked, ended.err()))
                        .containsExactly(CommandLine.ExitCode.USAGE, List.of(),
                                List.of("vespera publish takes --deliverable or --invocation, not both.")));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A folder named that is not there, or that holds no marker naming the run that drew it, is refused before any destination")
    void aFolderNotThereOrHoldingNoMarkerIsRefused() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        Path notThere = elsewhere.resolve("not there");
        Path unmarked = Files.createDirectories(elsewhere.resolve("no marker"));
        Path confluence = Files.createDirectories(unmarked.resolve(Publisher.RENDERING_FOLDER));
        Files.writeString(confluence.resolve(Publisher.PAGE_LIST_FILE_NAME), "{}");
        Recording publisher = new Recording();

        Ended gone = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", notThere.toString());
        Ended noMarker = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", unmarked.toString());

        claim("each ended 1, the publisher never asked, the first in the line saying the folder is not there and the"
                        + " second in the line saying it holds no marker naming its run",
                () -> assertThat(List.of(gone.exit(), gone.err(), noMarker.exit(), noMarker.err(), publisher.asked))
                        .containsExactly(
                                CommandLine.ExitCode.SOFTWARE,
                                List.of("vespera publish sent nothing: " + notThere.toAbsolutePath().normalize()
                                        + " is no folder that is there." + NAME_ANOTHER),
                                CommandLine.ExitCode.SOFTWARE,
                                List.of("vespera publish sent nothing: " + unmarked.toAbsolutePath().normalize()
                                        + " holds no " + DeliverableRoot.MARKER_FILE_NAME + " naming the run that drew"
                                        + " it, so it is no deliverable folder." + NAME_ANOTHER),
                                List.of()));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A value named that is no path at all is refused as typed, in the line saying it is no folder that is there, with no stack trace")
    void aValueThatIsNoPathIsRefusedAsTyped() {
        Ledger ledger = new Ledger(jdbcTemplate);
        String noPath = "a\u0000b";
        Recording publisher = new Recording();

        Ended ended = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", noPath);

        claim("the publish ended 1, the publisher never asked, its one line on standard error saying the value, as"
                        + " typed, is no folder that is there, and nothing else written there",
                () -> assertThat(List.of(ended.exit(), ended.err(), publisher.asked)).containsExactly(
                        CommandLine.ExitCode.SOFTWARE,
                        List.of("vespera publish sent nothing: " + noPath + " is no folder that is there."
                                + NAME_ANOTHER),
                        List.of()));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A run named by its id that stands neither in the deliverable folder nor at the deliverable root named is refused, naming where it was looked for")
    void aRunIdStandingNowhereIsRefused() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        Path root = elsewhere.resolve("output named now");
        drawnConfluence(root, "cd".repeat(32));
        Recording publisher = new Recording();

        Ended noRootNamed = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Ended aRootNamed = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, root.toString()),
                "--deliverable", A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Path deliverableFolder = workingDirectory.resolve("deliverable").toAbsolutePath().normalize();

        claim("each ended 1, the publisher never asked; with no root named the line names the deliverable folder, and"
                        + " with one named, whose marker names another run, it names that root too",
                () -> assertThat(List.of(noRootNamed.exit(), noRootNamed.err(), aRootNamed.exit(), aRootNamed.err(),
                        publisher.asked)).containsExactly(
                                CommandLine.ExitCode.SOFTWARE,
                                List.of("vespera publish sent nothing: no deliverable folder "
                                        + A_RUN_THE_LEDGER_DOES_NOT_NAME + " stands in " + deliverableFolder + "."
                                        + NAME_ANOTHER),
                                CommandLine.ExitCode.SOFTWARE,
                                List.of("vespera publish sent nothing: no deliverable folder "
                                        + A_RUN_THE_LEDGER_DOES_NOT_NAME + " stands in " + deliverableFolder
                                        + " or at " + root.toAbsolutePath().normalize() + "." + NAME_ANOTHER),
                                List.of()));
    }

    @Test
    @Story("A publish may name a deliverable folder")
    @DisplayName("A folder named that holds no rendering of a destination is refused for that destination, in a line naming the folder")
    void aFolderHoldingNoRenderingOfADestinationIsRefusedForIt() throws IOException {
        Ledger ledger = new Ledger(jdbcTemplate);
        Path tree = marked(elsewhere.resolve("website alone"), A_RUN_THE_LEDGER_DOES_NOT_NAME);
        Files.createDirectories(tree.resolve(WEBSITE));
        Recording publisher = new Recording();

        Ended ended = publish(new VesperaCommand.Publish(ledger, publisher, workingDirectory, ""),
                "--deliverable", tree.toString());

        claim("the bare publish ended 1, the publisher not asked, in the one line saying the folder holds no Confluence"
                        + " rendering",
                () -> assertThat(List.of(ended.exit(), publisher.asked, ended.err()))
                        .containsExactly(CommandLine.ExitCode.SOFTWARE, List.of(),
                                List.of("vespera publish sent nothing: " + tree.toAbsolutePath().normalize()
                                        + " holds no Confluence rendering." + NAME_ANOTHER)));
    }

    /** One publish with {@code arguments}, parsed by picocli, both streams captured line by line. */
    private static Ended publish(VesperaCommand.Publish publish, String... arguments) {
        List<String> out = Collections.synchronizedList(new ArrayList<>());
        List<String> err = Collections.synchronizedList(new ArrayList<>());
        PrintStream standardOutput = System.out;
        PrintStream standardError = System.err;
        int exit;
        try (PrintStream capturedOut = linesInto(out);
                PrintStream capturedErr = linesInto(err)) {
            System.setOut(capturedOut);
            System.setErr(capturedErr);
            exit = new CommandLine(publish).execute(arguments);
        } finally {
            System.setOut(standardOutput);
            System.setErr(standardError);
        }
        return new Ended(exit, List.copyOf(out), List.copyOf(err));
    }

    /** A stream adding each line written to it, stripped, to {@code lines}, an empty line left out. */
    private static PrintStream linesInto(List<String> lines) {
        return new PrintStream(new OutputStream() {
            private final ByteArrayOutputStream line = new ByteArrayOutputStream();

            @Override
            public synchronized void write(int b) {
                if (b == '\n') {
                    String written = line.toString(StandardCharsets.UTF_8).strip();
                    if (!written.isEmpty()) {
                        lines.add(written);
                    }
                    line.reset();
                } else {
                    line.write(b);
                }
            }
        }, true, StandardCharsets.UTF_8);
    }

    /** A generation run whose generation step is recorded finished. */
    private static RunId finished(Ledger ledger, WalkId walk, String config) {
        RunId run = ledger.runs().startRun(StageModules.GENERATION.stage(), "test", config, walk, List.of());
        ledger.runs().finishStep(run, StepNames.GENERATION);
        return run;
    }

    /** {@code <working directory>/deliverable/<generation run>}, where a tree is drawn when no root is named. */
    private Path unnamedTreeOf(String generationRun) {
        return workingDirectory.resolve("deliverable").resolve(generationRun);
    }

    /** {@code tree}, made, its marker naming this working directory and {@code generationRun}. */
    private Path marked(Path tree, String generationRun) throws IOException {
        Files.createDirectories(tree);
        Files.writeString(tree.resolve(DeliverableRoot.MARKER_FILE_NAME), "working-directory="
                + workingDirectory.toRealPath() + "\ngeneration-run=" + generationRun + "\n", StandardCharsets.UTF_8);
        return tree;
    }

    /** {@code tree}, marked for {@code generationRun}, its {@code confluence/} holding a page list and saying drawn. */
    private Path drawnConfluence(Path tree, String generationRun) throws IOException {
        marked(tree, generationRun);
        Path confluence = Files.createDirectories(tree.resolve(Publisher.RENDERING_FOLDER));
        Files.writeString(confluence.resolve(Publisher.PAGE_LIST_FILE_NAME), "{}");
        Files.writeString(confluence.resolve(Plugin.DRAWING_STATE_FILE_NAME), Plugin.DRAWN + "\n");
        return tree;
    }

    /**
     * {@code tree}'s {@code confluence/}, drawn, holding a page list of {@code format} for the run the tree's marker
     * names, English, of one root page {@code en:root} whose body {@code page.xml} stands beside it, the list giving it
     * {@code bodySha256}, or the body's own digest where that is null. Returns the folder, absolute and normalised.
     */
    private static Path pageListAndBody(Path tree, int format, String bodySha256) throws IOException {
        Path confluence = Files.createDirectories(tree.resolve(Publisher.RENDERING_FOLDER)).toAbsolutePath().normalize();
        byte[] body = "<p>The root page of the folder named.</p>".getBytes(StandardCharsets.UTF_8);
        Files.write(confluence.resolve("page.xml"), body);
        Files.writeString(confluence.resolve(Publisher.PAGE_LIST_FILE_NAME), "{\"format\":" + format
                + ",\"generationRun\":\"" + A_RUN_THE_LEDGER_DOES_NOT_NAME + "\",\"marker\":\"a1b2c3d4e5f6\","
                + "\"language\":\"en\",\"pages\":[{\"key\":\"en:root\",\"parent\":null,\"title\":\"Vespera_en\","
                + "\"body\":\"page.xml\",\"bodySha256\":\"" + (bodySha256 == null ? sha256(body) : bodySha256)
                + "\",\"files\":[]}]}", StandardCharsets.UTF_8);
        Files.writeString(confluence.resolve(Plugin.DRAWING_STATE_FILE_NAME), Plugin.DRAWN + "\n");
        return confluence;
    }

    /** The copy {@code logs/report-<LAST>.json} of the last {@code vespera run}, which arrived at {@code generation}. */
    private void copyOfTheLastRun(RunId generation) throws IOException {
        String report = "{\"format\":" + InvocationReport.FORMAT + ",\"invocation\":{\"id\":\"" + LAST
                + "\",\"pid\":4242,\"command\":\"run\",\"outcome\":\"completed\"},\"arrivedAt\":[{\"stage\":\""
                + StageModules.ARRANGEMENT.stage() + "\",\"run\":\"arrangement-of-" + LAST + "\"},{\"stage\":\""
                + StageModules.GENERATION.stage() + "\",\"run\":\"" + generation.value() + "\"}]}";
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Files.writeString(logs.resolve("report-" + LAST + ".json"), report, StandardCharsets.UTF_8);
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required of every JVM", e);
        }
    }
}
