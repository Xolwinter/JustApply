package io.github.xolwinter.justapply.application;

import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.FactRepository;
import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** The two things every prompt about a job is built on: the ad and the confirmed facts. */
@Component
public class JobMaterial {

    private final ApplicationRepository applications;
    private final FactRepository facts;

    JobMaterial(ApplicationRepository applications, FactRepository facts) {
        this.applications = applications;
        this.facts = facts;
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
                """.formatted(ad, confirmed.stream()
                .map(f -> "[%d] (experience %d, %s) %s".formatted(f.id(), f.experienceId(), f.category(), f.text()))
                .collect(Collectors.joining("\n")));
    }
}
