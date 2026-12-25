package io.github.xolwinter.justapply.library;

import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class QuestionRepository {

    private final JdbcClient jdbc;

    QuestionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Question> of(long experienceId) {
        return jdbc.sql("SELECT * FROM questions WHERE experience_id = ? ORDER BY id").param(experienceId)
                .query(Question.class).list();
    }

    Question get(long id) {
        return jdbc.sql("SELECT * FROM questions WHERE id = ?").param(id).query(Question.class).optional()
                .orElseThrow(UserError::notFound);
    }

    void add(long experienceId, Question q) {
        jdbc.sql("INSERT INTO questions (experience_id, question, why, answer, status) VALUES (?, ?, ?, ?, ?)")
                .params(experienceId, q.question(), q.why(), q.answer(), q.status().name()).update();
    }

    void update(Question q) {
        jdbc.sql("""
                UPDATE questions SET used = CASE WHEN answer = :answer THEN used ELSE 0 END,
                  answer = :answer, status = :status WHERE id = :id
                """).param("answer", q.answer()).param("status", q.status().name()).param("id", q.id()).update();
    }

    /** Answers the AI has not read yet. */
    int countUnused(long experienceId) {
        return jdbc.sql("SELECT count(*) FROM questions WHERE experience_id = ? AND status = 'ANSWERED' AND used = 0")
                .param(experienceId).query(Integer.class).single();
    }

    void markUsed(long experienceId) {
        jdbc.sql("UPDATE questions SET used = 1 WHERE experience_id = ? AND status = 'ANSWERED'")
                .param(experienceId).update();
    }

    /** A question with an answer is always kept, even when it is open again. */
    void deleteUnanswered(long experienceId) {
        jdbc.sql("DELETE FROM questions WHERE experience_id = ? AND status = 'OPEN' AND answer = ''").param(experienceId).update();
    }
}
