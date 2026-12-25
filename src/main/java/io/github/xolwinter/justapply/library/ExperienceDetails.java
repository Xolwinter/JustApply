package io.github.xolwinter.justapply.library;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.util.List;

/** An experience with everything attached to it. */
public record ExperienceDetails(@JsonUnwrapped Experience experience, List<Fact> facts,
                                List<Question> questions) {
}
