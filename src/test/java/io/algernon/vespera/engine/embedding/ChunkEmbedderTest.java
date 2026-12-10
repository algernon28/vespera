package io.algernon.vespera.engine.embedding;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.manyTimes;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.EmbeddingResponseMetadata;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * A chunk is embedded under {@code truncate: false} and its vector stored keyed by the whole embedder
 * identity (ADR-084, ADR-085, ADR-091, #107) — never written over once a vector already exists under
 * that exact identity, and never silently truncated when the runtime rejects an input it cannot fit.
 *
 * <p>The vector cache is the real one against a real database, mirroring {@link
 * io.algernon.vespera.engine.extraction.HybridChunkerTest}'s own reasoning: a stubbed cache would make a hit
 * an assumption rather than a claim. The embedding runtime is a hand-written fake rather than a
 * MockRestServiceServer stub, because what is under test here is {@link ChunkEmbedder}'s own reaction
 * to a rejection — not the wire shape of a call Spring AI's own client already owns.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Epic("Embedding")
@Feature("Embedding a chunk")
@Issue("107")
@Link(name = "ADR-084", url = Adr.THE_EMBEDDING_MODEL_IS_A_PROFILE_GATE, type = "adr")
@Link(name = "ADR-085", url = Adr.VECTORS_LIVE_IN_SQLITE, type = "adr")
@Link(name = "ADR-091", url = Adr.THERE_IS_NO_TOKENIZER, type = "adr")
class ChunkEmbedderTest {

    /**
     * The tokens the scripted runtime adds to each input it evaluates beyond its words, as a model's opening and closing
     * tokens: an input of three words is reported as five tokens.
     */
    private static final int TOKENS_BEYOND_THE_WORDS = 2;

    private static final String CONTENT_HASH = "0".repeat(63) + "1";
    private static final String CHUNKER_IDENTITY = "docling-hybrid-chunker-v1";
    private static final String CHUNKING_RULE_IDENTITY = "words-512-v1";
    private static final String MODEL = "a-comparing-model:0.6b";
    private static final String DIGEST = "ac6da0dfba84a81fdbfbaf330198c33cd77c4cdfc53e8bc50eb581914a15621d";
    private static final String DTYPE = "Q4_K_M";

    private static final String TAGS_RESPONSE =
            """
            {"models": [{"name": "%s", "digest": "%s", "details": {"quantization_level": "%s"}}]}
            """
                    .formatted(MODEL, DIGEST, DTYPE);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @Story("A chunk's vector is stored under its whole embedder identity")
    @DisplayName("Embedding the same chunk under the same identity twice stores it once, and the first vector stands")
    void isIdempotentUnderOneIdentity() {
        WordCountEmbeddingModel model = new WordCountEmbeddingModel(Integer.MAX_VALUE);
        ChunkEmbedder embedder = ChunkEmbedderBeans.real(jdbcTemplate, model, ollamaClient());

        // The second call's text embeds to 2.0 where the first's embeds to 3.0, under the same identity, so
        // which vector stands says whether the stored one was written over.
        embedder.embed(CONTENT_HASH, CHUNKER_IDENTITY, CHUNKING_RULE_IDENTITY, 0, "three little words", MODEL);
        embedder.embed(CONTENT_HASH, CHUNKER_IDENTITY, CHUNKING_RULE_IDENTITY, 0, "two words", MODEL);

        claim(
                "a chunk already stored under the embedder identity this call would produce is not"
                        + " duplicated: one row stands",
                () -> assertThat(rowCount()).isEqualTo(1));
        claim(
                "and it is left alone rather than written over: the vector stored is the first call's 3.0,"
                        + " not the second's 2.0",
                () -> assertThat(storedVector()).containsExactly(3.0f));
    }

    @Test
    @Story("An input the runtime rejects is split and retried, never silently truncated")
    @DisplayName("A chunk the runtime refuses under truncate: false is split in half and the halves averaged")
    void splitsAndRetriesAChunkTheRuntimeRejects() {
        WordCountEmbeddingModel model = new WordCountEmbeddingModel(2);
        ChunkEmbedder embedder = ChunkEmbedderBeans.real(jdbcTemplate, model, ollamaClient());

        embedder.embed(CONTENT_HASH, CHUNKER_IDENTITY, CHUNKING_RULE_IDENTITY, 0, "one two three", MODEL);

        claim(
                "the rejected call is split and retried rather than the run failing, so exactly one"
                        + " vector still lands for this chunk's ordinal",
                () -> assertThat(rowCount()).isEqualTo(1));
        claim(
                "and the stored vector is the two halves' vectors averaged component-wise -- \"one\""
                        + " embeds to 1.0 and \"two three\" embeds to 2.0, so the average is 1.5 -- rather"
                        + " than either half alone or the whole rejected call's opening",
                () -> assertThat(storedVector()).containsExactly(1.5f));
    }

    /** ADR-478 §1: one call, its answer's {@code prompt_eval_count} returned as the chunk's tokens. */
    @Test
    @Issue("1008")
    @Link(name = "ADR-478", url = Adr.EMBEDDING_SCORINGS_CHART_COUNTS_THE_TOKENS_THE_RUNTIME_REPORTED, type = "adr")
    @Story("A chunk's tokens are what the runtime reported for it")
    @DisplayName("Embedding a chunk returns the tokens the runtime reported for it")
    void aChunksTokensAreWhatTheRuntimeReportedForIt() {
        WordCountEmbeddingModel model = WordCountEmbeddingModel.reportingTokens(Integer.MAX_VALUE);
        ChunkEmbedder embedder = ChunkEmbedderBeans.real(jdbcTemplate, model, ollamaClient());

        long tokens = embedder.embed(CONTENT_HASH, CHUNKER_IDENTITY, CHUNKING_RULE_IDENTITY, 0, "three little words", MODEL);

        claim("the chunk of three words, which the runtime reports as its three words and the "
                        + TOKENS_BEYOND_THE_WORDS + " tokens it adds to each input, counts 5 tokens",
                () -> assertThat(tokens).isEqualTo(3 + TOKENS_BEYOND_THE_WORDS));
        claim("and its vector is stored as before, one row", () -> assertThat(rowCount()).isEqualTo(1));
    }

    /** ADR-478 §1, with ADR-144: a chunk refused as too long counts the tokens of its pieces' calls, summed. */
    @Test
    @Issue("1008")
    @Link(name = "ADR-478", url = Adr.EMBEDDING_SCORINGS_CHART_COUNTS_THE_TOKENS_THE_RUNTIME_REPORTED, type = "adr")
    @Link(name = "ADR-144", url = Adr.A_REFUSED_CHUNK_SPLITS_UNTIL_IT_FITS, type = "adr")
    @Story("A chunk's tokens are what the runtime reported for it")
    @DisplayName("A chunk the runtime refuses as too long and that is split counts the tokens of its pieces, summed, and nothing of the call refused")
    void aChunkRefusedAndSplitCountsItsPiecesTokensSummed() {
        WordCountEmbeddingModel model = WordCountEmbeddingModel.reportingTokens(2);
        ChunkEmbedder embedder = ChunkEmbedderBeans.real(jdbcTemplate, model, ollamaClient());

        long tokens = embedder.embed(CONTENT_HASH, CHUNKER_IDENTITY, CHUNKING_RULE_IDENTITY, 0, "one two three", MODEL);

        claim("the runtime refused the three words and took the two pieces they were split into, \"one\" and"
                        + " \"two three\"",
                () -> assertThat(model.accepted()).containsExactly("one", "two three"));
        claim("the chunk counts the pieces' tokens summed, 1 + " + TOKENS_BEYOND_THE_WORDS + " and 2 + "
                        + TOKENS_BEYOND_THE_WORDS + ", 7, and nothing of the call refused, which carried no answer",
                () -> assertThat(tokens).isEqualTo(1 + TOKENS_BEYOND_THE_WORDS + 2 + TOKENS_BEYOND_THE_WORDS));
    }

    /** ADR-478 §1 and §6: a runtime whose answers carry no count gives the chunk no tokens. */
    @Test
    @Issue("1008")
    @Link(name = "ADR-478", url = Adr.EMBEDDING_SCORINGS_CHART_COUNTS_THE_TOKENS_THE_RUNTIME_REPORTED, type = "adr")
    @Story("A chunk's tokens are what the runtime reported for it")
    @DisplayName("A chunk embedded by a runtime that reports no token count counts no tokens, and its vector is stored as before")
    void aRuntimeReportingNoTokensGivesNone() {
        WordCountEmbeddingModel model = new WordCountEmbeddingModel(Integer.MAX_VALUE);
        ChunkEmbedder embedder = ChunkEmbedderBeans.real(jdbcTemplate, model, ollamaClient());

        long tokens = embedder.embed(CONTENT_HASH, CHUNKER_IDENTITY, CHUNKING_RULE_IDENTITY, 0, "three little words", MODEL);

        claim("the runtime's answer carried no count, so the chunk counts none",
                () -> assertThat(tokens).isZero());
        claim("and its vector is stored as before, one row holding 3.0",
                () -> {
                    assertThat(rowCount()).as("the rows stored").isEqualTo(1);
                    assertThat(storedVector()).as("the vector stored").containsExactly(3.0f);
                });
    }

    private OllamaClient ollamaClient() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ollama.example");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(manyTimes(), requestTo("http://ollama.example/api/tags"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(TAGS_RESPONSE, MediaType.APPLICATION_JSON));
        return new OllamaClient(builder.build());
    }

    private long rowCount() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM vector", Long.class);
        return count == null ? 0 : count;
    }

    private float[] storedVector() {
        byte[] blob = jdbcTemplate.queryForObject("SELECT embedding FROM vector", byte[].class);
        ByteBuffer buffer = ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN);
        float[] vector = new float[blob.length / Float.BYTES];
        for (int i = 0; i < vector.length; i++) {
            vector[i] = buffer.getFloat();
        }
        return vector;
    }

    /**
     * Embeds any text to a single-component vector holding its word count, so the test can tell which
     * half a stored value came from without a real embedding model — and refuses (as the runtime does
     * under {@code truncate: false}) any input wider than {@code maxWords} words or {@code maxCharacters}
     * characters, with the message Ollama itself returns. Or it refuses everything with {@code
     * refusal}, standing in for a runtime refusing for a reason other than length.
     */
    private static final class WordCountEmbeddingModel implements EmbeddingModel {

        /** Ollama's own words, as #272 recorded them. */
        private static final String TOO_LONG = "HTTP 400 - {\"error\":\"the input length exceeds the context length\"}";

        private final int maxWords;
        private final int maxCharacters;
        private final String refusal;

        /** Whether each answer carries a token count, its input's words and {@link #TOKENS_BEYOND_THE_WORDS} more. */
        private boolean reportsTokens;
        private final List<EmbeddingRequest> requests = new ArrayList<>();
        private final List<String> accepted = new ArrayList<>();

        WordCountEmbeddingModel(int maxWords) {
            this(maxWords, Integer.MAX_VALUE, null);
        }

        private WordCountEmbeddingModel(int maxWords, int maxCharacters, String refusal) {
            this.maxWords = maxWords;
            this.maxCharacters = maxCharacters;
            this.refusal = refusal;
        }

        static WordCountEmbeddingModel refusingMoreCharactersThan(int maxCharacters) {
            return new WordCountEmbeddingModel(Integer.MAX_VALUE, maxCharacters, null);
        }

        /** As {@link #WordCountEmbeddingModel(int)}, each answer reporting its input's words and two more as its tokens. */
        static WordCountEmbeddingModel reportingTokens(int maxWords) {
            WordCountEmbeddingModel model = new WordCountEmbeddingModel(maxWords);
            model.reportsTokens = true;
            return model;
        }

        static WordCountEmbeddingModel refusingEverythingWith(String refusal) {
            return new WordCountEmbeddingModel(Integer.MAX_VALUE, Integer.MAX_VALUE, refusal);
        }

        @Override
        public EmbeddingResponse call(EmbeddingRequest request) {
            requests.add(request);
            if (refusal != null) {
                throw new NonTransientAiException(refusal);
            }
            String text = request.getInstructions().get(0);
            int words = text.isBlank() ? 0 : text.trim().split("\\s+").length;
            if (words > maxWords || text.length() > maxCharacters) {
                throw new NonTransientAiException(TOO_LONG);
            }
            accepted.add(text);
            EmbeddingResponseMetadata metadata = reportsTokens
                    ? new EmbeddingResponseMetadata(MODEL, new DefaultUsage(words + TOKENS_BEYOND_THE_WORDS, 0))
                    : new EmbeddingResponseMetadata();
            return new EmbeddingResponse(List.of(new Embedding(new float[] {words}, 0)), metadata);
        }

        /** Every input the runtime took, in the order it took them. */
        List<String> accepted() {
            return accepted;
        }

        @Override
        public float[] embed(Document document) {
            throw new UnsupportedOperationException("not used by this test");
        }

        List<EmbeddingRequest> requests() {
            return requests;
        }
    }
}
