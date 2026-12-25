package io.github.xolwinter.justapply.application;

import static java.util.Objects.requireNonNullElse;

public record JobApplication(Long id, String company, String role, Country country, Language language, String ad,
                             String created) {

    public JobApplication {
        company = requireNonNullElse(company, "");
        role = requireNonNullElse(role, "");
        country = requireNonNullElse(country, Country.FR);
        language = requireNonNullElse(language, Language.FR);
        ad = requireNonNullElse(ad, "");
    }

    /** A partial edit: null means "leave as it is". */
    public record Change(String company, String role, Country country, Language language, String ad) {

        JobApplication applyTo(JobApplication a) {
            return new JobApplication(a.id, requireNonNullElse(company, a.company), requireNonNullElse(role, a.role),
                    requireNonNullElse(country, a.country), requireNonNullElse(language, a.language),
                    requireNonNullElse(ad, a.ad), a.created);
        }
    }
}
