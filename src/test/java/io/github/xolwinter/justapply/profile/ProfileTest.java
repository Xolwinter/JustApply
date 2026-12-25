package io.github.xolwinter.justapply.profile;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.xolwinter.justapply.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProfileTest extends ApiTest {

    @Test
    void isEmptyThenRemembersWhatIsSaved() throws Exception {
        assertThat(get("/api/profile").get("name").asString()).isEmpty();
        ok("PUT", "/api/profile", Map.of("name", "Zoé", "languages_fr", "Anglais : C1"));
        var saved = get("/api/profile");
        assertThat(saved.get("name").asString()).isEqualTo("Zoé");
        assertThat(saved.get("languages_fr").asString()).isEqualTo("Anglais : C1");
        assertThat(saved.get("hide").asString()).isEmpty();
    }

    @Test
    void explainsUnreadableRequests() throws Exception {
        assertThat(send("PUT", "/api/profile", "not json").getStatus()).isEqualTo(400);
    }
}
