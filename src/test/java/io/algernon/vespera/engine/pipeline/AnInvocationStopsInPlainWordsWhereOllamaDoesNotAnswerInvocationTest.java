package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.corpus.Walk;
import io.algernon.vespera.engine.embedding.LabelQuestion;
import io.algernon.vespera.engine.embedding.RelevanceLabeller;
import io.algernon.vespera.engine.profile.ProfileStore;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.io.Reader;
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.ResourceAccessException;

/**
 * Where the relevance cut-off cannot be computed because Ollama does not answer the local labeller, the invocation
 * stops there and says so in plain words: what it needs, why it could not compute it, and that running again carries
 * on from there (ADR-461 section 6). The file beside the closing line wants the cut-off, so that the control panel
 * outlines its row (ADR-294, ADR-461 section 7).
 *
 * <p>The boilerplate floor is the operator's, so that the one value this invocation is left to compute is the
 * relevance cut-off. The labeller is a scripted double that may be used, and whose every answer fails as Spring's
 * client fails on a refused connection. No test here reaches a model.
 */
@CascadeSliceTest
@Import({
    SeedScriptedExtractionBeans.class,
    AutoLabelling.class,
    AnInvocationStopsInPlainWordsWhereOllamaDoesNotAnswerInvocationTest.Beans.class
})
@Epic("Pipeline")
@Feature("Values computed when not given")
@Link(name = "ADR-461", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
@Link(name = "ADR-294", url = Adr.THE_CONTROL_PANEL_LEARNS_WHAT_THE_NEXT_INVOCATION_WANTS_FROM_A_FILE, type = "adr")
class AnInvocationStopsInPlainWordsWhereOllamaDoesNotAnswerInvocationTest {

    private static final String THE_LABELLER = "scripted-labeller";

    /** What Spring's client says of a connection Ollama refused, the cause beneath it the socket's. */
    private static final String OLLAMA_REFUSED = "I/O error on POST request for \"http://localhost:11434/api/chat\":"
            + " Connection refused";

    /** The value the stop wants: the relevance cut-off, which the operator can also set. */
    private static final String THE_CUT_OFF = "relevanceScoreFloor";

    @TestConfiguration
    static class Beans {
        /** A local labeller that may be used, and whose Ollama refuses every question. */
        @Bean
        RelevanceLabeller unansweredLabeller() {
            return new RelevanceLabeller() {
                @Override
                public String identity() {
                    return THE_LABELLER;
                }

                @Override
                public Optional<String> refusal() {
                    return Optional.empty();
                }

                @Override
                public Optional<Boolean> answer(LabelQuestion question) {
                    throw new ResourceAccessException(OLLAMA_REFUSED, new ConnectException("Connection refused"));
                }
            };
        }
    }

    @TempDir
    static Path workingDirectory;

    @DynamicPropertySource
    static void workingDirectory(DynamicPropertyRegistry registry) {
        registry.add("vespera.working-dir", workingDirectory::toString);
    }

    @Autowired
    private VesperaCli cli;

    @Autowired
    private ProfileStore profileStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ListAppender<ILoggingEvent> operatorLines;

    @BeforeEach
    void captureOperatorLines() {
        operatorLines = new ListAppender<>();
        operatorLines.start();
        ((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(OperatorLines.LOGGER_NAME)).addAppender(operatorLines);
    }

    @AfterEach
    void releaseOperatorLines() {
        ((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(OperatorLines.LOGGER_NAME))
                .detachAppender(operatorLines);
        operatorLines.stop();
    }

    @Test
    @Story("A run stops only where a value cannot be computed, and says so in plain words")
    @DisplayName("With Ollama not answering, the run stops before the finished pages, saying Ollama did not answer and that running again carries on")
    void theClosingLineSaysOllamaDidNotAnswerAndThatRunningAgainCarriesOn(@TempDir Path root, @TempDir Path seeds)
            throws IOException {
        Files.writeString(root.resolve("corpus.txt"), "a corpus document");
        Files.writeString(seeds.resolve("seed.txt"), "a seed document");
        // the seed folder, the operator's boilerplate floor and the embedding model; no cut-off and no approval
        EveryGateOpen.throughStageFive(profileStore, seeds);

        cli.run("run", root.toString());

        String closing = theClosingLine();
        Properties next = theNextInvocation();
        claim("the run ends as a stop for a value does, with exit code 0: nothing failed",
                () -> assertThat(cli.getExitCode()).isZero());
        claim("no finished pages were written, there being no cut-off to write them over",
                () -> assertThat(generationRuns(root)).isEmpty());
        claim("the last line says the cut-off could not be computed because Ollama did not answer, and that running"
                        + " again carries on from the relevance report",
                () -> assertThat(closing).contains("relevance cut-off could not be computed")
                        .contains("Ollama did not answer")
                        .contains("carries on from the relevance report"));
        claim("and holds none of the words a person new to the tool reads as a fault",
                () -> assertThat(closing).doesNotContainIgnoringCase("gate").doesNotContain("Next:"));
        claim("the file beside it names a run as what comes next, and the cut-off as the value wanted",
                () -> {
                    assertThat(next.getProperty("invocation")).isEqualTo("run");
                    assertThat(next.getProperty("wants")).isEqualTo(THE_CUT_OFF);
                });
    }

    /** The last line the invocation wrote for an operator that does not start Report: , which is its closing line. */
    private String theClosingLine() {
        List<String> lines = operatorLines.list.stream().map(ILoggingEvent::getFormattedMessage)
                .filter(line -> !line.startsWith("Report: ")).toList();
        return lines.getLast();
    }

    /** What {@code next-invocation.properties} beside the closing line holds. */
    private static Properties theNextInvocation() throws IOException {
        Properties next = new Properties();
        try (Reader reader = Files.newBufferedReader(
                workingDirectory.resolve(NextInvocationFile.FILE_NAME), StandardCharsets.UTF_8)) {
            next.load(reader);
        }
        return next;
    }

    /** Every generation run over {@code root}'s walks, scoped to this test's own archive. */
    private List<String> generationRuns(Path root) {
        return jdbcTemplate.queryForList(
                "SELECT r.id FROM run r JOIN walk w ON w.id = r.walk_id WHERE r.stage = ? AND w.root = ?",
                String.class,
                "generation",
                Walk.canonicalRoot(root).toString());
    }
}
