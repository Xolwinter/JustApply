package io.github.xolwinter.justapply.library;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum Kind {
    @JsonProperty("job") JOB,
    @JsonProperty("project") PROJECT,
    @JsonProperty("education") EDUCATION,
    @JsonProperty("certification") CERTIFICATION,
    @JsonProperty("volunteering") VOLUNTEERING
}
