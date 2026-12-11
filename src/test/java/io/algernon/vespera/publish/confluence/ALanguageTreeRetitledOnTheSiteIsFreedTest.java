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
 * A language tree retitled on the site is freed beside a new tree (ADR-485): the publish compares the root page's
 * title with the title it last sent the page, which the page's property holds, before it judges the parent. A root
 * page whose title on the site is neither the tree's title nor the property's was retitled on the site: the publish
 * frees the tree, sending each page under its root page its body again with the old root's title added, and makes a
 * new tree beside it. A root page whose property keeps its title is one the profile retitled, and the publish retitles
 * it in place. The site is answered in memory, no connection opened, so CI runs it (ADR-320 §6): under the folder
 * {@code 7001} stands an English tree of two pages, its root page titled as each test states; every read is answered
 * from those pages and every write is recorded and refused, so the publish stops at its first, and the test reads
 * which write that was. The whole publish, the freed tree kept to the end, is {@code
 * PublishUpdatesOneTreeInPlaceIT}'s.
 */
@Epic("Operation")
@Feature("The publish")
@Issue("1018")
@Link(name = "ADR-485", url = Adr.A_LANGUAGE_TREE_RETITLED_ON_THE_SITE_IS_LEFT_BESIDE_A_NEW_TREE, type = "adr")
class ALanguageTreeRetitledOnTheSiteIsFreedTest {

    /** The title the operator gave the root page on the site, to keep it. */
    private static final String RETITLED = "vespera_old";

    /** A title the profile gave the root page before, which the site's property still keeps. */
    private static final String A_PROFILE_TITLE = "Manual_en";

    /** The English tree's title, which the profile gives when nothing is stated. */
    private static final String THE_TREES_TITLE = Rendering.ROOT_TITLE;

    private static final String ROOT_ID = "9001";

    private static final String TOPIC_ID = "9002";

    /** The topic page's title once the freeing added the old root's title before its closing paren. */
    private static final String THE_TOPIC_FREED = "Seeds (1 · en · vespera_old)";

    @TempDir
    Path folder;

    @Test
    @Story("A language tree retitled on the site is left beside a new tree")
    @DisplayName("A root page retitled on the site has its tree freed: the first write the publish sends retitles the page under it, and no write before it creates a page")
    void aRootPageRetitledOnTheSiteHasItsTreeFreedTheFirstWriteRetitlingAPageUnderIt() throws IOException {
        Rendering rendering = Rendering.drawnIn(folder.resolve("en"));
        SiteInMemory site = new SiteInMemory(folder.resolve("en"), RETITLED, THE_TREES_TITLE);
        List<String> lines = new ArrayList<>();
        Publisher.Outcome outcome = publisherFor(site).publish(
                rendering.confluence(), Rendering.RUN,
                Files.createDirectories(folder.resolve("work")), lines::add);

        claim("the publish stopped at the first write it sent, which the test's site refuses",
                () -> assertThat(outcome.published()).as(lines.toString()).isFalse());
        claim("the first write it sent retitles the topic page under the root page, adding the old root's title"
                        + " before its closing paren",
                () -> assertThat(site.writes()).isNotEmpty()
                        .element(0).isEqualTo("PUT /wiki/api/v2/pages/" + TOPIC_ID + " " + THE_TOPIC_FREED));
        claim("no write before it created a page",
                () -> assertThat(site.writes().stream()
                        .takeWhile(write -> !write.startsWith("PUT /wiki/api/v2/pages/" + TOPIC_ID)))
                        .noneMatch(write -> write.startsWith("POST")));
    }

    @Test
    @Story("A language tree retitled on the site is left beside a new tree")
    @DisplayName("A root page whose title its property keeps, a title the profile changed, is retitled in place: the first write the publish sends is the root page's body under the tree's title")
    void aRootPageWhoseTitleItsPropertyKeepsIsRetitledInPlace() throws IOException {
        Rendering rendering = Rendering.drawnIn(folder.resolve("en"));
        SiteInMemory site = new SiteInMemory(folder.resolve("en"), A_PROFILE_TITLE, A_PROFILE_TITLE);
        List<String> lines = new ArrayList<>();
        Publisher.Outcome outcome = publisherFor(site).publish(
                rendering.confluence(), Rendering.RUN,
                Files.createDirectories(folder.resolve("work")), lines::add);

        claim("the publish stopped at the first write it sent, which the test's site refuses",
                () -> assertThat(outcome.published()).as(lines.toString()).isFalse());
        claim("the first write it sent is the root page's body under the tree's title, sent in place",
                () -> assertThat(site.writes()).isNotEmpty()
                        .element(0).isEqualTo("PUT /wiki/api/v2/pages/" + ROOT_ID + " " + THE_TREES_TITLE));
    }

    @Test
    @Story("A language tree retitled on the site is left beside a new tree")
    @DisplayName("A page to be retitled whose body the site gives with no value stops the freeing before any write")
    void aBodyTheSiteGivesWithNoValueStopsTheFreeingBeforeAnyWrite() throws IOException {
        Rendering rendering = Rendering.drawnIn(folder.resolve("en"));
        SiteInMemory site = new SiteInMemory(folder.resolve("en"), RETITLED, THE_TREES_TITLE, true);
        List<String> lines = new ArrayList<>();
        Publisher.Outcome outcome = publisherFor(site).publish(
                rendering.confluence(), Rendering.RUN,
                Files.createDirectories(folder.resolve("work")), lines::add);

        claim("the publish stopped, saying the site gave no body for the topic's page",
                () -> assertThat(outcome.closingLine()).as("published: %s", outcome.published())
                        .contains("the site gave no body for the page " + Rendering.TOPIC_TITLE + " of the tree "
                                + RETITLED));
        claim("and it sent no write", () -> assertThat(site.writes()).isEmpty());
    }

    /** A publisher of the English rendering to the site in memory {@code site}, the profile stating no title. */
    private Publisher publisherFor(SiteInMemory site) {
        Map<String, String> environment = Map.of(StubConfluence.EMAIL_VARIABLE, StubConfluence.USER,
                ConfluenceSite.TOKEN_VARIABLE, StubConfluence.TOKEN);
        return new Publisher(environment::get, site, duration -> { }, Clock.systemUTC(),
                StubConfluence.BASE_URL, StubConfluence.SPACE_KEY, StubConfluence.PARENT_ID, "",
                directory -> ConfluenceValues.NONE);
    }

    /**
     * The site in memory. A page is its id, title, parent, label, key, the title its property holds, its body and the
     * files it holds; the folder {@value StubConfluence#PARENT_ID} holds the root page and under it the topic page, the
     * root page holding the listing file a publish before this one left. It answers the space's read, the parent's read
     * as a folder (and {@code 404} as a page), a label's search, a search by title character for character, the
     * folder's and a page's children, a page's read with or without its body (with no value, where the test asks), a page's property with the title in it,
     * and a page's attachments from the files it holds. Every request that is not a read is recorded, as its method and
     * path and, for a page created or retitled, its title, and answered {@code 403}. Any other read is answered
     * {@code 404}, naming it.
     */
    private static final class SiteInMemory implements ClientHttpRequestFactory {

        private static final JsonMapper JSON = JsonMapper.builder().build();

        private static final String PAGES = "/wiki/api/v2/pages";

        private static final String THE_FOLDER = "/wiki/api/v2/folders/" + StubConfluence.PARENT_ID;

        private static final Pattern A_PAGE = Pattern.compile(PAGES + "/(\\d+)(/properties|/direct-children)?");

        private static final Pattern THE_ATTACHMENTS = Pattern.compile(PAGES + "/(\\d+)/attachments");

        private static final Pattern A_LABEL = Pattern.compile("label = \"([^\"]+)\"");

        private record Page(String id, String title, String parentId, String label, String key, String propertyTitle,
                String body, List<Attachment> attachments) {}

        /**
         * A file a publish before this one left on a page: its id and name, its size, and the file's sha256 as its
         * comment, as the publish sends it.
         */
        private record Attachment(String id, String title, long size, String comment) {}

        private final Map<String, Page> pages = new LinkedHashMap<>();

        private final List<String> writes = new ArrayList<>();

        /** Whether a page's body is read with no value: {@code body} holding no {@code storage.value}. */
        private final boolean bodiesWithNoValue;

        SiteInMemory(Path drawn, String rootTitle, String rootPropertyTitle) throws IOException {
            this(drawn, rootTitle, rootPropertyTitle, false);
        }

        SiteInMemory(Path drawn, String rootTitle, String rootPropertyTitle, boolean bodiesWithNoValue)
                throws IOException {
            this.bodiesWithNoValue = bodiesWithNoValue;
            Path listing = drawn.resolve(Rendering.LISTING);
            pages.put(ROOT_ID, new Page(ROOT_ID, rootTitle, StubConfluence.PARENT_ID, Rendering.LABEL,
                    Rendering.ROOT, rootPropertyTitle, "<p>A body.</p>",
                    List.of(new Attachment("att1", Rendering.LISTING, Files.size(listing),
                            Publisher.sha256(listing)))));
            pages.put(TOPIC_ID, new Page(TOPIC_ID, Rendering.TOPIC_TITLE, ROOT_ID, Rendering.LABEL, Rendering.TOPIC,
                    Rendering.TOPIC_TITLE, "<p>A body.</p>", List.of()));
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
                Matcher page = A_PAGE.matcher(path);
                if (method.equals("POST") && path.equals(PAGES)) {
                    var sent = JSON.readTree(body);
                    writes.add(method + " " + path + " " + sent.path("title").asString("") + " under "
                            + sent.path("parentId").asString(""));
                } else if (method.equals("PUT") && page.matches() && page.group(2) == null) {
                    writes.add(method + " " + path + " " + JSON.readTree(body).path("title").asString(""));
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
                        .filter(page -> page.title().equals(title))
                        .map(SiteInMemory::read).toList()));
            }
            Matcher page = A_PAGE.matcher(path);
            if (page.matches() && pages.containsKey(page.group(1))) {
                Page held = pages.get(page.group(1));
                if (page.group(2) == null) {
                    Map<String, Object> read = new LinkedHashMap<>(read(held));
                    if ("storage".equals(query.get("body-format"))) {
                        read.put("body", bodiesWithNoValue ? Map.of()
                                : Map.of("storage", Map.of("value", held.body())));
                    }
                    return json(200, read);
                }
                if (page.group(2).equals("/properties")) {
                    return json(200, results(Map.of("id", "p" + held.id(), "key", ConfluenceApi.PROPERTY_KEY,
                            "version", Map.of("number", 2),
                            "value", Map.of("key", held.key(), "bodySha256", "0".repeat(64),
                                    "title", held.propertyTitle()))));
                }
                return json(200, childrenOf(held.id()));
            }
            Matcher attachments = THE_ATTACHMENTS.matcher(path);
            if (attachments.matches() && pages.containsKey(attachments.group(1))) {
                Page held = pages.get(attachments.group(1));
                return json(200, Map.of("results", held.attachments().stream()
                        .map(file -> Map.of("id", file.id(), "title", file.title(),
                                "fileSize", file.size(), "comment", file.comment()))
                        .toList()));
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
