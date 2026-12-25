package io.github.xolwinter.justapply.library;

import io.github.xolwinter.justapply.web.UserError;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LibraryService {

    private final ExperienceRepository experiences;
    private final FactRepository facts;

    LibraryService(ExperienceRepository experiences, FactRepository facts) {
        this.experiences = experiences;
        this.facts = facts;
    }

    public ExperienceDetails details(long id) {
        return new ExperienceDetails(experiences.get(id), facts.of(id));
    }

    ExperienceDetails create(Experience experience) {
        return details(experiences.add(experience));
    }

    ExperienceDetails edit(long id, Experience.Change change) {
        experiences.update(change.applyTo(experiences.get(id)));
        return details(id);
    }

    void delete(long id) {
        experiences.delete(id);
    }

    ExperienceDetails addFact(long experienceId, Fact.Typed typed) {
        Fact fact = typed.toFact(experiences.get(experienceId).id());
        if (fact.text().isEmpty()) {
            throw UserError.badRequest("Write the fact first.");
        }
        facts.add(experienceId, fact);
        return details(experienceId);
    }

    ExperienceDetails editFact(long factId, Fact.Change change) {
        Fact fact = facts.get(factId);
        facts.update(change.applyTo(fact));
        return details(fact.experienceId());
    }
}
