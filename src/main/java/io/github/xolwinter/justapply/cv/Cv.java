package io.github.xolwinter.justapply.cv;

import static java.util.Objects.requireNonNullElse;

import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Stream;

/** The content of a CV. Dates and employers are not here: they always come from the library. */
public record Cv(Line headline, Line summary, List<Job> experiences, List<SkillGroup> skills) {

    /**
     * @param ok       the person said they can defend this line
     * @param flags    reasons to check it, worked out again on every read
     * @param baseline the text before the person's edits, moved forward once those edits have been searched for new
     *                 facts. Null for lines saved before this was recorded.
     */
    public record Line(String text, List<Long> factIds, boolean ok, List<String> flags, String baseline) {

        public static final Line EMPTY = new Line("", List.of(), false, List.of(), "");

        public Line {
            text = requireNonNullElse(text, "").strip();
            factIds = requireNonNullElse(factIds, List.of());
            flags = requireNonNullElse(flags, List.of());
        }

        /** A line as an AI has just written it. */
        public static Line written(String text, List<Long> factIds) {
            Line line = new Line(text, factIds, false, null, null);
            return new Line(line.text, line.factIds, false, null, line.text);
        }

        public boolean isEdited() {
            return !text.isEmpty() && !text.equals(baseline);
        }

        /** Its edits have been searched: the facts found are now part of what the line relies on. */
        public Line searched(List<Long> found) {
            return new Line(text, Stream.concat(factIds.stream(), found.stream()).distinct().toList(), ok, flags, text);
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
    Cv asWritten() {
        Cv fresh = mapLines((experienceId, line) -> Line.written(line.text(), line.factIds()));
        return new Cv(fresh.headline, fresh.summary, fresh.experiences.stream()
                .map(e -> new Job(e.experienceId, e.title, false, e.titleFlags, e.bullets)).toList(), fresh.skills);
    }

    /** Rewrites every line, always in the same order. The experience id is null for lines about the whole career. */
    public Cv mapLines(BiFunction<Long, Line, Line> change) {
        return new Cv(change.apply(null, headline), change.apply(null, summary),
                experiences.stream().map(e -> new Job(e.experienceId, e.title, e.titleOk, e.titleFlags,
                        e.bullets.stream().map(line -> change.apply(e.experienceId, line)).toList())).toList(),
                skills.stream().map(g -> new SkillGroup(g.group,
                        g.items.stream().map(line -> change.apply(null, line)).toList())).toList());
    }
}
