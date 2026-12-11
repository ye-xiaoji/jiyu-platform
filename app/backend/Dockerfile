# syntax=docker/dockerfile:1
# 构建上下文为仓库根目录。
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build/backend
COPY app/backend/pom.xml ./
RUN mvn -B -ntp dependency:go-offline
COPY app/backend/src ./src
RUN mvn -B -ntp -DskipTests package && \
    cp target/jiyu-backend-*.jar /build/app.jar

# 运行镜像不要求安装 HTTP 工具；探针只使用 JRE 自带的 API。
RUN <<'EOF'
mkdir -p /build/probe
cat > /build/probe/HealthCheck.java <<'JAVA'
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
public class HealthCheck {
    public static void main(String[] args) throws Exception {
        String port = System.getenv().getOrDefault("SERVER_PORT", "8084");
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/health"))
                .timeout(Duration.ofSeconds(5)).GET().build();
        int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        if (status != 200) System.exit(1);
    }
}
JAVA
javac -d /build/probe /build/probe/HealthCheck.java
EOF

FROM eclipse-temurin:21-jre
RUN groupadd --gid 10001 jiyu && useradd --uid 10001 --gid jiyu --no-create-home jiyu && \
    mkdir -p /app/backend/var/media /app/probe && chown -R jiyu:jiyu /app
WORKDIR /app/backend
COPY --from=build --chown=jiyu:jiyu /build/app.jar ./app.jar
COPY --from=build --chown=jiyu:jiyu /build/probe/HealthCheck.class /app/probe/
USER jiyu
EXPOSE 8084
HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
    CMD ["java", "-cp", "/app/probe", "HealthCheck"]
ENTRYPOINT ["java", "-jar", "app.jar"]
