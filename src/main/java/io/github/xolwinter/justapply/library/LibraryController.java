package io.github.xolwinter.justapply.library;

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
@RequestMapping("/api")
class LibraryController {

    private final LibraryService library;
    private final ExperienceRepository experiences;

    LibraryController(LibraryService library, ExperienceRepository experiences) {
        this.library = library;
        this.experiences = experiences;
    }

    @GetMapping("/experiences")
    List<ExperienceSummary> list() {
        return experiences.summaries();
    }

    @PostMapping("/experiences")
    ExperienceDetails create(@RequestBody Experience experience) {
        return library.create(experience);
    }

    @GetMapping("/experiences/{id}")
    ExperienceDetails read(@PathVariable long id) {
        return library.details(id);
    }

    @PatchMapping("/experiences/{id}")
    ExperienceDetails edit(@PathVariable long id, @RequestBody Experience.Change change) {
        return library.edit(id, change);
    }

    @DeleteMapping("/experiences/{id}")
    void delete(@PathVariable long id) {
        library.delete(id);
    }

    @PostMapping("/experiences/{id}/facts")
    ExperienceDetails addFact(@PathVariable long id, @RequestBody Fact.Typed fact) {
        return library.addFact(id, fact);
    }

    @PatchMapping("/facts/{id}")
    ExperienceDetails editFact(@PathVariable long id, @RequestBody Fact.Change change) {
        return library.editFact(id, change);
    }

    @PatchMapping("/questions/{id}")
    ExperienceDetails answer(@PathVariable long id, @RequestBody Question.Change change) {
        return library.answer(id, change);
    }
}
