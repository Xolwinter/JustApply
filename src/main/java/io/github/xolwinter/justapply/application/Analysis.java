package io.github.xolwinter.justapply.application;

import static java.util.Objects.requireNonNullElse;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Set;

/** What the job asks for, and which confirmed facts answer it. */
public record Analysis(String company, String role, List<Requirement> requirements) {

    public enum Coverage {
        @JsonProperty("covered") COVERED,
        @JsonProperty("partial") PARTIAL,
        @JsonProperty("gap") GAP
    }

    public enum Importance {
        @JsonProperty("must") MUST,
        @JsonProperty("nice") NICE
    }

    public record Requirement(String text, Importance importance, Coverage status, List<Long> factIds, String note) {

        public Requirement {
            text = requireNonNullElse(text, "");
            importance = requireNonNullElse(importance, Importance.MUST);
            status = requireNonNullElse(status, Coverage.GAP);
            factIds = requireNonNullElse(factIds, List.of());
            note = requireNonNullElse(note, "");
        }

        /** Without a confirmed fact behind it, a requirement is a gap, whatever the AI said. */
        Requirement provenBy(Set<Long> confirmed) {
            List<Long> proof = factIds.stream().filter(confirmed::contains).toList();
            return new Requirement(text, importance, proof.isEmpty() ? Coverage.GAP : status, proof, note);
        }
    }

    public Analysis {
        company = requireNonNullElse(company, "");
        role = requireNonNullElse(role, "");
        requirements = requireNonNullElse(requirements, List.of());
    }

    Analysis provenBy(Set<Long> confirmed) {
        return new Analysis(company, role, requirements.stream().map(r -> r.provenBy(confirmed)).toList());
    }
}
