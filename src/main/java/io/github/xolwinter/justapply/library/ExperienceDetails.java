package io.github.xolwinter.justapply.library;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.util.List;

/**
 * An experience with everything attached to it.
 *
 * @param unusedAnswers answers that have not been turned into facts yet
 */
public record ExperienceDetails(@JsonUnwrapped Experience experience, List<Fact> facts,
                                List<Question> questions, int unusedAnswers) {
}
