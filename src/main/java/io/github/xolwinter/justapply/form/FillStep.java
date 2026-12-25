package io.github.xolwinter.justapply.form;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.ai.AiStep;
import io.github.xolwinter.justapply.ai.AnswerReader;
import io.github.xolwinter.justapply.ai.Prompts;
import io.github.xolwinter.justapply.application.ApplicationRepository;
import io.github.xolwinter.justapply.application.JobMaterial;
import io.github.xolwinter.justapply.application.Language;
import io.github.xolwinter.justapply.cv.Cv.Line;
import io.github.xolwinter.justapply.form.FormService.Form;
import io.github.xolwinter.justapply.web.UserError;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Writes the text for each box of an application form, from confirmed facts only. */
@Component
class FillStep implements AiStep {

    private static final String TASK = """

            <fields>
            %s
            </fields>

            TASK: write the text for each field of an online application form, for this job. Write in %s.

            - Follow what the label asks for: a description is short plain text, keywords are a comma-separated list.
            - Plain text only, ready to paste: no Markdown. Use line breaks starting with "- " if a list reads better.
            - Stay under the character limit when there is one, spaces included.
            - Use only facts of the experience named by the field. List the fact_ids each answer relies on.
            - Put first what matters for this job. Do not copy phrases from the ad.
            - Reword plainly, as the candidate would say it aloud. No filler such as "passionate" or "results-driven".
            - Keep numbers exactly as given. Do not turn participation into leadership.
            - If no fact answers a field, leave its text empty.

            {"answers": [{"field": 1, "text": "...", "fact_ids": [1]}]}
            """;

    record Answer(int field, String text, List<Long> factIds) {
    }

    record Answers(List<Answer> answers) {
    }

    private final JobMaterial material;
    private final ApplicationRepository applications;
    private final AnswerReader reader;
    private final FormService forms;

    FillStep(JobMaterial material, ApplicationRepository applications, AnswerReader reader, FormService forms) {
        this.material = material;
        this.applications = applications;
        this.reader = reader;
        this.forms = forms;
    }

    @Override
    public String name() {
        return "fill";
    }

    @Override
    public String prompt(long id) {
        List<FormField> fields = forms.get(id).fields();
        if (fields.isEmpty()) {
            throw UserError.badRequest("Add at least one box first.");
        }
        StringBuilder list = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            FormField f = fields.get(i);
            list.append("field %d: \"%s\", about %s, %s\n".formatted(i + 1, f.label(),
                    f.experienceId() == null ? "the whole career" : "experience " + f.experienceId(),
                    f.maxLength() == null ? "no limit" : "at most " + f.maxLength() + " characters"));
        }
        String language = applications.get(id).language() == Language.FR ? "French" : "English";
        return Prompts.RULES + material.describe(id) + TASK.formatted(list.toString().strip(), language);
    }

    @Override
    public Form apply(long id, String text) {
        Answers answers = reader.read(text, Answers.class, "answers");
        List<FormField> fields = new ArrayList<>(forms.get(id).fields());
        for (Answer answer : requireNonNullElse(answers.answers(), List.<Answer>of())) {
            int index = answer.field() - 1;
            if (index >= 0 && index < fields.size()) {
                fields.set(index, fields.get(index).with(new Line(answer.text(), answer.factIds(), false, null)));
            }
        }
        return forms.save(id, new Form(fields));
    }
}
