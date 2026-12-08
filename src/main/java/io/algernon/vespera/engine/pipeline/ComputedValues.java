package io.algernon.vespera.engine.pipeline;

import io.algernon.vespera.engine.profile.NumericValue;
import io.algernon.vespera.engine.profile.Profile;
import io.algernon.vespera.engine.profile.ProfileValue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.batch.infrastructure.item.ExecutionContext;

/**
 * Which profile values are Vespera's and which the operator's, and the writing of a computed one only over an unset
 * value or Vespera's own (ADR-461 section 5); and the record, in the job's execution context, of each value this
 * invocation computed, which its closing line names (section 8) and which an invocation going on once more does not
 * compute again (section 3.5).
 */
final class ComputedValues {

    /** The keys computed where unset, in the order a closing line names them (ADR-461 section 1). */
    static final String BOILERPLATE_FLOOR = "boilerplateDocumentFrequencyFloor";
    static final String RELEVANCE_FLOOR = "relevanceScoreFloor";
    static final String ARRANGEMENT_APPROVED = "arrangementApproved";

    /** What every provenance of a value Vespera computed opens with. */
    static final String MARK = "computed by Vespera";

    /** The job parameter naming the keys an earlier job of this invocation computed, separated by commas. */
    static final String COMPUTED_EARLIER = "computedEarlier";

    private static final List<String> IN_ORDER = List.of(BOILERPLATE_FLOOR, RELEVANCE_FLOOR, ARRANGEMENT_APPROVED);

    /** Namespaced so these keys cannot collide with anything else a step writes into the context. */
    private static final String KEY_PREFIX = "vespera.computed.";
    private static final String WRITTEN_PREFIX = "vespera.computed-written.";
    private static final String ONCE_MORE_KEY = "vespera.goes-on-once-more";

    private ComputedValues() {}

    /**
     * Whether {@code value} is Vespera's: its provenance begins {@value #MARK}, or ADR-197's own words, whoever wrote
     * the line; and a number can be read from it, an unreadable value being the operator's (ADR-120).
     */
    static boolean isVesperas(ProfileValue value) {
        if (!value.isSet() || value.provenance() == null) {
            return false;
        }
        if (value instanceof NumericValue numeric && numeric.reading() instanceof NumericValue.Unreadable) {
            return false;
        }
        String provenance = value.provenance().strip();
        return provenance.startsWith(MARK) || provenance.startsWith(AutoLabelling.FLOOR_PROVENANCE_PREFIX);
    }

    /** Whether a value computed now may be written over {@code value}: it is unset, or Vespera's. */
    static boolean mayBeComputed(ProfileValue value) {
        return !value.isSet() || isVesperas(value);
    }

    /** Whether writing {@code value} with {@code provenance} over {@code held} changes what the file holds. */
    private static boolean differs(ProfileValue held, String value, String provenance) {
        return !value.equals(held.value()) || !provenance.equals(held.provenance());
    }

    /** {@code profile} with the boilerplate floor computed written over it, where it may be; otherwise as it is. */
    static Profile boilerplateFloor(Profile profile, BoilerplateFloorKnee.Computed computed) {
        NumericValue held = profile.boilerplateDocumentFrequencyFloor();
        if (!mayBeComputed(held) || !differs(held, computed.value(), computed.provenance())) {
            return profile;
        }
        return profile.withBoilerplateDocumentFrequencyFloor(computed.value(), computed.provenance());
    }

    /** {@code profile} with the relevance floor computed written over it, where it may be; otherwise as it is. */
    static Profile relevanceFloor(Profile profile, String value, String provenance) {
        NumericValue held = profile.relevanceScoreFloor();
        if (!mayBeComputed(held) || !differs(held, value, provenance)) {
            return profile;
        }
        return profile.withRelevanceScoreFloor(value, provenance);
    }

    /** {@code profile} with the approval computed written over it, where it may be; otherwise as it is. */
    static Profile arrangementApproved(Profile profile, String value, String provenance) {
        ProfileValue held = profile.arrangementApproved();
        if (!mayBeComputed(held) || !differs(held, value, provenance)) {
            return profile;
        }
        return profile.withArrangementApproved(value, provenance);
    }

    /**
     * Records in {@code job}'s context that this invocation computed {@code key} as {@code value}, and whether that
     * changed what {@code profile.yaml} held.
     */
    static void record(ExecutionContext job, String key, String value, boolean written) {
        job.putString(KEY_PREFIX + key, value);
        job.putString(WRITTEN_PREFIX + key, Boolean.toString(written));
    }

    /** Each value this job computed and wrote into the profile, in the order the closing line names them. */
    static SequencedMap<String, String> recorded(ExecutionContext job) {
        SequencedMap<String, String> computed = new LinkedHashMap<>();
        for (String key : IN_ORDER) {
            if (job.containsKey(KEY_PREFIX + key) && "true".equals(job.getString(WRITTEN_PREFIX + key, "false"))) {
                computed.put(key, job.getString(KEY_PREFIX + key));
            }
        }
        return computed;
    }

    /** The keys this job computed, written or not, as the {@value #COMPUTED_EARLIER} job parameter carries them. */
    static String computedKeys(ExecutionContext job) {
        return String.join(",", IN_ORDER.stream().filter(key -> job.containsKey(KEY_PREFIX + key)).toList());
    }

    /**
     * Records in {@code job}'s context that the relevance report wrote a floor that is not the one the scoring run was
     * minted under, so that the steps after it do nothing in this job and the invocation goes on once more from
     * embedding scoring (ADR-461 section 3.5).
     */
    static void goOnOnceMore(ExecutionContext job) {
        job.putString(ONCE_MORE_KEY, "true");
    }

    /** Whether {@code job} recorded that the invocation goes on once more. */
    static boolean goesOnOnceMore(ExecutionContext job) {
        return job.containsKey(ONCE_MORE_KEY);
    }

    /** Whether the invocation goes on once more after {@code execution}: it was not unsuccessful and its context carries the mark (ADR-470). */
    static boolean goesOnOnceMore(org.springframework.batch.core.job.JobExecution execution) {
        return !execution.getStatus().isUnsuccessful() && goesOnOnceMore(execution.getExecutionContext());
    }

    /** The keys named by the {@value #COMPUTED_EARLIER} job parameter's text, none where it is null or blank. */
    static Set<String> computedEarlier(String parameter) {
        Set<String> keys = new TreeSet<>();
        if (parameter != null) {
            for (String key : parameter.split(",")) {
                if (!key.isBlank()) {
                    keys.add(key.strip());
                }
            }
        }
        return keys;
    }

    /**
     * What the closing line says of the values computed, before what it says of the deliverable (ADR-461 section 8),
     * or {@code ""} where none was.
     */
    static String sentence(SequencedMap<String, String> computed) {
        if (computed.isEmpty()) {
            return "";
        }
        List<String> named = new ArrayList<>();
        computed.forEach((key, value) -> named.add(key + " " + value));
        String listed = named.size() == 1
                ? named.getFirst()
                : String.join(", ", named.subList(0, named.size() - 1)) + " and " + named.getLast();
        return "Vespera computed " + listed + ", and wrote " + (named.size() == 1 ? "it" : "each")
                + " into profile.yaml with how it was computed; change any in the Profile window, and running again"
                + " redoes what it changes.";
    }
}
