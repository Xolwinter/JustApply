package io.github.xolwinter.justapply.ai;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Replaces confidential names. Rules are written one per line: real name => public wording. */
public final class Redactor {

    private Redactor() {
    }

    public static String redact(String text, String rules) {
        for (String rule : rules.lines().toList()) {
            String[] parts = rule.split("=>", 2);
            String secret = parts[0].strip();
            String wording = parts.length > 1 && !parts[1].isBlank() ? parts[1].strip() : "[confidential]";
            if (!secret.isEmpty()) {
                text = Pattern.compile(Pattern.quote(secret), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                        .matcher(text).replaceAll(Matcher.quoteReplacement(wording));
            }
        }
        return text;
    }
}
