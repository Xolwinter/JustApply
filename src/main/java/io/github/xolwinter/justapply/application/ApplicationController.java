package io.github.xolwinter.justapply.application;

import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
class ApplicationController {

    private final ApplicationRepository applications;

    ApplicationController(ApplicationRepository applications) {
        this.applications = applications;
    }

    @GetMapping
    List<ApplicationSummary> list() {
        return applications.summaries();
    }

    @PostMapping
    ApplicationDetails create(@RequestBody JobApplication application) {
        return applications.details(applications.add(application));
    }

    @GetMapping("/{id}")
    ApplicationDetails read(@PathVariable long id) {
        return applications.details(id);
    }

    @PatchMapping("/{id}")
    ApplicationDetails edit(@PathVariable long id, @RequestBody JobApplication.Change change) {
        applications.update(change.applyTo(applications.get(id)));
        return applications.details(id);
    }

    @DeleteMapping("/{id}")
    void delete(@PathVariable long id) {
        applications.delete(id);
    }
}
