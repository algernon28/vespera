package io.algernon.vespera;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.cache.ContextCache;
import org.springframework.test.context.cache.ContextCacheUtils;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * The unit run's fork has a heap of its own, the same on every machine, and Spring's test support caches no more
 * contexts than the run was measured passing with (ADR-488 §1, §2). Each cached context strongly holds the class-file
 * metadata its bean factory parsed, so the cache's bound is what bounds the run's heap; surefire's {@code argLine}
 * states the heap, twice the 1 GB the whole run passed in.
 *
 * <p>The pom is read as written, not as Maven resolves it. The cache's bound is read as Spring's test support reads
 * it, in this JVM, so a {@code spring.properties} that leaves the class path's root, or is shadowed, fails here.
 */
@Epic("Architecture")
@Feature("The unit run's memory")
@Issue("1021")
@Link(name = "ADR-488", url = Adr.THE_UNIT_RUNS_HEAP_IS_STATED_AND_ITS_CONTEXT_CACHE_BOUNDED, type = "adr")
class TheUnitRunsHeapIsStatedAndItsContextCacheBoundedTest {

    private static final Path POM = Path.of("pom.xml");

    /** The plugin that runs the unit tests in one forked JVM. */
    private static final String THE_UNIT_RUNNER = "maven-surefire-plugin";

    /** The fork's heap: twice the 1 GB the whole unit run was measured passing in. */
    private static final String THE_HEAP = "-Xmx2g";

    /** The most test contexts the cache keeps: the bound the 1 GB run was measured under. */
    private static final int CACHED_CONTEXTS = 8;

    @Test
    @Story("The unit run fits the same heap on every machine")
    @DisplayName("The unit tests' JVM is started with a 2 GB heap, whatever the machine's memory")
    void theUnitRunsForkIsStartedWithATwoGigabyteHeap() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Element project = factory.newDocumentBuilder().parse(POM.toFile()).getDocumentElement();
        List<Element> runners = children(child(child(project, "build"), "plugins"), "plugin").stream()
                .filter(plugin -> THE_UNIT_RUNNER.equals(childText(plugin, "artifactId")))
                .toList();

        claim("the build configures the unit test runner once among its plugins",
                () -> assertThat(runners).hasSize(1));
        List<String> heapOptions = Arrays.stream(String.valueOf(childText(child(runners.getFirst(), "configuration"),
                        "argLine")).split("\\s+"))
                .filter(option -> option.startsWith("-Xmx") || option.startsWith("-XX:MaxHeapSize")
                        || option.startsWith("-XX:MaxRAMPercentage"))
                .toList();
        claim("the arguments its JVM starts with set the heap once, at 2 GB, rather than leave it to the machine's memory",
                () -> assertThat(heapOptions).containsExactly(THE_HEAP));
    }

    @Test
    @Story("The unit run fits the same heap on every machine")
    @DisplayName("The test contexts kept for reuse are at most eight, fewer than are kept by default")
    void theContextCacheKeepsAtMostEightContexts() {
        claim("the test support keeps at most eight contexts, fewer than it keeps by default",
                () -> assertThat(ContextCacheUtils.retrieveMaxCacheSize())
                        .isEqualTo(CACHED_CONTEXTS)
                        .isLessThan(ContextCache.DEFAULT_MAX_CONTEXT_CACHE_SIZE));
    }

    /** The one direct child of {@code parent} named {@code name}, or {@code null}. */
    private static Element child(Element parent, String name) {
        List<Element> named = children(parent, name);
        return named.isEmpty() ? null : named.getFirst();
    }

    /** Every direct child of {@code parent} named {@code name}, none where {@code parent} is {@code null}. */
    private static List<Element> children(Element parent, String name) {
        List<Element> named = new ArrayList<>();
        if (parent == null) {
            return named;
        }
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && element.getTagName().equals(name)) {
                named.add(element);
            }
        }
        return named;
    }

    /** The trimmed text of {@code parent}'s direct child {@code name}, or {@code null} where it has none. */
    private static String childText(Element parent, String name) {
        Element child = parent == null ? null : child(parent, name);
        return child == null ? null : child.getTextContent().strip();
    }
}
