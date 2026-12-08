package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * For a class whose tests draw a cockpit with {@code ControlPanelWindow.drawn}: fails the class when a thread
 * {@link ReadingClock#THREAD} that it started is still alive once its last test has ended, which is a cockpit one of its
 * sites never closed (ADR-469 §13). Threads alive before the class began, another class's, are not its own and are
 * left out by identity. A closed cockpit's thread ends within a moment of the close, so the check waits for it.
 */
final class NoCockpitDrawnForATestOutlivesItsClass implements BeforeAllCallback, AfterAllCallback {

    /** How long after the last test a closed cockpit's reading thread may take to end. */
    private static final Duration ENDS_WITHIN = Duration.ofSeconds(10);

    private static final Duration LOOK = Duration.ofMillis(50);

    private static final ExtensionContext.Namespace OURS = ExtensionContext.Namespace.create(
            NoCockpitDrawnForATestOutlivesItsClass.class);

    @Override
    public void beforeAll(ExtensionContext context) {
        context.getStore(OURS).put("before", ClockThreads.alive(ReadingClock.THREAD));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void afterAll(ExtensionContext context) throws InterruptedException {
        Set<Thread> before = context.getStore(OURS).get("before", Set.class);
        Set<Thread> left = leftSince(before);
        long deadline = System.nanoTime() + ENDS_WITHIN.toNanos();
        while (!left.isEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(LOOK.toMillis());
            left = leftSince(before);
        }
        Set<Thread> stillLeft = left;
        claim("no reading thread this class's cockpits started is alive after its last test: each cockpit drawn was closed",
                () -> assertThat(stillLeft).as("reading threads left by " + context.getRequiredTestClass().getSimpleName())
                        .isEmpty());
    }

    private static Set<Thread> leftSince(Set<Thread> before) {
        Set<Thread> left = new HashSet<>(ClockThreads.alive(ReadingClock.THREAD));
        left.removeAll(before);
        return left;
    }
}
