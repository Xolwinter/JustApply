package io.github.xolwinter.justapply.cv;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.application.ApplicationRepository;
import io.github.xolwinter.justapply.web.UserError;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@Transactional
public class CvService {

    /** A partial edit: null means "leave as it is". */
    public record Look(Style style, String accent) {
    }

    private record Row(String content, Style style, String accent) {
    }

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final CvChecker checker;
    private final ApplicationRepository applications;

    CvService(JdbcClient jdbc, JsonMapper json, CvChecker checker, ApplicationRepository applications) {
        this.jdbc = jdbc;
        this.json = json;
        this.checker = checker;
        this.applications = applications;
    }

    public CvView get(long applicationId) {
        applications.get(applicationId);
        return jdbc.sql("SELECT content, style, accent FROM cvs WHERE application_id = ?").param(applicationId)
                .query(Row.class).optional()
                .map(row -> new CvView(checker.check(json.readValue(row.content(), Cv.class)), row.style(), row.accent()))
                .orElse(new CvView(null, Style.MODERN, ""));
    }

    public CvView save(long applicationId, Cv content) {
        applications.get(applicationId);
        jdbc.sql("""
                INSERT INTO cvs (application_id, content) VALUES (?, ?)
                ON CONFLICT (application_id) DO UPDATE SET content = excluded.content
                """).params(applicationId, json.writeValueAsString(content)).update();
        return get(applicationId);
    }

    CvView restyle(long applicationId, Look look) {
        if (look.accent() != null && !look.accent().matches("#[0-9a-fA-F]{6}")) {
            throw UserError.badRequest("Choose a valid colour.");
        }
        CvView now = get(applicationId);
        jdbc.sql("UPDATE cvs SET style = ?, accent = ? WHERE application_id = ?")
                .params(requireNonNullElse(look.style(), now.style()).name(),
                        requireNonNullElse(look.accent(), now.accent()), applicationId).update();
        return get(applicationId);
    }
}
