package io.github.xolwinter.justapply.learn;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.xolwinter.justapply.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class LearnTest extends ApiTest {

    private long experience;
    private long fact;
    private long job;

    @BeforeEach
    void writeAnswers() throws Exception {
        experience = ok("POST", "/api/experiences", Map.of("title", "Lead")).get("id").asLong();
        fact = ok("POST", "/api/experiences/" + experience + "/facts", Map.of("text", "Wrote Python scripts"))
                .get("facts").get(0).get("id").asLong();
        job = ok("POST", "/api/applications", Map.of("ad", "Lead wanted")).get("id").asLong();
        ok("POST", "/api/ai/fill/" + job + "/paste", Map.of("text", """
                {"answers": [{"field": 1, "text": "Wrote Python scripts", "fact_ids": [%d]}]}""".formatted(fact)));
    }

    private JsonNode answer() throws Exception {
        return get("/api/applications/" + job + "/form").get("fields").get(0).get("answer");
    }

    private void edit(String text) throws Exception {
        String form = send("GET", "/api/applications/" + job + "/form", null).getContentAsString();
        ok("PUT", "/api/applications/" + job + "/form",
                form.replace("\"text\":\"Wrote Python scripts\"", "\"text\":\"" + text + "\""));
    }

    private JsonNode learn(String facts) throws Exception {
        return ok("POST", "/api/ai/learn/" + job + "/paste", Map.of("text", "{\"facts\": [" + facts + "]}"));
    }

    @Test
    void onlyLooksAtWhatThePersonChanged() throws Exception {
        assertThat(get("/api/applications/" + job + "/learn").get("edited").asInt()).isZero();
        assertThat(send("GET", "/api/ai/learn/" + job + "/prompt", null).getStatus()).isEqualTo(400);
        edit("Wrote 30 Python scripts on AWS");
        assertThat(get("/api/applications/" + job + "/learn").get("edited").asInt()).isEqualTo(1);
        assertThat(get("/api/ai/learn/" + job + "/prompt").get("prompt").asString())
                .contains("before: Wrote Python scripts\nnow: Wrote 30 Python scripts on AWS");
    }

    @Test
    void aConfirmedDiscoverySupportsTheTextItCameFrom() throws Exception {
        edit("Wrote 30 Python scripts on AWS");
        assertThat(answer().get("flags").size()).isEqualTo(2);
        var view = learn("""
                {"edit": 1, "experience_id": 99999, "category": "tool", "text": "Wrote 30 scripts on AWS", "quote": "30 Python scripts on AWS"},
                {"edit": 1, "text": "Wrote scripts", "quote": "Python scripts"},
                {"edit": 7, "text": "Unrelated", "quote": "x"}""");
        assertThat(view.get("edited").asInt()).as("the same edit is not searched twice").isZero();
        var suggestions = view.get("suggestions");
        assertThat(suggestions.size()).isEqualTo(2);
        assertThat(suggestions.get(0).get("experience").asString()).isEqualTo("Lead");
        assertThat(suggestions.get(0).get("fact").get("grounded").asBoolean()).isTrue();
        assertThat(suggestions.get(1).get("fact").get("grounded").asBoolean()).as("already there before").isFalse();
        assertThat(answer().get("flags").size()).as("a proposal proves nothing").isEqualTo(2);

        ok("PATCH", "/api/facts/" + suggestions.get(0).get("fact").get("id").asLong(), Map.of("status", "confirmed"));
        assertThat(answer().get("flags").size()).isZero();
        assertThat(get("/api/applications/" + job + "/learn").get("suggestions").size()).isEqualTo(1);
    }

    @Test
    void rejectedFactsAreNotProposedAgain() throws Exception {
        ok("PATCH", "/api/facts/" + fact, Map.of("status", "rejected"));
        edit("Something else");
        assertThat(get("/api/ai/learn/" + job + "/prompt").get("prompt").asString())
                .contains("Wrote Python scripts (rejected)");
        assertThat(learn("{\"edit\": 1, \"text\": \"wrote python scripts\"}").get("suggestions").size()).isZero();
    }

    @Test
    void worksForACvAndForTextsSavedByAnOlderVersion() throws Exception {
        ok("PUT", "/api/applications/" + job + "/cv", """
                {"headline": {"text": "Lead", "ok": false, "baseline": "Lead"}, "experiences": [
                  {"experience_id": %d, "title_ok": false, "bullets": [{"text": "Trained 4 people", "ok": false}]}]}"""
                .formatted(experience));
        assertThat(get("/api/ai/learn/" + job + "/prompt").get("prompt").asString())
                .contains("edit 1, about experience " + experience + "\nbefore: (unknown)\nnow: Trained 4 people");
        var suggestion = learn("{\"edit\": 1, \"text\": \"Trained 4 people\", \"quote\": \"Trained 4 people\"}")
                .get("suggestions").get(0).get("fact");
        assertThat(suggestion.get("grounded").asBoolean()).as("nobody knows who wrote it").isFalse();
    }
}
