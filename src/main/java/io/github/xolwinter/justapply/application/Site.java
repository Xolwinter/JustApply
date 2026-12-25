package io.github.xolwinter.justapply.application;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

final class Site {

    private Site() {
    }

    /** The website of a job link, such as "businessfrance.fr". Empty when the link cannot be read. */
    static String of(String url) {
        String link = url.strip();
        if (link.isEmpty()) {
            return "";
        }
        try {
            String host = new URI(link.contains("://") ? link : "https://" + link).getHost();
            return host == null || !host.contains(".") ? "" : host.toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        } catch (URISyntaxException e) {
            return "";
        }
    }
}
