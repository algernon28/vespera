package io.algernon.vespera.ui;

import java.util.Set;
import java.util.stream.Collectors;

/** The live threads of one name, by identity, for a test that asks what a cockpit started and what it left running. */
final class ClockThreads {

    private ClockThreads() {
    }

    /** Every thread alive now that is named {@code name}. */
    static Set<Thread> alive(String name) {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(thread -> name.equals(thread.getName()) && thread.isAlive())
                .collect(Collectors.toUnmodifiableSet());
    }
}
