package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.corpus.Walk;
import io.algernon.vespera.engine.deliverable.Deliverable;
import io.algernon.vespera.engine.embedding.LabelQuestion;
import io.algernon.vespera.engine.embedding.RelevanceLabeller;
import io.algernon.vespera.engine.profile.Profile;
import io.algernon.vespera.engine.profile.ProfileFixture;
import io.algernon.vespera.engine.profile.ProfileStore;
import io.algernon.vespera.engine.profile.ProfileValue;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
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
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * One {@code vespera run} over a profile that names the seed folder and no value an invocation stops for, ending with
 * the deliverable (ADR-455 sections 1, 3, 4, 5 and 8): the boilerplate floor computed off stage 3's rows, the labels
 * set by the local labeller and the relevance floor by the rule over them, and the approval {@code auto}, each written
 * into the profile marked as computed; and a value the operator wrote used as written.
 *
 * <p>The labeller is a scripted double that says relevant to every document it is asked about. No test here reaches a
 * model. The embedding model is named, as every whole-job test names it, because the scripted serving runtime answers
 * for that model alone: it is a value that ships with a default, not one an invocation stops for.
 */
@CascadeSliceTest
@Import({
    SeedScriptedExtractionBeans.class,
    AutoLabelling.class,
    AnInvocationGivenNoValueEndsWithTheDeliverableInvocationTest.Beans.class
})
@Epic("Pipeline")
@Feature("Values computed when not given")
@Link(name = "ADR-455", url = Adr.AN_INVOCATION_COMPUTES_EACH_VALUE_IT_IS_NOT_GIVEN, type = "adr")
@Link(name = "ADR-197", url = Adr.A_LOCAL_MODEL_LABELS_AND_THE_FLOOR_IS_A_RULE, type = "adr")
@Link(name = "ADR-317", url = Adr.AN_APPROVAL_OF_AUTO_OPENS_THE_GATE_ON_EVERY_ARRANGEMENT, type = "adr")
class AnInvocationGivenNoValueEndsWithTheDeliverableInvocationTest {

    /** What every provenance Vespera writes over a value it computed opens with. */
    private static final String COMPUTED = "computed by Vespera";

    /** The standing approval that opens generation on whatever arrangement the invocation arrives at. */
    private static final String AUTO = "auto";

    /** How much every call in this class may read, stated so the profile cannot carry another's. */
    private static final String THE_READING_WINDOW = "4096";

    /** A boilerplate floor the operator wrote, and why: 1.0 marks no passage this small corpus repeats. */
    private static final String THE_OPERATORS_FLOOR = "1.0";
    private static final String THE_OPERATORS_WORDS = "set by the operator: nothing here is a template";

    /** The documents the corpus holds, so that the deliverable has something to list. */
    private static final String WHAT_A_CORPUS_DOCUMENT_SAYS = "a corpus document";
    private static final String WHAT_THE_OTHER_CORPUS_DOCUMENT_SAYS = "a second corpus document";

    /** One piece of writing over this corpus, and one tree named after it. */
    private static final int ONE_GENERATION_RUN = 1;

    private static final String THE_LABELLER = "scripted-labeller";

    @TestConfiguration
    static class Beans {
        /** A local labeller that may be used, and says every document it is asked about is relevant. */
        @Bean
        RelevanceLabeller scriptedLabeller() {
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
                    return Optional.of(true);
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
    void forgetWhatAnEarlierClassScripted() {
        GenerationScriptedBeans.forgetScriptedAnswers();
    }

    @AfterEach
    void forgetWhatWasScripted() {
        GenerationScriptedBeans.forgetScriptedAnswers();
    }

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
    @Story("A run given no value goes from the archive to the finished pages in one go")
    @DisplayName("One run over a profile naming only the seed folder ends with the finished pages, every value it needed computed and written down")
    void anInvocationGivenNoValueEndsWithTheDeliverable(@TempDir Path root, @TempDir Path seeds) throws IOException {
        aCorpus(root, seeds);
        profileStore.save(theSeedFolderAlone(seeds).build());

        cli.run("run", root.toString());

        Profile after = profileStore.load();
        List<String> generations = generationRuns(root);
        claim("the run ends as a run that finished ends, with exit code 0",
                () -> assertThat(cli.getExitCode()).isZero());
        claim("it wrote the finished pages: " + ONE_GENERATION_RUN + " piece of writing over this archive, its index"
                        + " on disk",
                () -> {
                    assertThat(generations).hasSize(ONE_GENERATION_RUN);
                    assertThat(workingDirectory.resolve(Deliverable.DIRECTORY_NAME).resolve(generations.getFirst())
                            .resolve(Deliverable.INDEX_FILE_NAME)).isRegularFile();
                });
        claim("the repeated-text floor, the relevance cut-off and the approval each stand in the profile, each with a"
                        + " reason saying it was computed",
                () -> assertThat(List.<ProfileValue>of(after.boilerplateDocumentFrequencyFloor(),
                                after.relevanceScoreFloor(), after.arrangementApproved()))
                        .allSatisfy(value -> {
                            assertThat(value.isSet()).isTrue();
                            assertThat(value.provenance()).startsWith(COMPUTED);
                        }));
        claim("the approval is the standing one, so every grouping is written over unread",
                () -> assertThat(after.arrangementApproved().value()).isEqualTo(AUTO));
        claim("and the last line names each value computed",
                () -> assertThat(theClosingLine()).contains("Vespera computed")
                        .contains("boilerplateDocumentFrequencyFloor")
                        .contains("relevanceScoreFloor")
                        .contains("arrangementApproved " + AUTO));
    }

    @Test
    @Story("A value the operator set always wins")
    @DisplayName("A repeated-text floor the operator wrote is used as written, and the run still ends with the finished pages")
    void aValueTheOperatorSetIsUsedAndNotComputed(@TempDir Path root, @TempDir Path seeds) throws IOException {
        aCorpus(root, seeds);
        profileStore.save(theSeedFolderAlone(seeds)
                .boilerplateDocumentFrequencyFloor(THE_OPERATORS_FLOOR, THE_OPERATORS_WORDS)
                .build());

        cli.run("run", root.toString());

        Profile after = profileStore.load();
        List<String> floorsUsed = new RunsOver(jdbcTemplate, root).configConsumed("content-redundancy").stream()
                .map(config -> YAMLMapper.builder().build().readTree(config)
                        .path("boilerplateDocumentFrequencyFloor").asString())
                .toList();
        claim("the floor in the profile is the operator's " + THE_OPERATORS_FLOOR + ", with the operator's reason",
                () -> {
                    assertThat(after.boilerplateDocumentFrequencyFloor().value()).isEqualTo(THE_OPERATORS_FLOOR);
                    assertThat(after.boilerplateDocumentFrequencyFloor().provenance()).isEqualTo(THE_OPERATORS_WORDS);
                });
        claim("and the deduplication was done under it, the one run of it over this archive",
                () -> assertThat(floorsUsed).containsExactly(THE_OPERATORS_FLOOR));
        claim("and the run still went on to write the finished pages",
                () -> assertThat(generationRuns(root)).hasSize(ONE_GENERATION_RUN));
    }

    /** Two documents and an exemplar. */
    private static void aCorpus(Path root, Path seeds) throws IOException {
        Files.writeString(root.resolve("corpus.txt"), WHAT_A_CORPUS_DOCUMENT_SAYS);
        Files.writeString(root.resolve("another-corpus-document.txt"), WHAT_THE_OTHER_CORPUS_DOCUMENT_SAYS);
        Files.writeString(seeds.resolve("seed.txt"), "a seed document");
    }

    /**
     * A profile naming the seed folder, and none of the four values an invocation used to stop for: the embedding model
     * and the reading window are named as every whole-job test names them, and the conversion floor is left as the
     * working directory holds it.
     */
    private ProfileFixture theSeedFolderAlone(Path seeds) {
        return ProfileFixture.profile()
                .seedFolder(seeds.toString(), "set by this test")
                .degenerateOutputConfidenceFloor(profileStore.load().degenerateOutputConfidenceFloor())
                .embeddingModel(EveryGateOpen.EMBEDDING_MODEL, "set by this test, so the scripted runtime answers")
                .generationContextWindow(THE_READING_WINDOW, "set by this test, so every test here reads alike");
    }

    /** The last line the invocation wrote for an operator that does not start Report: , which is its closing line. */
    private String theClosingLine() {
        List<String> lines = operatorLines.list.stream().map(ILoggingEvent::getFormattedMessage)
                .filter(line -> !line.startsWith("Report: ")).toList();
        return lines.getLast();
    }

    /** Every generation run over {@code root}'s walks, oldest first, scoped to this test's own archive. */
    private List<String> generationRuns(Path root) {
        return jdbcTemplate.queryForList(
                "SELECT r.id FROM run r JOIN walk w ON w.id = r.walk_id WHERE r.stage = ? AND w.root = ? ORDER BY r.rowid",
                String.class,
                "generation",
                Walk.canonicalRoot(root).toString());
    }
}
