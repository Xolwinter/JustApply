package io.github.xolwinter.justapply.application;

import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class ApplicationRepository {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    ApplicationRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    List<ApplicationSummary> summaries() {
        return jdbc.sql("""
                SELECT id, company, role, country, created, analysis IS NOT NULL AS analysed
                FROM applications ORDER BY id DESC
                """).query(ApplicationSummary.class).list();
    }

    public JobApplication get(long id) {
        return jdbc.sql("SELECT id, company, role, country, language, ad, url, needs, created FROM applications WHERE id = ?")
                .param(id).query(JobApplication.class).optional().orElseThrow(UserError::notFound);
    }

    /** Null until the ad has been compared. */
    Analysis analysis(long id) {
        return jdbc.sql("SELECT analysis FROM applications WHERE id = ? AND analysis IS NOT NULL")
                .param(id).query(String.class).optional()
                .map(text -> json.readValue(text, Analysis.class)).orElse(null);
    }

    long add(JobApplication a) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO applications (company, role, country, language, ad, url) VALUES (?, ?, ?, ?, ?, ?)")
                .params(a.company(), a.role(), a.country().name(), a.language().name(), a.ad(), a.url())
                .update(key);
        return key.getKey().longValue();
    }

    void update(JobApplication a) {
        jdbc.sql("UPDATE applications SET company = ?, role = ?, country = ?, language = ?, ad = ?, url = ? WHERE id = ?")
                .params(a.company(), a.role(), a.country().name(), a.language().name(), a.ad(), a.url(), a.id())
                .update();
    }

    void saveNeeds(long id, Needs needs) {
        jdbc.sql("UPDATE applications SET needs = ? WHERE id = ?").params(needs.name(), id).update();
    }

    void saveAnalysis(long id, Analysis analysis) {
        jdbc.sql("UPDATE applications SET analysis = ? WHERE id = ?")
                .params(json.writeValueAsString(analysis), id).update();
    }

    void delete(long id) {
        jdbc.sql("DELETE FROM applications WHERE id = ?").param(id).update();
    }
}
