package io.github.xolwinter.justapply.cvimport;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.ai.AiStep;
import io.github.xolwinter.justapply.ai.AnswerReader;
import io.github.xolwinter.justapply.ai.Prompts;
import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import org.springframework.stereotype.Component;

/** Splits the text of a CV into experiences, each with a few facts. */
@Component
class ReadCvStep implements AiStep {

    private static final String TASK = """

            <cv>
            %s
            </cv>

            TASK: list the experiences of this CV. The text comes from a file, so its order may be mixed up: put
            together what belongs together.

            - One entry for each job, project, degree, certification and volunteering role.
            - kind: job, project, education, certification or volunteering.
            - title, organisation, location: as written in the CV. Leave empty what is not there.
            - start, end: YYYY-MM, or YYYY when the month is missing. Leave "end" empty when it is ongoing.
            - raw: copy the text about this experience word for word, one line per idea. Do not improve, translate or
              summarise it.
            - facts: what this text states, one idea each, short, in the language of the CV. "quote" must be copied
              character for character from "raw".
            - Ignore contact details, age, photo and hobbies. Lists of skills and languages are not experiences.

            {"experiences": [{"kind": "job", "title": "...", "organisation": "...", "location": "...",
              "start": "2024-09", "end": "", "raw": "...",
              "facts": [{"category": "context|action|tool|result", "text": "...", "quote": "..."}]}]}
            """;

    record Answer(List<FoundExperience> experiences) {
    }

    private final CvImportService imports;
    private final AnswerReader reader;

    ReadCvStep(CvImportService imports, AnswerReader reader) {
        this.imports = imports;
        this.reader = reader;
    }

    @Override
    public String name() {
        return "read-cv";
    }

    @Override
    public String prompt(long id) {
        String text = imports.get(id).text();
        if (text.isBlank()) {
            throw UserError.badRequest("Paste the text of your CV first.");
        }
        return Prompts.RULES + TASK.formatted(text);
    }

    @Override
    public CvImport apply(long id, String answer) {
        return imports.saveFound(id, requireNonNullElse(
                reader.read(answer, Answer.class, "experiences").experiences(), List.of()));
    }
}
