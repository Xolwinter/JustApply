package io.github.xolwinter.justapply.application;

import io.github.xolwinter.justapply.ai.Redactor;
import io.github.xolwinter.justapply.enhance.TextMatch;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.FactRepository;
import io.github.xolwinter.justapply.library.LibraryService;
import io.github.xolwinter.justapply.library.Question;
import io.github.xolwinter.justapply.profile.ProfileRepository;
import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * The two things every prompt about a job is built on: the ad and the confirmed facts. Each fact comes with its origin,
 * the question and answer or the passage behind it, so the AI understands what it is about.
 */
@Component
public class JobMaterial {

    private final ApplicationRepository applications;
    private final FactRepository facts;
    private final LibraryService library;
    private final ProfileRepository profiles;

    JobMaterial(ApplicationRepository applications, FactRepository facts, LibraryService library,
                ProfileRepository profiles) {
        this.applications = applications;
        this.facts = facts;
        this.library = library;
        this.profiles = profiles;
    }

    public String describe(long applicationId) {
        String ad = applications.get(applicationId).ad();
        if (ad.isBlank()) {
            throw UserError.badRequest("Paste the job ad first.");
        }
        List<Fact> confirmed = facts.confirmed();
        if (confirmed.isEmpty()) {
            throw UserError.badRequest("Confirm some facts in your library first: the CV is built only from them.");
        }
        return """

                <job_ad>
                %s
                </job_ad>

                <facts>
                %s
                </facts>

                The origin under a fact is there to help you understand it, choose it and word it well. Only the fact
                itself is confirmed: never state a number, tool, name or result that appears only in an origin.
                """.formatted(ad, list(confirmed));
    }

    private String list(List<Fact> confirmed) {
        String hide = profiles.get().hide();
        Map<Long, List<Question>> answered = confirmed.stream().map(Fact::experienceId).distinct()
                .collect(Collectors.toMap(id -> id, id -> library.details(id).questions().stream()
                        .filter(q -> q.status() == Question.Status.ANSWERED).toList()));
        return confirmed.stream()
                .map(f -> "[%d] (experience %d, %s) %s".formatted(f.id(), f.experienceId(), f.category(), f.text())
                        + origin(f, answered.get(f.experienceId()), hide))
                .collect(Collectors.joining("\n"));
    }

    /** Empty for a fact typed by the person, or when its quote was never found in their words. */
    private static String origin(Fact fact, List<Question> answered, String hide) {
        if (fact.quote().isBlank() || !fact.grounded()) {
            return "";
        }
        return answered.stream()
                .filter(q -> TextMatch.isQuoted(fact.quote(),
                        List.of(q.answer(), Redactor.redact(q.answer(), hide)))) // the AI quotes the redacted text
                .findFirst()
                .map(q -> "\n    origin: asked \"%s\", the candidate answered \"%s\"".formatted(q.question(), q.answer()))
                .orElse("\n    origin: \"" + fact.quote() + "\"");
    }
}
