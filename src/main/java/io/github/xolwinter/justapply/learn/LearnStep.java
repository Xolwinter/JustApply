package io.github.xolwinter.justapply.learn;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.ai.AiStep;
import io.github.xolwinter.justapply.ai.AnswerReader;
import io.github.xolwinter.justapply.ai.Prompts;
import io.github.xolwinter.justapply.ai.Redactor;
import io.github.xolwinter.justapply.cv.Cv.Line;
import io.github.xolwinter.justapply.enhance.TextMatch;
import io.github.xolwinter.justapply.learn.LearnService.Edit;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.LibraryService;
import io.github.xolwinter.justapply.profile.ProfileRepository;
import io.github.xolwinter.justapply.web.UserError;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Finds facts in what the person changed by hand, so the next application can use them too. */
@Component
class LearnStep implements AiStep {

    private static final String TASK = """

            <edits>
            %s
            </edits>

            <experiences>
            %s
            </experiences>

            <facts>
            %s
            </facts>

            TASK: the candidate corrected texts written for a job application. Find the facts they added about
            themselves that are not in <facts> yet.

            - Keep only new information: a number, a tool, a task, a responsibility, a context, a result, or the
              correction of one of these. Ignore rewording, style, order, translation and removed text.
            - When "before" is unknown, keep only what no fact in the list says.
            - One idea per fact, short, in the language of the edited text. Do not go further than the text does.
            - "quote" must be copied character for character from "now".
            - "experience_id": the experience the edit is about. When it says "whole career", choose the one it belongs
              to, and leave the fact out if you cannot tell.
            - Facts marked (rejected) were refused by the candidate: do not propose them again.
            - If there is nothing new, return an empty list.

            {"facts": [{"edit": 1, "experience_id": 1, "category": "context|action|tool|result", "text": "...",
                        "quote": "..."}]}
            """;

    record Found(int edit, Long experienceId, Fact.Category category, String text, String quote) {
    }

    record Answer(List<Found> facts) {
    }

    private final LearnService learning;
    private final LibraryService library;
    private final ProfileRepository profiles;
    private final AnswerReader reader;

    LearnStep(LearnService learning, LibraryService library, ProfileRepository profiles, AnswerReader reader) {
        this.learning = learning;
        this.library = library;
        this.profiles = profiles;
        this.reader = reader;
    }

    @Override
    public String name() {
        return "learn";
    }

    @Override
    public String prompt(long id) {
        List<Edit> edits = learning.edits(id);
        if (edits.isEmpty()) {
            throw UserError.badRequest("There is no change to look at.");
        }
        List<String> texts = new ArrayList<>();
        for (Edit edit : edits) {
            Line line = edit.line();
            texts.add("edit %d, about %s\nbefore: %s\nnow: %s".formatted(texts.size() + 1,
                    edit.experienceId() == null ? "the whole career" : "experience " + edit.experienceId(),
                    line.baseline() == null ? "(unknown)" : line.baseline().isEmpty() ? "(empty)" : line.baseline(),
                    line.text()));
        }
        var details = learning.library();
        String experiences = details.stream().map(d -> "experience %d: %s, \"%s\"".formatted(d.experience().id(),
                d.experience().kind(), d.experience().title())).collect(Collectors.joining("\n"));
        String facts = details.stream().flatMap(d -> d.facts().stream())
                .map(f -> "(experience %d) %s%s".formatted(f.experienceId(), f.text(),
                        f.status() == Fact.Status.REJECTED ? " (rejected)" : ""))
                .collect(Collectors.joining("\n"));
        return Prompts.RULES + TASK.formatted(String.join("\n\n", texts), experiences, facts);
    }

    /** Facts are only proposed. Each one is attached to its text, which it supports once confirmed. */
    @Override
    @Transactional
    public LearnView apply(long id, String text) {
        List<Found> found = requireNonNullElse(reader.read(text, Answer.class, "facts").facts(), List.of());
        List<Edit> edits = learning.edits(id);
        String hide = profiles.get().hide();
        Set<Long> known = learning.library().stream().map(d -> d.experience().id()).collect(Collectors.toSet());
        List<List<Long>> ids = new ArrayList<>();
        for (int i = 0; i < edits.size(); i++) {
            Edit edit = edits.get(i);
            List<Long> attached = new ArrayList<>();
            for (Found f : found) {
                Long experience = edit.experienceId() != null ? edit.experienceId() : f.experienceId();
                if (f.edit() == i + 1 && experience != null && known.contains(experience)) {
                    attached.addAll(library.propose(experience, List.of(new Fact(null, experience, f.category(),
                            f.text(), f.quote(), isTheirs(f.quote(), edit.line(), hide), Fact.Status.PROPOSED))));
                }
            }
            ids.add(attached);
        }
        learning.markSearched(id, ids);
        return learning.view(id);
    }

    /** True when the words are in the edited text and were not already there before the edit. */
    private static boolean isTheirs(String quote, Line line, String hide) {
        return quote != null && line.baseline() != null
                && TextMatch.isQuoted(quote, List.of(line.text(), Redactor.redact(line.text(), hide)))
                && !TextMatch.isQuoted(quote, List.of(line.baseline(), Redactor.redact(line.baseline(), hide)));
    }
}
