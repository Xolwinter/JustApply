package io.github.xolwinter.justapply.learn;

import io.github.xolwinter.justapply.cv.Cv.Line;
import io.github.xolwinter.justapply.cv.CvService;
import io.github.xolwinter.justapply.cv.CvView;
import io.github.xolwinter.justapply.form.FormService;
import io.github.xolwinter.justapply.learn.LearnView.Suggestion;
import io.github.xolwinter.justapply.library.ExperienceDetails;
import io.github.xolwinter.justapply.library.ExperienceRepository;
import io.github.xolwinter.justapply.library.Fact;
import io.github.xolwinter.justapply.library.LibraryService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Follows what the person changed in the answers and the CV of an application. */
@Service
@Transactional
public class LearnService {

    /** @param experienceId null when the text is about the whole career */
    record Edit(Long experienceId, Line line) {
    }

    private final FormService forms;
    private final CvService cvs;
    private final LibraryService library;
    private final ExperienceRepository experiences;

    LearnService(FormService forms, CvService cvs, LibraryService library, ExperienceRepository experiences) {
        this.forms = forms;
        this.cvs = cvs;
        this.library = library;
        this.experiences = experiences;
    }

    LearnView view(long applicationId) {
        List<Edit> texts = texts(applicationId);
        Set<Long> cited = new HashSet<>();
        texts.forEach(edit -> cited.addAll(edit.line().factIds()));
        List<Suggestion> suggestions = new ArrayList<>();
        for (ExperienceDetails details : library()) {
            details.facts().stream().filter(f -> f.status() == Fact.Status.PROPOSED && cited.contains(f.id()))
                    .forEach(f -> suggestions.add(new Suggestion(f, details.experience().title())));
        }
        return new LearnView((int) texts.stream().filter(edit -> edit.line().isEdited()).count(), suggestions);
    }

    List<Edit> edits(long applicationId) {
        return texts(applicationId).stream().filter(edit -> edit.line().isEdited()).toList();
    }

    List<ExperienceDetails> library() {
        return experiences.all().stream().map(e -> library.details(e.id())).toList();
    }

    /** @param found the ids of the facts found in each edit, in the order given by {@link #edits} */
    void markSearched(long applicationId, List<List<Long>> found) {
        Iterator<List<Long>> next = found.iterator();
        forms.mapAnswers(applicationId, (id, line) -> line.isEdited() ? line.searched(next.next()) : line);
        CvView cv = cvs.get(applicationId);
        if (cv.content() != null) {
            cvs.save(applicationId,
                    cv.content().mapLines((id, line) -> line.isEdited() ? line.searched(next.next()) : line));
        }
    }

    /** The form first, then the CV: the same order as markSearched. */
    private List<Edit> texts(long applicationId) {
        List<Edit> texts = new ArrayList<>();
        forms.get(applicationId).fields().forEach(f -> texts.add(new Edit(f.experienceId(), f.answer())));
        CvView cv = cvs.get(applicationId);
        if (cv.content() != null) {
            cv.content().mapLines((id, line) -> {
                texts.add(new Edit(id, line));
                return line;
            });
        }
        return texts;
    }
}
