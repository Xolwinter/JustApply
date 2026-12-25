package io.github.xolwinter.justapply.library;

import static java.util.Objects.requireNonNullElse;

public record Experience(Long id, Kind kind, String title, String organisation, String location,
                         String start, String end, String raw) {

    public Experience {
        kind = requireNonNullElse(kind, Kind.JOB);
        title = requireNonNullElse(title, "");
        organisation = requireNonNullElse(organisation, "");
        location = requireNonNullElse(location, "");
        start = requireNonNullElse(start, "");
        end = requireNonNullElse(end, "");
        raw = requireNonNullElse(raw, "");
    }

    /** A partial edit: null means "leave as it is". */
    public record Change(Kind kind, String title, String organisation, String location,
                         String start, String end, String raw) {

        Experience applyTo(Experience e) {
            return new Experience(e.id, requireNonNullElse(kind, e.kind), requireNonNullElse(title, e.title),
                    requireNonNullElse(organisation, e.organisation), requireNonNullElse(location, e.location),
                    requireNonNullElse(start, e.start), requireNonNullElse(end, e.end),
                    requireNonNullElse(raw, e.raw));
        }
    }
}
