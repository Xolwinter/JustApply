package io.github.xolwinter.justapply.cvimport;

import java.util.List;

/** @param found null until the AI has read the text */
public record CvImport(long id, String text, List<FoundExperience> found) {
}
