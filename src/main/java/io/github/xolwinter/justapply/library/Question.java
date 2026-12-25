package io.github.xolwinter.justapply.library;

import static java.util.Objects.requireNonNullElse;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Something the AI found missing in an experience. */
public record Question(Long id, Long experienceId, String question, String why, String answer, Status status) {

    public enum Status {
        @JsonProperty("open") OPEN,
        @JsonProperty("answered") ANSWERED,
        @JsonProperty("skipped") SKIPPED
    }

    public Question {
        question = requireNonNullElse(question, "").strip();
        why = requireNonNullElse(why, "");
        answer = requireNonNullElse(answer, "").strip();
        status = requireNonNullElse(status, Status.OPEN);
    }

    /** A partial edit: null means "leave as it is". */
    public record Change(String answer, Status status) {

        Question applyTo(Question q) {
            return new Question(q.id, q.experienceId, q.question, q.why, requireNonNullElse(answer, q.answer),
                    requireNonNullElse(status, q.status));
        }
    }
}
