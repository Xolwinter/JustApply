package io.github.xolwinter.justapply.library;

import static java.util.stream.Collectors.toSet;

import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LibraryService {

    private final ExperienceRepository experiences;
    private final FactRepository facts;
    private final QuestionRepository questions;

    LibraryService(ExperienceRepository experiences, FactRepository facts, QuestionRepository questions) {
        this.experiences = experiences;
        this.facts = facts;
        this.questions = questions;
    }

    public ExperienceDetails details(long id) {
        return new ExperienceDetails(experiences.get(id), facts.of(id), questions.of(id), questions.countUnused(id));
    }

    public ExperienceDetails create(Experience experience) {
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

    ExperienceDetails answer(long questionId, Question.Change change) {
        Question question = change.applyTo(questions.get(questionId));
        if (question.status() == Question.Status.ANSWERED && question.answer().isEmpty()) {
            throw UserError.badRequest("Write an answer, or skip the question.");
        }
        questions.update(question);
        return details(question.experienceId());
    }

    /** Swaps the suggestions not yet handled for new ones. Everything the person already decided stays. */
    public ExperienceDetails replaceSuggestions(long experienceId, List<Fact> newFacts, List<Question> newQuestions) {
        experiences.get(experienceId);
        facts.deleteProposed(experienceId);
        questions.deleteUnanswered(experienceId);
        questions.markUsed(experienceId);
        Set<String> knownFacts = facts.of(experienceId).stream().map(f -> key(f.text())).collect(toSet());
        newFacts.stream().filter(f -> !f.text().isEmpty() && knownFacts.add(key(f.text())))
                .forEach(f -> facts.add(experienceId, f));
        Set<String> knownQuestions = questions.of(experienceId).stream().map(q -> key(q.question())).collect(toSet());
        newQuestions.stream().filter(q -> !q.question().isEmpty() && knownQuestions.add(key(q.question())))
                .forEach(q -> questions.add(experienceId, q));
        return details(experienceId);
    }

    /** Adds facts to confirm, leaving out those already known. Returns the ids of the ones that matter, new or known. */
    public List<Long> propose(long experienceId, List<Fact> newFacts) {
        experiences.get(experienceId);
        Set<String> wanted = newFacts.stream().map(f -> key(f.text())).filter(k -> !k.isEmpty()).collect(toSet());
        Set<String> known = facts.of(experienceId).stream().map(f -> key(f.text())).collect(toSet());
        newFacts.stream().filter(f -> !f.text().isEmpty() && known.add(key(f.text())))
                .forEach(f -> facts.add(experienceId, f));
        return facts.of(experienceId).stream().filter(f -> wanted.contains(key(f.text()))).map(Fact::id).toList();
    }

    private static String key(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
