package io.github.xolwinter.justapply.application;

import io.github.xolwinter.justapply.web.UserError;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ApplicationService {

    private final ApplicationRepository applications;
    private final SiteRepository sites;

    ApplicationService(ApplicationRepository applications, SiteRepository sites) {
        this.applications = applications;
        this.sites = sites;
    }

    ApplicationDetails details(long id) {
        JobApplication application = applications.get(id);
        String site = application.site();
        return new ApplicationDetails(application, applications.analysis(id), site, sites.recall(site).orElse(null));
    }

    ApplicationDetails create(JobApplication application) {
        return details(applications.add(application));
    }

    ApplicationDetails edit(long id, JobApplication.Change change) {
        JobApplication edited = change.applyTo(applications.get(id));
        applications.update(edited);
        String site = edited.site();
        if (edited.needs() != null && sites.recall(site).isEmpty()) { // the link was added after the choice
            sites.remember(site, edited.needs());
        }
        return details(id);
    }

    /** Keeps the choice for this application, and for the next ones on the same website. */
    ApplicationDetails choose(long id, Needs needs) {
        if (needs == null) {
            throw UserError.badRequest("Choose what this application asks for.");
        }
        applications.saveNeeds(id, needs);
        sites.remember(applications.get(id).site(), needs);
        return details(id);
    }

    ApplicationDetails saveAnalysis(long id, Analysis analysis) {
        applications.update(applications.get(id).named(analysis.company(), analysis.role()));
        applications.saveAnalysis(id, analysis);
        return details(id);
    }
}
