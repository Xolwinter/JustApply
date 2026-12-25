package io.github.xolwinter.justapply.cv;

import static io.github.xolwinter.justapply.enhance.TextMatch.normalise;

import io.github.xolwinter.justapply.cv.Cv.Job;
import io.github.xolwinter.justapply.cv.Cv.Line;
import io.github.xolwinter.justapply.cv.Cv.SkillGroup;
import io.github.xolwinter.justapply.library.Experience;
import io.github.xolwinter.justapply.library.ExperienceRepository;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.FactRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Compares each line of a CV with the confirmed facts it cites. */
@Component
public class CvChecker {

    private final ExperienceRepository experiences;
    private final FactRepository facts;

    CvChecker(ExperienceRepository experiences, FactRepository facts) {
        this.experiences = experiences;
        this.facts = facts;
    }

    Cv check(Cv cv) {
        Map<Long, Fact> confirmed = facts.confirmed().stream().collect(Collectors.toMap(Fact::id, Function.identity()));
        Map<Long, Experience> library = experiences.all().stream()
                .collect(Collectors.toMap(Experience::id, Function.identity()));
        String titles = library.values().stream().map(Experience::title).collect(Collectors.joining(" "));
        return new Cv(sentence(cv.headline(), confirmed, titles), sentence(cv.summary(), confirmed, titles),
                cv.experiences().stream().filter(job -> library.containsKey(job.experienceId()))
                        .map(job -> job(job, library.get(job.experienceId()), confirmed)).toList(),
                cv.skills().stream().map(group -> new SkillGroup(group.group(),
                        group.items().stream().map(item -> skill(item, confirmed)).toList())).toList());
    }

    /** Checks free text about one experience, or about all of them when the id is null. */
    public Line check(Line line, Long experienceId) {
        var usable = facts.confirmed().stream()
                .filter(f -> experienceId == null || f.experienceId().equals(experienceId))
                .collect(Collectors.toMap(Fact::id, Function.identity()));
        String context = experiences.all().stream().filter(e -> experienceId == null || e.id().equals(experienceId))
                .map(e -> e.title() + " " + e.organisation()).collect(Collectors.joining(" "));
        return sentence(line, usable, context);
    }

    private static Job job(Job job, Experience experience, Map<Long, Fact> confirmed) {
        var ownFacts = confirmed.values().stream().filter(f -> f.experienceId().equals(experience.id()))
                .collect(Collectors.toMap(Fact::id, Function.identity()));
        String title = job.title().isEmpty() ? experience.title() : job.title();
        List<String> titleFlags = normalise(title).equals(normalise(experience.title())) ? List.of()
                : List.of("Your own title is “" + experience.title() + "”");
        String context = experience.title() + " " + experience.organisation();
        return new Job(job.experienceId(), title, job.titleOk(), titleFlags,
                job.bullets().stream().map(bullet -> sentence(bullet, ownFacts, context)).toList());
    }

    private static Line sentence(Line line, Map<Long, Fact> usable, String context) {
        List<Long> ids = line.factIds().stream().filter(usable::containsKey).toList();
        return new Line(line.text(), line.factIds(), line.ok(), line.text().isEmpty() ? List.of()
                : LineCheck.sentence(line.text(), texts(ids, usable), context),
                line.baseline());
    }

    private static Line skill(Line line, Map<Long, Fact> usable) {
        List<Long> ids = line.factIds().stream().filter(usable::containsKey).toList();
        return new Line(line.text(), line.factIds(), line.ok(), line.text().isEmpty() ? List.of()
                : LineCheck.skill(line.text(), texts(ids, usable)), line.baseline());
    }

    private static List<String> texts(List<Long> ids, Map<Long, Fact> facts) {
        return ids.stream().map(id -> facts.get(id).text()).toList();
    }
}
