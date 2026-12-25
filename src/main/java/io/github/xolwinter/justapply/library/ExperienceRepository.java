package io.github.xolwinter.justapply.library;

import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ExperienceRepository {

    private final JdbcClient jdbc;

    ExperienceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Most recent first. */
    public List<Experience> all() {
        return jdbc.sql("SELECT * FROM experiences ORDER BY start DESC, id DESC").query(Experience.class).list();
    }

    List<ExperienceSummary> summaries() {
        return jdbc.sql("""
                SELECT e.*,
                  (SELECT count(*) FROM facts WHERE experience_id = e.id AND status = 'CONFIRMED') AS confirmed,
                  (SELECT count(*) FROM facts WHERE experience_id = e.id AND status = 'PROPOSED') AS proposed,
                  (SELECT count(*) FROM questions WHERE experience_id = e.id AND status = 'OPEN') AS open_questions
                FROM experiences e ORDER BY start DESC, id DESC
                """).query(ExperienceSummary.class).list();
    }

    Experience get(long id) {
        return jdbc.sql("SELECT * FROM experiences WHERE id = ?").param(id).query(Experience.class).optional()
                .orElseThrow(UserError::notFound);
    }

    long add(Experience e) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO experiences (kind, title, organisation, location, start, "end", raw)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """).params(e.kind().name(), e.title(), e.organisation(), e.location(), e.start(), e.end(), e.raw())
                .update(key);
        return key.getKey().longValue();
    }

    void update(Experience e) {
        jdbc.sql("""
                UPDATE experiences SET kind = ?, title = ?, organisation = ?, location = ?, start = ?, "end" = ?, raw = ?
                WHERE id = ?
                """).params(e.kind().name(), e.title(), e.organisation(), e.location(), e.start(), e.end(), e.raw(),
                e.id()).update();
    }

    void delete(long id) {
        jdbc.sql("DELETE FROM experiences WHERE id = ?").param(id).update();
    }
}
