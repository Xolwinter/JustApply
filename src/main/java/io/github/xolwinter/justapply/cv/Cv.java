package io.github.xolwinter.justapply.cv;

import static java.util.Objects.requireNonNullElse;

import java.util.List;

/** The content of a CV. Dates and employers are not here: they always come from the library. */
public record Cv(Line headline, Line summary, List<Job> experiences, List<SkillGroup> skills) {

    /**
     * @param ok    the person said they can defend this line
     * @param flags reasons to check it, worked out again on every read
     */
    public record Line(String text, List<Long> factIds, boolean ok, List<String> flags) {

        public static final Line EMPTY = new Line("", List.of(), false, List.of());

        public Line {
            text = requireNonNullElse(text, "").strip();
            factIds = requireNonNullElse(factIds, List.of());
            flags = requireNonNullElse(flags, List.of());
        }

        public Line unapproved() {
            return new Line(text, factIds, false, flags);
        }
    }

    public record Job(long experienceId, String title, boolean titleOk, List<String> titleFlags, List<Line> bullets) {

        public Job {
            title = requireNonNullElse(title, "").strip();
            titleFlags = requireNonNullElse(titleFlags, List.of());
            bullets = requireNonNullElse(bullets, List.of());
        }
    }

    public record SkillGroup(String group, List<Line> items) {

        public SkillGroup {
            group = requireNonNullElse(group, "");
            items = requireNonNullElse(items, List.of());
        }
    }

    public Cv {
        headline = requireNonNullElse(headline, Line.EMPTY);
        summary = requireNonNullElse(summary, Line.EMPTY);
        experiences = requireNonNullElse(experiences, List.of());
        skills = requireNonNullElse(skills, List.of());
    }

    /** Only the person can approve a line, so approvals written by an AI are dropped. */
    Cv unapproved() {
        return new Cv(headline.unapproved(), summary.unapproved(),
                experiences.stream().map(e -> new Job(e.experienceId, e.title, false, e.titleFlags,
                        e.bullets.stream().map(Line::unapproved).toList())).toList(),
                skills.stream().map(g -> new SkillGroup(g.group, g.items.stream().map(Line::unapproved).toList()))
                        .toList());
    }
}
