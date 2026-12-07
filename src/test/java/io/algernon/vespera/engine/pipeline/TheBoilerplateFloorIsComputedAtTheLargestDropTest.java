package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.similarity.DocumentFrequency;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The boilerplate floor computed where the operator set none (ADR-455 section 2): the higher share of the largest
 * ratio between two consecutive rows of the page above 0.00, clear where more than twice, held between 0.2 and 0.8,
 * and 0.5 where no drop is clear or there is no row.
 *
 * <p>Every row here is built by hand over a hundred documents measured, so that a row's share and its fewest
 * documents divided by the hundred are the same number and each row reads as the page would show it.
 */
@Epic("Pipeline")
@Feature("Values computed when not given")
@Link(name = "ADR-455", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
class TheBoilerplateFloorIsComputedAtTheLargestDropTest {

    /** How many documents every set of rows here was measured over, so that a share of 0.38 is 38 documents. */
    private static final long A_HUNDRED_DOCUMENTS = 100;

    /** How many passages each row holds: the rule reads the shares, never this count. */
    private static final long SOME_PASSAGES = 7;

    /** Where a floor is raised to, held to, and set where no drop is clear. */
    private static final BigDecimal THE_LOWER_RAIL = new BigDecimal("0.2");
    private static final BigDecimal THE_UPPER_RAIL = new BigDecimal("0.8");
    private static final BigDecimal HALF = new BigDecimal("0.5");

    /** What every provenance the rule writes opens with. */
    private static final String COMPUTED = "computed by Vespera: ";

    @Test
    @Story("The boilerplate floor sits at the largest drop between the rows of the repeated-text page")
    @DisplayName("Shares of 0.95, 0.42 and 0.38, then nothing down to 0.06, put the floor at 0.38")
    void theOperatorsExampleSitsAtTheRowAfterTheLargestDrop() {
        // 0.00 to 0.06 a hundredth apart, the text quoted between a few documents; then a stock sentence, a disclaimer
        // and a footer. The widest gap as a difference is 0.42 to 0.95; as a ratio, 0.06 to 0.38, six times over.
        List<String> shares = new ArrayList<>(aRun("0.00", "0.06"));
        shares.addAll(List.of("0.38", "0.42", "0.95"));

        BoilerplateFloorKnee.Computed computed = BoilerplateFloorKnee.over(rows(shares));

        claim("the floor is 0.38, the share of the row after the largest drop, so the stock sentence, the disclaimer"
                        + " and the footer are boilerplate and the clause quoted in 6% of the documents is not",
                () -> assertThat(computed.floor()).isEqualByComparingTo("0.38"));
        claim("and its provenance says it was computed, at the largest drop, and between which two shares",
                () -> assertThat(computed.provenance())
                        .isEqualTo(COMPUTED + "largest drop, between 38% and 6% of documents"));
    }

    @Test
    @Story("The boilerplate floor sits at the largest drop between the rows of the repeated-text page")
    @DisplayName("Rows a hundredth apart all the way up hold no clear drop, and the floor is 0.5")
    void aDistributionWithNoClearDropIsHalf() {
        // The most a row a hundredth above another makes is 0.02 over 0.01, twice, and a clear drop is more than that.
        BoilerplateFloorKnee.Computed computed = BoilerplateFloorKnee.over(rows(aRun("0.01", "0.30")));

        claim("with no drop of more than twice, the floor is 0.5",
                () -> assertThat(computed.floor()).isEqualByComparingTo(HALF));
        claim("and its provenance says no drop was clear",
                () -> assertThat(computed.provenance())
                        .isEqualTo(COMPUTED + "no clear drop between the rows of document-frequency.html, so 0.5"));
    }

    @Test
    @Story("The boilerplate floor is held between 0.2 and 0.8")
    @DisplayName("A largest drop at 0.12 is raised to the lower rail, 0.2")
    void aDropBelowTheLowerRailIsRaisedToIt() {
        // 0.03 to 0.12 is four times over, the largest; 0.01 to 0.02 is twice, and the rest less.
        BoilerplateFloorKnee.Computed computed =
                BoilerplateFloorKnee.over(rows(List.of("0.01", "0.02", "0.03", "0.12", "0.13", "0.14")));

        claim("the drop sits at 0.12, under the lower rail, so the floor is raised to 0.2",
                () -> assertThat(computed.floor()).isEqualByComparingTo(THE_LOWER_RAIL));
        claim("and its provenance names the drop and says it was raised",
                () -> assertThat(computed.provenance())
                        .isEqualTo(COMPUTED + "largest drop, between 12% and 3% of documents, raised to 0.2"));
    }

    @Test
    @Story("The boilerplate floor is held between 0.2 and 0.8")
    @DisplayName("A largest drop at 0.95 is held to the upper rail, 0.8")
    void aDropAboveTheUpperRailIsHeldToIt() {
        List<String> shares = new ArrayList<>(aRun("0.01", "0.06"));
        shares.add("0.95");

        BoilerplateFloorKnee.Computed computed = BoilerplateFloorKnee.over(rows(shares));

        claim("the drop sits at 0.95, over the upper rail, so the floor is held to 0.8, which still marks that row",
                () -> assertThat(computed.floor()).isEqualByComparingTo(THE_UPPER_RAIL));
        claim("and its provenance names the drop and says it was held",
                () -> assertThat(computed.provenance())
                        .isEqualTo(COMPUTED + "largest drop, between 95% and 6% of documents, held to 0.8"));
    }

    @Test
    @Story("The boilerplate floor sits at the largest drop between the rows of the repeated-text page")
    @DisplayName("With no passage found in two documents or more, the floor is 0.5")
    void noRowsIsHalf() {
        BoilerplateFloorKnee.Computed measuredNothing =
                BoilerplateFloorKnee.over(new DocumentFrequency.Shares(0, List.of()));
        BoilerplateFloorKnee.Computed sharedNothing =
                BoilerplateFloorKnee.over(new DocumentFrequency.Shares(A_HUNDRED_DOCUMENTS, List.of()));

        claim("with no row, whether no document was measured or none shares a passage, the floor is 0.5",
                () -> {
                    assertThat(measuredNothing.floor()).isEqualByComparingTo(HALF);
                    assertThat(sharedNothing.floor()).isEqualByComparingTo(HALF);
                });
        claim("and its provenance says no passage is found in two documents or more",
                () -> {
                    assertThat(measuredNothing.provenance())
                            .isEqualTo(COMPUTED + "no passage is found in two documents or more, so 0.5");
                    assertThat(sharedNothing.provenance()).isEqualTo(measuredNothing.provenance());
                });
    }

    /** Every share from {@code first} to {@code last}, a hundredth apart, as the page writes them. */
    private static List<String> aRun(String first, String last) {
        List<String> shares = new ArrayList<>();
        for (BigDecimal share = new BigDecimal(first); share.compareTo(new BigDecimal(last)) <= 0;
                share = share.add(new BigDecimal("0.01"))) {
            shares.add(share.toPlainString());
        }
        return shares;
    }

    /** The page's rows at {@code shares}, in ascending order, over a hundred documents measured. */
    private static DocumentFrequency.Shares rows(List<String> shares) {
        List<DocumentFrequency.ShareLine> lines = new ArrayList<>();
        for (String share : shares) {
            BigDecimal shown = new BigDecimal(share);
            // the fewest documents of a row of 0.00 is 2: a passage on the page is found in two documents or more
            long fewest = Math.max(2, shown.multiply(BigDecimal.valueOf(A_HUNDRED_DOCUMENTS)).longValueExact());
            lines.add(new DocumentFrequency.ShareLine(shown, SOME_PASSAGES, fewest));
        }
        return new DocumentFrequency.Shares(A_HUNDRED_DOCUMENTS, lines);
    }
}
