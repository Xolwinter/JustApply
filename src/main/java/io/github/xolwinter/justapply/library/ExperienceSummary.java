package io.github.xolwinter.justapply.library;

public record ExperienceSummary(long id, Kind kind, String title, String organisation, String start, String end,
                                int confirmed, int proposed, int openQuestions) {
}
