package io.github.xolwinter.justapply.cv;

import io.github.xolwinter.justapply.application.Country;
import io.github.xolwinter.justapply.application.JobApplication;
import io.github.xolwinter.justapply.application.Language;
import io.github.xolwinter.justapply.library.Experience;
import io.github.xolwinter.justapply.library.Kind;
import io.github.xolwinter.justapply.profile.Profile;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Everything printed on the page, ready to display in the right language and order. */
record CvPage(String lang, String documentTitle, String name, String headline, List<String> contact, String summary,
              List<Section> work, String skillsTitle, List<Skills> skills, List<Section> background,
              String languagesTitle, String languages, String styleClass, String pageCss) {

    record Section(String title, List<Entry> entries) {
    }

    record Entry(String title, String period, String employer, List<String> bullets) {
    }

    record Skills(String group, String items) {
    }

    private static final Map<Kind, String> TITLES_FR = Map.of(Kind.JOB, "Expérience professionnelle",
            Kind.PROJECT, "Projets", Kind.EDUCATION, "Formation", Kind.CERTIFICATION, "Certifications",
            Kind.VOLUNTEERING, "Engagements");
    private static final Map<Kind, String> TITLES_EN = Map.of(Kind.JOB, "Professional experience",
            Kind.PROJECT, "Projects", Kind.EDUCATION, "Education", Kind.CERTIFICATION, "Certifications",
            Kind.VOLUNTEERING, "Volunteering");
    private static final List<String> MONTHS_FR = List.of("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.",
            "août", "sept.", "oct.", "nov.", "déc.");
    private static final List<String> MONTHS_EN = List.of("Jan.", "Feb.", "Mar.", "Apr.", "May", "June", "July",
            "Aug.", "Sept.", "Oct.", "Nov.", "Dec.");

    static CvPage of(JobApplication job, CvView cv, Profile profile, List<Experience> library) {
        boolean french = job.language() == Language.FR;
        Cv content = cv.content();
        return new CvPage(french ? "fr" : "en",
                joined(" - ", "CV", profile.name(), job.company()),
                profile.name().isBlank() ? "Your name" : profile.name(),
                content.headline().text(),
                Stream.concat(Stream.of(profile.city(), profile.phone(), profile.email()),
                        Stream.of(profile.links().split("\\s+"))).filter(s -> !s.isBlank()).toList(),
                content.summary().text(),
                sections(content, library, french, Kind.JOB, Kind.PROJECT),
                french ? "Compétences" : "Skills",
                content.skills().stream().map(g -> new Skills(g.group() + (french ? "\u00a0: " : ": "),
                                joined(", ", g.items().stream().map(Cv.Line::text).toArray(String[]::new))))
                        .filter(g -> !g.items().isEmpty()).toList(),
                sections(content, library, french, Kind.EDUCATION, Kind.CERTIFICATION, Kind.VOLUNTEERING),
                french ? "Langues" : "Languages",
                french ? profile.languagesFr() : profile.languagesEn(),
                cv.style().name().toLowerCase(),
                pageCss(job.country(), cv.accent()));
    }

    /** The accent is checked when it is saved, so it can be written into the page. */
    private static String pageCss(Country country, String accent) {
        return country == Country.CA
                ? "@page{size:Letter}:root{--accent:%s;--w:215.9mm;--h:279.4mm}".formatted(accent)
                : "@page{size:A4}:root{--accent:%s;--w:210mm;--h:297mm}".formatted(accent);
    }

    private static List<Section> sections(Cv cv, List<Experience> library, boolean french, Kind... kinds) {
        Map<Long, Experience> byId = library.stream().collect(Collectors.toMap(Experience::id, Function.identity()));
        List<Section> sections = new ArrayList<>();
        for (Kind kind : kinds) {
            List<Entry> entries = new ArrayList<>(cv.experiences().stream()
                    .filter(e -> byId.get(e.experienceId()).kind() == kind)
                    .map(e -> entry(byId.get(e.experienceId()), e.title(), e.bullets(), french)).toList());
            if (kind == Kind.EDUCATION || kind == Kind.CERTIFICATION) { // listed even when the draft left them out
                var drafted = cv.experiences().stream().map(Cv.Job::experienceId).toList();
                library.stream().filter(e -> e.kind() == kind && !drafted.contains(e.id()))
                        .forEach(e -> entries.add(entry(e, e.title(), List.of(), french)));
            }
            if (!entries.isEmpty()) {
                sections.add(new Section((french ? TITLES_FR : TITLES_EN).get(kind), entries));
            }
        }
        return sections;
    }

    private static Entry entry(Experience e, String title, List<Cv.Line> bullets, boolean french) {
        return new Entry(title, period(e, french), joined(", ", e.organisation(), e.location()),
                bullets.stream().map(Cv.Line::text).filter(text -> !text.isEmpty()).toList());
    }

    private static String period(Experience e, boolean french) {
        String start = month(e.start(), french);
        String end = month(e.end(), french);
        boolean canBeOngoing = e.kind() != Kind.EDUCATION && e.kind() != Kind.CERTIFICATION;
        if (end.isEmpty() && !start.isEmpty() && canBeOngoing) {
            end = french ? "aujourd’hui" : "Present";
        }
        return start.equals(end) ? start : joined(" – ", start, end);
    }

    /** "2024-09" becomes "sept. 2024". Anything else is printed as typed. */
    private static String month(String date, boolean french) {
        if (!date.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            return date;
        }
        int month = Integer.parseInt(date.substring(5));
        return (french ? MONTHS_FR : MONTHS_EN).get(month - 1) + " " + date.substring(0, 4);
    }

    private static String joined(String separator, String... parts) {
        return Stream.of(parts).filter(part -> !part.isBlank()).collect(Collectors.joining(separator));
    }
}
