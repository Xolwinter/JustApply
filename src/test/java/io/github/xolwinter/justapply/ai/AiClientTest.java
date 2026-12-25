package io.github.xolwinter.justapply.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Talks to a small HTTP server standing in for the AI service. */
class AiClientTest {

    private HttpServer server;
    private String reply;
    private int status = 200;
    private String path;
    private String key;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            path = exchange.getRequestURI().getPath();
            key = exchange.getRequestHeaders().getFirst("x-api-key");
            byte[] body = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private AiClient client(String provider) {
        return new AiClient(new AiProperties(provider, "http://127.0.0.1:" + server.getAddress().getPort() + "/v1", "m", "k"));
    }

    @Test
    void readsClaudeAnswers() {
        reply = "{\"content\": [{\"type\": \"thinking\"}, {\"type\": \"text\", \"text\": \"héllo\"}]}";
        assertThat(client("anthropic").complete("hi")).isEqualTo("héllo");
        assertThat(path).isEqualTo("/v1/messages");
        assertThat(key).isEqualTo("k");
    }

    @Test
    void readsOpenAiCompatibleAnswers() {
        reply = "{\"choices\": [{\"message\": {\"content\": \"hello\"}}]}";
        assertThat(client("openai").complete("hi")).isEqualTo("hello");
        assertThat(path).isEqualTo("/v1/chat/completions");
    }

    @Test
    void explainsFailures() {
        reply = "{\"error\": \"bad key\"}";
        status = 401;
        assertThatThrownBy(() -> client("anthropic").complete("hi")).isInstanceOf(AiException.class)
                .hasMessageContaining("401").hasMessageContaining("bad key");
        status = 200;
        reply = "{\"stop_reason\": \"max_tokens\", \"content\": []}";
        assertThatThrownBy(() -> client("anthropic").complete("hi")).hasMessageContaining("cut off");
    }
}
