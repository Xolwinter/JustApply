package io.github.xolwinter.justapply.learn;

import io.github.xolwinter.justapply.library.Fact;
import java.util.List;

/**
 * What an application can still teach the library.
 *
 * @param edited      how many texts may contain something new
 * @param suggestions facts found in those texts, waiting for the person's answer
 */
public record LearnView(int edited, List<Suggestion> suggestions) {

    public record Suggestion(Fact fact, String experience) {
    }
}
