package io.github.xolwinter.justapply.ai;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/** Sends one prompt to the configured model and returns its text. */
@Component
class AiClient {

    private final AiProperties settings;
    private final RestClient http;

    AiClient(AiProperties settings) {
        this.settings = settings;
        var requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        requests.setReadTimeout(Duration.ofMinutes(5));
        this.http = RestClient.builder().requestFactory(requests).build();
    }

    String complete(String prompt) {
        if (!settings.ready()) {
            throw new AiException("No AI is connected. Fill in .env, or choose “Use my own chat”.");
        }
        try {
            String text = settings.provider().equals(AiProperties.ANTHROPIC) ? askClaude(prompt) : askOpenAi(prompt);
            if (text.isBlank()) {
                throw new AiException("The AI sent an empty answer. Try again.");
            }
            return text;
        } catch (RestClientResponseException e) {
            throw new AiException("The AI service answered %d: %s".formatted(e.getStatusCode().value(),
                    e.getResponseBodyAsString().lines().limit(5).collect(Collectors.joining(" "))));
        } catch (ResourceAccessException e) {
            throw new AiException("Could not reach the AI at " + settings.baseUrl() + ".");
        } catch (RestClientException e) {
            throw new AiException("The AI service sent an answer in an unexpected format.");
        }
    }

    private String askClaude(String prompt) {
        JsonNode answer = post("/messages", Map.of("model", settings.model(), "max_tokens", 16000,
                "messages", message(prompt)), "x-api-key", settings.apiKey());
        if (answer.path("stop_reason").asString("").equals("max_tokens")) {
            throw new AiException("The AI's answer was cut off. Try with a shorter text.");
        }
        return StreamSupport.stream(answer.path("content").spliterator(), false)
                .map(block -> block.path("text").asString(""))
                .collect(Collectors.joining());
    }

    private String askOpenAi(String prompt) {
        JsonNode answer = post("/chat/completions", Map.of("model", settings.model(), "messages", message(prompt)),
                "Authorization", "Bearer " + settings.apiKey());
        return answer.path("choices").path(0).path("message").path("content").asString("");
    }

    private static List<Map<String, String>> message(String prompt) {
        return List.of(Map.of("role", "user", "content", prompt));
    }

    private JsonNode post(String path, Object body, String authHeader, String authValue) {
        JsonNode answer = http.post().uri(settings.baseUrl() + path)
                .header(authHeader, authValue)
                .header("anthropic-version", "2023-06-01") // ignored by the other providers
                .body(body).retrieve().body(JsonNode.class);
        if (answer == null) {
            throw new AiException("The AI sent an empty answer. Try again.");
        }
        return answer;
    }
}
