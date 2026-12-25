package io.github.xolwinter.justapply.library;

import static java.util.Objects.requireNonNullElse;

import com.fasterxml.jackson.annotation.JsonProperty;

/** One thing the person did, used or achieved. CVs are written from confirmed facts only. */
public record Fact(Long id, Long experienceId, Category category, String text, String quote,
                   boolean grounded, Status status) {

    public enum Category {
        @JsonProperty("context") CONTEXT,
        @JsonProperty("action") ACTION,
        @JsonProperty("tool") TOOL,
        @JsonProperty("result") RESULT
    }

    public enum Status {
        @JsonProperty("proposed") PROPOSED,
        @JsonProperty("confirmed") CONFIRMED,
        @JsonProperty("rejected") REJECTED
    }

    public Fact {
        category = requireNonNullElse(category, Category.ACTION);
        text = requireNonNullElse(text, "").strip();
        quote = requireNonNullElse(quote, "");
        status = requireNonNullElse(status, Status.PROPOSED);
    }

    /** A fact typed by the person: it needs no further check. */
    public record Typed(Category category, String text) {

        Fact toFact(long experienceId) {
            return new Fact(null, experienceId, category, text, "", true, Status.CONFIRMED);
        }
    }

    /** A partial edit: null or empty means "leave as it is". */
    public record Change(String text, Status status) {

        Fact applyTo(Fact f) {
            String newText = text == null || text.isBlank() ? f.text : text;
            return new Fact(f.id, f.experienceId, f.category, newText, f.quote, f.grounded,
                    requireNonNullElse(status, f.status));
        }
    }
}
