package io.github.xolwinter.justapply.ai;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;

/** Reads the JSON object of an answer, even when the AI wrapped it in a sentence or a code block. */
@Component
public class AnswerReader {

    private final JsonMapper json;

    AnswerReader(JsonMapper json) {
        this.json = json.rebuild()
                .disable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .enable(EnumFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
                .build();
    }

    /** @param required a field that proves the answer is for this task */
    public <T> T read(String answer, Class<T> type, String required) {
        for (int at = answer.indexOf('{'); at >= 0; at = answer.indexOf('{', at + 1)) {
            JsonNode node;
            try {
                node = json.readTree(answer.substring(at));
            } catch (JacksonException e) {
                continue; // not the start of the JSON: try the next brace
            }
            if (!node.has(required)) {
                break;
            }
            try {
                return json.treeToValue(node, type);
            } catch (JacksonException e) {
                break;
            }
        }
        throw new AiException("The answer does not have the expected structure. Try again.");
    }
}
