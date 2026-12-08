package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The rules of the reader's looks (ADR-469 §5), driven look by look with no toolkit: {@link LookRules#next} is given what
 * each look is asked, the look at the child and the holder lines, and its plan says what that look reads. The report is
 * read as an invocation is first watched, then once every interval of looks, and at once as the window's own child ends
 * (ADR-362 §8); the ending is read only where what it is read for changed (ADR-417 §2, ADR-460).
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("958")
@Link(name = "ADR-469", url = Adr.THE_WINDOW_READS_ON_A_THREAD_OF_ITS_OWN_AND_ITS_TOOLKITS_THREAD_ONLY_DRAWS, type = "adr")
class TheLookRulesTest {

    /** The progress interval Command options holds, in seconds: the reader reads the report every this many looks. */
    private static final int INTERVAL = 3;

    /** The window's child, the next child it starts, and a process the window did not start, by their pids. */
    private static final long THE_CHILD = 4_242;
    private static final long THE_NEXT_CHILD = 4_343;
    private static final long ANOTHER_PROCESS = 5_151;

    /** When each process watched started, as the window takes it. */
    private static final Instant STARTED = Instant.parse("2026-12-07T10:00:00Z");

    /** The holder line another process's hold of the working directory gives. */
    private static final String HOLDER_LINE = "pid=5151 started=2026-12-07T10:00:00Z";

    /** How the window's child ended: one ending, the same at every look that finds it. */
    private static final Ending ITS_ENDING = new Ending(HowItEnded.FAILED_OR_REFUSED, 1, Optional.of("it failed"));

    private static final ControlPanelState.Look NO_CHILD = new ControlPanelState.Look(Optional.empty(), false,
            Optional.empty(), "", new Child.Held(0, List.of()));

    private static final ControlPanelState.HolderLook NOBODY = new ControlPanelState.HolderLook(
            new ControlPanelState.Holders(Optional.empty(), Optional.empty()), Optional.empty());

    private static final ControlPanelState.HolderLook ANOTHER_PROCESS_HOLDS = new ControlPanelState.HolderLook(
            new ControlPanelState.Holders(Optional.of(HOLDER_LINE), Optional.empty()),
            Optional.of(new ControlPanelState.Watched(ANOTHER_PROCESS, STARTED)));

    @Test
    @Story("The window reads the working directory as often as it must and no more")
    @DisplayName("The report is read as an invocation is first watched, then once every interval, and at once as the window's own command ends")
    void theReportIsReadAsAnInvocationIsFirstWatchedThenEveryIntervalOfLooksAndAsItsChildEnds(@TempDir Path folder)
            throws Exception {
        Path working = Files.createDirectories(folder.resolve("working"));
        Snapshot.Asked asked = asked(folder, 1, working, 0, 0);
        LookRules rules = new LookRules();

        List<Boolean> ofTheChild = new ArrayList<>();
        for (int look = 1; look <= 2 * INTERVAL + 1; look++) {
            ofTheChild.add(rules.next(asked, running(THE_CHILD), NOBODY).readsTheReport());
        }
        boolean asTheNextChildIsFirstWatched = rules.next(asked, running(THE_NEXT_CHILD), NOBODY).readsTheReport();
        boolean theLookAfter = rules.next(asked, running(THE_NEXT_CHILD), NOBODY).readsTheReport();
        boolean asItEnds = rules.next(asked, ended(THE_NEXT_CHILD), NOBODY).readsTheReport();

        claim("with an interval of " + INTERVAL + " seconds and the window's command running, the report is read at the"
                        + " first look, then once every " + INTERVAL + " looks: the 1st, 4th and 7th of seven",
                () -> assertThat(ofTheChild).containsExactly(true, false, false, true, false, false, true));
        claim("the next command started is read at once, the look after the 7th, and not at the look after that",
                () -> assertThat(List.of(asTheNextChildIsFirstWatched, theLookAfter)).containsExactly(true, false));
        claim("that command ending is read at once, at the next look, before its interval has passed",
                () -> assertThat(asItEnds).isTrue());
    }

    @Test
    @Story("The window reads the working directory as often as it must and no more")
    @DisplayName("How the last command ended is read again only where the working directory, its hold or the window's own command changed")
    void theEndingIsReadOnlyWhereWhatItIsReadForChanged(@TempDir Path folder) throws Exception {
        Path first = Files.createDirectories(folder.resolve("first"));
        Path second = Files.createDirectories(folder.resolve("second"));
        LookRules rules = new LookRules();

        List<Boolean> read = new ArrayList<>();
        read.add(rules.next(asked(folder, 1, first, 0, 0), NO_CHILD, NOBODY).readsTheEnding());
        read.add(rules.next(asked(folder, 1, first, 0, 0), NO_CHILD, NOBODY).readsTheEnding());
        // a save of the profile: an act, and the files asked again, the working directory the same
        read.add(rules.next(asked(folder, 2, first, 1, 0), NO_CHILD, NOBODY).readsTheEnding());
        read.add(rules.next(asked(folder, 3, second, 1, 1), NO_CHILD, NOBODY).readsTheEnding());
        read.add(rules.next(asked(folder, 3, second, 1, 1), NO_CHILD, ANOTHER_PROCESS_HOLDS).readsTheEnding());
        read.add(rules.next(asked(folder, 3, second, 1, 1), NO_CHILD, ANOTHER_PROCESS_HOLDS).readsTheEnding());
        read.add(rules.next(asked(folder, 3, second, 1, 1), NO_CHILD, NOBODY).readsTheEnding());
        // Run pressed on the second working directory
        read.add(rules.next(asked(folder, 4, second, 1, 1), running(THE_CHILD), NOBODY).readsTheEnding());
        read.add(rules.next(asked(folder, 4, second, 1, 1), ended(THE_CHILD), NOBODY).readsTheEnding());
        read.add(rules.next(asked(folder, 4, second, 1, 1), ended(THE_CHILD), NOBODY).readsTheEnding());

        claim("over ten looks the ending is read at the first, as the window opens; not at the second, nothing changed;"
                        + " not at the third, a save of the profile; at the fourth, another working directory chosen; not"
                        + " at the fifth or sixth, another process holding it; at the seventh, the hold gone; not at the"
                        + " eighth, the window's own command running; at the ninth, it ended; and not at the tenth",
                () -> assertThat(read).containsExactly(true, false, false, true, false, false, true, false, true, false));
    }

    /** What one look's plan reads of the working directory: the ending, the next invocation's file and the files. */
    private record Reads(boolean ending, boolean next, boolean files) {
    }

    @Test
    @Story("The window reads the working directory as often as it must and no more")
    @DisplayName("Choosing another working directory and then the first again, between two readings, reads the first again as a choice")
    void aChoiceThatReturnsBetweenTwoLooksToTheFolderLastLookedAtIsAChoice(@TempDir Path folder) throws Exception {
        Path first = Files.createDirectories(folder.resolve("first"));
        LookRules rules = new LookRules();

        List<Reads> read = new ArrayList<>();
        read.add(reads(rules.next(asked(folder, 1, first, 0, 0), NO_CHILD, NOBODY)));
        read.add(reads(rules.next(asked(folder, 1, first, 0, 0), NO_CHILD, NOBODY)));
        // the second working directory chosen, then the first again, both between this look and the last
        read.add(reads(rules.next(asked(folder, 3, first, 0, 2), NO_CHILD, NOBODY)));
        read.add(reads(rules.next(asked(folder, 3, first, 0, 2), NO_CHILD, NOBODY)));

        claim("over four looks at the same working directory, the ending, the next invocation's file and the profile are"
                        + " read at the first, as the window opens; not at the second; all three at the third, another"
                        + " working directory having been chosen and then this one again since the second; and none at"
                        + " the fourth",
                () -> assertThat(read).containsExactly(new Reads(true, true, true), new Reads(false, false, false),
                        new Reads(true, true, true), new Reads(false, false, false)));
    }

    private static Reads reads(LookRules.Plan plan) {
        return new Reads(plan.readsTheEnding(), plan.readsTheNextInvocation(), plan.readsTheFiles());
    }

    /**
     * What a look is asked: the act {@code act}, the working directory {@code working}, the files asked
     * {@code filesAsked} times and a working directory chosen {@code choices} times.
     */
    private static Snapshot.Asked asked(Path folder, long act, Path working, long filesAsked, long choices) {
        Path corpus = folder.resolve("corpus");
        return new Snapshot.Asked(act, Optional.of(working), Optional.of(corpus), corpus.toString(), working.toString(),
                "", INTERVAL, filesAsked, choices, Snapshot.Opened.NONE);
    }

    /** The look at the window's child {@code pid}, started and running. */
    private static ControlPanelState.Look running(long pid) {
        return new ControlPanelState.Look(Optional.empty(), true, Optional.of(new ControlPanelState.Watched(pid, STARTED)),
                "vespera run", new Child.Held(0, List.of()));
    }

    /** The look at the window's child {@code pid}, ended as {@link #ITS_ENDING}. */
    private static ControlPanelState.Look ended(long pid) {
        return new ControlPanelState.Look(Optional.of(ITS_ENDING), true,
                Optional.of(new ControlPanelState.Watched(pid, STARTED)), "vespera run", new Child.Held(0, List.of()));
    }
}
