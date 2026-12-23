package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.internal.ExplanationLoader;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The explanation scenarios against the real file, and startup validation on fixtures. */
class LessonExplanationsTest {

    private static final Curriculum CURRICULUM = CurriculumFileTest.CURRICULUM;
    private static final ExplanationLoader LOADER = new ExplanationLoader(new ConjugationEngine());
    private static final LessonExplanations REAL = LOADER.loadDefault(CURRICULUM);

    private static final String VALID = """
            a2-01:
              rules: ["O *regulă*."]
              vosotros: "La vosotros: habláis."
              table: [hablar]
              examples:
                - {es: "*Hablo* mucho.", ro: "Vorbesc mult."}
                - {es: "*Como* pan.", ro: "Mănânc pâine."}
                - {es: "¿*Vivís* aquí?", ro: "Locuiți aici?"}
            """;

    private static LessonExplanations load(String yaml) {
        Curriculum one = new Curriculum(List.of(CURRICULUM.lesson("a2-01").orElseThrow()), Map.of());
        return LOADER.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)), one);
    }

    private static String text(LessonExplanation e) {
        StringBuilder sb = new StringBuilder();
        e.rules().forEach(r -> sb.append(r.plain()).append('\n'));
        e.tables().forEach(t -> t.rows().forEach(r -> {
            sb.append(r.person());
            r.forms().forEach(f -> sb.append(' ').append(f.plain()));
            sb.append('\n');
        }));
        e.examples().forEach(x -> sb.append(x.spanish().plain()).append('\n'));
        return sb.toString();
    }

    @Test
    void regularPresentTense() {
        LessonExplanation e = REAL.of("a2-01", true);
        assertThat(text(e)).contains("-ar", "-er", "-ir", "vosotros habláis coméis vivís");
        assertThat(e.tables()).singleElement().satisfies(t -> {
            assertThat(t.rows()).hasSize(6);
            assertThat(t.rows().getFirst().forms().getFirst().highlights()).containsExactly("o");
        });
    }

    @Test
    void everyLessonHasATablePerTense() {
        for (Lesson lesson : CURRICULUM.lessons()) {
            assertThat(REAL.of(lesson.id(), true).tables()).as(lesson.id()).hasSameSizeAs(lesson.grammar());
        }
    }

    @Test
    void castilianOptionOffLeavesOutVosotros() {
        for (Lesson lesson : CURRICULUM.lessons()) {
            assertThat(text(REAL.of(lesson.id(), false))).as(lesson.id()).doesNotContainIgnoringCase("vosotros")
                    .doesNotContainPattern("(?i)[áé]is\\b|steis\\b");
        }
        assertThat(text(load(VALID).of("a2-01", false))).contains("Hablo").doesNotContain("Vivís");
    }

    @Test
    void highlightsIrregularFormsWholeAndHaberInCompoundTenses() {
        assertThat(REAL.of("a2-03", true).tables().getFirst().rows().getFirst().forms().getFirst().highlights())
                .containsExactly("pienso");
        assertThat(REAL.of("a2-12", true).tables().getFirst().rows().getFirst().forms().getFirst().highlights())
                .containsExactly("he");
    }

    @Test
    void misspelledFormInAnExample() {
        assertThatThrownBy(() -> load(VALID.replace("*Hablo*", "*Havlo*")))
                .hasMessageContaining("a2-01").hasMessageContaining("Havlo");
    }

    @Test
    void invalidFilesAreRejected() {
        assertThatThrownBy(() -> load(VALID.replace("a2-01", "zz-01"))).hasMessageContaining("unknown lesson");
        assertThatThrownBy(() -> load("{}")).hasMessageContaining("a2-01").hasMessageContaining("no explanation");
        assertThatThrownBy(() -> load(VALID.replace("[hablar]", "[flurbar]"))).hasMessageContaining("flurbar");
        assertThatThrownBy(() -> load(VALID.replace("*regulă*", "*regulă"))).hasMessageContaining("unpaired");
        assertThatThrownBy(() -> load(VALID.replace("O *regulă*", "Vosotros"))).hasMessageContaining("vosotros key");
    }
}
