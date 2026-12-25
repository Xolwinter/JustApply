package io.github.xolwinter.justapply.form;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.xolwinter.justapply.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class FormTest extends ApiTest {

    private long experience;
    private long fact;

    @BeforeEach
    void create() throws Exception {
        experience = ok("POST", "/api/experiences", Map.of("title", "Lead")).get("id").asLong();
        fact = ok("POST", "/api/experiences/" + experience + "/facts", Map.of("text", "Migrated 12 processes with Python"))
                .get("facts").get(0).get("id").asLong();
    }

    private long apply(String url) throws Exception {
        return ok("POST", "/api/applications", Map.of("ad", "Lead wanted", "url", url)).get("id").asLong();
    }

    private JsonNode choose(long id, String needs) throws Exception {
        return ok("PUT", "/api/applications/" + id + "/needs", Map.of("needs", needs));
    }

    @Test
    void remembersWhatAWebsiteAsksFor() throws Exception {
        long first = apply("https://www.jobs.example/offers/1");
        assertThat(get("/api/applications/" + first).get("suggestion").isNull()).isTrue();
        choose(first, "form");

        var second = get("/api/applications/" + apply("jobs.example/offers/2?x=1"));
        assertThat(second.get("site").asString()).isEqualTo("jobs.example");
        assertThat(second.get("suggestion").asString()).isEqualTo("form");
        assertThat(second.get("needs").isNull()).as("the person still has to confirm").isTrue();
        assertThat(get("/api/applications/" + apply("https://other.example/1")).get("suggestion").isNull()).isTrue();

        choose(second.get("id").asLong(), "both");
        assertThat(get("/api/applications/" + apply("https://jobs.example/3")).get("suggestion").asString())
                .isEqualTo("both");
    }

    @Test
    void remembersWhenTheLinkIsAddedAfterTheChoice() throws Exception {
        long id = apply("");
        choose(id, "cv");
        ok("PATCH", "/api/applications/" + id, Map.of("url", "https://late.example/1"));
        assertThat(get("/api/applications/" + apply("https://late.example/2")).get("suggestion").asString()).isEqualTo("cv");
    }

    @Test
    void fillsTheBoxesAndChecksThem() throws Exception {
        long id = apply("https://jobs.example/1");
        assertThat(get("/api/applications/" + id + "/form").get("fields").size()).isEqualTo(2);
        ok("PUT", "/api/applications/" + id + "/form", Map.of("fields", new Object[] {
                Map.of("label", "Mission", "experience_id", experience, "max_length", 500), Map.of("label", "Keywords")}));
        assertThat(get("/api/ai/fill/" + id + "/prompt").get("prompt").asString())
                .contains("field 1: \"Mission\", about experience " + experience + ", at most 500 characters",
                        "field 2: \"Keywords\", about the whole career, no limit");

        var fields = ok("POST", "/api/ai/fill/" + id + "/paste", Map.of("text", """
                {"answers": [{"field": 1, "text": "Migrated 12 processes:\\n- Python scripts", "fact_ids": [%1$d]},
                             {"field": 2, "text": "Python, Kubernetes", "fact_ids": [%1$d]},
                             {"field": 9, "text": "ignored", "fact_ids": []}]}""".formatted(fact))).get("fields");
        assertThat(fields.size()).isEqualTo(2);
        assertThat(fields.get(0).get("answer").get("flags").size()).isZero();
        assertThat(fields.get(1).get("answer").get("flags").get(0).asString()).contains("Kubernetes");
    }

    @Test
    void reusesTheBoxesOfTheSameWebsiteWithoutTheirText() throws Exception {
        ok("PUT", "/api/applications/" + apply("https://jobs.example/1") + "/form", Map.of("fields", new Object[] {
                Map.of("label", "Why us?", "max_length", 300, "answer", Map.of("text", "Old answer", "ok", true))}));
        var fields = get("/api/applications/" + apply("https://jobs.example/2") + "/form").get("fields");
        assertThat(fields.size()).isEqualTo(1);
        assertThat(fields.get(0).get("label").asString()).isEqualTo("Why us?");
        assertThat(fields.get(0).get("max_length").asInt()).isEqualTo(300);
        assertThat(fields.get(0).get("answer").get("text").asString()).isEmpty();
    }
}
