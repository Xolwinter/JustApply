package io.github.xolwinter.justapply.application;

import com.fasterxml.jackson.annotation.JsonProperty;

/** What an application asks for: a CV file, text boxes to fill in, or both. */
public enum Needs {
    @JsonProperty("cv") CV,
    @JsonProperty("form") FORM,
    @JsonProperty("both") BOTH
}
