package io.algernon.vespera.publish.confluence;

import static io.algernon.vespera.TestSteps.claim;
import static org.assertj.core.api.Assertions.assertThat;

import io.algernon.vespera.Adr;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Link;
import io.qameta.allure.Story;
import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * A tree an earlier publish made is taken only where its root page holds the title the publish gives its tree (ADR-480
 * §1): one whose root page the operator retitled is left as it stands, said in a line, and the publish makes its own
 * tree beside it (§3, §5). So is one whose root page holds the tree's title save for case, though the site answers a
 * search by title regardless of case: the publish compares a title character for character.
 *
 * <p>The site is answered in memory, no connection opened, so CI runs it (ADR-320 §6): the space {@code KT}, the folder
 * {@code 7001} named as the parent, and under it an Italian tree of ADR-328's form, its root page retitled {@code
 * vespera_old}, its topic's and its group's pages labelled {@code vespera} and keyed by their place. Every read is
 * answered from those pages; every write is recorded and refused, so the publish stops at its first, and the test reads
 * which write that was. Taking the earlier tree begins with writes to its pages, labelling them before the first page
 * of the list is created (ADR-378 §5); making a tree beside it begins with creating its root page. The whole publish,
 * the earlier tree untouched to the end, is {@code PublishUpdatesOneTreeInPlaceIT}'s.
 */
@Epic("Operation")
@Feature("The publish")
@Issue("1014")
@Link(name = "ADR-480", url = Adr.A_PUBLISH_TAKES_AN_EARLIER_TREE_ONLY_WHERE_ITS_ROOT_PAGE_IS_TITLED_AS_THE_TREE, type = "adr")
@Link(name = "ADR-378", url = Adr.EACH_DELIVERABLE_LANGUAGE_IS_PUBLISHED_AS_A_TREE_OF_ITS_OWN, type = "adr")
class AnEarlierTreeIsTakenOnlyUnderTheTreesTitleTest {

    /** The variable the shell states the root page's title in (ADR-398 §2). */
    private static final String ROOT_TITLE_VARIABLE = "VESPERA_CONFLUENCE_ROOT_TITLE";

    /** The title stated, and the Italian tree's title it gives, an underscore and the code appended (ADR-398 §3). */
    private static final String STATED = "vespera";

    private static final String THE_TREES_TITLE = "vespera_it";

    /** The title the operator gave the earlier tree's root page, to keep it. */
    private static final String RETITLED = "vespera_old";

    /** The earlier tree's three pages, root first, as ADR-328 made them: titles, keys and label. */
    private static final String ROOT_ID = "9001";

    private static final String TOPIC_ID = "9002";

    private static final String CLUSTER_ID = "9003";

    private static final String EARLIER_LABEL = "vespera";

    /** A root page's body as an Italian drawing opened it (ADR-328 §2, ADR-321 §4). */
    private static final String AN_ITALIAN_ROOT_BODY = "<h1>Base di conoscenza</h1>\n<p>An earlier body.</p>";

    /** The title of the tree, its case alone changed: not the tree's title, character for character (ADR-480 §1). */
    private static final String RETITLED_SAVE_FOR_CASE = "VESPERA_IT";

    /** The line a publish says of an earlier tree it leaves (ADR-480 §5). */
    private static String left(String title) {
        return "the tree " + title + " an earlier publish made is left as it stands: a publish takes an earlier tree"
                + " only where its root page is titled " + THE_TREES_TITLE;
    }

    @TempDir
    Path folder;

    @Test
    @Story("A tree an earlier publish made is taken only where the operator asks")
    @DisplayName("A tree an earlier publish made, its top page retitled by the operator, is left as it stands, and the publish's first write creates the new tree's top page under the parent")
    void anEarlierTreeTheOperatorRetitledIsLeftAndTheFirstWriteCreatesTheNewTreesRootPage() throws IOException {
        publishesBesideTheTreeTitled(RETITLED, false);
    }

    @Test
    @Story("A tree an earlier publish made is taken only where the operator asks")
    @DisplayName("A tree an earlier publish made, its top page titled as the tree save for case, is left as it stands, though the site answers its title regardless of case, and the publish's first write creates the new tree's top page")
    void anEarlierTreeTitledAsTheTreeSaveForCaseIsLeftAndTheFirstWriteCreatesTheNewTreesRootPage() throws IOException {
        publishesBesideTheTreeTitled(RETITLED_SAVE_FOR_CASE, true);
    }

    /**
     * Publishes the Italian rendering to a site holding the earlier tree, its root page titled {@code earlierTitle}, the
     * site answering a search by title {@code regardlessOfCase} or character for character, and claims the earlier tree
     * left, said so, and the one write sent creating the tree's root page under the parent.
     */
    private void publishesBesideTheTreeTitled(String earlierTitle, boolean regardlessOfCase) throws IOException {
        Rendering italian = Rendering.drawnIn(folder.resolve("it"), Rendering.ITALIAN);
        SiteInMemory site = new SiteInMemory(earlierTitle, regardlessOfCase);
        Map<String, String> environment = Map.of(StubConfluence.EMAIL_VARIABLE, StubConfluence.USER,
                ConfluenceSite.TOKEN_VARIABLE, StubConfluence.TOKEN, ROOT_TITLE_VARIABLE, STATED);
        Publisher publisher = new Publisher(environment::get, site, duration -> { }, Clock.systemUTC(),
                StubConfluence.BASE_URL, StubConfluence.SPACE_KEY, StubConfluence.PARENT_ID, "",
                directory -> ConfluenceValues.NONE);
        List<String> lines = new ArrayList<>();

        Publisher.Outcome outcome = publisher.publish(italian.confluence(), italian.run(),
                Files.createDirectories(folder.resolve("work")), lines::add);

        claim("the publish stopped at the first write it sent, which the test's site refuses",
                () -> assertThat(outcome.published()).as(lines.toString()).isFalse());
        claim("before it, a line said the earlier tree is left as it stands, and none that it is taken",
                () -> assertThat(List.of(lines.contains(left(earlierTitle)),
                        lines.stream().anyMatch(line -> line.contains("an earlier publish made is taken"))))
                        .as(lines.toString()).containsExactly(true, false));
        claim("the one write it sent created the new tree's top page, titled as the tree, directly under the parent",
                () -> assertThat(site.writes()).containsExactly("POST /wiki/api/v2/pages " + THE_TREES_TITLE
                        + " under " + StubConfluence.PARENT_ID));
    }

    /**
     * The site in memory. A page is its id, title, parent, label, key and body; the folder {@value
     * StubConfluence#PARENT_ID} holds the root page. It answers the space's read, the parent's read as a folder (and
     * {@code 404} as a page), a label's search, a search by title, character for character or regardless of case as
     * it is built, the folder's and a page's children, a page's read
     * with or without its body, and a page's property. Every request that is not a read is recorded, as its method and
     * path and, for a page created, its title and parent, and answered {@code 403}. Any other read is answered {@code
     * 404}, naming it.
     */
    private static final class SiteInMemory implements ClientHttpRequestFactory {

        private static final JsonMapper JSON = JsonMapper.builder().build();

        private static final String PAGES = "/wiki/api/v2/pages";

        private static final String THE_FOLDER = "/wiki/api/v2/folders/" + StubConfluence.PARENT_ID;

        private static final Pattern A_PAGE = Pattern.compile(PAGES + "/(\\d+)(/properties|/direct-children)?");

        private static final Pattern A_LABEL = Pattern.compile("label = \"([^\"]+)\"");

        private record Page(String id, String title, String parentId, String label, String key, String body) {}

        private final Map<String, Page> pages = new LinkedHashMap<>();

        private final List<String> writes = new ArrayList<>();

        private final boolean regardlessOfCase;

        SiteInMemory(String rootTitle, boolean regardlessOfCase) {
            this.regardlessOfCase = regardlessOfCase;
            pages.put(ROOT_ID, new Page(ROOT_ID, rootTitle, StubConfluence.PARENT_ID, EARLIER_LABEL, "root",
                    AN_ITALIAN_ROOT_BODY));
            pages.put(TOPIC_ID, new Page(TOPIC_ID, "Seeds (1)", ROOT_ID, EARLIER_LABEL, "1", "<p>An earlier body.</p>"));
            pages.put(CLUSTER_ID, new Page(CLUSTER_ID, "Payroll and leave (1.1)", TOPIC_ID, EARLIER_LABEL, "1.1",
                    "<p>An earlier body.</p>"));
        }

        /** Every request but a read, in order. */
        List<String> writes() {
            return List.copyOf(writes);
        }

        @Override
        public ClientHttpRequest createRequest(URI uri, HttpMethod method) {
            return new MockClientHttpRequest(method, uri) {
                @Override
                protected ClientHttpResponse executeInternal() {
                    return answer(method.name(), uri, getBodyAsBytes());
                }
            };
        }

        private ClientHttpResponse answer(String method, URI uri, byte[] body) {
            String path = uri.getRawPath();
            if (!method.equals("GET")) {
                if (method.equals("POST") && path.equals(PAGES)) {
                    var page = JSON.readTree(body);
                    writes.add(method + " " + path + " " + page.path("title").asString("") + " under "
                            + page.path("parentId").asString(""));
                } else {
                    writes.add(method + " " + path);
                }
                return json(403, Map.of("message", "the test's site records a write and takes none"));
            }
            Map<String, String> query = queryOf(uri);
            if (path.equals("/wiki/api/v2/spaces")) {
                return json(200, results(Map.of("id", StubConfluence.SPACE_ID, "key", StubConfluence.SPACE_KEY)));
            }
            if (path.equals(THE_FOLDER)) {
                return json(200, Map.of("id", StubConfluence.PARENT_ID, "title", StubConfluence.PARENT_TITLE,
                        "spaceId", StubConfluence.SPACE_ID));
            }
            if (path.equals(THE_FOLDER + "/direct-children")) {
                return json(200, childrenOf(StubConfluence.PARENT_ID));
            }
            if (path.equals("/wiki/rest/api/content/search")) {
                Matcher label = A_LABEL.matcher(query.getOrDefault("cql", ""));
                String named = label.find() ? label.group(1) : "";
                return json(200, Map.of("results", pages.values().stream().filter(page -> page.label().equals(named))
                        .map(page -> Map.of("id", page.id(), "type", "page", "title", page.title())).toList()));
            }
            if (path.equals(PAGES)) {
                String title = query.getOrDefault("title", "");
                return json(200, Map.of("results", pages.values().stream()
                        .filter(page -> regardlessOfCase ? page.title().equalsIgnoreCase(title)
                                : page.title().equals(title))
                        .map(SiteInMemory::read).toList()));
            }
            Matcher page = A_PAGE.matcher(path);
            if (page.matches() && pages.containsKey(page.group(1))) {
                Page held = pages.get(page.group(1));
                if (page.group(2) == null) {
                    Map<String, Object> read = new LinkedHashMap<>(read(held));
                    if ("storage".equals(query.get("body-format"))) {
                        read.put("body", Map.of("storage", Map.of("value", held.body())));
                    }
                    return json(200, read);
                }
                if (page.group(2).equals("/properties")) {
                    return json(200, results(Map.of("id", "p" + held.id(), "key", ConfluenceApi.PROPERTY_KEY,
                            "version", Map.of("number", 2),
                            "value", Map.of("key", held.key(), "bodySha256", "0".repeat(64)))));
                }
                return json(200, childrenOf(held.id()));
            }
            return json(404, Map.of("message", "the test's site does not answer GET " + path));
        }

        private Map<String, Object> childrenOf(String parentId) {
            return Map.of("results", pages.values().stream().filter(page -> page.parentId().equals(parentId))
                    .map(page -> Map.of("id", page.id(), "type", "page", "title", page.title())).toList());
        }

        private static Map<String, Object> read(Page page) {
            return Map.of("id", page.id(), "title", page.title(), "spaceId", StubConfluence.SPACE_ID,
                    "parentId", page.parentId(), "version", Map.of("number", 2));
        }

        private static Map<String, String> queryOf(URI uri) {
            Map<String, String> query = new LinkedHashMap<>();
            if (uri.getRawQuery() == null) {
                return query;
            }
            for (String pair : uri.getRawQuery().split("&")) {
                int equals = pair.indexOf('=');
                if (equals > 0) {
                    query.put(URLDecoder.decode(pair.substring(0, equals), StandardCharsets.UTF_8),
                            URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8));
                }
            }
            return query;
        }

        private static Map<String, Object> results(Object... results) {
            return Map.of("results", List.of(results));
        }

        private static ClientHttpResponse json(int status, Object body) {
            MockClientHttpResponse response = new MockClientHttpResponse(JSON.writeValueAsBytes(body), status);
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            return response;
        }
    }
}
