package io.algernon.vespera.ui;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A cockpit drawn on no stage, for a test that looks at the layout, holds the reading thread from the moment it is built
 * (ADR-469 §1) and nothing else hides it; closing it, which a try-with-resources does, stops that thread.
 */
@Epic("Operation")
@Feature("The control panel")
@Issue("985")
@Link(name = "ADR-469", url = Adr.THE_WINDOW_READS_ON_A_THREAD_OF_ITS_OWN_AND_ITS_TOOLKITS_THREAD_ONLY_DRAWS, type = "adr")
class ACockpitDrawnOnNoStageIsClosedWithItsTestTest {

    @TempDir
    static Path temporary;

    @Test
    @Story("The reading thread ends with the window")
    @DisplayName("No reading thread outlives a cockpit drawn on no stage and closed")
    void noReadingThreadOutlivesACockpitDrawnOnNoStageAndClosed() throws Exception {
        long before = readingThreads();
        AtomicReference<Long> whileOpen = new AtomicReference<>();
        HeadlessToolkit.onTheToolkit(() -> {
            try (Cockpit cockpit = ControlPanelWindow.drawn(new ControlPanelState(
                    new ChildRuntime(temporary.resolve("java"), temporary.resolve("vespera.jar")),
                    temporary.resolve("launch-values.properties"),
                    temporary.resolve("corpus-root-locks"),
                    "tester"))) {
                whileOpen.set(readingThreads());
                return cockpit.root();
            }
        });
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (readingThreads() > before && System.nanoTime() < deadline) {
            Thread.sleep(50);
        }

        claim("the cockpit reads on a thread of its own while it is open, so the count below reads something",
                () -> assertThat(whileOpen.get()).isGreaterThan(before));
        claim("and none of that cockpit's threads is left once it is closed",
                () -> assertThat(readingThreads()).as("reading threads after the close").isLessThanOrEqualTo(before));
    }

    private static long readingThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(thread -> ReadingClock.THREAD.equals(thread.getName()) && thread.isAlive())
                .count();
    }
}
