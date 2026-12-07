package io.algernon.vespera.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The four legs the job's steps fold into (ADR-361 §1): ADR-324 §1's table as ADR-394 redraws it, held as text,
 * because the control panel links no class of the jar but {@code DockerEngine} (ADR-390 §4; ADR-285 §3);
 * {@code pipeline.TheControlPanelsLegsAreTheReportsTest} holds it, and the rules of a leg's state and of which legs are
 * open, to the report's.
 */
public final class Legs {

    /** One leg: its name as the report writes it and its steps in the order the job runs them. */
    public record Leg(String name, List<String> steps) {
    }

    /** The four legs, in the report's order; their steps together are {@link StopCosts#ROWS}, in its order. */
    public static final List<Leg> ALL = List.of(
            new Leg("deduplication", List.of("census", "byte-level-reduction", "extraction", "content-census",
                    "redundancy-signature", "content-redundancy")),
            new Leg("relevance", List.of("seed-extraction", "seed-corpus-comparison", "embedding-scoring",
                    "relevance-scoring", "relevance-floor")),
            new Leg("clustering", List.of("clustering", "relevance-report")),
            new Leg("generation", List.of("arrangement", "generation")));

    private static final String WAITING = "waiting";
    private static final String NOT_STARTED = "not started";
    private static final String FINISHED = "finished";
    private static final String FAILED = "failed";
    private static final String GATE = "stopped at a gate";
    private static final String RUNNING = "running";

    /** What a step, a leg or a stage the report gives as stopped at a gate is drawn as (ADR-461 section 9). */
    public static final String WAITING_FOR_YOU = "waiting for you";

    private Legs() {
    }

    /**
     * {@code state}, a step's or a leg's as the report writes it, as it is drawn: {@value #WAITING_FOR_YOU} for one
     * stopped at a gate, which the report keeps (ADR-461 sections 9 and 9.4), and the report's word otherwise.
     */
    static String drawn(String state) {
        return GATE.equals(state) ? WAITING_FOR_YOU : state;
    }

    /** Whether {@code state}, as the report writes it, is a step's or leg's stopped at a gate. */
    static boolean waitsForYou(String state) {
        return GATE.equals(state);
    }

    /**
     * What a step waiting needs, after its words: {@code : it needs <title> (<key>)}, the key alone where it has no
     * title, and nothing where the report recorded no key for the step (ADR-461 section 9.1).
     */
    static String needs(InvocationReportFile.Report report, String step) {
        return report.gates().stream().filter(gate -> gate.step().equals(step)).findFirst()
                .map(InvocationReportFile.Gate::key).filter(key -> key != null && !key.isBlank())
                .map(key -> ": it needs " + named(key)).orElse("");
    }

    /** {@code key} named by its title and itself in brackets, as the Profile window's row of it carries the title. */
    static String named(String key) {
        return ProfileKey.named(key).map(ProfileKey::title).filter(title -> !title.isBlank())
                .map(title -> title + " (" + key + ")").orElse(key);
    }

    /** Each leg's state in words, by leg name, in {@link #ALL}'s order (ADR-361 §4). */
    public static Map<String, String> statesOf(InvocationReportFile.Report progress) {
        Map<String, String> byStep = new HashMap<>();
        progress.steps().forEach(step -> byStep.put(step.name(), step.state()));
        Map<String, String> states = new LinkedHashMap<>();
        for (Leg leg : ALL) {
            List<String> read = leg.steps().stream().map(step -> byStep.getOrDefault(step, WAITING)).toList();
            states.put(leg.name(), stateOf(read, progress.ended()));
        }
        return states;
    }

    private static String stateOf(List<String> read, boolean ended) {
        if (read.stream().allMatch(WAITING::equals)) {
            return WAITING;
        }
        List<String> steps = read.stream().map(each -> each.equals(WAITING) ? NOT_STARTED : each).toList();
        if (steps.stream().allMatch(NOT_STARTED::equals)) {
            return NOT_STARTED;
        }
        if (steps.stream().allMatch(FINISHED::equals)) {
            return FINISHED;
        }
        if (steps.contains(FAILED)) {
            return FAILED;
        }
        if (steps.contains(GATE)) {
            return GATE;
        }
        if (steps.contains(RUNNING)) {
            return RUNNING;
        }
        // some finished and the rest not started: the job is between two steps, or ended before the next
        return ended ? FAILED : RUNNING;
    }

    /** The legs that are open (ADR-361 §5): running or failed, or holding the first step stopped at a gate. */
    public static List<String> openOf(InvocationReportFile.Report progress) {
        Map<String, String> states = statesOf(progress);
        Map<String, String> byStep = new HashMap<>();
        progress.steps().forEach(step -> byStep.put(step.name(), step.state()));
        String firstGated = null;
        for (Leg leg : ALL) {
            for (String step : leg.steps()) {
                if (firstGated == null && GATE.equals(byStep.get(step))) {
                    firstGated = leg.name();
                }
            }
        }
        List<String> open = new ArrayList<>();
        for (Leg leg : ALL) {
            String state = states.get(leg.name());
            if (state.equals(RUNNING) || state.equals(FAILED) || leg.name().equals(firstGated)) {
                open.add(leg.name());
            }
        }
        return List.copyOf(open);
    }
}
