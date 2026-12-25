package io.github.xolwinter.justapply.cv;

import static io.github.xolwinter.justapply.enhance.TextMatch.normalise;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Looks for numbers, names and tools that the facts behind a line do not mention. Plain rules, no AI. It cannot see
 * every exaggeration, so it asks for a second look rather than giving a verdict.
 */
final class LineCheck {

    private static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,]\\d+)?");
    private static final Pattern WORD =
            Pattern.compile("[\\w+#]+(?:[.\\-][\\w+#]+)*", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern NAME = Pattern.compile("\\p{L}[\\w+#]*", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern MIXED_CASE = Pattern.compile("\\p{Ll}\\p{Lu}");

    /** Acronyms that change between French and English. */
    private static final List<Set<String>> SAME = List.of(Set.of("ai", "ia"), Set.of("it", "ti"), Set.of("hr", "rh"),
            Set.of("kpi", "kpis"), Set.of("sla", "slas"), Set.of("vat", "tva"));

    private LineCheck() {
    }

    /**
     * @param facts   the confirmed facts this line relies on
     * @param context other text the line may use, such as the job title
     */
    static List<String> sentence(String text, List<String> facts, String context) {
        if (facts.isEmpty()) {
            return List.of("No confirmed fact behind this line");
        }
        String source = String.join(" ", facts) + " " + context;
        List<String> flags = unknownNumbers(text, source);
        Set<String> known = words(source);
        NAME.matcher(text).results().forEach(match -> {
            String word = match.group();
            boolean acronym = word.length() > 1
                    && (word.equals(word.toUpperCase()) || MIXED_CASE.matcher(word).find());
            boolean name = Character.isUpperCase(word.charAt(0)) && !startsSentence(text, match);
            if ((acronym || name) && !isKnown(word, known)) {
                flags.add(missing(word));
            }
        });
        return flags.stream().distinct().toList();
    }

    static List<String> skill(String text, List<String> facts) {
        if (facts.isEmpty()) {
            return List.of("No confirmed fact behind this skill");
        }
        String source = String.join(" ", facts);
        List<String> flags = unknownNumbers(text, source);
        Set<String> known = words(source);
        if (!normalise(source).contains(normalise(text)) && !words(text).stream().allMatch(w -> isKnown(w, known))) {
            flags.add("Not worded this way in your facts: is it a real skill or just a translation?");
        }
        return flags;
    }

    private static List<String> unknownNumbers(String text, String source) {
        Set<String> known = NUMBER.matcher(source).results().map(MatchResult::group).collect(Collectors.toSet());
        return NUMBER.matcher(text).results().map(MatchResult::group).distinct().filter(n -> !known.contains(n))
                .map(LineCheck::missing).collect(Collectors.toCollection(ArrayList::new));
    }

    private static String missing(String word) {
        return "“" + word + "” is not in the facts used";
    }

    private static boolean startsSentence(String text, MatchResult match) {
        String all = text.substring(0, match.start());
        String before = all.stripTrailing();
        return before.isEmpty() || all.indexOf('\n', before.length()) >= 0 || ".:!?;•–—-*".indexOf(before.charAt(before.length() - 1)) >= 0;
    }

    private static Set<String> words(String text) {
        Set<String> words = new HashSet<>();
        WORD.matcher(normalise(text)).results().map(MatchResult::group).forEach(word -> {
            words.add(word);
            words.addAll(List.of(word.split("[.\\-]")));
        });
        return words;
    }

    private static boolean isKnown(String word, Set<String> known) {
        String w = normalise(word);
        return known.contains(w) || SAME.stream().anyMatch(s -> s.contains(w) && s.stream().anyMatch(known::contains));
    }
}
