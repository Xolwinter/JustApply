package io.github.xolwinter.justapply.form;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.application.ApplicationRepository;
import io.github.xolwinter.justapply.cv.Cv.Line;
import io.github.xolwinter.justapply.cv.CvChecker;
import io.github.xolwinter.justapply.library.Experience;
import io.github.xolwinter.justapply.library.ExperienceRepository;
import io.github.xolwinter.justapply.library.Kind;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@Transactional
public class FormService {

    public record Form(List<FormField> fields) {

        public Form {
            fields = requireNonNullElse(fields, List.of());
        }
    }

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final ApplicationRepository applications;
    private final ExperienceRepository experiences;
    private final CvChecker checker;

    FormService(JdbcClient jdbc, JsonMapper json, ApplicationRepository applications,
                ExperienceRepository experiences, CvChecker checker) {
        this.jdbc = jdbc;
        this.json = json;
        this.applications = applications;
        this.experiences = experiences;
        this.checker = checker;
    }

    /** The saved form. For a new one: the boxes last used on the same website, or two common ones. */
    public Form get(long applicationId) {
        String site = applications.get(applicationId).site();
        Form form = stored(applicationId).or(() -> lastOn(site)).orElseGet(this::common);
        List<Long> known = experiences.all().stream().map(Experience::id).toList();
        return new Form(form.fields().stream()
                .filter(f -> f.experienceId() == null || known.contains(f.experienceId()))
                .map(f -> f.with(checked(f))).toList());
    }

    public Form save(long applicationId, Form form) {
        applications.get(applicationId);
        jdbc.sql("INSERT OR REPLACE INTO forms (application_id, fields) VALUES (?, ?)")
                .params(applicationId, json.writeValueAsString(form)).update();
        return get(applicationId);
    }

    /** Rewrites every answer, always in the same order. */
    public void mapAnswers(long applicationId, BiFunction<Long, Line, Line> change) {
        save(applicationId, new Form(get(applicationId).fields().stream()
                .map(f -> f.with(change.apply(f.experienceId(), f.answer()))).toList()));
    }

    private Line checked(FormField field) {
        return field.answer().text().isEmpty() ? Line.EMPTY : checker.check(field.answer(), field.experienceId());
    }

    private Optional<Form> stored(long applicationId) {
        return jdbc.sql("SELECT fields FROM forms WHERE application_id = ?").param(applicationId)
                .query(String.class).optional().map(this::read);
    }

    private Optional<Form> lastOn(String site) {
        if (site.isEmpty()) {
            return Optional.empty();
        }
        return jdbc.sql("SELECT application_id FROM forms ORDER BY application_id DESC").query(Long.class).list()
                .stream().filter(id -> applications.get(id).site().equals(site)).findFirst().flatMap(this::stored)
                .map(form -> new Form(form.fields().stream().map(f -> f.with(Line.EMPTY)).toList()));
    }

    private Form common() {
        Long latest = experiences.all().stream().filter(e -> e.kind() == Kind.JOB).map(Experience::id)
                .findFirst().orElse(null);
        return new Form(List.of(new FormField("Description of the mission", latest, null, null),
                new FormField("Keywords", latest, null, null)));
    }

    private Form read(String text) {
        return json.readValue(text, Form.class);
    }
}
