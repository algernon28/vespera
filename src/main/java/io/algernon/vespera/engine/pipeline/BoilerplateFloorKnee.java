package io.algernon.vespera.engine.pipeline;

import io.algernon.vespera.engine.similarity.DocumentFrequency;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * The boilerplate floor computed where the operator set none: ADR-461 section 2's rule over the rows of
 * {@code document-frequency.html}, the share of the row after the largest drop between two rows next to each other,
 * held between the two rails, and 0.5 where no drop is clear or there is no row.
 *
 * <p>Decides no verdict of its own: what it gives is written into the profile as a value (ADR-461 section 5), and a
 * run is minted under it as under the same number written by hand.
 */
final class BoilerplateFloorKnee {

    /** What every provenance a value Vespera computed carries opens with (ADR-461 section 5). */
    static final String COMPUTED_BY_VESPERA = "computed by Vespera: ";

    private static final BigDecimal LOWER_RAIL = new BigDecimal("0.2");
    private static final BigDecimal UPPER_RAIL = new BigDecimal("0.8");
    private static final BigDecimal NO_CLEAR_DROP = new BigDecimal("0.5");
    private static final BigDecimal TWICE = BigDecimal.valueOf(2);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** A floor computed, and how, in the words its provenance carries. */
    record Computed(BigDecimal floor, String provenance) {

        /** The floor as it is written into the profile: a decimal in plain notation. */
        String value() {
            return floor.toPlainString();
        }
    }

    private BoilerplateFloorKnee() {}

    /** ADR-461 section 2 over {@code shares}, whose lines are in ascending order of share as the page shows them. */
    static Computed over(DocumentFrequency.Shares shares) {
        List<DocumentFrequency.ShareLine> rows = shares.lines().stream()
                .filter(line -> line.share().signum() > 0)
                .toList();
        if (shares.lines().isEmpty()) {
            return new Computed(NO_CLEAR_DROP, COMPUTED_BY_VESPERA + "no passage is found in two documents or more, so 0.5");
        }
        BigDecimal lower = null;
        BigDecimal higher = null;
        BigDecimal largest = null;
        for (int i = 1; i < rows.size(); i++) {
            BigDecimal l = rows.get(i - 1).share();
            BigDecimal h = rows.get(i).share();
            BigDecimal drop = h.divide(l, 10, RoundingMode.HALF_EVEN);
            // of two drops equal, the one between the higher rows: the later in ascending order
            if (largest == null || drop.compareTo(largest) >= 0) {
                largest = drop;
                lower = l;
                higher = h;
            }
        }
        if (largest == null || higher.compareTo(lower.multiply(TWICE)) <= 0) {
            return new Computed(NO_CLEAR_DROP,
                    COMPUTED_BY_VESPERA + "no clear drop between the rows of document-frequency.html, so 0.5");
        }
        String between = COMPUTED_BY_VESPERA + "largest drop, between " + percent(higher) + " and " + percent(lower)
                + " of documents";
        if (higher.compareTo(LOWER_RAIL) < 0) {
            return new Computed(LOWER_RAIL, between + ", raised to " + LOWER_RAIL.toPlainString());
        }
        if (higher.compareTo(UPPER_RAIL) > 0) {
            return new Computed(UPPER_RAIL, between + ", held to " + UPPER_RAIL.toPlainString());
        }
        return new Computed(higher, between);
    }

    /** A share as the page shows it, as a whole percent. */
    private static String percent(BigDecimal share) {
        return share.multiply(HUNDRED).setScale(0, RoundingMode.FLOOR).toPlainString() + "%";
    }
}
