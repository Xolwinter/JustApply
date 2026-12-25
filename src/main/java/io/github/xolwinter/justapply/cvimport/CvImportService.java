package io.github.xolwinter.justapply.cvimport;

import static io.github.xolwinter.justapply.enhance.TextMatch.normalise;
import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.ai.Redactor;
import io.github.xolwinter.justapply.enhance.TextMatch;
import io.github.xolwinter.justapply.library.Experience;
import io.github.xolwinter.justapply.library.ExperienceRepository;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.LibraryService;
import io.github.xolwinter.justapply.profile.ProfileRepository;
import io.github.xolwinter.justapply.web.UserError;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Service
@Transactional
public class CvImportService {

    private record Row(long id, String text, String found) {
    }

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final ProfileRepository profiles;
    private final ExperienceRepository experiences;
    private final LibraryService library;

    CvImportService(JdbcClient jdbc, JsonMapper json, ProfileRepository profiles, ExperienceRepository experiences,
                    LibraryService library) {
        this.jdbc = jdbc;
        this.json = json;
        this.profiles = profiles;
        this.experiences = experiences;
        this.library = library;
    }

    CvImport start(String text) {
        if (text == null || text.isBlank()) {
            throw UserError.badRequest("Paste the text of your CV first.");
        }
        var key = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO cv_imports (text) VALUES (?)")
                .param(ContactDetails.remove(text.strip(), profiles.get().name())).update(key);
        return get(key.getKey().longValue());
    }

    /** Imports started and not finished, most recent first. */
    List<Long> unfinished() {
        return jdbc.sql("SELECT id FROM cv_imports ORDER BY id DESC").query(Long.class).list();
    }

    CvImport get(long id) {
        Row row = jdbc.sql("SELECT * FROM cv_imports WHERE id = ?").param(id).query(Row.class).optional()
                .orElseThrow(UserError::notFound);
        return new CvImport(id, row.text(), row.found() == null ? null
                : json.readValue(row.found(), new TypeReference<List<FoundExperience>>() { }));
    }

    CvImport edit(long id, String text) {
        get(id);
        jdbc.sql("UPDATE cv_imports SET text = ? WHERE id = ?").params(requireNonNullElse(text, ""), id).update();
        return get(id);
    }

    /** Checks that each story is copied from the CV, and looks for experiences already in the library. */
    CvImport saveFound(long id, List<FoundExperience> found) {
        String text = get(id).text();
        List<String> sources = List.of(text, Redactor.redact(text, profiles.get().hide())); // what the AI saw
        List<Experience> known = experiences.all();
        List<FoundExperience> checked = found.stream().filter(e -> !e.title().isEmpty() || !e.raw().isEmpty())
                .map(e -> e.checked(isCopied(e.raw(), sources), known.stream().filter(k -> looksLike(k, e)).findFirst()
                        .map(Experience::title).orElse(null)))
                .toList();
        jdbc.sql("UPDATE cv_imports SET found = ? WHERE id = ?").params(json.writeValueAsString(checked), id).update();
        return get(id);
    }

    /** The CV itself is not kept: everything useful is now in the library. */
    void add(long id, List<FoundExperience> chosen) {
        get(id);
        if (chosen == null || chosen.isEmpty()) {
            throw UserError.badRequest("Choose at least one experience.");
        }
        for (FoundExperience e : chosen) {
            long experience = library.create(e.toExperience()).experience().id();
            library.propose(experience, e.facts().stream().map(f -> new Fact(null, experience, f.category(), f.text(),
                    f.quote(), f.quote() != null && TextMatch.isQuoted(f.quote(), List.of(e.raw())),
                    Fact.Status.PROPOSED)).toList());
        }
        delete(id);
    }

    void delete(long id) {
        jdbc.sql("DELETE FROM cv_imports WHERE id = ?").param(id).update();
    }

    /** Line by line, because the AI may join parts that were apart in the CV. */
    private static boolean isCopied(String raw, List<String> sources) {
        return raw.lines().map(line -> line.replaceFirst("^[\\s•▪◦*\\-–]+", "")).filter(line -> line.strip().length() > 2)
                .allMatch(line -> TextMatch.isQuoted(line, sources));
    }

    private static boolean looksLike(Experience known, FoundExperience found) {
        return same(known.title(), found.title()) || same(known.organisation(), found.organisation());
    }

    private static boolean same(String a, String b) {
        return !a.isBlank() && normalise(a).equals(normalise(b));
    }
}
