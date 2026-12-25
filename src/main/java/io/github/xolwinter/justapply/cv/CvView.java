package io.github.xolwinter.justapply.cv;

/** @param content null until a first draft exists */
public record CvView(Cv content, Style style, String accent) {
}
