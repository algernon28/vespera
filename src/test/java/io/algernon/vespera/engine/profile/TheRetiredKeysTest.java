package io.algernon.vespera.engine.profile;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;

/**
 * The two keys the translation step read, {@code translationSimilarityFloor} and {@code preferredLanguages}, are
 * retired keys (ADR-392 §4): a profile naming either loads, every other answer read as written; where one holds a
 * value, the first load of the file in this process says so in one line at WARN and no later load says it again; one
 * left unset says nothing; and the next save writes neither. Any other name the profile does not have still fails the
 * load (ADR-120). A value written by hand as a sequence or a mapping holds a value where it has an entry, an empty one
 * being unset, and no shape of one key's value keeps the other from being named (ADR-453). A retired key written flat,
 * a scalar, a sequence or a mapping naming none of {@code value}, {@code provenance} and {@code measurement} directly
 * under its name, is judged as though it were its {@code value} (ADR-464).
 *
 * <p>Each test writes its own file in its own folder, since the line is written once per file in a process. Every
 * claim but the last fails while the profile has a component for either key, or while a load refuses them.
 */
@Epic("Census")
@Feature("Profile")
@Issue("771")
@Link(name = "ADR-392", url = Adr.VESPERA_FINDS_NO_TRANSLATION_SETS, type = "adr")
@Link(name = "ADR-453", url = Adr.A_RETIRED_KEYS_SEQUENCE_OR_MAPPING_HOLDS_A_VALUE_WHERE_IT_HAS_AN_ENTRY, type = "adr")
@Link(name = "ADR-464", url = Adr.A_RETIRED_KEY_WRITTEN_WITH_NO_VALUE_BENEATH_IT_IS_JUDGED_AS_ITS_VALUE, type = "adr")
@Link(name = "ADR-120", url = Adr.A_PROFILE_VALUE_IS_TYPED_AND_UNREADABLE_IS_A_THIRD_STATE, type = "adr")
class TheRetiredKeysTest {

    private static final String SIMILARITY_FLOOR = "translationSimilarityFloor";

    private static final String PREFERRED_LANGUAGES = "preferredLanguages";

    /** An answer of a key the profile still has, which loading and saving beside the retired keys must leave as written. */
    private static final String RELEVANCE_FLOOR = "0.42";

    private static final String RELEVANCE_FLOOR_PROVENANCE = "read off the labelling page";

    private static final String THE_OTHER_ANSWER = """
            relevanceScoreFloor:
              value: "0.42"
              provenance: read off the labelling page
            """;

    /** Both retired keys holding a value, the floor with the page pointer an earlier version wrote beside it. */
    private static final String BOTH_HOLDING_A_VALUE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: "0.93"
              provenance: read off the translations page
              measurement:
                source: translations.html
                refreshedAt: "2026-10-20T09:00:00Z"
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** The languages holding a value, and the floor unset beside it with a provenance and no value. */
    private static final String THE_LANGUAGES_ALONE_HOLDING_A_VALUE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: null
              provenance: left for later
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** Both retired keys present and unset: one with a provenance and no value, the other blank. */
    private static final String BOTH_UNSET = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: null
              provenance: left for later
            preferredLanguages:
              value: "  "
              provenance: null
            """;

    /** The languages holding a sequence of two, written by hand, and the floor unset beside them (ADR-453 section 1). */
    private static final String THE_LANGUAGES_AS_A_SEQUENCE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: null
              provenance: left for later
            preferredLanguages:
              value: [it, en]
              provenance: the languages to keep
            """;

    /** The floor holding a mapping of two, written by hand, and no languages (ADR-453 section 1). */
    private static final String THE_FLOOR_AS_A_MAPPING = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value:
                it: "0.93"
                en: "0.91"
              provenance: one floor for each language
            """;

    /** The floor holding one scalar, and the languages a sequence written as a block (ADR-453 section 2). */
    private static final String THE_FLOOR_AS_A_SCALAR_THE_LANGUAGES_AS_A_SEQUENCE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: "0.93"
              provenance: read off the translations page
            preferredLanguages:
              value:
                - it
                - en
              provenance: the languages to keep
            """;

    /** The floor holding an empty sequence, and the languages one scalar (ADR-453 sections 1 and 2). */
    private static final String THE_FLOOR_AN_EMPTY_SEQUENCE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: []
              provenance: left for later
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** The floor holding an empty mapping, and the languages one scalar (ADR-453 sections 1 and 2). */
    private static final String THE_FLOOR_AN_EMPTY_MAPPING = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: {}
              provenance: left for later
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** The floor holding infinity, a number to YAML that Jackson cannot read as one, and the languages one scalar (ADR-453 section 1). */
    private static final String THE_FLOOR_INFINITY = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: .inf
              provenance: no floor at all
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** The floor holding a sequence of not-a-number, and the languages one scalar (ADR-453 sections 1 and 2). */
    private static final String THE_FLOOR_A_SEQUENCE_OF_NOT_A_NUMBER = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: [.nan]
              provenance: no floor yet
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** The floor written flat as one number, nothing beneath it, and the languages held under a value (ADR-464 section 1). */
    private static final String THE_FLOOR_WRITTEN_FLAT_AS_A_NUMBER = THE_OTHER_ANSWER + """
            translationSimilarityFloor: 0.93
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** The floor held under a value, and the languages written flat as a sequence of two (ADR-464 section 1). */
    private static final String THE_LANGUAGES_WRITTEN_FLAT_AS_A_SEQUENCE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              value: "0.93"
              provenance: read off the translations page
            preferredLanguages: [it, en]
            """;

    /**
     * The floor written flat as a mapping of one floor for each language, naming none of a key's three fields, and the
     * languages held under a value (ADR-464 section 1).
     */
    private static final String THE_FLOOR_WRITTEN_FLAT_AS_A_MAPPING = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              it: "0.93"
              en: "0.91"
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** The floor written flat as an empty sequence, and the languages held under a value (ADR-464 section 1). */
    private static final String THE_FLOOR_WRITTEN_FLAT_AS_AN_EMPTY_SEQUENCE = THE_OTHER_ANSWER + """
            translationSimilarityFloor: []
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /**
     * The floor's block holding a provenance and no value, the form a key takes with its value absent, and the
     * languages held under a value (ADR-464 section 1).
     */
    private static final String THE_FLOOR_A_PROVENANCE_AND_NO_VALUE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              provenance: left for later
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /**
     * The floor's block holding a measurement and no value, the form a key takes with its value absent, and the
     * languages held under a value (ADR-464 section 1).
     */
    private static final String THE_FLOOR_A_MEASUREMENT_AND_NO_VALUE = THE_OTHER_ANSWER + """
            translationSimilarityFloor:
              measurement:
                source: translations.html
                refreshedAt: "2026-10-20T09:00:00Z"
            preferredLanguages:
              value: it, en
              provenance: the languages to keep
            """;

    /** A name one letter short of a retired key's, which is no key the profile has or had. */
    private static final String A_NAME_NO_PROFILE_HAS = THE_OTHER_ANSWER + """
            preferredLanguage:
              value: it, en
              provenance: the languages to keep
            """;

    @Test
    @Story("A profile written by an earlier version")
    @DisplayName("A profile naming the two keys an earlier version read loads, every other answer as written, and they are no keys of the profile")
    void aProfileNamingARetiredKeyLoadsWithEveryOtherAnswer(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), BOTH_HOLDING_A_VALUE);

        Throwable refusal = catchThrowable(store::load);

        claim("the file loads, though it names the similarity floor for copies in other languages and the languages"
                        + " preferred",
                () -> assertThat(refusal).isNull());
        claim("and the relevance floor beside them reads as written, its value and how it was arrived at",
                () -> {
                    NumericValue floor = store.load().relevanceScoreFloor();
                    assertThat(floor.value()).isEqualTo(RELEVANCE_FLOOR);
                    assertThat(floor.provenance()).isEqualTo(RELEVANCE_FLOOR_PROVENANCE);
                });
        claim("and neither name is a key the profile carries",
                () -> assertThat(ProfileKeys.everyKey()).doesNotContain(SIMILARITY_FLOOR, PREFERRED_LANGUAGES));
    }

    @Test
    @Story("A profile written by an earlier version")
    @DisplayName("Where both keys an earlier version read hold a value, the first load says so in one line naming both, and a second load says nothing more")
    void aRetiredKeyHoldingAValueIsToldOfInOneLineOnce(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), BOTH_HOLDING_A_VALUE);

        List<String> warned = warningsWhile(() -> {
            store.load();
            store.load();
        });

        claim("two loads of the file write one line at WARN, naming the file and both keys in the profile's order,"
                        + " saying they are no longer read since every copy in another language is kept, and that"
                        + " the next write of the profile leaves them out",
                () -> assertThat(warned).containsExactly(store.file() + " holds translationSimilarityFloor and"
                        + " preferredLanguages, which Vespera no longer reads, since every copy of a document in"
                        + " another language is now kept: they are ignored, and left out the next time Vespera"
                        + " writes the profile"));
    }

    @Test
    @Story("A profile written by an earlier version")
    @DisplayName("Where one of the two keys holds a value and the other is unset, the line names the one holding a value alone")
    void aRetiredKeyHoldingAValueIsNamedAloneBesideOneUnset(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_LANGUAGES_ALONE_HOLDING_A_VALUE);

        List<String> warned = warningsWhile(store::load);

        claim("the one line names the languages preferred alone, the floor holding no value",
                () -> assertThat(warned).containsExactly(store.file() + " holds preferredLanguages, which Vespera"
                        + " no longer reads, since every copy of a document in another language is now kept: it is"
                        + " ignored, and left out the next time Vespera writes the profile"));
    }

    @Test
    @Story("A profile written by an earlier version")
    @DisplayName("Where neither key an earlier version read holds a value, the profile loads without a word")
    void aRetiredKeyLeftUnsetPassesSilently(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), BOTH_UNSET);

        List<String> warned = warningsWhile(store::load);

        claim("a key with no value, though it states how it was arrived at, and a key whose value is blank, write no"
                        + " line",
                () -> assertThat(warned).isEmpty());
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("949")
    @DisplayName("A key an earlier version read whose value is a sequence with an entry holds a value, and the line names it")
    void aRetiredKeyHoldingASequenceWithAnEntryIsNamed(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_LANGUAGES_AS_A_SEQUENCE);

        List<String> warned = warningsWhile(store::load);

        claim("the languages preferred, written as the sequence [it, en], are named in the one line, the floor holding"
                        + " no value",
                () -> assertThat(warned).containsExactly(theLineNaming(store, PREFERRED_LANGUAGES, "it is")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("949")
    @DisplayName("A key an earlier version read whose value is a mapping with an entry holds a value, and the line names it")
    void aRetiredKeyHoldingAMappingWithAnEntryIsNamed(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_AS_A_MAPPING);

        List<String> warned = warningsWhile(store::load);

        claim("the similarity floor, written as a mapping of one floor for each language, is named in the one line",
                () -> assertThat(warned).containsExactly(theLineNaming(store, SIMILARITY_FLOOR, "it is")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("949")
    @DisplayName("Where one key an earlier version read holds a sequence and the other a scalar, the one line names both")
    void aKeyHoldingASequenceIsNamedBesideTheOtherHoldingAScalar(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_AS_A_SCALAR_THE_LANGUAGES_AS_A_SEQUENCE);

        List<String> warned = warningsWhile(store::load);

        claim("the floor holding 0.93 and the languages holding a sequence are both named in the one line, in the"
                        + " profile's order, the sequence not keeping the floor from being named",
                () -> assertThat(warned).containsExactly(theLineNaming(store,
                        SIMILARITY_FLOOR + " and " + PREFERRED_LANGUAGES, "they are")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("949")
    @DisplayName("A key an earlier version read whose value is an empty sequence is unset, and the other holding a value is still named")
    void anEmptySequenceIsUnsetAndTheOtherKeyIsStillNamed(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_AN_EMPTY_SEQUENCE);

        List<String> warned = warningsWhile(store::load);

        claim("the one line names the languages preferred alone, the floor's [] holding nothing to be ignored",
                () -> assertThat(warned).containsExactly(theLineNaming(store, PREFERRED_LANGUAGES, "it is")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("949")
    @DisplayName("A key an earlier version read whose value is an empty mapping is unset, and the other holding a value is still named")
    void anEmptyMappingIsUnsetAndTheOtherKeyIsStillNamed(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_AN_EMPTY_MAPPING);

        List<String> warned = warningsWhile(store::load);

        claim("the one line names the languages preferred alone, the floor's {} holding nothing to be ignored",
                () -> assertThat(warned).containsExactly(theLineNaming(store, PREFERRED_LANGUAGES, "it is")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("949")
    @DisplayName("A key an earlier version read whose value is .inf, a number to YAML that Jackson cannot read as one, holds a value, and the line names it beside the other")
    void aNumberJacksonCannotReadIsNamedBesideTheOtherKey(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_INFINITY);

        List<String> warned = warningsWhile(store::load);

        claim("the floor holding .inf and the languages holding it, en are both named in the one line, in the"
                        + " profile's order, the floor's value not keeping either from being named",
                () -> assertThat(warned).containsExactly(theLineNaming(store,
                        SIMILARITY_FLOOR + " and " + PREFERRED_LANGUAGES, "they are")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("949")
    @DisplayName("A key an earlier version read whose value is the sequence [.nan] holds a value, and the line names it beside the other")
    void aSequenceOfANumberJacksonCannotReadIsNamedBesideTheOtherKey(@TempDir Path workingDirectory)
            throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_A_SEQUENCE_OF_NOT_A_NUMBER);

        List<String> warned = warningsWhile(store::load);

        claim("the floor holding [.nan] and the languages holding it, en are both named in the one line, in the"
                        + " profile's order, the floor's entry not keeping either from being named",
                () -> assertThat(warned).containsExactly(theLineNaming(store,
                        SIMILARITY_FLOOR + " and " + PREFERRED_LANGUAGES, "they are")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("967")
    @DisplayName("A key an earlier version read, written as one number with no value beneath it, holds a value, and the line names it beside the other")
    void aRetiredKeyWrittenFlatAsAScalarIsNamedBesideTheOther(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_WRITTEN_FLAT_AS_A_NUMBER);

        List<String> warned = warningsWhile(store::load);

        claim("the floor written as 0.93 directly after its name and the languages holding it, en beneath a value are"
                        + " both named in the one line, in the profile's order, the number not being dropped unsaid",
                () -> assertThat(warned).containsExactly(theLineNaming(store,
                        SIMILARITY_FLOOR + " and " + PREFERRED_LANGUAGES, "they are")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("967")
    @DisplayName("A key an earlier version read, written as a sequence with no value beneath it, holds a value, and the line names it beside the other")
    void aRetiredKeyWrittenFlatAsASequenceIsNamedBesideTheOther(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_LANGUAGES_WRITTEN_FLAT_AS_A_SEQUENCE);

        List<String> warned = warningsWhile(store::load);

        claim("the floor holding 0.93 beneath a value and the languages written as [it, en] directly after their name"
                        + " are both named in the one line, in the profile's order, the sequence not being dropped"
                        + " unsaid",
                () -> assertThat(warned).containsExactly(theLineNaming(store,
                        SIMILARITY_FLOOR + " and " + PREFERRED_LANGUAGES, "they are")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("967")
    @DisplayName("A key an earlier version read, written as a mapping with no value, provenance or measurement in it, holds a value, and the line names it beside the other")
    void aRetiredKeyWrittenFlatAsAMappingIsNamedBesideTheOther(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_WRITTEN_FLAT_AS_A_MAPPING);

        List<String> warned = warningsWhile(store::load);

        claim("the floor written as a mapping of one floor for each language, naming no value beneath it, and the"
                        + " languages holding it, en beneath a value are both named in the one line, in the profile's"
                        + " order",
                () -> assertThat(warned).containsExactly(theLineNaming(store,
                        SIMILARITY_FLOOR + " and " + PREFERRED_LANGUAGES, "they are")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("967")
    @DisplayName("A key an earlier version read, written as an empty sequence with no value beneath it, is unset, and the other holding a value is still named")
    void aRetiredKeyWrittenFlatAsAnEmptySequenceIsUnsetAndTheOtherIsStillNamed(@TempDir Path workingDirectory)
            throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_WRITTEN_FLAT_AS_AN_EMPTY_SEQUENCE);

        List<String> warned = warningsWhile(store::load);

        claim("the one line names the languages preferred alone, the floor's [] written directly after its name"
                        + " holding nothing to be ignored",
                () -> assertThat(warned).containsExactly(theLineNaming(store, PREFERRED_LANGUAGES, "it is")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("967")
    @DisplayName("A key an earlier version read whose block holds how it was arrived at and no value is unset, not a mapping written in place of a value, and the other is still named")
    void aRetiredKeysBlockHoldingAProvenanceAndNoValueIsUnset(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_A_PROVENANCE_AND_NO_VALUE);

        List<String> warned = warningsWhile(store::load);

        claim("the one line names the languages preferred alone, the floor's block stating only how it was arrived at"
                        + " holding no value to be ignored",
                () -> assertThat(warned).containsExactly(theLineNaming(store, PREFERRED_LANGUAGES, "it is")));
    }

    @Test
    @Story("A profile edited by hand")
    @Issue("967")
    @DisplayName("A key an earlier version read whose block holds a measurement and no value is unset, not a mapping written in place of a value, and the other is still named")
    void aRetiredKeysBlockHoldingAMeasurementAndNoValueIsUnset(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), THE_FLOOR_A_MEASUREMENT_AND_NO_VALUE);

        List<String> warned = warningsWhile(store::load);

        claim("the one line names the languages preferred alone, the floor's block holding only the page it was"
                        + " measured on holding no value to be ignored",
                () -> assertThat(warned).containsExactly(theLineNaming(store, PREFERRED_LANGUAGES, "it is")));
    }

    @Test
    @Story("A profile written by an earlier version")
    @DisplayName("The next save of a profile naming the two keys an earlier version read writes neither, and every other answer as it was")
    void theNextSaveLeavesTheRetiredKeysOut(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), BOTH_HOLDING_A_VALUE);

        store.save(store.load());
        List<String> lines = Files.readAllLines(store.file());

        claim("the file written names neither key, on any line",
                () -> assertThat(lines).noneMatch(line -> line.contains(SIMILARITY_FLOOR))
                        .noneMatch(line -> line.contains(PREFERRED_LANGUAGES)));
        claim("and the relevance floor is written as it was read, its value and how it was arrived at",
                () -> {
                    NumericValue floor = store.load().relevanceScoreFloor();
                    assertThat(floor.value()).isEqualTo(RELEVANCE_FLOOR);
                    assertThat(floor.provenance()).isEqualTo(RELEVANCE_FLOOR_PROVENANCE);
                });
    }

    @Test
    @Story("A profile that does not load says why")
    @DisplayName("A name one letter short of a key an earlier version read is no key, and still fails the load")
    void anyOtherKeyThatIsNotTheProfilesStillFailsTheLoad(@TempDir Path workingDirectory) throws IOException {
        ProfileStore store = new ProfileStore(workingDirectory);
        Files.writeString(store.file(), A_NAME_NO_PROFILE_HAS);

        Throwable refusal = catchThrowable(store::load);

        claim("the load is refused as a misshapen profile, only the two names an earlier version read being let"
                        + " through",
                () -> assertThat(refusal).isInstanceOf(MisshapenProfileException.class));
    }

    /** The one line ADR-392 section 4 has a load write, naming {@code keys}, with {@code ignored} "it is" or "they are". */
    private static String theLineNaming(ProfileStore store, String keys, String ignored) {
        return store.file() + " holds " + keys + ", which Vespera no longer reads, since every copy of a document in"
                + " another language is now kept: " + ignored + " ignored, and left out the next time Vespera writes"
                + " the profile";
    }

    /** The lines {@link ProfileStore} writes at WARN while {@code loads} runs, each as it is formatted. */
    private static List<String> warningsWhile(Runnable loads) {
        Logger logger = (Logger) LoggerFactory.getLogger(ProfileStore.class);
        ListAppender<ILoggingEvent> logged = new ListAppender<>();
        logged.start();
        logger.addAppender(logged);
        try {
            loads.run();
        } finally {
            logger.detachAppender(logged);
        }
        return logged.list.stream()
                .filter(event -> event.getLevel() == Level.WARN)
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }
}
