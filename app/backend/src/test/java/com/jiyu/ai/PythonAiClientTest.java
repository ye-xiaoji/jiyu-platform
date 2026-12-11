package com.jiyu.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.ai.config.AiProperties;
import com.jiyu.ai.service.PythonAiClient;
import com.jiyu.common.error.BizException;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 仅访问环回 HttpServer，验证真实字节签名及流协议，不访问模型。 */
class PythonAiClientTest {
    private HttpServer server;
    private PythonAiClient client;
    private AiProperties properties;
    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicReference<Throwable> serverFailure = new AtomicReference<>();
    private static final String PROPOSAL = "{\"type\":\"create_purchase_intent\",\"status\":\"requires_confirmation\","
            + "\"payload\":{\"productId\":7,\"message\":\"buy robot\"}}";
    private static final String RESULT = "{\"content\":\"answer\",\"sources\":[{\"type\":\"PRODUCT\",\"id\":7,\"title\":\"robot\"}],\"promptTokens\":2,\"completionTokens\":3,\"proposedAction\":" + PROPOSAL + "}";

    @BeforeEach void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        properties = new AiProperties();
        properties.setPythonBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        properties.setPythonInternalSecret("local-test-secret");
        client = new PythonAiClient(properties, mapper);
    }
    @AfterEach void stop() { server.stop(0); }
    private PythonAiClient.Request request() {
        return new PythonAiClient.Request(1L, 2L, "hello", 7L,
                List.of(new PythonAiClient.History("user", "before")), "trace-test");
    }
    @Test void signsExactRawBodyAndMapsResponse() {
        server.createContext("/internal/v1/chat", exchange -> {
            try {
                byte[] body = exchange.getRequestBody().readAllBytes();
                var json = mapper.readTree(body);
                assertThat(json.get("user_id").asLong()).isEqualTo(1);
                assertThat(json.get("session_id").asLong()).isEqualTo(2);
                assertThat(json.get("context_product_id").asLong()).isEqualTo(7);
                assertThat(json.get("message").asText()).isEqualTo("hello");
                assertThat(json.get("history").get(0).get("role").asText()).isEqualTo("user");
                assertThat(json.get("trace_id").asText()).isEqualTo("trace-test");
                assertThat(exchange.getRequestMethod()).isEqualTo("POST");
                assertThat(exchange.getRequestHeaders().getFirst("X-User-Id")).isEqualTo("1");
                assertThat(exchange.getRequestHeaders().getFirst("X-Trace-Id")).isEqualTo("trace-test");
                String ts = exchange.getRequestHeaders().getFirst("X-Internal-Timestamp");
                assertThat(Math.abs(java.time.Instant.now().getEpochSecond() - Long.parseLong(ts))).isLessThan(5);
                String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
                Mac mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec("local-test-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
                String signed = HexFormat.of().formatHex(mac.doFinal((ts + "\nPOST\n/internal/v1/chat\n" + hash).getBytes(StandardCharsets.UTF_8)));
                assertThat(exchange.getRequestHeaders().getFirst("X-Internal-Signature")).isEqualTo(signed);
                exchange.sendResponseHeaders(200, RESULT.length());
                exchange.getResponseBody().write(RESULT.getBytes(StandardCharsets.UTF_8));
            } catch (Throwable failure) { serverFailure.set(failure); }
            finally { exchange.close(); }
        });
        var result = client.chat(request());
        assertThat(serverFailure.get()).isNull();
        assertThat(result.content()).isEqualTo("answer");
        assertThat(result.sources().getFirst().id()).isEqualTo(7);
        assertThat(result.promptTokens()).isEqualTo(2);
        assertThat(result.proposedAction().path("type").asText()).isEqualTo("create_purchase_intent");
        assertThat(result.proposedAction().path("payload").path("productId").asInt()).isEqualTo(7);
        assertThat(result.proposedAction().path("payload").path("message").asText()).isEqualTo("buy robot");
    }
    @Test void parsesDeltaDoneAndError() throws Exception {
        respond(200, "event: delta\ndata: {\"text\":\"a\"}\n\nevent: done\ndata: " + RESULT + "\n\n");
        Probe probe = new Probe();
        client.stream(request(), probe);
        assertThat(probe.finished.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(probe.text.toString()).isEqualTo("a");
        assertThat(probe.result.get().completionTokens()).isEqualTo(3);
        assertThat(probe.result.get().proposedAction()).isEqualTo(mapper.readTree(PROPOSAL));
        server.removeContext("/internal/v1/chat");
        respond(200, "event: error\ndata: {\"code\":\"AI_UNAVAILABLE\",\"message\":\"failed\"}\n\n");
        Probe error = new Probe(); client.stream(request(), error);
        assertThat(error.finished.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(error.error.get()).isEqualTo("AI_UNAVAILABLE");
    }
    @Test void rejectsNon2xxAndMalformedPayloads() throws Exception {
        respond(503, "unavailable");
        assertThatThrownBy(() -> client.chat(request())).isInstanceOf(BizException.class);
        Probe probe = new Probe(); client.stream(request(), probe);
        assertThat(probe.finished.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(probe.error.get()).isEqualTo("AI_UNAVAILABLE");
        server.removeContext("/internal/v1/chat"); respond(200, "invalid-json");
        assertThatThrownBy(() -> client.chat(request())).isInstanceOf(BizException.class);
    }
    @Test void cancelClosesBlockedStreamAndDeadlineAlsoTerminates() throws Exception {
        CountDownLatch closed = new CountDownLatch(2);
        server.createContext("/internal/v1/chat/stream", exchange -> {
            try {
                exchange.sendResponseHeaders(200, 0);
                while (true) {
                    exchange.getResponseBody().write("event: delta\ndata: {\"text\":\"x\"}\n\n".getBytes(StandardCharsets.UTF_8));
                    exchange.getResponseBody().flush();
                    Thread.sleep(30);
                }
            } catch (Exception ignored) { closed.countDown(); }
            finally { exchange.close(); }
        });
        Probe probe = new Probe(); var handle = client.stream(request(), probe);
        assertThat(probe.delta.await(5, TimeUnit.SECONDS)).isTrue();
        handle.cancel();
        assertThat(probe.finished.await(5, TimeUnit.SECONDS)).isTrue();
        properties.setPythonReadTimeout(Duration.ofMillis(200));
        Probe timeout = new Probe(); client.stream(request(), timeout);
        assertThat(timeout.finished.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(closed.await(5, TimeUnit.SECONDS)).isTrue();
    }

    @Test void optionalMalformedProposalsDoNotBreakAnswers() {
        String[] proposals = {"null", "[]", "{}", "{\"type\":\"unknown\",\"status\":\"requires_confirmation\",\"payload\":{}}",
                "{\"type\":\"add_to_cart\",\"status\":\"executed\",\"payload\":{}}",
                "{\"type\":\"add_to_cart\",\"status\":\"requires_confirmation\",\"payload\":[]}",
                "{\"type\":\"add_to_cart\",\"status\":\"requires_confirmation\",\"payload\":{\"productId\":\"7\"}}",
                "{\"type\":\"add_to_cart\",\"status\":\"requires_confirmation\",\"payload\":{\"message\":7}}"};
        for (String proposal : proposals) {
            respond(200, RESULT.replace(PROPOSAL, proposal));
            var result = client.chat(request());
            assertThat(result.proposedAction()).isNull();
            assertThat(result.content()).isEqualTo("answer");
            assertThat(result.promptTokens()).isEqualTo(2);
            server.removeContext("/internal/v1/chat");
        }
        respond(200, RESULT.replace(",\"proposedAction\":" + PROPOSAL, ""));
        assertThat(client.chat(request()).proposedAction()).isNull();
    }

    private void respond(int status, String body) {
        server.createContext("/internal/v1/chat", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes); exchange.close();
        });
    }
    private static class Probe implements PythonAiClient.Handler {
        final CountDownLatch finished = new CountDownLatch(1), delta = new CountDownLatch(1);
        final StringBuilder text = new StringBuilder();
        final AtomicReference<PythonAiClient.Result> result = new AtomicReference<>();
        final AtomicReference<String> error = new AtomicReference<>();
        public void delta(String value) { text.append(value); delta.countDown(); }
        public void done(PythonAiClient.Result value) { result.set(value); finished.countDown(); }
        public void error(String code, String message) { error.set(code); finished.countDown(); }
    }
}
