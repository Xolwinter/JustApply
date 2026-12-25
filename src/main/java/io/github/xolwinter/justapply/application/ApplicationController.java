package io.github.xolwinter.justapply.application;

import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
class ApplicationController {

    record Choice(Needs needs) {
    }

    private final ApplicationRepository applications;
    private final ApplicationService service;

    ApplicationController(ApplicationRepository applications, ApplicationService service) {
        this.applications = applications;
        this.service = service;
    }

    @GetMapping
    List<ApplicationSummary> list() {
        return applications.summaries();
    }

    @PostMapping
    ApplicationDetails create(@RequestBody JobApplication application) {
        return service.create(application);
    }

    @GetMapping("/{id}")
    ApplicationDetails read(@PathVariable long id) {
        return service.details(id);
    }

    @PatchMapping("/{id}")
    ApplicationDetails edit(@PathVariable long id, @RequestBody JobApplication.Change change) {
        return service.edit(id, change);
    }

    @PutMapping("/{id}/needs")
    ApplicationDetails choose(@PathVariable long id, @RequestBody Choice choice) {
        return service.choose(id, choice.needs());
    }

    @DeleteMapping("/{id}")
    void delete(@PathVariable long id) {
        applications.delete(id);
    }
}
