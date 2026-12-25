package io.github.xolwinter.justapply.application;

import static java.util.Objects.requireNonNullElse;

public record JobApplication(Long id, String company, String role, Country country, Language language, String ad,
                             String url, Needs needs, String created) {

    public JobApplication {
        company = requireNonNullElse(company, "");
        role = requireNonNullElse(role, "");
        country = requireNonNullElse(country, Country.FR);
        language = requireNonNullElse(language, Language.FR);
        ad = requireNonNullElse(ad, "");
        url = requireNonNullElse(url, "").strip();
    }

    /** The website of the job link, empty if unknown. */
    public String site() {
        return Site.of(url);
    }

    /** Fills in the company and the role when the person has not. */
    JobApplication named(String foundCompany, String foundRole) {
        return new JobApplication(id, company.isBlank() ? foundCompany : company, role.isBlank() ? foundRole : role,
                country, language, ad, url, needs, created);
    }

    /** A partial edit: null means "leave as it is". */
    public record Change(String company, String role, Country country, Language language, String ad,
                         String url) {

        JobApplication applyTo(JobApplication a) {
            return new JobApplication(a.id, requireNonNullElse(company, a.company), requireNonNullElse(role, a.role),
                    requireNonNullElse(country, a.country), requireNonNullElse(language, a.language),
                    requireNonNullElse(ad, a.ad), requireNonNullElse(url, a.url), a.needs, a.created);
        }
    }
}
