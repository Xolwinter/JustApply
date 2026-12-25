package io.github.xolwinter.justapply.cv;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class LineCheckTest {

    private static final List<String> FACTS = List.of("Processus alimentant des modèles d'IA", "Migration de 12 processus en C#");

    @Test
    void acceptsRewordingAndTranslatedAcronyms() {
        assertThat(LineCheck.sentence("Migrated 12 processes feeding AI models. Wrote C# code", FACTS, "")).isEmpty();
    }

    @Test
    void flagsUnknownNumbersToolsAndNames() {
        assertThat(LineCheck.sentence("Migrated 40 processes with SAP and Kubernetes", FACTS, "")).hasSize(3);
    }

    @Test
    void flagsLinesWithoutAFact() {
        assertThat(LineCheck.sentence("Led a team", List.of(), "")).containsExactly("No confirmed fact behind this line");
    }

    @Test
    void checksSkills() {
        assertThat(LineCheck.skill("C#", FACTS)).isEmpty();
        assertThat(LineCheck.skill("Java", FACTS)).hasSize(1);
    }
}
