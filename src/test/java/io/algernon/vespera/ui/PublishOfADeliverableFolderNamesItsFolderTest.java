package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The command line of a publish the window starts with a row of Earlier deliverables chosen that no kept report names
 * (ADR-486 §6): {@code publish --deliverable <folder> --to <destinations>}, the folder absolute and normalised, {@code
 * --to} the last of the command's own arguments, before {@code --db-dir}, so that a publish to Confluence is still given
 * the token typed; no folder refused; and the table of the jar's arguments saying the list sets it.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1024")
@Issue("1028")
@Link(name = "ADR-486", url = Adr.EARLIER_DELIVERABLES_LISTS_A_DELIVERABLE_FOLDER_NO_KEPT_REPORT_NAMES, type = "adr")
class PublishOfADeliverableFolderNamesItsFolderTest {

    private static final Path JAVA = Path.of(System.getProperty("java.home"), "bin", "java");

    /** Relative on purpose, so that each must be made absolute. */
    private static final Path JAR = Path.of("vespera.jar");

    private static final Path WORKING_DIRECTORY = Path.of("work");

    private static final LaunchValues THE_TWO = new LaunchValues("corpus", WORKING_DIRECTORY.toString(), "", "", "",
            "", "", "");

    /** A deliverable folder, relative and with a step back in it, so that it must be made absolute and normalised. */
    private static final Path FOLDER = Path.of("work", "deliverable", "..", "deliverable",
            "bbbb000000000000000000000000000000000000000000000000000000000002");

    /** A token as the operator types it, synthetic. */
    private static final String TOKEN = "TOKEN-typed-0f1e2d3c-not-a-real-one";

    @Test
    @Story("Publish delivers the earlier deliverable chosen")
    @DisplayName("A publish of a folder no kept report names names the folder, absolute, before the destinations, the destinations last before the working folder, and a publish to Confluence still carries the token")
    void theChildIsGivenTheFolderAbsoluteBeforeItsDestinations() {
        ChildCommand publish = ChildCommand.publishDeliverable(JAVA, JAR, THE_TWO, List.of("confluence", "website"),
                FOLDER);
        List<String> command = publish.command();
        List<String> after = command.subList(command.indexOf("-jar") + 2, command.size());

        claim("after the jar come publish, --deliverable and the folder, absolute and normalised, --to and the"
                        + " destinations joined by commas, then --db-dir and the working folder, absolute",
                () -> assertThat(after).containsExactly("publish", "--deliverable",
                        FOLDER.toAbsolutePath().normalize().toString(), "--to", "confluence,website",
                        "--db-dir=" + WORKING_DIRECTORY.toAbsolutePath()));
        claim("and given a token, it carries it in its environment, Confluence being among its destinations",
                () -> assertThat(publish.withConfluenceToken(TOKEN).environment())
                        .containsEntry("VESPERA_CONFLUENCE_TOKEN", TOKEN));
    }

    @Test
    @Story("Publish delivers the earlier deliverable chosen")
    @DisplayName("No folder is refused before a command line is built")
    void noFolderIsRefusedBeforeACommandLineIsBuilt() {
        claim("a folder that is null is refused, in the window's own words",
                () -> assertThatThrownBy(() -> ChildCommand.publishDeliverable(JAVA, JAR, THE_TWO, List.of("website"),
                        null))
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("no deliverable folder was named"));
    }

    @Test
    @Story("Every option of the jar's commands is set from the control panel or said not to be")
    @DisplayName("The table of the jar's arguments says publish's deliverable folder is set by the Earlier deliverables list")
    void theArgumentsTableSaysEarlierDeliverablesSetsDeliverable() {
        List<ChildCommand.Argument> deliverable = ChildCommand.ARGUMENTS.stream()
                .filter(each -> each.command().equals("publish") && each.name().equals("deliverable"))
                .toList();

        claim("publish's deliverable is in the table once, set by the earlier-deliverables list, for the row no kept"
                        + " report names",
                () -> assertThat(deliverable).containsExactly(new ChildCommand.Argument("publish", "deliverable",
                        "earlier-deliverables", "The row chosen in Earlier deliverables that no kept report names, by"
                                + " its folder, absolute (ADR-486).")));
    }
}
