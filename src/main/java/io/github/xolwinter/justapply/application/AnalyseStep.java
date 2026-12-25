package io.github.xolwinter.justapply.application;

import static java.util.stream.Collectors.toSet;

import io.github.xolwinter.justapply.ai.AiStep;
import io.github.xolwinter.justapply.ai.AnswerReader;
import io.github.xolwinter.justapply.ai.Prompts;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.FactRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Compares a job ad with the confirmed facts. */
@Component
class AnalyseStep implements AiStep {

    private static final String TASK = """

            TASK: compare a job ad with the candidate's confirmed facts.
            List the 6 to 14 requirements that matter, in the language of the ad. For each one:
            - "covered": facts clearly prove it. "partial": facts come close. "gap": nothing proves it.
            - fact_ids: the ids that prove it (empty for a gap).
            - note: one short sentence. For partial or gap, say what the candidate should check they have really done.
            Be strict: a related tool is not the same tool.

            {"company": "...", "role": "...", "requirements": [
              {"text": "...", "importance": "must|nice", "status": "covered|partial|gap", "fact_ids": [1], "note": "..."}]}
            """;

    private final JobMaterial material;
    private final ApplicationRepository applications;
    private final FactRepository facts;
    private final AnswerReader reader;

    AnalyseStep(JobMaterial material, ApplicationRepository applications, FactRepository facts, AnswerReader reader) {
        this.material = material;
        this.applications = applications;
        this.facts = facts;
        this.reader = reader;
    }

    @Override
    public String name() {
        return "analyse";
    }

    @Override
    public String prompt(long id) {
        return Prompts.RULES + material.describe(id) + TASK;
    }

    @Override
    @Transactional
    public ApplicationDetails apply(long id, String answer) {
        Analysis analysis = reader.read(answer, Analysis.class, "requirements")
                .provenBy(facts.confirmed().stream().map(Fact::id).collect(toSet()));
        JobApplication a = applications.get(id);
        applications.update(new JobApplication(id, a.company().isBlank() ? analysis.company() : a.company(),
                a.role().isBlank() ? analysis.role() : a.role(), a.country(), a.language(), a.ad(), a.created()));
        applications.saveAnalysis(id, analysis);
        return applications.details(id);
    }
}
