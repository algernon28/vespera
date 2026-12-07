package io.algernon.vespera;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * A compiler warning fails the build, in {@code src/main} and {@code src/test} alike, with every lint on but four
 * (ADR-463 §1, §2): the compiler plugin's own configuration shows warnings, fails on any, and turns on
 * {@code -Xlint:all} less {@code serial}, {@code classfile}, {@code try} and {@code dangling-doc-comments},
 * {@code processing} among those on; it names no annotation processor, so ADR-216 §2's removal stands.
 *
 * <p>The pom is read as written, not as Maven resolves it. That the compiler then fails on a warning is the
 * compiler's, held by every compile of the tree.
 */
@Epic("Architecture")
@Feature("Compiler warnings")
@Link(name = "ADR-463", url = Adr.A_COMPILER_WARNING_FAILS_THE_BUILD, type = "adr")
@Link(name = "ADR-216", url = Adr.NOTHING_SHIPS_THAT_NO_DECISION_REQUIRES_AND_NOTHING_CALLS, type = "adr")
class ACompilerWarningFailsTheBuildTest {

    private static final Path POM = Path.of("pom.xml");

    /** The plugin that compiles both trees. */
    private static final String THE_COMPILER = "maven-compiler-plugin";

    /** The lint argument's head: every lint the compiler knows, a later JDK's included. */
    private static final String EVERY_LINT = "-Xlint:all";

    /** The four lints ADR-463 §2 turns off, each for a reason of its own. */
    private static final List<String> THE_FOUR_OFF = List.of("serial", "classfile", "try", "dangling-doc-comments");

    @Test
    @Story("A compiler warning is met where it is written")
    @DisplayName("The compiler fails the build on any warning, in the code and the tests alike, with every lint on but four")
    void theCompilerFailsOnAnyWarningWithEveryLintOnButFour() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Element project = factory.newDocumentBuilder().parse(POM.toFile()).getDocumentElement();
        List<Element> compilers = children(child(child(project, "build"), "plugins"), "plugin").stream()
                .filter(plugin -> THE_COMPILER.equals(childText(plugin, "artifactId")))
                .toList();

        claim("the build configures the compiler plugin once among its plugins",
                () -> assertThat(compilers).hasSize(1));
        Element compiler = compilers.getFirst();
        Element configuration = child(compiler, "configuration");
        claim("the configuration is the plugin's own and no execution's, so it holds for the code and the tests alike",
                () -> assertThat(List.of(configuration != null, child(compiler, "executions") == null))
                        .containsExactly(true, true));
        claim("the compiler shows its warnings and fails the build on any one of them",
                () -> assertThat(List.of(String.valueOf(childText(configuration, "showWarnings")),
                                String.valueOf(childText(configuration, "failOnWarning"))))
                        .containsExactly("true", "true"));

        Element compilerArgs = child(configuration, "compilerArgs");
        List<String> lintArguments = children(compilerArgs, "arg").stream()
                .map(arg -> arg.getTextContent().strip())
                .filter(arg -> arg.startsWith("-Xlint"))
                .toList();
        claim("its arguments are added to the parent's, not put in their place",
                () -> assertThat(compilerArgs == null ? null : compilerArgs.getAttribute("combine.children"))
                        .isEqualTo("append"));
        claim("one argument sets the lints, and it turns every one of them on",
                () -> assertThat(lintArguments).singleElement().asString().startsWith(EVERY_LINT + ","));
        claim("the lints turned off are serial, classfile, try and dangling-doc-comments, and no other, processing"
                        + " staying on",
                () -> assertThat(lintsOff(lintArguments.getFirst())).containsExactlyInAnyOrderElementsOf(THE_FOUR_OFF));
        claim("the compiler names no annotation processor, so the block ADR-216 took out of the pom stays out",
                () -> assertThat(List.of(child(configuration, "annotationProcessorPaths") == null,
                                child(configuration, "annotationProcessors") == null))
                        .containsExactly(true, true));
    }

    /** The lints {@code argument} turns off: each comma-separated part after {@code all}, its minus taken away. */
    private static List<String> lintsOff(String argument) {
        List<String> parts = Arrays.asList(argument.substring(EVERY_LINT.length()).split(","));
        List<String> off = new ArrayList<>();
        for (String part : parts) {
            if (!part.isBlank()) {
                off.add(part.startsWith("-") ? part.substring(1) : "+" + part);
            }
        }
        return off;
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
