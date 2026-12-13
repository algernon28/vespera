package io.algernon.vespera.publish.confluence;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.algernon.vespera.Adr;
import io.algernon.vespera.publish.confluence.ConfluenceApi.Reply;
import io.algernon.vespera.publish.confluence.ConfluenceApi.SitePage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Answers <a href="https://github.com/algernon28/vespera/issues/1025">#1025</a> on the operator's own Confluence Cloud
 * site, and holds nothing of Vespera's own code: whether a title differing from a page's only by letter case is refused
 * where a page is created with it ({@code POST /wiki/api/v2/pages}) and where a page is renamed to it ({@code PUT
 * /wiki/api/v2/pages/{id}}), and whether a search by title, v2's {@code ?title=} and CQL's {@code title = "…"} on {@code
 * /wiki/rest/api/search}, answers the page whose title differs only by case. Three pairs are tried, {@code Vespera_IT}
 * and {@code vespera_it}, {@code É} and {@code é}, {@code Ä} and {@code ä}, each title ending in the time of this
 * run and six characters drawn at random, so that no page of the space, no page an earlier run left in the trash, and
 * no page of another run started in the same second holds it. ADR-480 compares a root page's titles character for
 * character and leaves unmeasured whether Cloud refuses such a create and answers such a search ("What this does not
 * decide", a site that compares titles regardless of case); what is printed here measures them.
 *
 * <p><b>Where it sends, and as whom.</b> The site, the space, the parent, the email and the token are read from the
 * {@code VESPERA_CONFLUENCE_*} variables, as a publish typed on the command line reads them ({@link ConfluenceSite});
 * where any is unset, the test is skipped before anything is sent, so CI and a machine without them send nothing. Every
 * request is built from the site's {@code https} origin, and no link the site answers with is followed. Nothing of the
 * email or the token is printed.
 *
 * <p><b>What it makes, and leaves.</b> Under the parent it makes one page holding all of its pages, and, for each pair,
 * the page with the upper-case title, then the page with the lower-case one where the site takes it, and for the
 * renaming a second upper-case page and a page renamed first to a title no page holds, the control, then to the
 * lower-case title. Every page it made, whatever happened, is moved to the trash at the end, the holding page last;
 * none is purged, as no publish purges (ADR-328 §5). A page the site made but whose id never reached the run (a reply
 * lost after the site took the create, or a reply without an id) is found among the holding page's direct children,
 * and the holding page itself, where its own reply was lost, by its exact title; each is moved to the trash with the
 * others.
 *
 * <p><b>What it claims.</b> Nothing of the site's answers, which it prints in the row shape of {@code
 * docs/research/confluence-loading.md} §5, rows 9 to 12, to be pasted there, and writes to {@value #ROWS_FILE}. It
 * fails where a request it needs is answered outside what it measures (a page created with a title no page holds
 * refused, a search that fails, a status of account, permission or the site's own failure) and where a page it made is
 * not moved to the trash, or cannot be known to be. A renaming to a title no page holds that is refused leaves row 10's
 * cell for its pair not measured, with that reply, a refusal of the lower-case title being then no answer about the
 * title.
 *
 * <p>It is the first of ADR-489's third kind of test, a class measuring the operator's own Confluence site, neither a
 * unit test nor one of ADR-368 §3's integration tests. Its name ends in neither {@code Test} nor {@code IT}: neither
 * {@code ./mvnw test} nor {@code ./mvnw verify} runs it, and the seven integration tests ADR-368 §3 keeps stay seven,
 * its method counted toward neither them nor the suite's reference of 700. It runs only where named, by {@code -Dtest}.
 */
@Epic("Operation")
@Feature("The publish")
@Link(name = "ADR-489", url = Adr.A_CLASS_MEASURING_THE_OPERATORS_SITE_IS_A_THIRD_KIND_OF_TEST, type = "adr")
@Issue("1025")
@Tag("confluence")
class ATitleDifferingOnlyByCaseOnTheSite {

    /** The variables a publish on the command line reads the site, the space, the account and the token from. */
    private static final String BASE_URL = "VESPERA_CONFLUENCE_BASE_URL";

    private static final String SPACE_KEY = "VESPERA_CONFLUENCE_SPACE_KEY";

    private static final String FOLDER_ID = "VESPERA_CONFLUENCE_FOLDER_ID";

    private static final String FOLDER_TITLE = "VESPERA_CONFLUENCE_FOLDER_TITLE";

    /** A title and the same title differing only by letter case: an ASCII pair, an accented pair and an umlaut pair. */
    private record Pair(String upper, String lower) {}

    private static final List<Pair> PAIRS = List.of(
            new Pair("Vespera_IT", "vespera_it"),
            new Pair("Vespera É", "Vespera é"),
            new Pair("Vespera Ä", "Vespera ä"));

    /** The two sets of titles of a pair: the one created beside its case variant, the one renamed to it. */
    private static final int CREATED = 1;

    private static final int RENAMED = 2;

    /** How long a CQL search is waited for to find a page just made by its exact title, and how often it is asked. */
    private static final Duration INDEX_WAIT = Duration.ofMinutes(2);

    private static final Duration INDEX_POLL = Duration.ofSeconds(5);

    /** The statuses that are no answer about a title: the account, its permission, a page not found, pacing. */
    private static final List<Integer> NOT_ABOUT_THE_TITLE = List.of(401, 403, 404, 429);

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** The file the rows are written to besides the console, under the build's own folder. */
    private static final String ROWS_FILE = "target/titles-differing-only-by-case.md";

    @Test
    @Story("A title differing only by letter case, on the operator's site")
    @DisplayName("A title differing from a page's only by letter case is created, renamed to and searched for on the operator's Confluence site, every page made being moved to the trash")
    void aTitleDifferingOnlyByCaseIsCreatedRenamedToAndSearchedFor() throws InterruptedException {
        Function<String, String> environment = System::getenv;
        List<String> unset = new ArrayList<>();
        for (String variable : List.of(BASE_URL, SPACE_KEY, ConfluenceSite.EMAIL_VARIABLE,
                ConfluenceSite.TOKEN_VARIABLE)) {
            if (blank(environment.apply(variable))) {
                unset.add(variable);
            }
        }
        if (blank(environment.apply(FOLDER_ID)) && blank(environment.apply(FOLDER_TITLE))) {
            unset.add(FOLDER_ID + " or " + FOLDER_TITLE);
        }
        assumeTrue(unset.isEmpty(), () -> "not run against a site: " + String.join(", ", unset)
                + (unset.size() == 1 ? " is" : " are") + " not set");

        ConfluenceSite.Read read = ConfluenceSite.of(environment, environment.apply(BASE_URL),
                environment.apply(SPACE_KEY), environment.apply(FOLDER_ID), environment.apply(FOLDER_TITLE));
        claim("the variables set name a site, a space and a parent a publish would send to",
                () -> assertThat(read).as(read instanceof ConfluenceSite.Read.Refused refused ? refused.line() : "")
                        .isInstanceOf(ConfluenceSite.Read.Given.class));
        OnTheSite site = new OnTheSite(((ConfluenceSite.Read.Given) read).site(),
                DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC).format(Instant.now()) + "-"
                        + UUID.randomUUID().toString().substring(0, 6));

        List<Answers> answers = new ArrayList<>();
        List<String> notTrashed;
        int done = 0;
        try {
            site.holdingPage();
            for (int at = 0; at < PAIRS.size(); at++) {
                Answers answered = new Answers(PAIRS.get(at));
                answers.add(answered);
                site.measure(answered, at + 1);
                done++;
            }
        } finally {
            notTrashed = site.trashEverything();
            String rows = rows(answers, done, site);
            System.out.println(rows);
            written(rows);
        }
        claim("every page made on the site was moved to the trash",
                () -> assertThat(notTrashed).as("pages made and not moved to the trash").isEmpty());
    }

    /**
     * What the site answered for one pair: the creation, the renaming, and each search for the lower-case title, each
     * not measured until answered, so that a pair stopped part way keeps what it had.
     */
    private static final class Answers {

        private static final String NOT_MEASURED = "not measured";

        private final Pair pair;
        private String created = NOT_MEASURED;
        private String renamed = NOT_MEASURED;
        private String byV2;
        private String byCql;

        Answers(Pair pair) {
            this.pair = pair;
            this.byV2 = "`" + pair.lower() + "`: " + NOT_MEASURED;
            this.byCql = byV2;
        }
    }

    /** The rows of {@code docs/research/confluence-loading.md} §5 the answers make, with a line above and below. */
    private static String rows(List<Answers> answers, int done, OnTheSite site) {
        StringBuilder out = new StringBuilder(System.lineSeparator())
                .append("Titles differing only by letter case (#1025), on ").append(LocalDate.now(ZoneOffset.UTC))
                .append(", every title ending in 1025-").append(site.run).append(". Rows for")
                .append(" docs/research/confluence-loading.md section 5")
                .append(done < PAIRS.size() ? ", INCOMPLETE: the run stopped at pair " + (done + 1)
                        : "").append(':').append(System.lineSeparator()).append(System.lineSeparator());
        out.append(row(9, "A title differing from a page's only by letter case, created (`POST /wiki/api/v2/pages`)",
                answers, one -> "`" + one.pair.lower() + "` beside `" + one.pair.upper() + "`: " + one.created));
        out.append(row(10, "A page renamed to a title differing from another's only by letter case (`PUT"
                + " /wiki/api/v2/pages/{id}`)", answers, one -> "to `" + one.pair.lower() + "` beside `"
                + one.pair.upper() + "`: " + one.renamed));
        out.append(row(11, "Search by a title differing only by letter case, v2 (`GET /wiki/api/v2/pages?space-id=…"
                + "&title=…`)", answers, one -> one.byV2));
        out.append(row(12, "Search by a title differing only by letter case, CQL (`title = \"…\"` on"
                + " `/wiki/rest/api/search`)", answers, one -> one.byCql));
        out.append(System.lineSeparator()).append(site.made.size()).append(" pages made")
                .append(site.found == 0 ? "" : ", " + site.found + " of them known only by listing the site")
                .append("; ").append(site.trashed).append(" moved to the trash");
        if (!site.left.isEmpty()) {
            out.append("; NOT moved to the trash, to be removed by hand: ").append(String.join(", ", site.left));
        }
        return out.append(System.lineSeparator()).toString();
    }

    /**
     * The rows written also to {@value #ROWS_FILE} in UTF-8, so that {@code É} and {@code Ä} reach the research note
     * whole where the console's encoding cannot show them.
     */
    private static void written(String rows) {
        try {
            Files.createDirectories(Path.of(ROWS_FILE).getParent());
            Files.writeString(Path.of(ROWS_FILE), rows, StandardCharsets.UTF_8);
            System.out.println("The rows are also in " + Path.of(ROWS_FILE).toAbsolutePath());
        } catch (IOException notWritten) {
            System.out.println("The rows could not be written to " + ROWS_FILE + ": " + notWritten.getMessage());
        }
    }

    private static String row(int number, String question, List<Answers> answers, Function<Answers, String> cell) {
        List<String> cells = answers.stream().map(cell).map(text -> text.replace("|", "\\|")).toList();
        return "| " + number + " | " + question + " | " + (cells.isEmpty() ? "not measured" : String.join("; ",
                cells)) + ". |" + System.lineSeparator();
    }

    /** The site, the pages made on it in the order they were made, and what became of them. */
    private static final class OnTheSite {

        private final ConfluenceSite site;
        private final ConfluenceApi api;
        private final RestClient rest;
        private final String run;
        private final List<SitePage> made = new ArrayList<>();
        private final List<String> left = new ArrayList<>();
        private String spaceId;
        private String holding;
        private int trashed;
        private int found;

        OnTheSite(ConfluenceSite site, String run) {
            this.site = site;
            this.run = run;
            this.api = new ConfluenceApi(site, new JdkClientHttpRequestFactory(), Thread::sleep, Clock.systemUTC());
            this.rest = RestClient.builder()
                    .requestFactory(new JdkClientHttpRequestFactory())
                    .defaultHeader(HttpHeaders.AUTHORIZATION, site.authorization())
                    .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .build();
        }

        /** Finds the space and the parent as a publish does, and makes the one page all the others stand under. */
        void holdingPage() throws InterruptedException {
            spaceId = api.spaceId(site.spaceKey()).orElseThrow(() -> new IllegalStateException(
                    "the site holds no space with the key " + site.spaceKey() + " that this account can read"));
            String parent = site.parentId();
            if (parent == null) {
                List<String> titled = api.pagesOrFoldersTitled(site.spaceKey(), site.parentTitle());
                if (titled.size() != 1) {
                    throw new IllegalStateException(titled.size() + " pages or folders of the space are titled "
                            + site.parentTitle() + ", and the parent must be exactly one");
                }
                parent = titled.getFirst();
            }
            holding = make(holdingTitle(), parent).id();
        }

        private String holdingTitle() {
            return "Vespera 1025 titles differing only by case " + run;
        }

        /**
         * The four answers for one pair, the searches asked before the lower-case page is made, each kept in {@code
         * answers} as soon as it is had. The page to rename is renamed first to a title no page holds, the control, so
         * that a refusal of the lower-case title is one about the title and not about the request.
         */
        void measure(Answers answers, int number) throws InterruptedException {
            Pair pair = answers.pair;
            String upper = titled(pair.upper(), CREATED);
            String lower = titled(pair.lower(), CREATED);
            SitePage standing = make(upper, holding);
            answers.byV2 = byV2(pair, lower, upper, standing.id());
            answers.byCql = byCql(pair, lower, upper, standing.id());
            Reply created = measured(create(lower), "creating the page " + lower);
            if (created.ok()) {
                String id = created.body() == null ? "" : created.body().path("id").asString("");
                if (!id.isBlank()) {
                    made.add(new SitePage(id, lower, 1, holding, spaceId));
                }
            }
            answers.created = outcome(created);

            make(titled(pair.upper(), RENAMED), holding);
            String renamingTitle = "Vespera 1025 renamed " + number + " " + run;
            SitePage renaming = make(renamingTitle, holding);
            String controlTitle = renamingTitle + " control";
            Reply control = api.updatePage(renaming.id(), controlTitle, "", renaming.version() + 1);
            if (!control.ok()) {
                answers.renamed = "not measured, the control, renaming it to `" + controlTitle
                        + "` that no page holds, answering " + control.said();
                return;
            }
            int version = control.body() == null ? renaming.version() + 1
                    : control.body().path("version").path("number").asInt(renaming.version() + 1);
            Reply renamed = measured(api.updatePage(renaming.id(), titled(pair.lower(), RENAMED), "", version + 1),
                    "renaming the page " + renaming.id());
            answers.renamed = outcome(renamed);
        }

        /** What v2's {@code ?title=} answers for the lower-case title, the upper-case page alone standing. */
        private String byV2(Pair pair, String lower, String upper, String standingId) throws InterruptedException {
            boolean exact = idsOf(v2Search(upper), false).contains(standingId);
            List<JsonNode> found = v2Search(lower);
            return "`" + pair.lower() + "` answers " + found(found, false, pair, standingId)
                    + (exact ? "" : " (and `" + pair.upper() + "` itself answered no page)");
        }

        /**
         * What CQL's {@code title =} answers for the lower-case title, once it finds the upper-case page by its exact
         * title: the search is indexed, and a page just made is not found at once.
         */
        private String byCql(Pair pair, String lower, String upper, String standingId) throws InterruptedException {
            Instant until = Instant.now().plus(INDEX_WAIT);
            while (!idsOf(cqlSearch(upper), true).contains(standingId)) {
                if (Instant.now().isAfter(until)) {
                    return "`" + pair.lower() + "`: not measured, `" + pair.upper() + "` itself answering no page"
                            + " within " + INDEX_WAIT.toSeconds() + " s";
                }
                Thread.sleep(INDEX_POLL);
            }
            return "`" + pair.lower() + "` answers " + found(cqlSearch(lower), true, pair, standingId);
        }

        private List<JsonNode> v2Search(String title) throws InterruptedException {
            return results(get(uri("/wiki/api/v2/pages", "space-id", spaceId, "title", title, "status", "current")),
                    "searching v2 for the title " + title);
        }

        private List<JsonNode> cqlSearch(String title) throws InterruptedException {
            String cql = "space = " + quoted(site.spaceKey()) + " and type = page and title = " + quoted(title);
            return results(get(uri("/wiki/rest/api/search", "cql", cql, "limit", "25")),
                    "searching CQL for the title " + title);
        }

        /**
         * The pages a search answered, each by the upper-case title where it is the page standing, else by its own
         * title and id; a CQL result holds its page under {@code content}.
         */
        private static String found(List<JsonNode> results, boolean cql, Pair pair, String standingId) {
            if (results.isEmpty()) {
                return "no page";
            }
            List<String> pages = new ArrayList<>();
            for (JsonNode result : results) {
                JsonNode page = cql ? result.path("content") : result;
                String id = page.path("id").asString("");
                pages.add(id.equals(standingId) ? "`" + pair.upper() + "`"
                        : "`" + page.path("title").asString("") + "` (id " + id + ")");
            }
            return String.join(", ", pages);
        }

        private static List<String> idsOf(List<JsonNode> results, boolean cql) {
            return results.stream().map(result -> (cql ? result.path("content") : result).path("id").asString(""))
                    .toList();
        }

        /**
         * Makes a page with a title no page holds; a refusal is no measurement, and stops the run, as does a page taken
         * without an id, then found by {@link #trashEverything()}.
         */
        private SitePage make(String title, String parent) throws InterruptedException {
            SitePage page = api.createPage(spaceId, parent, title);
            if (page.id() == null || page.id().isBlank()) {
                throw new IllegalStateException("the site took the page " + title + " and answered no id for it");
            }
            made.add(page);
            return page;
        }

        private Reply create(String title) throws InterruptedException {
            Map<String, Object> page = new LinkedHashMap<>();
            page.put("spaceId", spaceId);
            page.put("status", "current");
            page.put("title", title);
            page.put("parentId", holding);
            page.put("body", Map.of("representation", "storage", "value", ""));
            URI uri = uri("/wiki/api/v2/pages");
            return paced(() -> rest.post().uri(uri).contentType(MediaType.APPLICATION_JSON).body(page)
                    .exchange((request, response) -> reply(response.getStatusCode().value(), response.getHeaders(),
                            response.getBody())));
        }

        /**
         * Every page made moved to the trash, the latest first so that the holding page goes last; a page the site
         * answers 404 to is gone already. A page whose id never reached the run is first found, among the holding
         * page's direct children, every one of them this run's, or, the holding page's own reply lost, as the page
         * of the space titled exactly as the holding page. Gives the pages not moved, or not known to be, each with
         * what the site answered.
         */
        List<String> trashEverything() {
            try {
                findTheUnknown();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                left.add("pages made whose id never reached the run, not looked for (interrupted)");
            } catch (RuntimeException failed) {
                left.add("pages made whose id never reached the run, not looked for (" + failed.getMessage() + ")");
            }
            for (int at = made.size() - 1; at >= 0; at--) {
                SitePage page = made.get(at);
                try {
                    Reply reply = api.trashPage(page.id());
                    if (reply.ok() || reply.status() == 404) {
                        trashed++;
                    } else {
                        left.add(page.title() + " (id " + page.id() + ", " + reply.said() + ")");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    left.add(page.title() + " (id " + page.id() + ", interrupted)");
                } catch (RuntimeException failed) {
                    left.add(page.title() + " (id " + page.id() + ", " + failed.getMessage() + ")");
                }
            }
            return left;
        }

        /**
         * Adds to {@code made} the pages the site made whose id never reached the run: the holding page's direct
         * children not in it, placed after the holding page so that it still goes last; or, where there is no holding
         * page, the page of the space titled exactly as it would be, first.
         */
        private void findTheUnknown() throws InterruptedException {
            if (holding != null) {
                List<String> known = made.stream().map(SitePage::id).toList();
                List<ConfluenceApi.Child> children = api.children(holding, false).orElse(List.of());
                for (ConfluenceApi.Child child : children) {
                    if (!known.contains(child.id())) {
                        made.add(1, new SitePage(child.id(), child.title(), 0, holding, spaceId));
                        found++;
                    }
                }
            } else if (spaceId != null) {
                Optional<SitePage> lost = api.pageTitled(spaceId, holdingTitle());
                if (lost.isPresent()) {
                    holding = lost.get().id();
                    made.addFirst(lost.get());
                    found++;
                }
            }
        }

        private String titled(String base, int set) {
            return base + " 1025-" + run + "-" + set;
        }

        private Reply get(URI uri) throws InterruptedException {
            return paced(() -> rest.get().uri(uri).exchange((request, response) ->
                    reply(response.getStatusCode().value(), response.getHeaders(), response.getBody())));
        }

        private static List<JsonNode> results(Reply reply, String doing) {
            if (!reply.ok() || reply.body() == null) {
                throw ConfluenceApi.refused(doing, reply);
            }
            List<JsonNode> results = new ArrayList<>();
            reply.body().path("results").forEach(results::add);
            return results;
        }

        /** The reply where it is an answer about the title, taken or refused; any other stops the run. */
        private static Reply measured(Reply reply, String doing) {
            if (reply.ok() || (reply.status() >= 400 && reply.status() < 500
                    && !NOT_ABOUT_THE_TITLE.contains(reply.status()))) {
                return reply;
            }
            throw ConfluenceApi.refused(doing, reply);
        }

        private static String outcome(Reply reply) {
            return reply.ok() ? "**taken** (HTTP " + reply.status() + ")" : "**refused** (" + reply.said() + ")";
        }

        /** Sends the request, waiting out each answer that paces it as {@link ConfluenceApi} does. */
        private Reply paced(Supplier<Reply> request) throws InterruptedException {
            Reply reply = request.get();
            for (int tries = 1; tries < ConfluenceApi.MOST_TRIES && paces(reply); tries++) {
                Thread.sleep(api.waitFor(reply, tries));
                reply = request.get();
            }
            return reply;
        }

        /** A 429, or a 503 saying when to ask again, as {@link ConfluenceApi} reads pacing (ADR-308). */
        private static boolean paces(Reply reply) {
            return reply.status() == 429
                    || (reply.status() == 503 && (reply.headers().getFirst(HttpHeaders.RETRY_AFTER) != null
                            || reply.headers().getFirst("X-RateLimit-Reset") != null));
        }

        private static Reply reply(int status, HttpHeaders headers, InputStream body) throws IOException {
            byte[] bytes = body == null ? new byte[0] : body.readAllBytes();
            JsonNode json = null;
            if (bytes.length > 0) {
                try {
                    json = JSON.readTree(bytes);
                } catch (RuntimeException notJson) {
                    json = null;
                }
            }
            HttpHeaders kept = new HttpHeaders();
            kept.putAll(headers);
            return new Reply(status, kept, json);
        }

        /** {@code path} on the site's origin alone, with its query's pairs encoded. */
        private URI uri(String path, String... query) {
            StringBuilder uri = new StringBuilder(site.site().toString()).append(path);
            for (int at = 0; at + 1 < query.length; at += 2) {
                uri.append(at == 0 ? '?' : '&').append(query[at]).append('=')
                        .append(URLEncoder.encode(query[at + 1], StandardCharsets.UTF_8).replace("+", "%20"));
            }
            return URI.create(uri.toString());
        }

        private static String quoted(String text) {
            return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
