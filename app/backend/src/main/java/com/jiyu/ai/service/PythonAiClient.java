package com.jiyu.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.ai.config.AiProperties;
import com.jiyu.ai.dto.AiDtos;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 内部 Python 协议适配器；正文和签名均不进入日志，取消会关闭响应体。 */
@Component
@RequiredArgsConstructor
public class PythonAiClient {
    private final AiProperties properties;
    private final ObjectMapper mapper;
    private static final ScheduledExecutorService DEADLINES = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "python-ai-deadline");
        thread.setDaemon(true);
        return thread;
    });

    public record History(String role, String content) {}
    public record Request(Long user_id, Long session_id, String message, Long context_product_id,
            List<History> history, String trace_id) {}
    /** model 与 promptVersion 只用于落库与对账；旧版 Python 未返回时为空。 */
    public record Result(String content, List<AiDtos.SourceView> sources, int promptTokens, int completionTokens,
            String model, String promptVersion, JsonNode proposedAction) {}
    public interface Handler {
        void delta(String text);
        void done(Result result);
        void error(String code, String message);
    }

    public Result chat(Request request) {
        try (HttpClient client = client()) {
            HttpResponse<String> response = client.send(request(request, "/internal/v1/chat"),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() / 100 != 2) throw unavailable();
            Result result = result(mapper.readTree(response.body()));
            if (result.content() == null || result.content().isBlank()) throw unavailable();
            return result;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (Exception exception) {
            throw unavailable();
        }
    }

    public StreamHandle stream(Request request, Handler handler) {
        StreamHandle handle = new StreamHandle();
        Thread worker = Thread.ofVirtual().unstarted(() -> {
            var deadline = DEADLINES.schedule(handle::cancel, properties.getPythonReadTimeout().toMillis(), TimeUnit.MILLISECONDS);
            try (HttpClient client = client()) {
                HttpResponse<InputStream> response = client.send(request(request, "/internal/v1/chat/stream"),
                        HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream body = response.body();
                        BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
                    handle.attach(body);
                    if (response.statusCode() / 100 != 2) throw unavailable();
                    String event = "";
                    StringBuilder data = new StringBuilder();
                    String line;
                    while (!handle.cancelled.get() && (line = reader.readLine()) != null) {
                        if (line.isEmpty()) {
                            if (!data.isEmpty()) {
                                JsonNode json = mapper.readTree(data.toString());
                                switch (event) {
                                    case "delta" -> {
                                        if (!json.path("text").isTextual()) throw unavailable();
                                        handler.delta(json.get("text").asText());
                                    }
                                    case "done" -> { handler.done(result(json)); return; }
                                    case "error" -> {
                                        if (!json.path("code").isTextual() || !json.path("message").isTextual()) throw unavailable();
                                        handler.error(json.get("code").asText(), json.get("message").asText());
                                        return;
                                    }
                                    default -> throw unavailable();
                                }
                            }
                            event = "";
                            data.setLength(0);
                        } else if (line.startsWith("event:")) {
                            event = line.substring(6).trim();
                        } else if (line.startsWith("data:")) {
                            if (!data.isEmpty()) data.append('\n');
                            data.append(line.substring(5).stripLeading());
                        }
                    }
                    throw unavailable();
                }
            } catch (Exception exception) {
                // 取消中断只用于停止远程读取，终态回调仍需获得数据库连接保存部分回答。
                Thread.interrupted();
                handler.error("AI_UNAVAILABLE", "AI 服务暂时不可用");
            } finally {
                deadline.cancel(false);
                handle.closeBody();
            }
        });
        handle.worker = worker;
        worker.start();
        return handle;
    }

    public static class StreamHandle {
        private final AtomicBoolean cancelled = new AtomicBoolean();
        private volatile InputStream body;
        private volatile Thread worker;
        private void attach(InputStream stream) {
            body = stream;
            if (cancelled.get()) closeBody();
        }
        private void closeBody() {
            InputStream stream = body;
            if (stream != null) try { stream.close(); } catch (Exception ignored) { }
        }
        public void cancel() {
            cancelled.set(true);
            if (worker != null && worker != Thread.currentThread()) worker.interrupt();
            closeBody();
        }
    }

    private HttpClient client() {
        return HttpClient.newBuilder().connectTimeout(properties.getPythonConnectTimeout()).build();
    }

    private HttpRequest request(Request request, String path) throws Exception {
        byte[] body = mapper.writeValueAsBytes(request);
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(properties.getPythonInternalSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(
                (timestamp + "\nPOST\n" + path + "\n" + hash).getBytes(StandardCharsets.UTF_8)));
        URI base = URI.create(properties.getPythonBaseUrl());
        if (base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null
                || base.getFragment() != null || !(base.getPath().isEmpty() || base.getPath().equals("/"))) throw unavailable();
        return HttpRequest.newBuilder(base.resolve(path)).timeout(properties.getPythonReadTimeout())
                .header("Content-Type", "application/json").header("X-Internal-Timestamp", timestamp)
                .header("X-Internal-Signature", signature).header("X-User-Id", request.user_id().toString())
                .header("X-Trace-Id", request.trace_id()).POST(HttpRequest.BodyPublishers.ofByteArray(body)).build();
    }

    private Result result(JsonNode json) {
        if (!json.isObject() || !json.path("sources").isArray()
                || !json.path("promptTokens").isIntegralNumber() || !json.path("completionTokens").isIntegralNumber()
                || !json.path("promptTokens").canConvertToInt() || !json.path("completionTokens").canConvertToInt()
                || json.path("promptTokens").asInt() < 0 || json.path("completionTokens").asInt() < 0) throw unavailable();
        List<AiDtos.SourceView> sources = new java.util.ArrayList<>();
        for (JsonNode source : json.get("sources")) {
            if (!source.path("type").isTextual() || !source.path("id").canConvertToLong()
                    || !source.path("title").isTextual()) throw unavailable();
            sources.add(new AiDtos.SourceView(source.get("type").asText(), source.get("id").asLong(), source.get("title").asText()));
        }
        return new Result(json.path("content").asText(null), List.copyOf(sources),
                json.get("promptTokens").asInt(), json.get("completionTokens").asInt(),
                optionalText(json, "model", 64), optionalText(json, "promptVersion", 32),
                AiDtos.ProposedActionView.fromJson(json.get("proposedAction")) == null ? null : json.get("proposedAction"));
    }

    /** 新增字段按可选处理：旧版 Python 不返回时留空，且截断到列宽避免写库失败。 */
    private String optionalText(JsonNode json, String field, int maxLength) {
        JsonNode value = json.path(field);
        if (!value.isTextual() || value.asText().isBlank()) return null;
        String text = value.asText();
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private BizException unavailable() { return new BizException(ErrorCode.AI_UNAVAILABLE); }
}
