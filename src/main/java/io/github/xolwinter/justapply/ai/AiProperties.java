package io.github.xolwinter.justapply.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("justapply.ai")
public record AiProperties(String provider, String baseUrl, String model, String apiKey) {

    static final String ANTHROPIC = "anthropic";
    static final String OPENAI = "openai";

    public AiProperties {
        if (ANTHROPIC.equals(provider) && baseUrl.isBlank()) {
            baseUrl = "https://api.anthropic.com/v1";
        }
    }

    boolean ready() {
        return switch (provider) {
            case ANTHROPIC -> !model.isBlank() && !apiKey.isBlank();
            case OPENAI -> !model.isBlank() && !baseUrl.isBlank();
            default -> false;
        };
    }

    /** Never shows the key, even in a log. */
    @Override
    public String toString() {
        return "AiProperties[%s, %s, %s]".formatted(provider, baseUrl, model);
    }
}
