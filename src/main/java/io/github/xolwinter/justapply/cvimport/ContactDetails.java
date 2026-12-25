package io.github.xolwinter.justapply.cvimport;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Takes the obvious contact details out of a CV. An address cannot be recognised, so the person reads the text too. */
final class ContactDetails {

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern PHONE = Pattern.compile("(?<![\\d/])(?:"
            + "0\\d(?:[ .-]?\\d{2}){4}" // 06 12 34 56 78
            + "|\\+\\d{1,3}(?:[ .()-]{0,2}\\d){8,12}" // +33 6 12 34 56 78
            + "|\\(?\\d{3}\\)?[ .-]\\d{3}[ .-]\\d{4}" // 514 555 0123
            + ")(?![\\d/])");

    private ContactDetails() {
    }

    static String remove(String text, String name) {
        text = PHONE.matcher(EMAIL.matcher(text).replaceAll("[email]")).replaceAll("[phone]");
        return name.isBlank() ? text : Pattern.compile(Pattern.quote(name.strip()),
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(text).replaceAll(Matcher.quoteReplacement("[name]"));
    }
}
