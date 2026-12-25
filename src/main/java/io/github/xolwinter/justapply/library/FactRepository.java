package io.github.xolwinter.justapply.library;

import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class FactRepository {

    private final JdbcClient jdbc;

    FactRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The only facts a CV may use. */
    public List<Fact> confirmed() {
        return jdbc.sql("SELECT * FROM facts WHERE status = 'CONFIRMED' ORDER BY experience_id, id")
                .query(Fact.class).list();
    }

    List<Fact> of(long experienceId) {
        return jdbc.sql("SELECT * FROM facts WHERE experience_id = ? ORDER BY id").param(experienceId)
                .query(Fact.class).list();
    }

    Fact get(long id) {
        return jdbc.sql("SELECT * FROM facts WHERE id = ?").param(id).query(Fact.class).optional()
                .orElseThrow(UserError::notFound);
    }

    void add(long experienceId, Fact f) {
        jdbc.sql("""
                INSERT INTO facts (experience_id, category, text, quote, grounded, status) VALUES (?, ?, ?, ?, ?, ?)
                """).params(experienceId, f.category().name(), f.text(), f.quote(), f.grounded(), f.status().name())
                .update();
    }

    void deleteProposed(long experienceId) {
        jdbc.sql("DELETE FROM facts WHERE experience_id = ? AND status = 'PROPOSED'").param(experienceId).update();
    }

    void update(Fact f) {
        jdbc.sql("UPDATE facts SET text = ?, status = ? WHERE id = ?").params(f.text(), f.status().name(), f.id())
                .update();
    }
}
