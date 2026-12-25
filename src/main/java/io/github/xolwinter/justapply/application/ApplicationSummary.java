package io.github.xolwinter.justapply.application;

public record ApplicationSummary(long id, String company, String role, Country country, String created,
                                 boolean analysed) {
}
