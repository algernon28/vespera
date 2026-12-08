package io.algernon.vespera.engine.pipeline;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.algernon.vespera.Adr;
import io.algernon.vespera.engine.corpus.AnomalyLog;
import io.algernon.vespera.engine.corpus.ContentIdentity;
import io.algernon.vespera.engine.corpus.DetectedFormats;
import io.algernon.vespera.engine.corpus.WalkRecorder;
import io.algernon.vespera.engine.extraction.CuedExtractor;
import io.algernon.vespera.engine.extraction.DoclingCallRejectedException;
import io.algernon.vespera.engine.extraction.DoclingConnectionLostException;
import io.algernon.vespera.engine.extraction.ExtractorIdentity;
import io.algernon.vespera.engine.ledger.ImplementationVersions;
import io.algernon.vespera.engine.ledger.Ledger;
import io.algernon.vespera.engine.ledger.OccurrenceId;
import io.algernon.vespera.engine.ledger.OccurrencePath;
import io.algernon.vespera.engine.ledger.WalkId;
import io.algernon.vespera.engine.profile.ProfileStore;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import javax.sql.DataSource;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.aop.support.AopUtils;
import org.springframework.batch.core.scope.StepScope;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.ItemStreamReader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.test.context.ActiveProfiles;

/**
 * What stage 2's reader reads and dispatches while the step waits on one slow conversion (ADR-466): the step thread,
 * waiting in {@link PendingConversions#take}, reads on and keeps the workers fed, one free worker at a time, up to
 * {@link ExtractionJobConfiguration#MOST_DISPATCHED_AND_NOT_TAKEN} occurrences dispatched and not taken, and everything
 * ADR-140, ADR-176, ADR-181, ADR-184 and ADR-210 rest on still holds.
 *
 * <p>The test's own thread is the step's: it calls {@link ConversionDispatch#read} a chunk at a time and takes each
 * occurrence as {@link ExtractionItemProcessor} does, the occurrences filed as could not be read first. The ledger is
 * real and stage 1 really runs first, as in {@link ConversionDispatchTest}, so every lookup a dispatch makes is the
 * production one, on that thread's connection. The converter is a {@link CuedExtractor}: the first occurrence's call is
 * held until a second thread of the test lets it go, and the rest answer at once, from its cache where a test says so.
 * The second thread lets calls go and notes what the step thread had read; it touches no connection.
 *
 * <p>The files are written at one length, so stage 1 hashes every one and the reader opens none; a test that needs the
 * reader to hash a file writes that one at a length of its own.
 *
 * <p>A claim about what was not read is read off the listing once the step thread is waiting again with no answer due
 * that could wake it: the held call's is the only one, every other answer being in the cache or given already. A
 * thread's state has nothing to wait on, so it is looked at every {@link #LOOKED_AT_EVERY}. The second thread's waits
 * each end by {@link #UNTIL}, and it then lets every held call go, so that against a reader that reads nothing while
 * it waits a test fails instead of hanging; a held call answers by itself only after {@link #HELD_AT_MOST}, long
 * after, so that what the second thread notes is never what a call let go by itself brought about.
 *
 * <p>Every test hands the reader a {@link PendingConversions} of its own but one, which hands it the step-scoped proxy
 * the step itself is built with, {@link ExtractionJobConfiguration}'s {@value #THE_SHIPPED_BEAN}, and binds a step to
 * the test's thread as the step does to its own. A worker's thread has no step bound, which is what that test is
 * about.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Epic("Extraction")
@Feature("Stage 2 step")
@Issue("960")
@Link(name = "ADR-466", url = Adr.STAGE_2_KEEPS_ITS_WORKERS_FED_WHILE_IT_WAITS_ON_A_SLOW_CONVERSION, type = "adr")
class ConversionDispatchFeedsWhileWaitingTest {

    /** Stage 1's working directory, a folder of this test's own outside the corpus root, as in {@link ConversionDispatchTest}. */
    @TempDir
    Path stage1Working;

    /** The engine every dispatched call is attributed to; which engine it is does not matter here. */
    private static final ExtractorIdentity IDENTITY = new ExtractorIdentity("docling-serve;cued");

    /** How many conversions stage 2 runs at once, as the step builds its reader. */
    private static final int AT_ONCE = ExtractionJobConfiguration.CONVERSION_CONCURRENCY;

    /** How many occurrences the step reads before it takes any of them. */
    private static final int CHUNK = ExtractionJobConfiguration.CHUNK_SIZE;

    /** How many occurrences beyond the one handed over the reader keeps asked for. */
    private static final int LOOKAHEAD = ExtractionJobConfiguration.LOOKAHEAD;

    /** How many occurrences may be dispatched and not yet taken, the one waited on included. */
    private static final int BOUND = ExtractionJobConfiguration.MOST_DISPATCHED_AND_NOT_TAKEN;

    /** How many occurrences the reader has read once it has handed over one chunk, when nothing waits: 32. */
    private static final int READ_WHEN_NOTHING_WAITS = CHUNK + LOOKAHEAD;

    /** A listing longer than the bound by a chunk, so that a reader that passed the bound would show it. */
    private static final int BEYOND_THE_BOUND = BOUND + CHUNK;

    /** A listing of three chunks, longer than what is read when nothing waits. */
    private static final int THREE_CHUNKS = 3 * CHUNK;

    /** A listing of four chunks, longer than what the reads of two chunks read when nothing waits. */
    private static final int FOUR_CHUNKS = 4 * CHUNK;

    /** The occurrence whose conversion is held: the first listed, the one the step waits on. */
    private static final int FIRST = 0;

    /** The occurrence after it. */
    private static final int SECOND = 1;

    /**
     * How many of the 31 conversions asked for behind the held one must be answered before fewer calls are unanswered
     * than convert at once: 25, which leaves the held one and six others, seven.
     */
    private static final int ANSWERED_BEFORE_A_WORKER_IS_FREE = READ_WHEN_NOTHING_WAITS - AT_ONCE + 1;

    /**
     * The occurrence whose file the reader has to open: the 37th, four past what is read when nothing waits, so that
     * only a reader reading while the step waits reaches it before the held one is taken.
     */
    private static final int OPENED_BY_THE_READER = READ_WHEN_NOTHING_WAITS + 4;

    /** No occurrence is written at a length of its own. */
    private static final int NONE = -1;

    /** The text of the one occurrence written at a length no other has, so stage 1 leaves it unhashed. */
    private static final String A_LENGTH_OF_ITS_OWN = "the content of the one occurrence whose length no other shares";

    /**
     * How long a claim waits for the workers to have converted what it counts, or for the step thread to be waiting
     * again, and how long the held call waits for its cue. Generous: on a reader that does what is claimed, each
     * wait ends in well under a second.
     */
    private static final Duration UNTIL = Duration.ofSeconds(20);

    /** How long a held call waits for its cue before it answers by itself, should the test's second thread never come. */
    private static final Duration HELD_AT_MOST = Duration.ofMinutes(5);

    /** How often a thread's state is looked at, having nothing to wait on. */
    private static final Duration LOOKED_AT_EVERY = Duration.ofMillis(1);

    /** What the step meets taking an occurrence that was answered. */
    private static final String ANSWERED = "answered";

    /** What it meets taking one the converter refused, before the occurrence's name the refusal carries. */
    private static final String REFUSED = "refused, naming ";

    /** What it meets taking one whose call lost its connection. */
    private static final String LOST_ITS_CONNECTION = "lost its connection";

    /** What it meets taking one the reader filed as could not be read, before what the file system said. */
    private static final String COULD_NOT_BE_READ = "could not be read: ";

    /** What it meets taking one nothing was dispatched for. */
    private static final String NOTHING_DISPATCHED = "nothing dispatched";

    /** The step-scoped bean {@link ExtractionJobConfiguration} declares, which the step's reader and processor share. */
    private static final String THE_SHIPPED_BEAN = "extractionPendingConversions";

    private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    private final CuedExtractor converter = new CuedExtractor(HELD_AT_MOST);

    private ConversionDispatch reader;

    /** Closed first, so the worker threads end, and let go second, in case a claim failed before either. */
    @AfterEach
    void endTheConversions() {
        if (reader != null) {
            reader.close();
        }
        converter.letGoEverything();
    }

    @Test
    @Story("A slow conversion does not leave the other workers idle")
    @DisplayName("While one conversion is held, the other workers go on converting the occurrences after it, as many as may be asked for and not yet taken, and every occurrence is then taken once, in the order listed")
    @Link(name = "ADR-176", url = Adr.STAGE_2_READS_AHEAD_ACROSS_CHUNKS, type = "adr")
    void theOtherWorkersGoOnConvertingWhileOneConversionIsHeld(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, BEYOND_THE_BOUND, NONE);
        converter.hold(corpus.file(FIRST));
        reader = readerOver(corpus, new Listing(corpus.occurrences()));
        AtomicInteger answeredWhileHeld = new AtomicInteger(-1);

        Beside beside = Beside.start(converter, () -> {
            converter.endedWithin(BOUND - 1, UNTIL);
            answeredWhileHeld.set(converter.ended());
        });
        List<Taken> taken = drain(reader, corpus.pending());
        beside.join();

        claim(
                "while the first occurrence's conversion was held, the converter answered the " + (BOUND - 1)
                        + " occurrences after it, so that " + BOUND + " were asked for and not yet taken, where only the "
                        + (READ_WHEN_NOTHING_WAITS - 1) + " after it are asked for when nothing waits",
                () -> assertThat(answeredWhileHeld.get()).isEqualTo(BOUND - 1));
        claim(
                "then each of the " + BEYOND_THE_BOUND + " occurrences was taken once, with its answer, in the order listed",
                () -> assertThat(taken).containsExactlyElementsOf(corpus.occurrences().stream()
                        .map(occurrence -> new Taken(occurrence, ANSWERED))
                        .toList()));
        claim(
                "and none was converted twice: the converter began one conversion for each occurrence",
                () -> assertThat(converter.started()).containsExactlyInAnyOrderElementsOf(corpus.names()));
    }

    @Test
    @Story("A slow conversion does not leave the other workers idle")
    @DisplayName("While one conversion is held and every other occurrence is already in the extraction cache, the reader reads as many as may be asked for and not yet taken, and not one more")
    void readsNoFurtherThanTheBoundOfOccurrencesDispatchedAndNotTaken(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, BEYOND_THE_BOUND, NONE);
        converter.hold(corpus.file(FIRST));
        IntStream.range(SECOND, BEYOND_THE_BOUND).forEach(occurrence -> converter.answerFromTheCache(corpus.file(occurrence)));
        Listing listing = new Listing(corpus.occurrences());
        reader = readerOver(corpus, listing);
        Thread step = Thread.currentThread();
        AtomicInteger readWhileWaiting = new AtomicInteger(-1);

        Beside beside = Beside.start(converter, () -> {
            within(UNTIL, () -> listing.handedOut() >= BOUND && waiting(step));
            readWhileWaiting.set(listing.handedOut());
        });
        aChunk(reader);
        corpus.pending().take(corpus.occurrence(FIRST));
        beside.join();

        claim(
                "the reader had read " + BOUND + " occurrences when the step was left waiting on the held one, those "
                        + CHUNK + " handed over with it among them, and not one more of the " + BEYOND_THE_BOUND
                        + " listed: " + BOUND + " is as many as may be asked for and not yet taken",
                () -> assertThat(readWhileWaiting.get()).isEqualTo(BOUND));
    }

    @Test
    @Story("A slow conversion does not leave the other workers idle")
    @DisplayName("While the step waits, the reader asks for another occurrence only when a worker is free, and one for each worker freed")
    @Link(name = "ADR-140", url = Adr.STAGE_2_CONVERTS_EIGHT_AT_A_TIME, type = "adr")
    void readsWhileWaitingOnlyForAWorkerThatIsFree(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, THREE_CHUNKS, NONE);
        converter.holdEveryCall();
        Listing listing = new Listing(corpus.occurrences());
        AtomicBoolean waitingOnTheFirst = new AtomicBoolean();
        List<Integer> unansweredAtAReadWhileWaiting = new CopyOnWriteArrayList<>();
        listing.beforeEachRead(() -> {
            if (waitingOnTheFirst.get()) {
                unansweredAtAReadWhileWaiting.add(converter.lookedUp().size() - converter.ended());
            }
        });
        reader = readerOver(corpus, listing);
        Path first = corpus.file(FIRST);
        AtomicInteger readOnceAWorkerWasFree = new AtomicInteger(-1);
        AtomicInteger readOnceAnotherWas = new AtomicInteger(-1);

        Beside beside = Beside.start(converter, () -> {
            for (int answered = 0; answered < ANSWERED_BEFORE_A_WORKER_IS_FREE; answered++) {
                if (converter.letGoTheOldestHeldOtherThan(first, UNTIL).isEmpty()) {
                    return;
                }
            }
            within(UNTIL, () -> listing.handedOut() > READ_WHEN_NOTHING_WAITS);
            readOnceAWorkerWasFree.set(listing.handedOut());
            if (converter.letGoTheOldestHeldOtherThan(first, UNTIL).isEmpty()) {
                return;
            }
            within(UNTIL, () -> listing.handedOut() > READ_WHEN_NOTHING_WAITS + 1);
            readOnceAnotherWas.set(listing.handedOut());
        });
        aChunk(reader);
        waitingOnTheFirst.set(true);
        corpus.pending().take(corpus.occurrence(FIRST));
        waitingOnTheFirst.set(false);
        beside.join();

        claim(
                "no occurrence was read while the step waited with " + AT_ONCE + " or more conversions unanswered, as"
                        + " many as convert at once",
                () -> assertThat(unansweredAtAReadWhileWaiting).allSatisfy(unanswered -> assertThat(unanswered)
                        .isLessThan(AT_ONCE)));
        claim(
                "once " + ANSWERED_BEFORE_A_WORKER_IS_FREE + " of the " + (READ_WHEN_NOTHING_WAITS - 1)
                        + " conversions behind the held one were answered, leaving " + (AT_ONCE - 1)
                        + " unanswered, the reader read exactly one occurrence more than the " + READ_WHEN_NOTHING_WAITS
                        + " read before the wait",
                () -> assertThat(readOnceAWorkerWasFree.get()).isEqualTo(READ_WHEN_NOTHING_WAITS + 1));
        claim(
                "and when one more was answered, exactly one more again",
                () -> assertThat(readOnceAnotherWas.get()).isEqualTo(READ_WHEN_NOTHING_WAITS + 2));
    }

    @Test
    @Story("A slow conversion does not leave the other workers idle")
    @DisplayName("Refusals that came back while the step waited reach it one after another, in the order the occurrences were listed, each about its own occurrence")
    @Link(name = "ADR-140", url = Adr.STAGE_2_CONVERTS_EIGHT_AT_A_TIME, type = "adr")
    @Link(name = "ADR-184", url = Adr.FIVE_FAILURES_IN_A_ROW_STOP_STAGE_2_ONLY_AFTER_A_FAILED_CONTROL_CONVERSION, type = "adr")
    void failuresMetWhileWaitingReachTheStepOneAfterAnotherInTheOrderListed(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, BEYOND_THE_BOUND, NONE);
        converter.hold(corpus.file(FIRST));
        converter.refuseEveryCallNotHeld();
        reader = readerOver(corpus, new Listing(corpus.occurrences()));
        AtomicInteger refusedWhileHeld = new AtomicInteger(-1);

        Beside beside = Beside.start(converter, () -> {
            converter.endedWithin(BOUND - 1, UNTIL);
            refusedWhileHeld.set(converter.ended());
        });
        List<Taken> taken = drain(reader, corpus.pending());
        beside.join();
        List<Taken> answerThenRefusals = new ArrayList<>();
        answerThenRefusals.add(new Taken(corpus.occurrence(FIRST), ANSWERED));
        IntStream.range(SECOND, BEYOND_THE_BOUND).forEach(occurrence -> answerThenRefusals.add(
                new Taken(corpus.occurrence(occurrence), REFUSED + corpus.names().get(occurrence))));

        claim(
                "while the first occurrence's conversion was held, the converter refused the " + (BOUND - 1)
                        + " occurrences after it",
                () -> assertThat(refusedWhileHeld.get()).isEqualTo(BOUND - 1));
        claim(
                "the step met the first occurrence's answer, then every refusal one after another with nothing between"
                        + " them, in the order the occurrences were listed, each naming its own occurrence",
                () -> assertThat(taken).containsExactlyElementsOf(answerThenRefusals));
    }

    @Test
    @Story("A step that ends with occurrences asked ahead")
    @DisplayName("When the step ends after occurrences were asked for while it waited, nothing is waiting for any of them and only the answer it took is kept")
    @Link(name = "ADR-181", url = Adr.A_STOPPED_STAGE_2_RESUMES_FROM_WHAT_ITS_COMMITTED_CHUNKS_RECORDED, type = "adr")
    void closingDropsEveryOccurrenceReadWhileWaitingAndKeepsNoneOfItsAnswers(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, BEYOND_THE_BOUND, NONE);
        converter.hold(corpus.file(FIRST));
        reader = readerOver(corpus, new Listing(corpus.occurrences()));
        AtomicInteger answeredWhileHeld = new AtomicInteger(-1);

        Beside beside = Beside.start(converter, () -> {
            converter.endedWithin(BOUND - 1, UNTIL);
            answeredWhileHeld.set(converter.ended());
        });
        aChunk(reader);
        corpus.pending().take(corpus.occurrence(FIRST));
        beside.join();
        String firstKey = converter.lookedUp().getFirst();
        reader.close();
        List<OccurrenceId> readAheadAndNotHandedOver = corpus.occurrences().subList(CHUNK, BOUND);

        claim(
                "while the first occurrence's conversion was held, the converter answered the " + (BOUND - 1)
                        + " occurrences after it",
                () -> assertThat(answeredWhileHeld.get()).isEqualTo(BOUND - 1));
        claim(
                "once the step has ended, none of the " + (BOUND - CHUNK) + " occurrences read ahead and not handed"
                        + " over has an answer waiting for it: asking for each returns at once with nothing",
                () -> assertThat(CompletableFuture.supplyAsync(() -> readAheadAndNotHandedOver.stream()
                                .map(corpus.pending()::take)
                                .toList()))
                        .succeedsWithin(UNTIL)
                        .asInstanceOf(InstanceOfAssertFactories.LIST)
                        .hasSize(BOUND - CHUNK)
                        .containsOnly(Optional.empty()));
        claim(
                "and the extraction cache was asked to keep the answer the step took, the first occurrence's, and no"
                        + " other: the " + (BOUND - 1) + " others are converted again when the step next runs",
                () -> assertThat(converter.remembered()).containsExactly(firstKey));
    }

    @Test
    @Story("Waiting for the conversions under way before a control conversion")
    @DisplayName("Waiting for every conversion already asked for to end asks for no further occurrence, though workers are free")
    @Link(name = "ADR-184", url = Adr.FIVE_FAILURES_IN_A_ROW_STOP_STAGE_2_ONLY_AFTER_A_FAILED_CONTROL_CONVERSION, type = "adr")
    void waitingForEveryDispatchedConversionReadsNothingMore(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, THREE_CHUNKS, NONE);
        converter.hold(corpus.file(FIRST));
        IntStream.range(SECOND, THREE_CHUNKS).forEach(occurrence -> converter.answerFromTheCache(corpus.file(occurrence)));
        Listing listing = new Listing(corpus.occurrences());
        reader = readerOver(corpus, listing);
        Thread step = Thread.currentThread();
        AtomicInteger readWhileWaiting = new AtomicInteger(-1);

        Beside beside = Beside.start(converter, () -> {
            within(UNTIL, () -> listing.handedOut() >= READ_WHEN_NOTHING_WAITS && waiting(step));
            readWhileWaiting.set(listing.handedOut());
        });
        aChunk(reader);
        corpus.pending().awaitAllDispatched();
        beside.join();

        claim(
                "while the step waited for every conversion asked for to end, the reader read no occurrence beyond the "
                        + READ_WHEN_NOTHING_WAITS + " read before the wait, though " + (AT_ONCE - 1)
                        + " workers were free and every occurrence after them was in the extraction cache",
                () -> assertThat(readWhileWaiting.get()).isEqualTo(READ_WHEN_NOTHING_WAITS));
    }

    @Test
    @Story("A file that cannot be read")
    @DisplayName("An occurrence whose file is gone, met while the step waits, is marked as not read and never sent, and the occurrences after it are still converted")
    @Link(name = "ADR-210", url = Adr.A_FILE_THAT_CANNOT_BE_READ_IS_MARKED_AND_THE_STEP_GOES_ON, type = "adr")
    void aFileThatCannotBeHashedWhileWaitingIsFiledAsNotReadAndTheReadingGoesOn(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, THREE_CHUNKS, OPENED_BY_THE_READER);
        Files.delete(corpus.file(OPENED_BY_THE_READER));
        converter.hold(corpus.file(FIRST));
        reader = readerOver(corpus, new Listing(corpus.occurrences()));
        AtomicInteger answeredWhileHeld = new AtomicInteger(-1);
        int everyOtherOccurrence = THREE_CHUNKS - 2;

        Beside beside = Beside.start(converter, () -> {
            converter.endedWithin(everyOtherOccurrence, UNTIL);
            answeredWhileHeld.set(converter.ended());
        });
        List<Taken> taken = drain(reader, corpus.pending());
        beside.join();
        OccurrenceId gone = corpus.occurrence(OPENED_BY_THE_READER);
        String goneName = corpus.names().get(OPENED_BY_THE_READER);

        claim(
                "while the first occurrence's conversion was held, the converter answered the " + everyOtherOccurrence
                        + " occurrences after it but the one whose file was gone, those listed after that one among them",
                () -> assertThat(answeredWhileHeld.get()).isEqualTo(everyOtherOccurrence));
        claim(
                "the converter was never asked about the occurrence whose file was gone",
                () -> assertThat(converter.started()).doesNotContain(goneName));
        claim(
                "every occurrence was taken once in the order listed, each with its answer but that one, which was found"
                        + " already marked as one that could not be read, the file system saying its file does not exist",
                () -> assertThat(taken)
                        .extracting(Taken::occurrence)
                        .containsExactlyElementsOf(corpus.occurrences()));
        claim(
                "and that marking is the one the occurrence's own turn finds, the rest being answered",
                () -> assertThat(taken).allSatisfy(each -> {
                    if (each.occurrence().equals(gone)) {
                        assertThat(each.outcome()).matches(Pattern.compile(
                                Pattern.quote(COULD_NOT_BE_READ + "NoSuchFileException: ") + ".*"
                                        + Pattern.quote(goneName)));
                    } else {
                        assertThat(each.outcome()).isEqualTo(ANSWERED);
                    }
                }));
    }

    @Test
    @Story("A file that cannot be read")
    @DisplayName("An archive that goes away while the step waits stops the step at once, naming the corpus root and not the occurrence it was waiting on, and keeps nothing")
    @Link(name = "ADR-210", url = Adr.A_FILE_THAT_CANNOT_BE_READ_IS_MARKED_AND_THE_STEP_GOES_ON, type = "adr")
    void anArchiveGoneWhileWaitingStopsTheStepAndBlamesNoOccurrence(@TempDir Path temporary) throws Exception {
        Path corpusRoot = temporary.resolve("root");
        Corpus corpus = corpusOf(corpusRoot, THREE_CHUNKS, OPENED_BY_THE_READER);
        converter.hold(corpus.file(FIRST));
        reader = readerOver(corpus, new Listing(corpus.occurrences()));
        aChunk(reader);
        Files.move(corpusRoot, temporary.resolve("moved away"));
        AtomicBoolean asked = new AtomicBoolean();

        Beside beside = Beside.start(converter, () -> within(UNTIL, asked::get));
        Throwable stop = catchThrowable(() -> corpus.pending().take(corpus.occurrence(FIRST)));
        boolean stillHeldWhenItStopped = !converter.hasEnded(corpus.file(FIRST));
        asked.set(true);
        beside.join();

        claim(
                "asking for the held occurrence's answer stopped with the archive gone, naming the corpus root, and not"
                        + " with an answer or a failure about that occurrence",
                () -> assertThat(stop)
                        .isInstanceOf(ArchiveGoneException.class)
                        .hasMessageContaining(corpus.stage2().canonicalRoot().toString()));
        claim(
                "the stop came while that occurrence's conversion was still held: the step did not wait on it",
                () -> assertThat(stillHeldWhenItStopped).isTrue());
        claim(
                "and nothing was kept in the extraction cache",
                () -> assertThat(converter.remembered()).isEmpty());
    }

    @Test
    @Story("A conversion that lost its connection")
    @DisplayName("While an answer that lost its connection waits to be taken, the reader asks for no further occurrence though a worker is free, and once it is taken, reads on")
    @Link(name = "ADR-175", url = Adr.A_FILE_THAT_FAILS_IS_MARKED_AND_SKIPPED, type = "adr")
    void nothingIsReadWhileAnAnswerThatLostItsConnectionWaitsToBeTaken(@TempDir Path root) throws Exception {
        Corpus corpus = corpusOf(root, FOUR_CHUNKS, NONE);
        // Eight calls under way when the step starts waiting, as many as convert at once, so that nothing is read until
        // one is answered: the first and the second, the five after them, and the first of the second chunk. The
        // second loses its connection when let go; every other occurrence is in the cache.
        List<Integer> underWay = new ArrayList<>(IntStream.range(FIRST, AT_ONCE - 1).boxed().toList());
        underWay.add(CHUNK);
        for (int occurrence = FIRST; occurrence < FOUR_CHUNKS; occurrence++) {
            if (occurrence == SECOND) {
                converter.holdAndThenLoseTheConnection(corpus.file(occurrence));
            } else if (underWay.contains(occurrence)) {
                converter.hold(corpus.file(occurrence));
            } else {
                converter.answerFromTheCache(corpus.file(occurrence));
            }
        }
        Listing listing = new Listing(corpus.occurrences());
        reader = readerOver(corpus, listing);
        Thread step = Thread.currentThread();
        AtomicInteger readWhileTheLossWaited = new AtomicInteger(-1);
        AtomicInteger readOnceItWasTaken = new AtomicInteger(-1);

        Beside beside = Beside.start(converter, () -> {
            within(UNTIL, () -> listing.handedOut() >= READ_WHEN_NOTHING_WAITS && waiting(step));
            long timesWaitedBefore = timesWaited(step);
            converter.letGo(corpus.file(SECOND));
            within(UNTIL, () -> timesWaited(step) > timesWaitedBefore && waiting(step));
            readWhileTheLossWaited.set(listing.handedOut());
            underWay.stream()
                    .filter(occurrence -> occurrence != CHUNK)
                    .forEach(occurrence -> converter.letGo(corpus.file(occurrence)));
            within(UNTIL, () -> listing.handedOut() >= FOUR_CHUNKS && waiting(step));
            readOnceItWasTaken.set(listing.handedOut());
        });
        List<Taken> taken = drain(reader, corpus.pending());
        beside.join();

        claim(
                "once the second occurrence's conversion lost its connection, leaving a worker free, the reader read no"
                        + " occurrence beyond the " + READ_WHEN_NOTHING_WAITS + " read before the wait while that loss"
                        + " waited to be taken",
                () -> assertThat(readWhileTheLossWaited.get()).isEqualTo(READ_WHEN_NOTHING_WAITS));
        claim(
                "the step took the loss on the second occurrence's own turn",
                () -> assertThat(taken.get(SECOND)).isEqualTo(new Taken(corpus.occurrence(SECOND), LOST_ITS_CONNECTION)));
        claim(
                "and once it had, a later wait read on to the end of the " + FOUR_CHUNKS + " occurrences listed",
                () -> assertThat(readOnceItWasTaken.get()).isEqualTo(FOUR_CHUNKS));
    }

    @Test
    @Story("A slow conversion does not leave the other workers idle")
    @DisplayName("Through the step-scoped pending conversions the step is built with, a held conversion let go while the step waits on it wakes the step with its answer, though the worker that converted it has no step bound to its thread")
    @Link(name = "ADR-140", url = Adr.STAGE_2_CONVERTS_EIGHT_AT_A_TIME, type = "adr")
    void anAnswerWakesTheStepThroughTheStepScopedPendingConversionsItIsBuiltWith(@TempDir Path root) throws Exception {
        try (AnnotationConfigApplicationContext shipped = theShippedStepScope()) {
            PendingConversions stepScoped = shipped.getBean(THE_SHIPPED_BEAN, PendingConversions.class);
            Corpus corpus = corpusOf(root, THREE_CHUNKS, NONE, stepScoped);
            converter.hold(corpus.file(FIRST));
            Listing listing = new Listing(corpus.occurrences());
            Thread step = Thread.currentThread();
            AtomicBoolean seenWaiting = new AtomicBoolean();
            AtomicBoolean settled = new AtomicBoolean();
            AtomicBoolean answered = new AtomicBoolean();
            Throwable stop;
            boolean wokenInTime;
            Beside beside = null;

            StepSynchronizationManager.register(
                    InvocationRecordFixture.aStepOfAFreshInvocation().getStepContext().getStepExecution());
            try {
                reader = readerOver(corpus, listing);
                // Lets the held call go once the step waits on it, then ends a wait that no answer ended by UNTIL, so
                // that a wake that never comes fails the test instead of hanging it.
                beside = Beside.start(converter, () -> {
                    seenWaiting.set(within(UNTIL, () -> listing.handedOut() >= THREE_CHUNKS && waitingOnAnAnswer(step)));
                    converter.letGo(corpus.file(FIRST));
                    if (!within(UNTIL, settled::get) && settled.compareAndSet(false, true)) {
                        step.interrupt();
                    }
                });
                aChunk(reader);
                stop = catchThrowable(() -> answered.set(corpus.pending().take(corpus.occurrence(FIRST)).isPresent()));
                wokenInTime = settled.compareAndSet(false, true);
            } finally {
                settled.set(true);
                if (beside != null) {
                    beside.joinThroughItsInterrupt();
                }
                if (reader != null) {
                    reader.close();
                    reader = null;
                }
                StepSynchronizationManager.close();
            }
            boolean taken = answered.get();
            boolean beforeTheDeadline = wokenInTime;

            claim(
                    "the reader dispatched into, and the step took from, a step-scoped proxy of the pending conversions:"
                            + " the shipped bean " + THE_SHIPPED_BEAN + ", as the step is built with it",
                    () -> assertThat(AopUtils.isCglibProxy(stepScoped)).isTrue());
            claim(
                    "the step was waiting on the first occurrence's held answer, every one of the " + THREE_CHUNKS
                            + " listed read, when that conversion was let go",
                    () -> assertThat(seenWaiting.get()).isTrue());
            claim(
                    "once it was let go, taking it ended with its answer within " + UNTIL.toSeconds() + " s: the worker"
                            + " that converted it woke the step through the instance behind the proxy, never through the"
                            + " step scope, which has no step on a worker's thread",
                    () -> {
                        assertThat(stop).as("what taking the first occurrence threw").isNull();
                        assertThat(beforeTheDeadline).as("woken before the second thread ended the wait").isTrue();
                        assertThat(taken).as("the first occurrence's answer was taken").isTrue();
                    });
        }
    }

    /**
     * {@link ExtractionJobConfiguration} as the application declares it, under Spring Batch's step scope, every bean
     * left unbuilt until asked for, so that {@link #THE_SHIPPED_BEAN} is the one built and nothing the others need is.
     */
    private static AnnotationConfigApplicationContext theShippedStepScope() {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.addBeanFactoryPostProcessor(factory -> Arrays.stream(factory.getBeanDefinitionNames())
                .forEach(name -> factory.getBeanDefinition(name).setLazyInit(true)));
        context.register(ExtractionJobConfiguration.class);
        context.registerBean(StepScope.class);
        context.refresh();
        return context;
    }

    /**
     * Whether {@code step} is inside {@link PendingConversions}' wait for an answer: its innermost frames are {@code
     * Object}'s wait, and the first below them is {@link PendingConversions}', whose only such wait that is.
     */
    private static boolean waitingOnAnAnswer(Thread step) {
        StackTraceElement[] frames = step.getStackTrace();
        int below = 0;
        while (below < frames.length && frames[below].getClassName().equals(Object.class.getName())) {
            below++;
        }
        return below > 0
                && below < frames.length
                && frames[below].getClassName().equals(PendingConversions.class.getName());
    }

    /** The reader as the step builds it, over the real ledger, the cued converter and {@code delegate}. */
    private ConversionDispatch readerOver(Corpus corpus, ItemStreamReader<OccurrenceId> delegate) {
        ConversionDispatch dispatch = new ConversionDispatch(
                delegate,
                corpus.ledger(),
                new ContentIdentity(jdbcTemplate),
                new DetectedFormats(jdbcTemplate),
                converter,
                () -> IDENTITY,
                corpus.stage2(),
                corpus.pending(),
                AT_ONCE);
        dispatch.open(new ExecutionContext());
        return dispatch;
    }

    /**
     * A walked corpus of {@code files} distinct occurrences under {@code root}, written at one length but for the one at
     * {@code ofItsOwnLength}, with stage 1 already run over it and stage 2's run minted, as {@link
     * ConversionDispatchTest} builds one.
     */
    private Corpus corpusOf(Path root, int files, int ofItsOwnLength) throws Exception {
        return corpusOf(root, files, ofItsOwnLength, new PendingConversions());
    }

    /** The same, its dispatched answers filed in {@code pending}. */
    private Corpus corpusOf(Path root, int files, int ofItsOwnLength, PendingConversions pending) throws Exception {
        Files.createDirectories(root);
        List<OccurrencePath> paths = new ArrayList<>();
        List<Path> written = new ArrayList<>();
        for (int i = 0; i < files; i++) {
            String name = String.format(Locale.ROOT, "occurrence-%05d.txt", i);
            Path file = root.resolve(name);
            Files.writeString(
                    file,
                    i == ofItsOwnLength
                            ? A_LENGTH_OF_ITS_OWN
                            : String.format(Locale.ROOT, "the content of occurrence %05d", i));
            paths.add(new OccurrencePath(name));
            written.add(file);
        }
        Ledger ledger = new Ledger(jdbcTemplate);
        WalkId walkId = new WalkRecorder(ledger, new AnomalyLog(jdbcTemplate), new JdbcTransactionManager(dataSource))
                .walk(root);
        ImplementationVersions versions = new ImplementationVersions();
        ChunkContext step = InvocationRecordFixture.aStepOfAFreshInvocation();
        ProfileStore profileStore = new ProfileStore(stage1Working);
        new ByteLevelReductionTasklet(
                        ledger,
                        new ContentIdentity(jdbcTemplate),
                        new DetectedFormats(jdbcTemplate),
                        versions,
                        profileStore,
                        root,
                        stage1Working)
                .execute(null, step);
        StageRuns stageRuns = new StageRuns(
                ledger,
                versions,
                new StaticListableBeanFactory(Map.of("extractorIdentity", IDENTITY))
                        .getBeanProvider(ExtractorIdentity.class),
                new DegenerateOutputConfidenceFloor(null),
                null,
                null,
                null,
                profileStore,
                null,
                null,
                null,
                null,
                PresetsFixture.shipped(),
                root,
                InvocationRecordFixture.recordOf(step));
        stageRuns.extraction();
        List<OccurrenceId> occurrences = paths.stream()
                .map(path -> ledger.occurrences().occurrenceId(walkId, path).orElseThrow())
                .toList();
        return new Corpus(ledger, stageRuns, pending, occurrences, written);
    }

    /**
     * Reads a chunk at a time and takes each occurrence in turn, as the step and its processor do, until the reader has
     * nothing more, recording what each take met.
     */
    private static List<Taken> drain(ConversionDispatch reader, PendingConversions pending) throws Exception {
        List<Taken> taken = new ArrayList<>();
        for (List<OccurrenceId> chunk = aChunk(reader); !chunk.isEmpty(); chunk = aChunk(reader)) {
            for (OccurrenceId occurrence : chunk) {
                taken.add(new Taken(occurrence, takenAsTheProcessorTakesIt(pending, occurrence)));
            }
        }
        return taken;
    }

    /** One chunk's reads, as Spring Batch makes them before it processes any: fewer where the reader runs out. */
    private static List<OccurrenceId> aChunk(ConversionDispatch reader) throws Exception {
        List<OccurrenceId> chunk = new ArrayList<>();
        for (int read = 0; read < CHUNK; read++) {
            OccurrenceId occurrence = reader.read();
            if (occurrence == null) {
                break;
            }
            chunk.add(occurrence);
        }
        return chunk;
    }

    /**
     * What the processor meets for {@code occurrence}: a marking that it could not be read, looked for first, else the
     * answer, the refusal or the lost connection its call brought.
     */
    private static String takenAsTheProcessorTakesIt(PendingConversions pending, OccurrenceId occurrence) {
        Optional<String> notRead = pending.takeCouldNotBeRead(occurrence);
        if (notRead.isPresent()) {
            return COULD_NOT_BE_READ + notRead.get();
        }
        try {
            return pending.take(occurrence).isPresent() ? ANSWERED : NOTHING_DISPATCHED;
        } catch (DoclingCallRejectedException refused) {
            return REFUSED + refused.body();
        } catch (DoclingConnectionLostException lost) {
            return LOST_ITS_CONNECTION;
        }
    }

    /** Whether {@code condition} holds, looking every {@link #LOOKED_AT_EVERY} for up to {@code atMost}. */
    private static boolean within(Duration atMost, BooleanSupplier condition) {
        long deadline = System.nanoTime() + atMost.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() - deadline > 0) {
                return false;
            }
            LockSupport.parkNanos(LOOKED_AT_EVERY.toNanos());
        }
        return true;
    }

    /** Whether {@code step} is waiting, with or without a time limit. */
    private static boolean waiting(Thread step) {
        Thread.State state = step.getState();
        return state == Thread.State.WAITING || state == Thread.State.TIMED_WAITING;
    }

    /** How many times {@code step} has started to wait, so that a wait begun after a given moment can be told apart. */
    private static long timesWaited(Thread step) {
        return THREADS.getThreadInfo(step.threadId()).getWaitedCount();
    }

    /** One walked corpus, the run stage 2 reads it under, where dispatched answers are filed, and its files. */
    private record Corpus(
            Ledger ledger,
            StageRuns stage2,
            PendingConversions pending,
            List<OccurrenceId> occurrences,
            List<Path> files) {

        OccurrenceId occurrence(int at) {
            return occurrences.get(at);
        }

        Path file(int at) {
            return files.get(at);
        }

        List<String> names() {
            return files.stream().map(file -> file.getFileName().toString()).toList();
        }
    }

    /** What the step met taking one occurrence. */
    private record Taken(OccurrenceId occurrence, String outcome) {}

    /**
     * The survivors reader's stand-in: the occurrences in the order given, then nothing, counting how many it handed
     * out and running a check of the test's before each read.
     */
    private static final class Listing implements ItemStreamReader<OccurrenceId> {

        private final Iterator<OccurrenceId> remaining;
        private final AtomicInteger handedOut = new AtomicInteger();
        private volatile Runnable beforeEachRead = () -> { };

        Listing(List<OccurrenceId> occurrences) {
            this.remaining = occurrences.iterator();
        }

        void beforeEachRead(Runnable check) {
            this.beforeEachRead = check;
        }

        int handedOut() {
            return handedOut.get();
        }

        @Override
        public OccurrenceId read() {
            beforeEachRead.run();
            if (!remaining.hasNext()) {
                return null;
            }
            handedOut.incrementAndGet();
            return remaining.next();
        }
    }

    /** What the test's second thread does while the step thread waits. */
    @FunctionalInterface
    private interface Work {
        void run() throws Exception;
    }

    /**
     * The test's second thread: it does {@code work} beside the step thread, touching no connection, and then lets
     * every held conversion go, whatever happened, so that the step thread never waits past it.
     */
    private static final class Beside {

        private final Thread thread;
        private final AtomicReference<Throwable> failure = new AtomicReference<>();

        private Beside(CuedExtractor converter, Work work) {
            this.thread = Thread.ofPlatform().daemon().name("beside-the-step").unstarted(() -> {
                try {
                    work.run();
                } catch (Throwable thrown) {
                    failure.set(thrown);
                } finally {
                    converter.letGoEverything();
                }
            });
        }

        static Beside start(CuedExtractor converter, Work work) {
            Beside beside = new Beside(converter, work);
            beside.thread.start();
            return beside;
        }

        /** Waits for the work to end, and fails as it failed. */
        void join() throws InterruptedException {
            thread.join();
            failIfTheWorkFailed();
        }

        /**
         * Waits for the work to end, as {@link #join} does, through an interrupt the work itself sent this thread to end
         * a wait no answer ended, and leaves no interrupt set once the work has ended.
         */
        void joinThroughItsInterrupt() {
            while (thread.isAlive()) {
                try {
                    thread.join();
                } catch (InterruptedException sentByTheWork) {
                    // The work's own interrupt, which this join outlasts: the work ends soon after sending it.
                }
            }
            Thread.interrupted();
            failIfTheWorkFailed();
        }

        private void failIfTheWorkFailed() {
            Throwable thrown = failure.get();
            if (thrown != null) {
                throw new AssertionError("the test's second thread failed", thrown);
            }
        }
    }
}
