package io.algernon.vespera.publish.confluence;

import java.time.Clock;
import java.util.List;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

/**
 * A Confluence publisher whose site takes no request, for a test outside this package that must claim a publish sent
 * nothing (ADR-484 §2, §4): the account's email and token are set and the site, space and parent named, so a publish
 * goes past its values to the page list, and every request it then sends is written down, as its method and path,
 * and answered {@code 403}. No connection is opened.
 */
public final class SiteThatTakesNoRequest {

    private SiteThatTakesNoRequest() {
    }

    /** A publisher of the site, writing each request it is sent into {@code requests}. */
    public static Publisher publisherWritingEachRequestInto(List<String> requests) {
        ClientHttpRequestFactory site = (uri, method) -> new MockClientHttpRequest(method, uri) {
            @Override
            protected ClientHttpResponse executeInternal() {
                requests.add(method.name() + " " + uri.getRawPath());
                return new MockClientHttpResponse(new byte[0], 403);
            }
        };
        return new Publisher(StubConfluence.theAccount(), site, duration -> { }, Clock.systemUTC(),
                StubConfluence.BASE_URL, StubConfluence.SPACE_KEY, StubConfluence.PARENT_ID, "");
    }
}
