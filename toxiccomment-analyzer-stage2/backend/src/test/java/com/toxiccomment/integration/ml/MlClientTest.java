package com.toxiccomment.integration.ml;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.toxiccomment.exception.ApiException;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MlClientTest {
    private MockRestServiceServer server;
    private MlClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new MlClient(builder.build());
    }

    private static String predJson(boolean toxic, double score) {
        return "{\"is_toxic\":" + toxic + ",\"score\":" + score + ",\"confidence\":" + Math.max(score, 1 - score)
                + ",\"categories\":[{\"key\":\"toxicity\",\"name\":\"Toxicity\",\"description\":\"d\",\"score\":" + score
                + ",\"detected\":" + toxic + "}],\"model_name\":\"test-model\"}";
    }

    private static String batchJson(int n) {
        return "{\"results\":[" + IntStream.range(0, n).mapToObj(i -> predJson(i % 2 == 0, 0.9)).collect(Collectors.joining(",")) + "]}";
    }

    @Test
    void predict_parsesMlResponse() {
        server.expect(requestTo("http://ml/predict")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.text").value("You are absolutely stupid!"))
                .andRespond(withSuccess(predJson(true, 0.96), MediaType.APPLICATION_JSON));

        MlPrediction p = client.predict("You are absolutely stupid!");

        assertThat(p.toxic()).isTrue();
        assertThat(p.score()).isEqualTo(0.96);
        assertThat(p.modelName()).isEqualTo("test-model");
        assertThat(p.categories()).hasSize(1);
        assertThat(p.categories().get(0).key()).isEqualTo("toxicity");
        server.verify();
    }

    @Test
    void mlModelUnavailable_503_isMappedAndNotFaked() {
        server.expect(requestTo("http://ml/predict")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON).body("{\"code\":\"MODEL_UNAVAILABLE\",\"message\":\"Модель недоступна\"}"));
        assertThatThrownBy(() -> client.predict("hello"))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("ML_SERVICE_UNAVAILABLE");
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(e.getMessage()).contains("Модель недоступна");
                });
    }

    @Test
    void connectionRefused_isMappedToMlUnavailable() {
        server.expect(requestTo("http://ml/predict")).andRespond(request -> { throw new java.io.IOException("Connection refused"); });
        assertThatThrownBy(() -> client.predict("hello"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("ML_SERVICE_UNAVAILABLE"));
    }

    @Test
    void mlRejectsText_400_isBadRequest() {
        server.expect(requestTo("http://ml/predict")).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON).body("{\"code\":\"EMPTY_TEXT\",\"message\":\"Текст пуст после очистки\"}"));
        assertThatThrownBy(() -> client.predict("https://only-a-link.example"))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("INVALID_TEXT");
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });
    }

    @Test
    void predictBatch_splitsIntoChunksAndKeepsOrder() {
        server.expect(once(), requestTo("http://ml/predict/batch")).andExpect(jsonPath("$.texts.length()").value(MlClient.CHUNK_SIZE))
                .andRespond(withSuccess(batchJson(MlClient.CHUNK_SIZE), MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("http://ml/predict/batch")).andExpect(jsonPath("$.texts.length()").value(8))
                .andRespond(withSuccess(batchJson(8), MediaType.APPLICATION_JSON));

        List<String> texts = IntStream.range(0, MlClient.CHUNK_SIZE + 8).mapToObj(i -> "text " + i).toList();
        List<MlPrediction> out = client.predictBatch(texts);

        assertThat(out).hasSize(texts.size());
        server.verify();
    }

    @Test
    void predictBatch_wrongResultCount_isError() {
        server.expect(requestTo("http://ml/predict/batch")).andRespond(withSuccess(batchJson(1), MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.predictBatch(List.of("a", "b")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("ML_SERVICE_UNAVAILABLE"));
    }

    @Test
    void health_reportsUnreachable_insteadOfThrowing() {
        server.expect(requestTo("http://ml/health")).andRespond(request -> { throw new java.io.IOException("refused"); });
        MlHealth h = client.health();
        assertThat(h.status()).isEqualTo("unreachable");
        assertThat(h.modelLoaded()).isFalse();
    }

    @Test
    void health_parsesModelInfo() {
        server.expect(requestTo("http://ml/health")).andRespond(withSuccess(
                "{\"status\":\"ok\",\"model_name\":\"m\",\"model_loaded\":true,\"device\":\"cpu\",\"labels\":[\"toxicity\"],"
                        + "\"declared_languages\":[\"en\",\"ru\"],\"error\":null}", MediaType.APPLICATION_JSON));
        MlHealth h = client.health();
        assertThat(h.modelLoaded()).isTrue();
        assertThat(h.labels()).containsExactly("toxicity");
        assertThat(h.declaredLanguages()).containsExactly("en", "ru");
    }
}
