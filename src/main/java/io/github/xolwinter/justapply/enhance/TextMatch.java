package io.github.xolwinter.justapply.enhance;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Compares texts while ignoring case, spacing and typographic quotes. */
public final class TextMatch {

    private TextMatch() {
    }

    public static String normalise(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replace('’', '\'').replace('“', '"').replace('”', '"')
                .replaceAll("\\s+", " ").strip();
    }

    /** True when the quote really appears in one of the sources. */
    public static boolean isQuoted(String quote, List<String> sources) {
        String wanted = normalise(quote);
        return wanted.length() >= 3 && sources.stream().anyMatch(source -> normalise(source).contains(wanted));
    }
}
