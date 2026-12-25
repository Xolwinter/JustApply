package io.github.xolwinter.justapply.cv;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.xolwinter.justapply.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class CvTest extends ApiTest {

    private long experience;
    private long fact;
    private long job;

    @BeforeEach
    void create() throws Exception {
        experience = ok("POST", "/api/experiences", Map.of("title", "Project lead", "start", "2024-09")).get("id").asLong();
        fact = ok("POST", "/api/experiences/" + experience + "/facts", Map.of("text", "Migrated 12 processes"))
                .get("facts").get(0).get("id").asLong();
        job = ok("POST", "/api/applications", Map.of("ad", "Lead wanted", "country", "CA", "language", "en"))
                .get("id").asLong();
    }

    private JsonNode draft() throws Exception {
        return ok("POST", "/api/ai/draft/" + job + "/paste", Map.of("text", """
                {"headline": {"text": "Project lead", "fact_ids": [%1$d]},
                 "experiences": [
                   {"experience_id": %2$d, "title": "Senior director", "bullets": [
                     {"text": "Migrated 12 processes", "fact_ids": [%1$d], "ok": true},
                     {"text": "Migrated 40 processes on AWS", "fact_ids": [%1$d]},
                     {"text": "Ran <b>Kubernetes</b>", "fact_ids": [99999]}]},
                   {"experience_id": 99999, "bullets": []}]}""".formatted(fact, experience)));
    }

    @Test
    void flagsWhatTheFactsDoNotSay() throws Exception {
        var jobs = draft().get("content").get("experiences");
        assertThat(jobs.size()).isEqualTo(1);
        assertThat(jobs.get(0).get("title_flags").size()).isEqualTo(1);
        var bullets = jobs.get(0).get("bullets");
        assertThat(bullets.get(0).get("flags").size()).isZero();
        assertThat(bullets.get(0).get("ok").asBoolean()).as("an AI cannot approve a line").isFalse();
        assertThat(bullets.get(1).get("flags").size()).isEqualTo(2);
        assertThat(bullets.get(2).get("flags").get(0).asString()).startsWith("No confirmed fact");
    }

    @Test
    void approvalsAreKeptButRejectingAFactFlagsItsLinesAgain() throws Exception {
        String edited = json.writeValueAsString(draft().get("content")).replace("\"ok\":false", "\"ok\":true");
        var saved = ok("PUT", "/api/applications/" + job + "/cv", edited);
        assertThat(saved.get("content").get("headline").get("ok").asBoolean()).isTrue();
        ok("PATCH", "/api/facts/" + fact, Map.of("status", "rejected"));
        assertThat(get("/api/applications/" + job + "/cv").get("content").get("headline").get("flags").size()).isEqualTo(1);
    }

    @Test
    void printsAnEscapedPageInTheCountryFormat() throws Exception {
        assertThat(send("GET", "/cv/" + job, null).getStatus()).isEqualTo(404);
        ok("PUT", "/api/profile", Map.of("name", "<script>x</script>"));
        ok("POST", "/api/experiences", Map.of("title", "Master's degree", "kind", "education", "end", "2023"));
        draft();
        String page = send("GET", "/cv/" + job, null).getContentAsString();
        assertThat(page).contains("size:Letter", "Sept. 2024 – Present", "Professional experience", "Education", "2023")
                .doesNotContain("<script>", "<b>");
    }

    @Test
    void changesTheLook() throws Exception {
        draft();
        var cv = ok("PATCH", "/api/applications/" + job + "/cv", Map.of("style", "classic", "accent", "#112233"));
        assertThat(cv.get("style").asString()).isEqualTo("classic");
        assertThat(send("GET", "/cv/" + job, null).getContentAsString()).contains("--accent:#112233", "class=\"classic\"");
        assertThat(send("PATCH", "/api/applications/" + job + "/cv", Map.of("accent", "red}")).getStatus()).isEqualTo(400);
    }
}
