package io.github.xolwinter.justapply.profile;

import static java.util.Objects.requireNonNullElse;

/** Contact details printed on the CV. "hide" lists the names to replace before anything is sent to an AI. */
public record Profile(String name, String email, String phone, String city, String links,
                      String languagesFr, String languagesEn, String hide) {

    public static final Profile EMPTY = new Profile("", "", "", "", "", "", "", "");

    public Profile {
        name = requireNonNullElse(name, "");
        email = requireNonNullElse(email, "");
        phone = requireNonNullElse(phone, "");
        city = requireNonNullElse(city, "");
        links = requireNonNullElse(links, "");
        languagesFr = requireNonNullElse(languagesFr, "");
        languagesEn = requireNonNullElse(languagesEn, "");
        hide = requireNonNullElse(hide, "");
    }
}
