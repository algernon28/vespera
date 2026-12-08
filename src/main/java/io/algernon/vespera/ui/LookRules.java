package io.algernon.vespera.ui;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * The rules of the reader's looks (ADR-469 §5): look by look, what a look reads, from what it is asked and what the look
 * at the child and the holder lines found, holding what it must remember between looks. It names no JavaFX type and
 * reads no file: the folders it compares, it compares as text, as {@code Cockpit.sameFolder} does. The report is read as
 * an invocation is first watched, as the window's own child is seen ended, and otherwise once every
 * {@link Snapshot.Asked#intervalSeconds()} looks (ADR-362 §8); the ending only where what it is read for changed
 * (ADR-417 §2, ADR-460 §1); {@code next-invocation.properties} as the window opens, as another working directory is
 * chosen, as the child ends and as a hold of another process ends (ADR-404 §1, §5).
 */
final class LookRules {

    /** What the ending was read for while no working directory is chosen (ADR-436 §4); no path is it. */
    private static final String NONE_IS_CHOSEN = "\0no working directory is chosen";

    /**
     * What one look reads.
     *
     * @param watched the invocation watched, empty where none is
     * @param ownChild whether it is the window's own child
     * @param readsTheReport whether the report is read
     * @param readsTheEnding whether the ending is read
     * @param readsTheFiles whether the working directory's files are read
     * @param readsTheNextInvocation whether {@code next-invocation.properties} is read
     * @param readsTheRows whether the rows of the list, the reports written and the effective values are read, as the
     *        child ends
     */
    record Plan(Optional<ControlPanelState.Watched> watched, boolean ownChild, boolean readsTheReport,
            boolean readsTheEnding, boolean readsTheFiles, boolean readsTheNextInvocation, boolean readsTheRows,
            boolean readsTheCorpusFolders) {
    }

    /**
     * What the ending panel shows, as {@code Cockpit.showTheEnding} once decided it (ADR-469 §2): its kind, the working
     * directory it is for, whether that is a change from what the last look decided, the window's own child's ending
     * where it is the one to show, and the instant the window saw the child end.
     */
    record EndingCall(Snapshot.EndingReading.Kind kind, boolean changed, Optional<Path> folder, Ending own,
            Instant noticedAt) {
    }

    private EndingCall endingCall = new EndingCall(Snapshot.EndingReading.Kind.NONE_IS_CHOSEN, false, Optional.empty(),
            null, Instant.now());
    private Ending noticedEnding;
    private Instant noticedAt = Instant.now();

    /** What the last look decided the ending panel shows. */
    EndingCall endingCall() {
        return endingCall;
    }

    private boolean seen;
    private Optional<Path> lastFolder = Optional.empty();
    private long lastFilesAsked;
    private long lastChoices;
    private Optional<Path> lastCorpusRoot = Optional.empty();

    /** Who the report is read for, the looks since it was read, and the ending it was last read for. */
    private ControlPanelState.Watched watching;
    private int looksSinceProgress;
    private Ending reportedEnding;

    /** The ending the rows and the next invocation were last read for. */
    private Ending wantedFor;
    private Optional<Path> foreignHoldSeenOn = Optional.empty();

    /** The window's own child last seen, where it was started and whether its ending is still the last of the folder. */
    private long childSeenPid = -1;
    private Optional<Path> childFolder = Optional.empty();
    private boolean childIsStillTheLast;

    /** What the ending was last read for or cleared for (ADR-460 §7). */
    private boolean endingCleared;
    private Ending endingReadOf;
    private String endingReadFor;
    private String endingClearedFor;

    /** What the look asked is to read, given what it is asked and what the looks at the child and the holders found. */
    Plan next(Snapshot.Asked asked, ControlPanelState.Look child, ControlPanelState.HolderLook holders) {
        Optional<Path> folder = asked.workingDirectory();
        boolean first = !seen;
        seen = true;
        // a choice is the folder asked changing, or the count of choices moving: B then A between two looks is one (ADR-469 §3, §5)
        boolean chosen = first || !same(lastFolder, folder) || asked.choices() != lastChoices;
        boolean corpusRootChanged = first || !same(lastCorpusRoot, asked.corpusRoot());
        boolean filesAsked = asked.filesAsked() != lastFilesAsked;
        Optional<Ending> ending = child.ending();
        boolean runs = child.runs();
        Optional<ControlPanelState.Watched> ownChild = child.child();
        if (chosen && !(folder.isPresent() && childFolder.isPresent() && same(childFolder, folder))) {
            // the child's ending is shown only until another working directory is chosen (ADR-417 §2)
            childIsStillTheLast = false;
        }

        // the report (ADR-362 §8)
        boolean readsTheReport = false;
        boolean ownChildWatched = false;
        Optional<ControlPanelState.Watched> who = Optional.empty();
        if (folder.isPresent()) {
            boolean justEnded = ending.isPresent() && ending.get() != reportedEnding;
            ownChildWatched = ownChild.isPresent() && (runs || justEnded);
            who = ownChildWatched ? ownChild : holders.foreign();
            if (who.isEmpty()) {
                watching = null;
            } else {
                boolean fresh = !who.get().equals(watching);
                if (fresh) {
                    watching = who.get();
                    looksSinceProgress = asked.intervalSeconds();
                }
                if (!ownChildWatched) {
                    justEnded = false;
                }
                looksSinceProgress++;
                if (fresh || justEnded || looksSinceProgress >= asked.intervalSeconds()) {
                    readsTheReport = true;
                    looksSinceProgress = 0;
                    if (justEnded) {
                        reportedEnding = ending.get();
                    }
                }
            }
        }

        // the child ended: however it ended (ADR-404 §5)
        boolean childEnded = ending.isPresent() && ending.get() != wantedFor;
        if (childEnded) {
            wantedFor = ending.get();
        }

        // a hold of another process on the working directory chosen, and its end (ADR-404 §5)
        Optional<Long> ownPid = ownChild.map(ControlPanelState.Watched::pid);
        boolean foreignHold = holders.holders().workingDirectory().isPresent()
                && holders.foreign().filter(held -> !ownPid.equals(Optional.of(held.pid()))).isPresent();
        boolean foreignHoldEnded = false;
        if (foreignHold && folder.isPresent()) {
            foreignHoldSeenOn = folder;
            // another process held the working directory since: the child's ending is no longer its last (ADR-417 §2)
            childIsStillTheLast = false;
        } else {
            Optional<Path> seenOn = foreignHoldSeenOn;
            foreignHoldSeenOn = Optional.empty();
            foreignHoldEnded = seenOn.isPresent() && folder.isPresent() && same(seenOn, folder);
        }

        if (ending.isPresent() && ending.get() != noticedEnding) {
            noticedEnding = ending.get();
            noticedAt = Instant.now();
        }
        boolean readsTheEnding = readsTheEnding(folder, ending, runs, ownChild, holders, chosen);

        lastFolder = folder;
        lastFilesAsked = asked.filesAsked();
        lastChoices = asked.choices();
        lastCorpusRoot = asked.corpusRoot();
        boolean readsTheFiles = first || chosen || filesAsked;
        return new Plan(who, ownChildWatched, readsTheReport, readsTheEnding, readsTheFiles,
                first || chosen || childEnded || foreignHoldEnded, childEnded, readsTheFiles || corpusRootChanged);
    }

    /** Whether the ending is read: where what it is read for changed, never while an invocation runs or a hold stands (ADR-460 §1). */
    private boolean readsTheEnding(Optional<Path> folder, Optional<Ending> ending, boolean runs,
            Optional<ControlPanelState.Watched> ownChild, ControlPanelState.HolderLook holders, boolean chosen) {
        if (ownChild.isPresent() && ownChild.get().pid() != childSeenPid) {
            // a child this window started, seen as it runs or as it has ended: its ending is the last of the working directory now chosen
            childSeenPid = ownChild.get().pid();
            childFolder = folder;
            childIsStillTheLast = true;
        }
        if (folder.isEmpty() && !runs) {
            boolean changed = chosen || !(NONE_IS_CHOSEN.equals(endingReadFor) && !endingCleared);
            endingCleared = false;
            endingReadOf = null;
            endingReadFor = NONE_IS_CHOSEN;
            endingClearedFor = null;
            endingCall = new EndingCall(Snapshot.EndingReading.Kind.NONE_IS_CHOSEN, changed, Optional.empty(), null,
                    noticedAt);
            return false;
        }
        boolean cleared = runs || holders.holders().workingDirectory().isPresent() || folder.isEmpty();
        Ending own = !cleared && ending.isPresent() && childIsStillTheLast && same(childFolder, folder)
                ? ending.get() : null;
        String readFor = cleared ? null : named(folder.get());
        String clearedFor = cleared && folder.isPresent() ? named(folder.get()) : null;
        if (!chosen && cleared == endingCleared && own == endingReadOf && Objects.equals(readFor, endingReadFor)
                && Objects.equals(clearedFor, endingClearedFor)) {
            endingCall = new EndingCall(endingCall.kind(), false, endingCall.folder(), endingCall.own(), noticedAt);
            return false;
        }
        endingReadOf = own;
        endingReadFor = readFor;
        if (cleared) {
            endingCleared = true;
            endingClearedFor = clearedFor;
            endingCall = new EndingCall(Snapshot.EndingReading.Kind.CLEARED, true, folder, null, noticedAt);
            return false;
        }
        endingCleared = false;
        endingClearedFor = null;
        endingCall = new EndingCall(Snapshot.EndingReading.Kind.READ, true, folder, own, noticedAt);
        return true;
    }

    /** Whether both name a folder and it is the same one, compared absolute and normalized, ignoring case on Windows. */
    private static boolean same(Optional<Path> one, Optional<Path> other) {
        if (one.isEmpty() || other.isEmpty()) {
            return one.isEmpty() && other.isEmpty();
        }
        String was = named(one.get());
        String now = named(other.get());
        boolean windows = System.getProperty("os.name", "").startsWith("Windows");
        return windows ? was.equalsIgnoreCase(now) : was.equals(now);
    }

    private static String named(Path folder) {
        try {
            return folder.toAbsolutePath().normalize().toString();
        } catch (java.io.IOError | RuntimeException cannotBeHeld) {
            return folder.toString();
        }
    }
}
