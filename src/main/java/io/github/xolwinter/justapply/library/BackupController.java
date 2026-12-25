package io.github.xolwinter.justapply.library;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.profile.Profile;
import io.github.xolwinter.justapply.profile.ProfileRepository;
import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Saves the whole library to one JSON file, and reads it back. */
@RestController
class BackupController {

    record Entry(Kind kind, String title, String organisation, String location, String start, String end, String raw,
                 List<Fact> facts, List<Question> questions) {

        static Entry of(ExperienceDetails d) {
            Experience e = d.experience();
            return new Entry(e.kind(), e.title(), e.organisation(), e.location(), e.start(), e.end(), e.raw(),
                    d.facts(), d.questions());
        }

        Experience experience() {
            return new Experience(null, kind, title, organisation, location, start, end, raw);
        }
    }

    record Backup(Profile profile, List<Entry> experiences) {
    }

    private final LibraryService library;
    private final ExperienceRepository experiences;
    private final FactRepository facts;
    private final QuestionRepository questions;
    private final ProfileRepository profiles;

    BackupController(LibraryService library, ExperienceRepository experiences, FactRepository facts,
                     QuestionRepository questions, ProfileRepository profiles) {
        this.library = library;
        this.experiences = experiences;
        this.facts = facts;
        this.questions = questions;
        this.profiles = profiles;
    }

    @GetMapping("/api/export")
    ResponseEntity<Backup> export() {
        var entries = experiences.all().stream().map(e -> Entry.of(library.details(e.id()))).toList();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"justapply-library.json\"")
                .body(new Backup(profiles.get(), entries));
    }

    /** Adds the experiences of the file. The profile is only filled in when it is still empty. */
    @PostMapping("/api/import")
    @Transactional
    public Map<String, Integer> restore(@RequestBody Backup backup) {
        if (backup.experiences() == null) {
            throw UserError.badRequest("This file is not a JustApply library.");
        }
        if (backup.profile() != null && profiles.get().equals(Profile.EMPTY)) {
            profiles.save(backup.profile());
        }
        for (Entry entry : backup.experiences()) {
            long id = experiences.add(entry.experience());
            requireNonNullElse(entry.facts(), List.<Fact>of()).forEach(fact -> facts.add(id, fact));
            requireNonNullElse(entry.questions(), List.<Question>of()).forEach(q -> questions.add(id, q));
        }
        return Map.of("added", backup.experiences().size());
    }
}
