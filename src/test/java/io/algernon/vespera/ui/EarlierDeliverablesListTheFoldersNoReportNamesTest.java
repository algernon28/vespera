package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * The rows of the window's Earlier deliverables that no kept report names (ADR-486): a folder directly under the working
 * directory's {@code deliverable} folder, or the deliverable root in use, whose marker can be read and holds both of
 * its lines, whose marker's generation run no kept {@code vespera run}'s copy reached, and that holds a destination's
 * list, is a row with no invocation, no date and no corpus root, never the latest, after the rows read from the copies
 * and in the order of the folders' paths; a folder whose run a copy reached is that copy's row alone, or no row where
 * that copy says its writing is not finished.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1024")
@Issue("1028")
@Link(name = "ADR-486", url = Adr.EARLIER_DELIVERABLES_LISTS_A_DELIVERABLE_FOLDER_NO_KEPT_REPORT_NAMES, type = "adr")
class EarlierDeliverablesListTheFoldersNoReportNamesTest {

    private static final ZoneId ROME = ZoneId.of("Europe/Rome");

    /** The corpus root each run's copy names, as text. */
    private static final String CORPUS_ROOT = "/archives/Letters";

    /** Generation runs, by the names the unnamed root gives their folders. */
    private static final String REACHED = "aaaa000000000001";

    private static final String NOT_REACHED = "bbbb000000000002";

    private static final String ALSO_NOT_REACHED = "0000000000000003";

    private static final String NOT_FINISHED = "dddd000000000004";

    /** The id of the kept copy, and its start in UTC and in Rome. */
    private static final String COPY_ID = "20261210T080000Z";

    private static final String COPY_STARTED = "2026-12-10T08:00:00.000Z";

    private static final String COPY_STARTED_IN_ROME = "2026-12-10 09:00";

    /** What a runs reading says of the generation step's work under the run a copy reached. */
    private static final String FINISHED = "finished";

    private static final String WRITING_NOT_FINISHED = "not finished";

    /** The marker at the top of a tree, as the jar names it (ADR-276 §3). */
    private static final String MARKER = "vespera-deliverable.txt";

    @TempDir
    Path workingDirectory;

    @TempDir
    Path elsewhere;

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("A marked folder whose run no kept report reached is listed after the reports' rows, by its folder, in the order of the folders' paths")
    void aMarkedFolderNoReportNamesIsListedAfterTheReportsRowsInTheOrderOfItsPath() throws IOException {
        Path reached = markedTree(unnamed(REACHED), REACHED, "confluence", "website");
        Path notReached = markedTree(unnamed(NOT_REACHED), NOT_REACHED, "website");
        Path alsoNotReached = markedTree(unnamed(ALSO_NOT_REACHED), ALSO_NOT_REACHED, "retrieval");
        copy(COPY_ID, COPY_STARTED, REACHED, FINISHED);

        List<EarlierDeliverable> rows = EarlierDeliverable.of(workingDirectory, ROME);

        claim("three rows: the one the kept report gives, the latest, its date and corpus root; then the two folders no"
                        + " kept report names, the one named 0000… before the one named bbbb…, though drawn after it,"
                        + " each with no invocation, no date, no corpus root and not the latest",
                () -> assertThat(rows).containsExactly(
                        new EarlierDeliverable(COPY_ID, COPY_STARTED_IN_ROME, CORPUS_ROOT, reached,
                                List.of("confluence", "website"), true),
                        new EarlierDeliverable("", "", "", alsoNotReached, List.of("retrieval"), false),
                        new EarlierDeliverable("", "", "", notReached, List.of("website"), false)));
    }

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("A marked folder whose run a kept report reached is listed once, by that report, and not at all where that report says its writing is not finished")
    void aFolderAReportNamesIsListedOnceByItsReportAndOneWhoseReportSaysItIsNotFinishedNotAtAll() throws IOException {
        Path reached = markedTree(unnamed(REACHED), REACHED, "website");
        markedTree(unnamed(NOT_FINISHED), NOT_FINISHED, "confluence", "website");
        copy("20261209T080000Z", "2026-12-09T08:00:00.000Z", REACHED, FINISHED);
        copy(COPY_ID, COPY_STARTED, NOT_FINISHED, WRITING_NOT_FINISHED);

        List<EarlierDeliverable> rows = EarlierDeliverable.of(workingDirectory, ROME);

        claim("one row, the earlier report's, not the latest: the folder its run drew is not listed again by its"
                        + " folder, and the folder of the run the newest report says is not finished is not listed,"
                        + " by that report or by its folder",
                () -> assertThat(rows).containsExactly(new EarlierDeliverable("20261209T080000Z", "2026-12-09 09:00",
                        CORPUS_ROOT, reached, List.of("website"), false)));
    }

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("A folder with no marker, a marker lacking either line or one that is no file, or a marked folder holding no destination's list, is not listed")
    void aFolderWithNoMarkerOrAMarkerLackingALineOrNoListIsNotListed() throws IOException {
        listsIn(unnamed("eeee000000000005"), "confluence");
        Path noRun = unnamed("ffff000000000006");
        listsIn(noRun, "confluence");
        Files.writeString(noRun.resolve(MARKER), "working-directory=" + workingDirectory + "\n",
                StandardCharsets.UTF_8);
        Path noWorkingDirectory = unnamed("1111000000000007");
        listsIn(noWorkingDirectory, "website");
        Files.writeString(noWorkingDirectory.resolve(MARKER), "generation-run=1111000000000007\n",
                StandardCharsets.UTF_8);
        Path aFolder = unnamed("2222000000000008");
        listsIn(aFolder, "website");
        Files.createDirectories(aFolder.resolve(MARKER));
        Files.createDirectories(markedTree(unnamed("3333000000000009"), "3333000000000009").resolve("website"));
        copy(COPY_ID, COPY_STARTED, REACHED, FINISHED);
        Path reached = markedTree(unnamed(REACHED), REACHED, "confluence");

        List<EarlierDeliverable> rows = EarlierDeliverable.of(workingDirectory, ROME);

        claim("only the kept report's row: the folder with no marker, the marker naming no generation run, the marker"
                        + " naming no working directory, the marker that is a folder and the marked folder holding no"
                        + " list are each passed over",
                () -> assertThat(rows).containsExactly(new EarlierDeliverable(COPY_ID, COPY_STARTED_IN_ROME,
                        CORPUS_ROOT, reached, List.of("confluence"), true)));
    }

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("The output folder in use, its marker naming a run no kept report reached, is listed as one folder; one naming the working folder's own deliverable folder adds no row")
    void theDeliverableRootInUseIsListedWhereNoReportNamesItsRun() throws IOException {
        Path named = markedTree(elsewhere.resolve("named-output"), NOT_REACHED, "confluence");
        markedTree(named.resolve("an-older-tree"), ALSO_NOT_REACHED, "website");
        Path underTheWorkingDirectory = markedTree(unnamed(ALSO_NOT_REACHED), ALSO_NOT_REACHED, "website");

        List<EarlierDeliverable> atTheNamedRoot = EarlierDeliverable.of(workingDirectory, named.toString(), ROME);
        List<EarlierDeliverable> atTheUnnamedRoot = EarlierDeliverable.of(workingDirectory,
                workingDirectory.resolve("deliverable").toString(), ROME);

        claim("with the output folder named elsewhere, it is a row of its own, read at its top and not in its"
                        + " subfolders, beside the folder under the working folder's deliverable folder, in the order"
                        + " of their paths",
                () -> assertThat(atTheNamedRoot).containsExactlyElementsOf(
                        inPathOrder(new EarlierDeliverable("", "", "", named, List.of("confluence"), false),
                                new EarlierDeliverable("", "", "", underTheWorkingDirectory, List.of("website"),
                                        false))));
        claim("and with the output folder naming the working folder's own deliverable folder, that folder alone",
                () -> assertThat(atTheUnnamedRoot).containsExactly(
                        new EarlierDeliverable("", "", "", underTheWorkingDirectory, List.of("website"), false)));
    }

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("A folder under the working folder's deliverable folder, named as the output folder through a link, is one row, spelled as under the deliverable folder")
    void aFolderReachedBothWaysThroughALinkIsOneRowSpelledAsUnderTheDeliverableFolder() throws IOException {
        Path underTheWorkingDirectory = markedTree(unnamed(NOT_REACHED), NOT_REACHED, "confluence", "website");
        Path link = elsewhere.resolve("link-to-deliverable");
        try {
            Files.createSymbolicLink(link, workingDirectory.resolve("deliverable").toAbsolutePath());
        } catch (IOException | UnsupportedOperationException noLinks) {
            assumeTrue(false, "this user cannot make a symbolic link here: " + noLinks);
        }
        String throughTheLink = link.resolve(NOT_REACHED).toString();

        List<EarlierDeliverable> rows = EarlierDeliverable.of(workingDirectory, throughTheLink, ROME);

        claim("one row, not two: the output folder names, by its real path, the folder already read under the working"
                        + " folder's deliverable folder, and the row is spelled as under that folder, not through the"
                        + " link",
                () -> assertThat(rows).containsExactly(new EarlierDeliverable("", "", "", underTheWorkingDirectory,
                        List.of("confluence", "website"), false)));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("On Windows, a folder under the working folder's deliverable folder, named as the output folder with a trailing dot, is one row, spelled as under the deliverable folder")
    void aFolderReachedBothWaysWithATrailingDotIsOneRowOnWindows() throws IOException {
        Path underTheWorkingDirectory = markedTree(unnamed(NOT_REACHED), NOT_REACHED, "website");
        String withATrailingDot = underTheWorkingDirectory + ".";

        List<EarlierDeliverable> rows = EarlierDeliverable.of(workingDirectory, withATrailingDot, ROME);

        claim("one row, spelled as under the deliverable folder: Windows reads the name with its trailing dot as the"
                        + " folder without it, and the two are compared by their real paths",
                () -> assertThat(rows).containsExactly(new EarlierDeliverable("", "", "", underTheWorkingDirectory,
                        List.of("website"), false)));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("On Windows, a folder under the working folder's deliverable folder, named as the output folder in another case, is one row, spelled as under the deliverable folder")
    void aFolderReachedBothWaysInAnotherCaseIsOneRowOnWindows() throws IOException {
        Path underTheWorkingDirectory = markedTree(unnamed(NOT_REACHED), NOT_REACHED, "website");
        String inAnotherCase = underTheWorkingDirectory.getParent()
                .resolve(underTheWorkingDirectory.getFileName().toString().toUpperCase(java.util.Locale.ROOT))
                .toString();

        List<EarlierDeliverable> rows = EarlierDeliverable.of(workingDirectory, inAnotherCase, ROME);

        claim("one row, spelled as under the deliverable folder: Windows reads the name in capitals as the folder"
                        + " spelled in small letters, and the two are compared by their real paths",
                () -> assertThat(rows).containsExactly(new EarlierDeliverable("", "", "", underTheWorkingDirectory,
                        List.of("website"), false)));
    }

    @Test
    @EnabledOnOs(OS.LINUX)
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("A folder under the deliverable folder whose real path cannot be read does not keep a folder named as the output folder through a link from being one row")
    void aFolderWhoseRealPathCannotBeReadKeepsAFolderReachedBothWaysOneRow() throws IOException {
        Path underTheWorkingDirectory = markedTree(unnamed(NOT_REACHED), NOT_REACHED, "confluence");
        Path link = elsewhere.resolve("link-to-deliverable");
        List<Path> toDelete = new java.util.ArrayList<>();
        try {
            Files.createSymbolicLink(link, workingDirectory.resolve("deliverable").toAbsolutePath());
            Path tooLong = workingDirectory.resolve("deliverable").resolve("aaaa-its-real-path-is-too-long");
            Files.createSymbolicLink(tooLong, folderWhoseRealPathIsTooLong(elsewhere.resolve("deep"), toDelete));
            toDelete.add(0, tooLong);
            claim("set up: the folder sorted first under the deliverable folder is a folder, but its real path cannot"
                            + " be read, being longer than Linux reads a path",
                    () -> {
                        assertThat(tooLong).isDirectory();
                        org.assertj.core.api.Assertions.assertThatThrownBy(tooLong::toRealPath)
                                .isInstanceOf(IOException.class);
                    });

            List<EarlierDeliverable> rows = EarlierDeliverable.of(workingDirectory,
                    link.resolve(NOT_REACHED).toString(), ROME);

            claim("one row, not two: the folder whose real path cannot be read is passed over in the comparison, and"
                            + " the output folder, named through the link, is still the folder already read under the"
                            + " deliverable folder, spelled as under it",
                    () -> assertThat(rows).containsExactly(new EarlierDeliverable("", "", "",
                            underTheWorkingDirectory, List.of("confluence"), false)));
        } finally {
            for (Path each : toDelete) {
                Files.deleteIfExists(each);
            }
        }
    }

    /**
     * A folder reached from {@code base} through three links, each to a chain of eight folders of two hundred letters
     * reached through the link before it, so that it stands and is reached by a short path while its real path is
     * longer than {@code PATH_MAX}; {@code toDelete} given, deepest first, every path to delete, each spelled short
     * enough to be deleted, since the temporary folder's own deletion walks the real paths and cannot.
     */
    private static Path folderWhoseRealPathIsTooLong(Path base, List<Path> toDelete) throws IOException {
        String name = "d".repeat(200);
        Path start = Files.createDirectories(base.resolve("r0"));
        Path hop = Files.createSymbolicLink(base.resolve("h0"), start);
        List<Path> created = new java.util.ArrayList<>(List.of(start, hop));
        for (int i = 1; i <= 3; i++) {
            Path deep = hop;
            for (int level = 0; level < 8; level++) {
                deep = deep.resolve(name);
                created.add(deep);
            }
            Files.createDirectories(deep);
            hop = Files.createSymbolicLink(base.resolve("h" + i), deep);
            created.add(hop);
        }
        java.util.Collections.reverse(created);
        toDelete.addAll(created);
        return hop;
    }

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("A working folder that keeps no run's report lists its marked folders, and says it keeps none")
    void aWorkingDirectoryKeepingNoRunsReportListsItsMarkedFolders() throws IOException {
        Path notReached = markedTree(unnamed(NOT_REACHED), NOT_REACHED, "confluence", "website");

        EarlierDeliverable.Listing listing = EarlierDeliverable.read(workingDirectory, "", ROME);

        claim("the marked folder is listed though no logs folder is there",
                () -> assertThat(listing.rows()).containsExactly(
                        new EarlierDeliverable("", "", "", notReached, List.of("confluence", "website"), false)));
        claim("and the listing says no run's report is kept, so that the boxes with no row chosen are as before",
                () -> assertThat(listing.keepsARun()).isFalse());
    }

    @Test
    @Story("The window lists the earlier deliverables of a working folder")
    @DisplayName("A row no kept report names reads that no kept report names it, its output folder and what is drawn there")
    void aFolderRowsWordsSayNoKeptReportNamesIt() {
        Path tree = workingDirectory.resolve("deliverable").resolve(NOT_REACHED);

        EarlierDeliverable row = new EarlierDeliverable("", "", "", tree, List.of("confluence", "website"), false);

        claim("its words say no kept report names it, then its output folder and both destinations",
                () -> assertThat(row.words()).isEqualTo("no kept report names it — output folder: " + tree
                        + "; drawn: confluence, website"));
    }

    private Path unnamed(String run) {
        return workingDirectory.resolve("deliverable").resolve(run).toAbsolutePath().normalize();
    }

    /** {@code tree}, its marker naming this working directory and {@code run}, a list for each destination. */
    private Path markedTree(Path tree, String run, String... destinations) throws IOException {
        Path folder = Files.createDirectories(tree).toAbsolutePath().normalize();
        Files.writeString(folder.resolve(MARKER), "working-directory=" + workingDirectory.toRealPath()
                + "\ngeneration-run=" + run + "\nvespera=0-SNAPSHOT\n", StandardCharsets.UTF_8);
        listsIn(folder, destinations);
        return folder;
    }

    private static void listsIn(Path tree, String... destinations) throws IOException {
        Files.createDirectories(tree);
        for (String destination : destinations) {
            Files.writeString(Files.createDirectories(tree.resolve(destination))
                    .resolve(ChildCommand.DESTINATION_LISTS.get(destination)), "{}", StandardCharsets.UTF_8);
        }
    }

    private static List<EarlierDeliverable> inPathOrder(EarlierDeliverable... rows) {
        return java.util.Arrays.stream(rows).sorted(java.util.Comparator.comparing(EarlierDeliverable::tree)).toList();
    }

    /**
     * The copy {@code logs/report-<id>.json} of an ended {@code vespera run} that reached {@code generation}, drawn at
     * the working directory's own {@code deliverable} folder, its runs reading saying {@code state} of that run's
     * generation step.
     */
    private void copy(String id, String started, String generation, String state) throws IOException {
        String root = workingDirectory.resolve("deliverable").toAbsolutePath().normalize().toString();
        String report = "{\"format\":" + InvocationReportFile.FORMAT + ",\"invocation\":{\"id\":\"" + id
                + "\",\"pid\":4242,\"command\":\"run\",\"started\":\"" + started + "\",\"ended\":\"" + started
                + "\",\"state\":\"ended\",\"outcome\":\"completed\",\"exitCode\":0,\"writtenAt\":\"" + started
                + "\",\"interval\":1},\"places\":{\"workingDirectory\":" + json(workingDirectory.toString())
                + ",\"corpusRoot\":" + json(CORPUS_ROOT) + ",\"deliverableRoot\":" + json(root) + "},\"steps\":[],"
                + "\"legs\":[],\"arrivedAt\":[{\"stage\":\"generation\",\"run\":\"" + generation + "\"}],"
                + "\"runs\":{\"read\":\"end\",\"rows\":[{\"walk\":1,\"stage\":\"generation\",\"ordinal\":1,"
                + "\"stepsFinished\":" + (FINISHED.equals(state) ? 1 : 0) + ",\"stepsOf\":1,\"state\":\"" + state
                + "\",\"thisInvocation\":true,\"verdicts\":{}}]},\"next\":null}";
        Path logs = Files.createDirectories(workingDirectory.resolve("logs"));
        Files.writeString(logs.resolve("report-" + id + ".json"), report, StandardCharsets.UTF_8);
    }

    private static String json(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
