package io.github.xolwinter.justapply.library;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.xolwinter.justapply.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LibraryTest extends ApiTest {

    private long create() throws Exception {
        return ok("POST", "/api/experiences", Map.of("title", "Project lead", "raw", "I led a migration."))
                .get("id").asLong();
    }

    @Test
    void editsOnlyWhatIsSent() throws Exception {
        long id = create();
        var edited = ok("PATCH", "/api/experiences/" + id, Map.of("end", "2026-12", "kind", "project"));
        assertThat(edited.get("title").asString()).isEqualTo("Project lead");
        assertThat(edited.get("raw").asString()).isEqualTo("I led a migration.");
        assertThat(edited.get("end").asString()).isEqualTo("2026-12");
        assertThat(edited.get("kind").asString()).isEqualTo("project");
    }

    @Test
    void factsTypedByThePersonAreConfirmed() throws Exception {
        long id = create();
        var fact = ok("POST", "/api/experiences/" + id + "/facts", Map.of("text", " Used Java ")).get("facts").get(0);
        assertThat(fact.get("text").asString()).isEqualTo("Used Java");
        assertThat(fact.get("status").asString()).isEqualTo("confirmed");
        assertThat(get("/api/experiences").get(0).get("confirmed").asInt()).isEqualTo(1);

        ok("PATCH", "/api/facts/" + fact.get("id").asLong(), Map.of("status", "rejected"));
        assertThat(get("/api/experiences").get(0).get("confirmed").asInt()).isZero();
        assertThat(send("POST", "/api/experiences/" + id + "/facts", Map.of("text", " ")).getStatus()).isEqualTo(400);
    }

    @Test
    void deletingAnExperienceDeletesItsFacts() throws Exception {
        long id = create();
        long fact = ok("POST", "/api/experiences/" + id + "/facts", Map.of("text", "Used Java"))
                .get("facts").get(0).get("id").asLong();
        assertThat(send("DELETE", "/api/experiences/" + id, null).getStatus()).isEqualTo(200);
        assertThat(send("PATCH", "/api/facts/" + fact, Map.of("text", "x")).getStatus()).isEqualTo(404);
        assertThat(send("GET", "/api/experiences/" + id, null).getContentAsString()).contains("may have been deleted");
    }

    @Test
    void exportsThenImports() throws Exception {
        long id = create();
        ok("POST", "/api/experiences/" + id + "/facts", Map.of("text", "Used Java", "category", "tool"));
        String backup = send("GET", "/api/export", null).getContentAsString();
        ok("POST", "/api/import", backup);
        var list = get("/api/experiences");
        assertThat(list.size()).isEqualTo(2);
        assertThat(list.get(0).get("confirmed").asInt()).isEqualTo(1);
        assertThat(send("POST", "/api/import", "{}").getStatus()).isEqualTo(400);
    }
}
