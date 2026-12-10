package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.profile.ProfileStore;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.EmbeddingResponseMetadata;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * ADR-467 §2 and §5 and ADR-478 §2, §3 and §7, end to end: what embedding scoring's step tells {@code CharactersEmbedded}
 * as it chunks, embeds and finishes each occurrence, and {@code TokensEmbedded} as each chunk's call returns the tokens
 * the runtime reported; that a step run again after one that did not finish counts both from nothing; and that once it
 * has finished, its frozen chart's last point and the report's count and total of it are its tokens. A corpus of one
 * survivor whose conversion the chunker cuts in two, and one usable seed of one chunk.
 *
 * <p>At each call to the embedding model made on embedding scoring's thread, the scripted model reads what both measures
 * have reached under the step bound to that thread, as the sampler would at a reading there: before the chunk it is
 * asked for is counted. Every answer reports {@link #TOKENS_A_CALL} tokens. In the first invocation the model fails the
 * call for the survivor's second chunk, so the step fails and records no completion, the survivor's first chunk stored;
 * the second invocation runs the step whole.
 */
@CascadeSliceTest
@Import({SeedScriptedExtractionBeans.class, EmbeddingScoringCountsTheCharactersOfWhatItEmbedsInvocationTest.Beans.class})
@Epic("Operation")
@Feature("The control panel")
@Issue("975")
@Link(name = "ADR-467", url = Adr.EMBEDDING_SCORINGS_DONE_IS_THE_CHARACTERS_IT_HAS_EMBEDDED, type = "adr")
@Link(name = "ADR-478", url = Adr.EMBEDDING_SCORINGS_CHART_COUNTS_THE_TOKENS_THE_RUNTIME_REPORTED, type = "adr")
class EmbeddingScoringCountsTheCharactersOfWhatItEmbedsInvocationTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** How many components each vector the scripted model answers has. */
    private static final int DIMENSION = 8;

    /** The call to the model the first invocation fails: the survivor's second chunk. */
    private static final int THE_CALL_THAT_FAILS = 2;

    /** How many chunks the chunker cuts the survivor's conversion into. */
    private static final long THE_SURVIVORS_CHUNKS = 2;

    /** The tokens the scripted model reports for every call it answers. */
    private static final int TOKENS_A_CALL = 7;

    /** The chunks the second invocation embeds: the survivor's two and the seed's one. */
    private static final int CHUNKS_IN_ALL = 3;

    /**
     * What the measure had reached at each call the model was asked on embedding scoring's thread, in the invocation
     * {@link #invocation} names, null where it held nothing. Static, as the bean is built once for the context.
     */
    private static final List<List<StageProgress.Reached>> READINGS = Collections.synchronizedList(new ArrayList<>());

    /** What the tokens' measure had reached at each of the same calls, null where it held nothing. */
    private static final List<List<Long>> TOKEN_READINGS = Collections.synchronizedList(new ArrayList<>());

    /** Whether the model fails {@link #THE_CALL_THAT_FAILS} in the invocation running. */
    private static volatile boolean failing;

    private static volatile int callsInTheInvocation;

    /** A model that reads the measure at each call on embedding scoring's thread, and fails the one scripted. */
    @TestConfiguration
    static class Beans {

        @Bean
        @Primary
        EmbeddingModel aModelThatReadsTheMeasureAtEachCall() {
            return new EmbeddingModel() {
                @Override
                public EmbeddingResponse call(EmbeddingRequest request) {
                    StepContext context = StepSynchronizationManager.getContext();
                    if (context != null
                            && StepNames.EMBEDDING_SCORING.equals(context.getStepExecution().getStepName())) {
                        READINGS.getLast().add(CharactersEmbedded.reachedBy(context.getStepExecution()));
                        TOKEN_READINGS.getLast().add(TokensEmbedded.reachedBy(context.getStepExecution()));
                        callsInTheInvocation++;
                        if (failing && callsInTheInvocation == THE_CALL_THAT_FAILS) {
                            throw new IllegalStateException("the scripted model fails the survivor's second chunk");
                        }
                    }
                    float[] ones = new float[DIMENSION];
                    Arrays.fill(ones, 1f);
                    return new EmbeddingResponse(List.of(new Embedding(ones, 0)),
                            new EmbeddingResponseMetadata("a-scripted-model", new DefaultUsage(TOKENS_A_CALL, 0)));
                }

                @Override
                public float[] embed(Document document) {
                    throw new UnsupportedOperationException("not used by this fixture");
                }
            };
        }
    }

    @TempDir
    static Path workingDirectory;

    @TempDir
    static Path root;

    @TempDir
    static Path seeds;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("vespera.working-dir", workingDirectory::toString);
    }

    @Autowired
    private VesperaCli cli;

    @Autowired
    private ProfileStore profileStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void theRuntimeServesEveryModel() {
        EmbeddingScriptedBeans.servesEveryModel();
    }

    @Test
    @Story("The window shows how each step has gone")
    @DisplayName("Embedding scoring's characters and tokens move with each chunk it embeds, an invocation after one that did not finish it counts both from nothing, and once it has finished its tokens are its count")
    void eachChunkMovesDoneAndARunAgainCountsFromZero() throws IOException {
        Files.writeString(root.resolve(SeedScriptedExtractionBeans.TWO_CHUNKS_OF_TEXT), "a document of two chunks");
        Files.writeString(seeds.resolve("seed.txt"), "a seed document");
        EveryGateOpen.throughStageFiveWithTheFloorSet(profileStore, seeds);

        invocation(true);
        int theFirstsExit = cli.getExitCode();
        invocation(false);
        int theSecondsExit = cli.getExitCode();

        long survivor = lettersAndDigitsUnder("extraction");
        long seed = lettersAndDigitsUnder("seed-measurement");
        long total = survivor + seed;
        long half = survivor / THE_SURVIVORS_CHUNKS;
        claim("the first invocation failed, the model failing the survivor's second chunk, and the second succeeded",
                () -> {
                    assertThat(theFirstsExit).as("the first's exit code").isNotZero();
                    assertThat(theSecondsExit).as("the second's exit code").isZero();
                });
        claim("in the first invocation embedding scoring held no count as it sent the survivor's first chunk, and half"
                        + " the survivor's letters and digits, over the survivor's and the seed's, as it sent its second",
                () -> assertThat(READINGS.getFirst())
                        .containsExactly(null, new StageProgress.Reached(half, total)));
        claim("in the second it held no count as it sent the survivor's first chunk again, the one stored before counted"
                        + " for nothing, then half the survivor's, then the survivor's whole as it sent the seed's one"
                        + " chunk, over the same total",
                () -> assertThat(READINGS.getLast()).containsExactly(
                        null, new StageProgress.Reached(half, total), new StageProgress.Reached(survivor, total)));
        claim("in the first invocation its tokens held nothing as it sent the survivor's first chunk, and that chunk's 7 as"
                        + " it sent its second; in the second nothing, 7 and 14, counted again from nothing",
                () -> {
                    assertThat(TOKEN_READINGS.getFirst()).as("the first's").containsExactly(null, (long) TOKENS_A_CALL);
                    assertThat(TOKEN_READINGS.getLast()).as("the second's")
                            .containsExactly(null, (long) TOKENS_A_CALL, 2L * TOKENS_A_CALL);
                });
        JsonNode chart = JSON.readTree(Files.readString(
                workingDirectory.resolve("chart-step-" + StepNames.EMBEDDING_SCORING + ".json"), UTF_8));
        JsonNode progress = progressOf(StepNames.EMBEDDING_SCORING);
        long tokens = (long) CHUNKS_IN_ALL * TOKENS_A_CALL;
        claim("once the step ended, its frozen chart's last done and the report's count and total of it are the 21 tokens"
                        + " its three chunks were reported at in the second invocation, named as tokens",
                () -> {
                    assertThat(lastDoneOf(chart)).as("the chart's last done").isEqualTo((double) tokens);
                    assertThat(progress.get("done").asLong()).as("the report's count").isEqualTo(tokens);
                    assertThat(progress.get("total").asLong()).as("the report's total").isEqualTo(tokens);
                    assertThat(progress.path("doneUnit").isString() ? progress.path("doneUnit").asString() : null)
                            .as("the report's unit").isEqualTo("tokens");
                });
    }

    /** One {@code vespera run} of the corpus, its readings kept apart from the other's, failing as scripted. */
    private void invocation(boolean failingTheSecondChunk) {
        READINGS.add(Collections.synchronizedList(new ArrayList<>()));
        TOKEN_READINGS.add(Collections.synchronizedList(new ArrayList<>()));
        callsInTheInvocation = 0;
        failing = failingTheSecondChunk;
        try {
            cli.run("run", root.toString());
        } finally {
            failing = false;
        }
    }

    /** The letters and digits recorded for the one occurrence with a metrics row under a run of {@code stage}. */
    private long lettersAndDigitsUnder(String stage) {
        return jdbcTemplate.queryForObject(
                "SELECT m.alphanumeric_char_count FROM extraction_metric m JOIN run r ON r.id = m.run_id"
                        + " WHERE r.stage = ?",
                Long.class,
                stage);
    }

    private static double lastDoneOf(JsonNode chart) {
        for (JsonNode line : chart.path("lines")) {
            if ("done".equals(line.path("name").asString())) {
                JsonNode values = line.path("values");
                assertThat(values.size()).as("how many points the chart's done holds").isPositive();
                return values.get(values.size() - 1).asDouble();
            }
        }
        throw new AssertionError("the chart holds no done line: " + chart);
    }

    private JsonNode progressOf(String step) throws IOException {
        JsonNode report = JSON.readTree(Files.readString(workingDirectory.resolve(InvocationReport.FILE_NAME), UTF_8));
        for (JsonNode each : report.get("steps")) {
            if (each.get("name").asString().equals(step)) {
                JsonNode progress = each.get("progress");
                if (progress == null || progress.isNull()) {
                    throw new AssertionError("report.json gives step " + step + " no progress");
                }
                return progress;
            }
        }
        throw new AssertionError("report.json lists no step " + step);
    }
}
