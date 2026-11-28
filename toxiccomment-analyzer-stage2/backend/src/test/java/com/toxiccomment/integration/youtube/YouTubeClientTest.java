package com.toxiccomment.integration.youtube;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toxiccomment.exception.ApiException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

class YouTubeClientTest {
    private MockRestServiceServer server;
    private YouTubeClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://yt.test/v3");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new YouTubeClient(builder.build(), "test-key", new ObjectMapper());
    }

    private static String item(String id, String text) {
        return "{\"id\":\"" + id + "\",\"snippet\":{\"topLevelComment\":{\"id\":\"" + id + "\",\"snippet\":{"
                + "\"textOriginal\":\"" + text + "\",\"authorDisplayName\":\"Author\",\"publishedAt\":\"2024-05-01T10:00:00Z\"}}}}";
    }

    private static ResponseCreator json(String body) {
        return withSuccess(body, MediaType.APPLICATION_JSON);
    }

    private static ResponseCreator error(HttpStatus status, String reason) {
        return withStatus(status).contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"code\":" + status.value() + ",\"message\":\"m\",\"errors\":[{\"reason\":\"" + reason + "\"}]}}");
    }

    @Test
    void isConfigured_dependsOnKey() {
        assertThat(client.isConfigured()).isTrue();
        assertThat(new YouTubeClient(RestClient.create(), "", new ObjectMapper()).isConfigured()).isFalse();
        assertThat(new YouTubeClient(RestClient.create(), null, new ObjectMapper()).isConfigured()).isFalse();
    }

    @Test
    void fetchVideo_returnsMetadata() {
        server.expect(requestTo(containsString("/videos"))).andRespond(
                json("{\"items\":[{\"snippet\":{\"title\":\"My video\",\"channelTitle\":\"Chan\"}}]}"));
        VideoMeta meta = client.fetchVideo("dQw4w9WgXcQ");
        assertThat(meta.title()).isEqualTo("My video");
        assertThat(meta.channelTitle()).isEqualTo("Chan");
        assertThat(meta.url()).endsWith("dQw4w9WgXcQ");
        server.verify();
    }

    @Test
    void fetchVideo_emptyItems_isVideoNotFound() {
        server.expect(requestTo(containsString("/videos"))).andRespond(json("{\"items\":[]}"));
        assertThatThrownBy(() -> client.fetchVideo("dQw4w9WgXcQ"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("VIDEO_NOT_FOUND"));
    }

    @Test
    void fetchComments_followsPagination() {
        server.expect(requestTo(containsString("maxResults=10"))).andRespond(
                json("{\"nextPageToken\":\"T2\",\"items\":[" + item("c1", "one") + "," + item("c2", "two") + "]}"));
        server.expect(requestTo(containsString("pageToken=T2"))).andRespond(
                json("{\"items\":[" + item("c3", "three") + "]}"));

        List<RawComment> comments = client.fetchComments("dQw4w9WgXcQ", 10);

        assertThat(comments).extracting(RawComment::externalId).containsExactly("c1", "c2", "c3");
        assertThat(comments.get(0).text()).isEqualTo("one");
        assertThat(comments.get(0).publishedAt()).isNotNull();
        server.verify();
    }

    @Test
    void fetchComments_stopsAtMax() {
        server.expect(requestTo(containsString("maxResults=2"))).andRespond(
                json("{\"nextPageToken\":\"T2\",\"items\":[" + item("c1", "a") + "," + item("c2", "b") + "," + item("c3", "c") + "]}"));
        assertThat(client.fetchComments("dQw4w9WgXcQ", 2)).hasSize(2);
        server.verify();   // второй запрос не выполнялся
    }

    @Test
    void commentsDisabled_isMapped() {
        server.expect(requestTo(containsString("/commentThreads"))).andRespond(error(HttpStatus.FORBIDDEN, "commentsDisabled"));
        assertThatThrownBy(() -> client.fetchComments("dQw4w9WgXcQ", 10))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("COMMENTS_DISABLED");
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                });
    }

    @Test
    void quotaExceeded_isMapped() {
        server.expect(requestTo(containsString("/commentThreads"))).andRespond(error(HttpStatus.FORBIDDEN, "quotaExceeded"));
        assertThatThrownBy(() -> client.fetchComments("dQw4w9WgXcQ", 10))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("YOUTUBE_QUOTA_EXCEEDED");
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                });
    }

    @Test
    void invalidKey_isMapped_andDoesNotLeakKey() {
        server.expect(requestTo(containsString("/videos"))).andRespond(error(HttpStatus.BAD_REQUEST, "keyInvalid"));
        assertThatThrownBy(() -> client.fetchVideo("dQw4w9WgXcQ"))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("YOUTUBE_API_KEY_INVALID");
                    assertThat(e.getMessage()).doesNotContain("test-key");
                });
    }

    @Test
    void networkFailure_isMapped() {
        server.expect(requestTo(containsString("/videos"))).andRespond(request -> { throw new java.io.IOException("refused"); });
        assertThatThrownBy(() -> client.fetchVideo("dQw4w9WgXcQ"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("YOUTUBE_API_ERROR"));
    }
}
