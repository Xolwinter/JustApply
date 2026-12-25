package io.github.xolwinter.justapply.enhance;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.ai.AiStep;
import io.github.xolwinter.justapply.ai.AnswerReader;
import io.github.xolwinter.justapply.ai.Prompts;
import io.github.xolwinter.justapply.ai.Redactor;
import io.github.xolwinter.justapply.library.Experience;
import io.github.xolwinter.justapply.library.ExperienceDetails;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.LibraryService;
import io.github.xolwinter.justapply.library.Question;
import io.github.xolwinter.justapply.profile.ProfileRepository;
import io.github.xolwinter.justapply.web.UserError;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Splits a raw experience into facts to confirm, and asks about what is missing. */
@Component
class EnhanceStep implements AiStep {

    private static final String TASK = """

            TASK: turn a raw experience into atomic facts, then ask about what is missing.

            Experience: %s, "%s", from %s to %s

            <raw>
            %s
            </raw>

            <answers>
            %s
            </answers>

            Already confirmed (do not repeat): %s
            Rejected by the candidate (do not propose again): %s
            Questions already asked (do not repeat): %s

            Facts: one idea each, short, in the language of the raw text. "quote" must be copied character for character
            from <raw> or from an answer (never from a question).
            Questions: at most 6, most useful first, answerable in one or two sentences, in the language of the raw text.
            Look for: context and scale (team size, users, budget, duration), what the candidate personally did versus
            the team, tools and how they were used, results before/after, difficulties solved. Never suggest an answer.
            If nothing important is missing, return an empty list.

            {"facts": [{"category": "context|action|tool|result", "text": "...", "quote": "..."}],
             "questions": [{"question": "...", "why": "what a recruiter gains from the answer"}]}
            """;

    record Answer(List<Fact> facts, List<Question> questions) {
    }

    private final LibraryService library;
    private final ProfileRepository profiles;
    private final AnswerReader reader;
    private final JsonMapper json;

    EnhanceStep(LibraryService library, ProfileRepository profiles, AnswerReader reader, JsonMapper json) {
        this.library = library;
        this.profiles = profiles;
        this.reader = reader;
        this.json = json;
    }

    @Override
    public String name() {
        return "enhance";
    }

    @Override
    public String prompt(long id) {
        ExperienceDetails details = library.details(id);
        Experience e = details.experience();
        if (e.raw().isBlank()) {
            throw UserError.badRequest("Write the story in your words first.");
        }
        String answers = details.questions().stream().filter(q -> q.status() == Question.Status.ANSWERED)
                .map(q -> "Q: " + q.question() + "\nA: " + q.answer()).collect(Collectors.joining("\n\n"));
        var asked = details.questions().stream().filter(q -> q.status() != Question.Status.OPEN)
                .map(Question::question).toList();
        return Prompts.RULES + TASK.formatted(e.kind(), e.title(), orElse(e.start(), "unknown"),
                orElse(e.end(), "present or unknown"), e.raw(), orElse(answers, "(none yet)"),
                texts(details, Fact.Status.CONFIRMED), texts(details, Fact.Status.REJECTED),
                json.writeValueAsString(asked));
    }

    /** Facts stay "proposed" until the person confirms them. A quote that cannot be found is marked as such. */
    @Override
    public ExperienceDetails apply(long id, String text) {
        Answer answer = reader.read(text, Answer.class, "facts");
        ExperienceDetails details = library.details(id);
        String hide = profiles.get().hide();
        List<String> sources = new ArrayList<>();
        sources.add(details.experience().raw());
        details.questions().stream().filter(q -> q.status() == Question.Status.ANSWERED)
                .forEach(q -> sources.add(q.answer()));
        List.copyOf(sources).forEach(source -> sources.add(Redactor.redact(source, hide))); // what the AI saw

        var facts = requireNonNullElse(answer.facts(), List.<Fact>of()).stream()
                .map(f -> new Fact(null, id, f.category(), f.text(), f.quote(), TextMatch.isQuoted(f.quote(), sources),
                        Fact.Status.PROPOSED))
                .toList();
        var questions = requireNonNullElse(answer.questions(), List.<Question>of()).stream().limit(6)
                .map(q -> new Question(null, id, q.question(), q.why(), "", Question.Status.OPEN))
                .toList();
        return library.replaceSuggestions(id, facts, questions);
    }

    private String texts(ExperienceDetails details, Fact.Status status) {
        return json.writeValueAsString(details.facts().stream().filter(f -> f.status() == status)
                .map(Fact::text).toList());
    }

    private static String orElse(String value, String fallback) {
        return value.isBlank() ? fallback : value;
    }
}
