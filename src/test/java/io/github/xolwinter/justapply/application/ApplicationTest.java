package io.github.xolwinter.justapply.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.xolwinter.justapply.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApplicationTest extends ApiTest {

    private long create(String ad) throws Exception {
        return ok("POST", "/api/applications", Map.of("ad", ad, "country", "CA", "language", "en")).get("id").asLong();
    }

    @Test
    void needsAnAdAndConfirmedFacts() throws Exception {
        assertThat(send("GET", "/api/ai/analyse/" + create("") + "/prompt", null).getContentAsString())
                .contains("Paste the job ad");
        assertThat(send("GET", "/api/ai/analyse/" + create("Need Java") + "/prompt", null).getContentAsString())
                .contains("Confirm some facts");
    }

    @Test
    void aRequirementWithoutAConfirmedFactIsAGap() throws Exception {
        long experience = ok("POST", "/api/experiences", Map.of("title", "Dev")).get("id").asLong();
        long fact = ok("POST", "/api/experiences/" + experience + "/facts", Map.of("text", "Used Java"))
                .get("facts").get(0).get("id").asLong();
        long id = create("Need Java and AWS");
        assertThat(get("/api/ai/analyse/" + id + "/prompt").get("prompt").asString())
                .contains("Need Java and AWS").contains("Used Java");

        var details = ok("POST", "/api/ai/analyse/" + id + "/paste", Map.of("text", """
                {"company": "Acme", "role": "Developer", "requirements": [
                  {"text": "Java", "status": "covered", "fact_ids": [%d]},
                  {"text": "AWS", "status": "covered", "fact_ids": [99999]}]}""".formatted(fact)));
        assertThat(details.get("company").asString()).isEqualTo("Acme");
        var requirements = details.get("analysis").get("requirements");
        assertThat(requirements.get(0).get("status").asString()).isEqualTo("covered");
        assertThat(requirements.get(1).get("status").asString()).isEqualTo("gap");
        assertThat(get("/api/applications").get(0).get("analysed").asBoolean()).isTrue();
    }

    @Test
    void editsAndDeletes() throws Exception {
        long id = create("Ad");
        var edited = ok("PATCH", "/api/applications/" + id, Map.of("language", "fr"));
        assertThat(edited.get("language").asString()).isEqualTo("fr");
        assertThat(edited.get("country").asString()).isEqualTo("CA");
        send("DELETE", "/api/applications/" + id, null);
        assertThat(send("GET", "/api/applications/" + id, null).getStatus()).isEqualTo(404);
    }
}
