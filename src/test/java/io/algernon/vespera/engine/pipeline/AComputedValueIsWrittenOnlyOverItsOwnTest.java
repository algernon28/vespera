package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.profile.NumericValue;
import io.algernon.vespera.engine.profile.Profile;
import io.algernon.vespera.engine.profile.ProfileFixture;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Which values a computed one is written over (ADR-455 section 5): an unset value, or one whose provenance says Vespera
 * computed it, and never one the operator wrote, a value no number can be read from among them (ADR-120).
 *
 * <p>The computed floor is handed in whole, so that what is held here is where it is written, apart from how it was
 * worked out, which {@code TheBoilerplateFloorIsComputedAtTheLargestDropTest} holds.
 */
@Epic("Pipeline")
@Feature("Values computed when not given")
@Link(name = "ADR-455", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
@Link(name = "ADR-120", url = Adr.A_PROFILE_VALUE_IS_TYPED_AND_UNREADABLE_IS_A_THIRD_STATE, type = "adr")
class AComputedValueIsWrittenOnlyOverItsOwnTest {

    /** The floor computed now, and how. */
    private static final String THE_FLOOR_COMPUTED = "0.38";
    private static final String HOW_IT_WAS_COMPUTED = "computed by Vespera: largest drop, between 38% and 6% of documents";
    private static final BoilerplateFloorKnee.Computed COMPUTED =
            new BoilerplateFloorKnee.Computed(new BigDecimal(THE_FLOOR_COMPUTED), HOW_IT_WAS_COMPUTED);

    /** A floor the operator wrote, and why. */
    private static final String THE_OPERATORS_FLOOR = "0.7";
    private static final String THE_OPERATORS_WORDS = "read off document-frequency.html: the footer's row";

    /** A floor an earlier invocation computed, over rows that have changed since. */
    private static final String AN_EARLIER_FLOOR = "0.5";
    private static final String HOW_THE_EARLIER_WAS_COMPUTED =
            "computed by Vespera: no clear drop between the rows of document-frequency.html, so 0.5";

    /** A floor the operator wrote with a decimal comma, which no number can be read from. */
    private static final String A_DECIMAL_COMMA = "0,4";

    @Test
    @Story("A value the operator did not set is computed and written with how")
    @DisplayName("A floor nobody set is written with the value computed and how it was computed")
    void anUnsetValueIsWrittenWithHowItWasComputed() {
        Profile unset = ProfileFixture.profile().build();

        NumericValue written = ComputedValues.boilerplateFloor(unset, COMPUTED).boilerplateDocumentFrequencyFloor();

        claim("the floor reads " + THE_FLOOR_COMPUTED + ", the value computed",
                () -> assertThat(written.value()).isEqualTo(THE_FLOOR_COMPUTED));
        claim("and its provenance says Vespera computed it and how",
                () -> assertThat(written.provenance()).isEqualTo(HOW_IT_WAS_COMPUTED));
    }

    @Test
    @Story("A value the operator set always wins")
    @DisplayName("A floor the operator wrote is left as it is, value and reason")
    void aValueTheOperatorSetWins() {
        Profile operators = ProfileFixture.profile()
                .boilerplateDocumentFrequencyFloor(THE_OPERATORS_FLOOR, THE_OPERATORS_WORDS)
                .build();

        NumericValue after = ComputedValues.boilerplateFloor(operators, COMPUTED).boilerplateDocumentFrequencyFloor();

        claim("the floor still reads the operator's " + THE_OPERATORS_FLOOR + ", with the operator's own reason",
                () -> {
                    assertThat(after.value()).isEqualTo(THE_OPERATORS_FLOOR);
                    assertThat(after.provenance()).isEqualTo(THE_OPERATORS_WORDS);
                });
    }

    @Test
    @Story("A value the operator did not set is computed and written with how")
    @DisplayName("A floor Vespera computed earlier is computed again and written over")
    void aValueVesperaComputedIsComputedAgain() {
        Profile earlier = ProfileFixture.profile()
                .boilerplateDocumentFrequencyFloor(AN_EARLIER_FLOOR, HOW_THE_EARLIER_WAS_COMPUTED)
                .build();

        NumericValue after = ComputedValues.boilerplateFloor(earlier, COMPUTED).boilerplateDocumentFrequencyFloor();

        claim("the earlier computed floor is replaced by the one computed now, with how it was computed now",
                () -> {
                    assertThat(after.value()).isEqualTo(THE_FLOOR_COMPUTED);
                    assertThat(after.provenance()).isEqualTo(HOW_IT_WAS_COMPUTED);
                });
    }

    @Test
    @Story("A value the operator set always wins")
    @DisplayName("A floor the operator wrote with a decimal comma is not computed over")
    void anUnreadableValueIsNotComputedOver() {
        Profile mistyped = ProfileFixture.profile()
                .boilerplateDocumentFrequencyFloor(A_DECIMAL_COMMA, THE_OPERATORS_WORDS)
                .build();

        NumericValue after = ComputedValues.boilerplateFloor(mistyped, COMPUTED).boilerplateDocumentFrequencyFloor();

        claim("what the operator wrote, " + A_DECIMAL_COMMA + ", stands with their reason: a decision that did not"
                        + " arrive is still theirs, and the invocation says so rather than replacing it",
                () -> {
                    assertThat(after.reading()).isInstanceOf(NumericValue.Unreadable.class);
                    assertThat(after.value()).isEqualTo(A_DECIMAL_COMMA);
                    assertThat(after.provenance()).isEqualTo(THE_OPERATORS_WORDS);
                });
    }
}
