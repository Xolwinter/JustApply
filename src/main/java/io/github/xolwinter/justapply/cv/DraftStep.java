package io.github.xolwinter.justapply.cv;

import io.github.xolwinter.justapply.ai.AiStep;
import io.github.xolwinter.justapply.ai.AnswerReader;
import io.github.xolwinter.justapply.ai.Prompts;
import io.github.xolwinter.justapply.application.ApplicationRepository;
import io.github.xolwinter.justapply.application.Country;
import io.github.xolwinter.justapply.application.JobApplication;
import io.github.xolwinter.justapply.application.JobMaterial;
import io.github.xolwinter.justapply.application.Language;
import io.github.xolwinter.justapply.library.ExperienceRepository;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Writes a first draft for one job, from confirmed facts only. */
@Component
class DraftStep implements AiStep {

    private static final String TASK = """

            <experiences>
            %s
            </experiences>

            TASK: draft a CV for this job by selecting, ordering and rewording confirmed facts.
            Write in %s. %s

            - Every line lists the fact_ids it relies on. A bullet may only use facts of its own experience.
            - Reword plainly and concretely, as the candidate would say it aloud. Start bullets with an action.
              No filler such as "passionate", "dynamic", "proven track record", "results-driven", "spearheaded".
            - Vary sentence length. Do not copy phrases from the ad. Use its keywords only where a fact supports them.
            - Keep numbers exactly as given. Do not turn participation into leadership.
            - Leave out facts that do not help for this job. Never mention missing skills.
            - title: the candidate's own job title, translated only if needed, never upgraded.
            - headline: a short professional title supported by the facts. summary: 2 sentences at most.
            - skills: 2 to 4 groups, only skills named in the facts.

            {"headline": {"text": "...", "fact_ids": [1]},
             "summary": {"text": "...", "fact_ids": [1]},
             "experiences": [{"experience_id": 1, "title": "...", "bullets": [{"text": "...", "fact_ids": [1]}]}],
             "skills": [{"group": "...", "items": [{"text": "...", "fact_ids": [1]}]}]}
            """;

    private final JobMaterial material;
    private final ApplicationRepository applications;
    private final ExperienceRepository experiences;
    private final AnswerReader reader;
    private final CvService cvs;

    DraftStep(JobMaterial material, ApplicationRepository applications, ExperienceRepository experiences,
              AnswerReader reader, CvService cvs) {
        this.material = material;
        this.applications = applications;
        this.experiences = experiences;
        this.reader = reader;
        this.cvs = cvs;
    }

    @Override
    public String name() {
        return "draft";
    }

    @Override
    public String prompt(long id) {
        JobApplication job = applications.get(id);
        String list = experiences.all().stream()
                .map(e -> "experience %d: %s, \"%s\", %s to %s".formatted(e.id(), e.kind(), e.title(),
                        e.start().isBlank() ? "?" : e.start(), e.end().isBlank() ? "present" : e.end()))
                .collect(Collectors.joining("\n"));
        return Prompts.RULES + material.describe(id)
                + TASK.formatted(list, language(job.country(), job.language()), market(job.country()));
    }

    @Override
    public CvView apply(long id, String answer) {
        return cvs.save(id, reader.read(answer, Cv.class, "experiences").unapproved());
    }

    private static String language(Country country, Language language) {
        return switch (country) {
            case FR -> language == Language.FR ? "French" : "British English";
            case CA -> language == Language.FR ? "French, with vocabulary natural in Quebec" : "Canadian English";
        };
    }

    private static String market(Country country) {
        return switch (country) {
            case FR -> "French employer: aim for one page, 3 to 5 bullets for the main experience, 1 to 3 for the others.";
            case CA -> "Canadian employer: up to two pages, 4 to 6 bullets for the main experience, results first when "
                    + "the facts contain some. Never mention age, nationality, gender or family status.";
        };
    }
}
