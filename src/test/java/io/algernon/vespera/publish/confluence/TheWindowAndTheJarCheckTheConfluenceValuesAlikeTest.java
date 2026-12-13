package io.algernon.vespera.publish.confluence;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.ui.ConfluenceValuesCheck;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The control panel links no class of the jar (ADR-285 §3), so it holds {@link ConfluenceSite}'s rule for the values a
 * publish the control panel started reads in a copy of its own, {@link ConfluenceValuesCheck} (ADR-487 §1); this holds
 * the two copies to one answer, so that the window never asks for a token the jar then refuses for a value the profile
 * lacks, nor disables Confluence's box for a profile the jar would publish with. A test may name both.
 *
 * <p>The jar is given the token and told the control panel started it, and the shell sets no value, as a child of the
 * control panel is (ADR-359 §3): what it reads is the profile's alone.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("1012")
@Link(name = "ADR-487", url = Adr.PUBLISH_CHECKS_THE_CONFLUENCE_VALUES_BEFORE_THE_TOKEN, type = "adr")
@Link(name = "ADR-359", url = Adr.THE_PUBLISH_READS_ITS_CONFLUENCE_VALUES_FROM_THE_PROFILE_AND_THE_CONTROL_PANEL_PASSES_THE_TOKEN, type = "adr")
class TheWindowAndTheJarCheckTheConfluenceValuesAlikeTest {

    /** What the profile states for each of the five values, in turn: nothing, blanks, and a value. */
    private static final List<String> NONE_BLANK_OR_SET_SITE = Arrays.asList(null, "  ", "https://example.atlassian.net");

    private static final List<String> NONE_BLANK_OR_SET_SPACE = Arrays.asList(null, "  ", "KT");

    private static final List<String> NONE_BLANK_OR_SET_ID = Arrays.asList(null, "  ", "123456789");

    private static final List<String> NONE_BLANK_OR_SET_TITLE = Arrays.asList(null, "  ", "Release notes");

    private static final List<String> NONE_BLANK_OR_SET_EMAIL = Arrays.asList(null, "  ", "operator@example.com");

    /** Three states for each of five values. */
    private static final int PROFILES = 3 * 3 * 3 * 3 * 3;

    /** The environment of a child the control panel started with a token typed, and no Confluence value of the shell. */
    private static final Map<String, String> THE_CHILDS_ENVIRONMENT = Map.of(
            ConfluenceSite.STARTED_BY_VARIABLE, ConfluenceSite.THE_CONTROL_PANEL,
            ConfluenceSite.TOKEN_VARIABLE, "TOKEN-for-the-check-0a1b2c");

    /** The jar's line for a parent named twice, started by the control panel (ADR-372 §1). */
    private static final String NAMED_TWICE = "vespera publish sent nothing: the parent is named both by"
            + " confluenceFolderId and by confluenceFolderTitle. Clear one in the control panel's Profile window, and"
            + " publish again.";

    @Test
    @Story("Publish checks the Confluence values before it asks for the token")
    @DisplayName("For every profile of a table, each of the five Confluence values absent, blank or set, the window finds missing what the jar names missing, in its order, and the parent named twice where the jar refuses it")
    void everyProfileOfATableIsCheckedAlike() {
        int compared = 0;
        List<String> apart = new ArrayList<>();
        for (String site : NONE_BLANK_OR_SET_SITE) {
            for (String space : NONE_BLANK_OR_SET_SPACE) {
                for (String id : NONE_BLANK_OR_SET_ID) {
                    for (String title : NONE_BLANK_OR_SET_TITLE) {
                        for (String email : NONE_BLANK_OR_SET_EMAIL) {
                            compared++;
                            String byTheJar = jarsAnswer(site, space, id, title, email);
                            String byTheWindow = windowsAnswer(ConfluenceValuesCheck.of(site, space, id, title, email));
                            if (!byTheJar.startsWith(byTheWindow)) {
                                apart.add(Arrays.asList(site, space, id, title, email) + ": the jar says <" + byTheJar
                                        + ">, the window <" + byTheWindow + ">");
                            }
                        }
                    }
                }
            }
        }
        int profiles = compared;

        claim("each of the " + PROFILES + " profiles, three states of each of five values, was compared",
                () -> assertThat(profiles).isEqualTo(PROFILES));
        claim("and for none do the window and the jar answer apart: where the window finds values missing, the jar"
                        + " refuses naming exactly those, in that order; where none, the jar refuses a parent named twice"
                        + " exactly where the window finds it so; and otherwise the jar is given a site",
                () -> assertThat(apart).isEmpty());
    }

    /** The jar's line refusing the profile, or {@code given} where it gives a site. */
    private static String jarsAnswer(String site, String space, String id, String title, String email) {
        ConfluenceSite.Read read = ConfluenceSite.of(THE_CHILDS_ENVIRONMENT::get, null, null, null, null,
                new ConfluenceValues(site, space, id, title, email, null));
        return read instanceof ConfluenceSite.Read.Refused refused ? refused.line() : "given";
    }

    /**
     * What the jar's answer begins with by the window's check: its refusal naming the values missing, its whole refusal
     * of a parent named twice, or {@code given}.
     */
    private static String windowsAnswer(ConfluenceValuesCheck check) {
        if (!check.missing().isEmpty()) {
            return "vespera publish sent nothing: " + String.join(", ", check.missing())
                    + (check.missing().size() == 1 ? " is" : " are") + " not set.";
        }
        return check.parentNamedTwice() ? NAMED_TWICE : "given";
    }
}
