package io.github.xolwinter.justapply.enhance;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.xolwinter.justapply.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class EnhanceTest extends ApiTest {

    private static final String ANSWER = """
            Sure! Here is {the result}:
            ```json
            {"facts": [
               {"category": "result", "text": "Migrated 12 processes", "quote": "migration of  12 processes"},
               {"category": "gadget", "text": "Used Kubernetes", "quote": "using Kubernetes"}],
             "questions": [{"question": "How big was the team?", "why": "Scale"}]}
            ```""";

    private long id;

    @BeforeEach
    void create() throws Exception {
        id = ok("POST", "/api/experiences", Map.of("title", "Lead",
                "raw", "I led the migration of 12 processes for BigCorp with Terraform.")).get("id").asLong();
    }

    private JsonNode paste(String answer) throws Exception {
        return ok("POST", "/api/ai/enhance/" + id + "/paste", Map.of("text", answer));
    }

    @Test
    void factsAreProposedAndCheckedAgainstTheRawText() throws Exception {
        var facts = paste(ANSWER).get("facts");
        assertThat(facts.get(0).get("grounded").asBoolean()).isTrue();
        assertThat(facts.get(1).get("grounded").asBoolean()).isFalse();
        assertThat(facts.get(1).get("category").asString()).isEqualTo("action");
        assertThat(facts.get(0).get("status").asString()).isEqualTo("proposed");
    }

    @Test
    void decisionsSurviveASecondLookAndAnswersBecomeASource() throws Exception {
        var first = paste(ANSWER);
        ok("PATCH", "/api/facts/" + first.get("facts").get(1).get("id").asLong(), Map.of("status", "rejected"));
        ok("PATCH", "/api/questions/" + first.get("questions").get(0).get("id").asLong(),
                Map.of("answer", "Five people", "status", "answered"));
        assertThat(get("/api/ai/enhance/" + id + "/prompt").get("prompt").asString()).contains("A: Five people");

        var facts = paste("""
                {"facts": [{"text": "used kubernetes"}, {"text": "Team of five", "quote": "five people"}]}""").get("facts");
        assertThat(facts.size()).isEqualTo(2);
        assertThat(facts.get(0).get("status").asString()).isEqualTo("rejected");
        assertThat(facts.get(1).get("text").asString()).isEqualTo("Team of five");
        assertThat(facts.get(1).get("grounded").asBoolean()).isTrue();
    }

    @Test
    void lookingAgainNeverDeletesAnAnswer() throws Exception {
        long question = paste(ANSWER).get("questions").get(0).get("id").asLong();
        ok("PATCH", "/api/questions/" + question, Map.of("answer", "Five people", "status", "open"));
        var questions = paste("""
                {"facts": [], "questions": [{"question": "How long did it last?"}]}""").get("questions");
        assertThat(questions.size()).isEqualTo(2);
        assertThat(questions.get(0).get("answer").asString()).isEqualTo("Five people");
    }

    @Test
    void countsTheAnswersNotYetTurnedIntoFacts() throws Exception {
        long question = paste(ANSWER).get("questions").get(0).get("id").asLong();
        var answered = ok("PATCH", "/api/questions/" + question, Map.of("answer", "Five", "status", "answered"));
        assertThat(answered.get("unused_answers").asInt()).isEqualTo(1);
        assertThat(paste("{\"facts\": []}").get("unused_answers").asInt()).isZero();
        assertThat(ok("PATCH", "/api/questions/" + question, Map.of("answer", "Six")).get("unused_answers").asInt())
                .as("a changed answer has to be read again").isEqualTo(1);
    }

    @Test
    void hiddenNamesNeverReachThePrompt() throws Exception {
        ok("PUT", "/api/profile", Map.of("name", "Zoé Secret", "hide", "bigcorp => a large retailer"));
        assertThat(get("/api/ai/enhance/" + id + "/prompt").get("prompt").asString())
                .contains("a large retailer").doesNotContain("BigCorp").doesNotContain("Zoé");
    }

    @Test
    void unusableAnswersChangeNothing() throws Exception {
        var before = paste(ANSWER);
        for (String bad : new String[] {"Sorry, I cannot.", "{\"other\": 1}", "{\"facts\": \"none\"}", ""}) {
            assertThat(send("POST", "/api/ai/enhance/" + id + "/paste", Map.of("text", bad)).getStatus())
                    .as(bad).isEqualTo(502);
        }
        assertThat(get("/api/experiences/" + id)).isEqualTo(before);
    }

    @Test
    void explainsWhenNoAiIsConnected() throws Exception {
        assertThat(send("POST", "/api/ai/enhance/" + id + "/run", null).getContentAsString()).contains("No AI is connected");
    }
}
