package io.github.xolwinter.justapply.form;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.cv.Cv.Line;

/**
 * One text box of a website.
 *
 * @param experienceId the experience it is about, or null for the whole career
 * @param maxLength    the limit in characters, or null when there is none
 */
public record FormField(String label, Long experienceId, Integer maxLength, Line answer) {

    public FormField {
        label = requireNonNullElse(label, "").strip();
        maxLength = maxLength == null || maxLength < 1 ? null : maxLength;
        answer = requireNonNullElse(answer, Line.EMPTY);
    }

    FormField with(Line newAnswer) {
        return new FormField(label, experienceId, maxLength, newAnswer);
    }
}
