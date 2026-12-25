package io.github.xolwinter.justapply.cvimport;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.library.Experience;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.Kind;
import java.util.List;

/**
 * An experience read in a CV, not in the library yet.
 *
 * @param faithful  the raw text really is in the CV
 * @param duplicate the title of an experience of the library that looks the same, or null
 */
public record FoundExperience(Kind kind, String title, String organisation, String location, String start, String end,
                              String raw, List<FoundFact> facts, Boolean faithful, String duplicate) {

    public record FoundFact(Fact.Category category, String text, String quote) {
    }

    public FoundExperience {
        kind = requireNonNullElse(kind, Kind.JOB);
        title = requireNonNullElse(title, "").strip();
        organisation = requireNonNullElse(organisation, "").strip();
        location = requireNonNullElse(location, "").strip();
        start = date(start);
        end = date(end);
        raw = requireNonNullElse(raw, "").strip();
        facts = requireNonNullElse(facts, List.of());
        faithful = requireNonNullElse(faithful, false);
    }

    FoundExperience checked(boolean isFaithful, String knownAs) {
        return new FoundExperience(kind, title, organisation, location, start, end, raw, facts, isFaithful, knownAs);
    }

    Experience toExperience() {
        return new Experience(null, kind, title, organisation, location, start, end, raw);
    }

    /** Keeps 2024-09 and 2024. Anything else is left for the person to fill in. */
    private static String date(String date) {
        return date != null && date.strip().matches("\\d{4}(-(0[1-9]|1[0-2]))?") ? date.strip() : "";
    }
}
