package com.jiyu.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jiyu.AbstractIntegrationTest;
import com.jiyu.ai.dto.AiDtos;
import com.jiyu.ai.service.AiService;
import com.jiyu.ai.store.AiQuotaStore;
import com.jiyu.common.error.BizException;
import com.jiyu.common.security.JwtTokenProvider;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 真实数据库与环回 Python 替身联合验证；不访问外部模型或共享 Redis。 */
@AutoConfigureMockMvc
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AiPythonEngineIntegrationTest extends AbstractIntegrationTest {
    private static final String PROPOSAL = "{\"type\":\"create_purchase_intent\",\"status\":\"requires_confirmation\","
            + "\"payload\":{\"productId\":7,\"message\":\"buy robot\"}}";
    private static final AtomicInteger calls = new AtomicInteger();
    private static final HttpServer SERVER = startServer();
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("jiyu.ai.engine", () -> "python");
        registry.add("jiyu.ai.python-base-url", () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
        registry.add("jiyu.ai.python-internal-secret", () -> "integration-test-secret");
    }
    private static HttpServer startServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/internal/v1/chat", exchange -> {
                calls.incrementAndGet();
                String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                boolean stream = exchange.getRequestURI().getPath().endsWith("/stream");
                String body = "{\"content\":\"answer\",\"sources\":[],\"promptTokens\":2,\"completionTokens\":3,"
                        + "\"model\":\"mock-model\",\"promptVersion\":\"p1-1\",\"proposedAction\":" + PROPOSAL + "}";
                if (stream) body = "event: delta\ndata: {\"text\":\"answer\"}\n\n"
                        + (request.contains("fail") ? "event: error\ndata: {\"code\":\"AI_UNAVAILABLE\",\"message\":\"failed\"}\n\n"
                        : "event: done\ndata: {\"sources\":[],\"promptTokens\":2,\"completionTokens\":3,"
                                + "\"model\":\"mock-model\",\"promptVersion\":\"p1-1\",\"proposedAction\":" + PROPOSAL + "}\n\n");
                if (request.contains("no-proposal")) body = body.replace(",\"proposedAction\":" + PROPOSAL, "");
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", stream ? "text/event-stream" : "application/json");
                exchange.sendResponseHeaders(request.contains("sync-fail") ? 503 : 200, bytes.length);
                exchange.getResponseBody().write(bytes); exchange.close();
            });
            server.start(); return server;
        } catch (Exception failure) { throw new IllegalStateException(failure); }
    }
    @AfterAll static void stop() { SERVER.stop(0); }
    @Autowired AiService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired JwtTokenProvider jwt;
    @Autowired AiQuotaStore quota;
    private long user;
    private long session;
    @BeforeEach void setup() {
        String name = "py-" + UUID.randomUUID().toString().substring(0, 20);
        user = jdbc.queryForObject("INSERT INTO sys_user(username,email,password_hash,nickname,role,status,email_verified) "
                + "VALUES (?, ?, 'unused-test-hash', 'python-test', 'USER', 'NORMAL', TRUE) RETURNING id",
                Long.class, name, name + "@example.com");
        session = service.createSession(user, new AiDtos.CreateSessionRequest(null, null)).id();
        calls.set(0);
    }
    @AfterEach void cleanup() {
        jdbc.update("DELETE FROM ai_call_log WHERE user_id = ?", user);
        jdbc.update("DELETE FROM ai_message WHERE session_id IN (SELECT id FROM ai_session WHERE user_id = ?)", user);
        jdbc.update("DELETE FROM ai_session WHERE user_id = ?", user);
        jdbc.update("DELETE FROM sys_user WHERE id = ?", user);
    }
    @Test void syncPersistsMessagesTokensAndFailureAudit() {
        var result = service.sendMessage(user, session, "hello");
        assertThat(result.assistantMessage().content()).isEqualTo("answer");
        assertThat(result.assistantMessage().promptTokens()).isEqualTo(2);
        assertProposal(result.assistantMessage());
        assertThat(result.userMessage().proposedAction()).isNull();
        assertProposal(service.detail(user, session).messages().getLast());
        assertThat(jdbc.queryForObject("SELECT proposed_action->>'type' FROM ai_message WHERE id = ?",
                String.class, result.assistantMessage().id())).isEqualTo("create_purchase_intent");
        assertThat(service.detail(user, session).messages()).hasSize(2);
        assertThat(jdbc.queryForObject("SELECT title FROM ai_session WHERE id = ?", String.class, session)).isEqualTo("hello");
        assertThatThrownBy(() -> service.sendMessage(user, session, "sync-fail")).isInstanceOf(BizException.class);
        assertThat(service.detail(user, session).messages()).hasSize(3);
        assertThat(jdbc.queryForList("SELECT status FROM ai_call_log WHERE session_id = ? ORDER BY id", String.class, session))
                .containsExactly("SUCCESS", "FAILED");
        assertThat(quota.current(user, LocalDate.now())).isEqualTo(2);
    }
    @Test void streamDonePersistsCompleteAnswer() throws Exception {
        String body = stream("hello");
        assertThat(body).contains("event:delta", "event:done", "messageId", "promptTokens").doesNotContain("event:cancel");
        assertThat(service.detail(user, session).messages()).hasSize(2);
        assertThat(service.detail(user, session).messages().getLast().incomplete()).isFalse();
        assertProposal(service.detail(user, session).messages().getLast());
        assertThat(body).contains("\"proposedAction\":", "\"productId\":7", "\"message\":\"buy robot\"");
        var detail = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                "/api/ai/sessions/" + session).header("Authorization", "Bearer " + jwt.createAccessToken(user, "USER")))
                .andReturn();
        assertThat(detail.getResponse().getContentAsString()).contains("\"proposedAction\":", "create_purchase_intent");
        assertThat(jdbc.queryForObject("SELECT status FROM ai_call_log WHERE session_id = ?", String.class, session)).isEqualTo("SUCCESS");
    }
    @Test void streamErrorSavesPartialExactlyOnce() throws Exception {
        String body = stream("fail");
        assertThat(body).contains("event:delta", "event:error").doesNotContain("event:done", "event:cancel");
        assertThat(service.detail(user, session).messages()).hasSize(2);
        assertThat(service.detail(user, session).messages().getLast().incomplete()).isTrue();
        assertThat(service.detail(user, session).messages().getLast().proposedAction()).isNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ai_call_log WHERE session_id = ? AND status = 'FAILED'", Integer.class, session)).isEqualTo(1);
    }
    @Test void invalidOwnershipContentAndQuotaNeverCallPythonOrInsertMessages() {
        assertThatThrownBy(() -> service.sendMessage(user + 100000, session, "hello")).isInstanceOf(BizException.class);
        assertThatThrownBy(() -> service.sendMessage(user, session, " ")).isInstanceOf(BizException.class);
        assertThatThrownBy(() -> service.sendMessage(user, session, "x".repeat(2001))).isInstanceOf(BizException.class);
        for (int i = 0; i < 20; i++) quota.increment(user, LocalDate.now(), Duration.ofHours(1));
        assertThatThrownBy(() -> service.sendMessage(user, session, "hello")).isInstanceOf(BizException.class);
        assertThat(calls.get()).isZero();
        assertThat(service.detail(user, session).messages()).isEmpty();
    }
    @Test void callAuditRecordsEngineTraceModelAndPromptVersion() {
        service.sendMessage(user, session, "hello");
        java.util.Map<String, Object> log = jdbc.queryForMap(
                "SELECT engine, trace_id, model FROM ai_call_log WHERE session_id = ? AND status = 'SUCCESS'", session);
        assertThat(log.get("engine")).isEqualTo("python");
        assertThat((String) log.get("trace_id")).isNotBlank();
        assertThat(log.get("model")).isEqualTo("mock-model");
        assertThat(jdbc.queryForObject(
                "SELECT prompt_version FROM ai_message WHERE session_id = ? AND role = 'ASSISTANT'", String.class,
                session)).isEqualTo("p1-1");
    }


    private void assertProposal(AiDtos.MessageView message) {
        assertThat(message.proposedAction().type()).isEqualTo("create_purchase_intent");
        assertThat(message.proposedAction().status()).isEqualTo("requires_confirmation");
        assertThat(message.proposedAction().payload().path("productId").asInt()).isEqualTo(7);
        assertThat(message.proposedAction().payload().path("message").asText()).isEqualTo("buy robot");
    }

    @Test void legacyResponsesHaveNoProposal() throws Exception {
        var sync = service.sendMessage(user, session, "no-proposal");
        assertThat(sync.assistantMessage().proposedAction()).isNull();
        assertThat(service.detail(user, session).messages().getLast().proposedAction()).isNull();
        assertThat(stream("no-proposal")).contains("\"proposedAction\":null");
        assertThat(service.detail(user, session).messages().getLast().proposedAction()).isNull();
    }

    private String stream(String content) throws Exception {
        var result = mvc.perform(post("/api/ai/sessions/" + session + "/messages/stream")
                .header("Authorization", "Bearer " + jwt.createAccessToken(user, "USER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + content + "\"}")).andReturn();
        result.getAsyncResult(10000);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch(result)).andReturn();
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
