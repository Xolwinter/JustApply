package io.github.xolwinter.justapply.cv;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum Style {
    @JsonProperty("modern") MODERN,
    @JsonProperty("classic") CLASSIC,
    @JsonProperty("compact") COMPACT
}
