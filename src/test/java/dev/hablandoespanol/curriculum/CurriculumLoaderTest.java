package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.internal.CurriculumLoader;
import dev.hablandoespanol.dele.DeleStructure;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Startup validation of the curriculum, on small inline fixtures. */
class CurriculumLoaderTest {

    private static final CurriculumLoader LOADER =
            new CurriculumLoader(new ConjugationEngine(), DeleStructure.loadDefault());

    private static final String CUES = """
            present_indicative: ["Hoy"]
            preterite: ["Ayer"]
            imperative_affirmative: ["Por favor,"]
            """;

    private static InputStream in(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }

    private static Curriculum load(String lessons) {
        return LOADER.load(in(lessons), in(CUES));
    }

    private static String lesson(String id, String verbs, String extra) {
        return """
                    - id: %s
                      title: "Lecția %s"
                      grammar: [{tense: present_indicative, persons: all}]
                      verbs: [%s]
                %s""".formatted(id, id, verbs, extra);
    }

    private static String file(String a2Lessons) {
        return """
                defaults: {minutes: 30, skill: reading}
                levels:
                  A2:
                """ + a2Lessons;
    }

    @Test
    void loadsAValidFixture() {
        Curriculum c = load(file(lesson("a2-01", "hablar, levantarse", "")
                + lesson("a2-02", "ser", "      dele: [B2.P1.T4]\n")));
        assertThat(c.lessons()).extracting(Lesson::id).containsExactly("a2-01", "a2-02");
        assertThat(c.lesson("a2-02").orElseThrow().deleTasks()).containsExactly("B2.P1.T4");
        assertThat(c.lesson("a2-01").orElseThrow().grammar().getFirst().persons()).hasSize(6);
    }

    @Test
    void unknownVerb() {
        assertThatThrownBy(() -> load(file(lesson("a2-01", "hablar, flurbar", ""))))
                .hasMessageContaining("a2-01").hasMessageContaining("flurbar");
    }

    @Test
    void unknownDeleTask() {
        assertThatThrownBy(() -> load(file(lesson("a2-01", "hablar", "      dele: [B2.P9.T1]\n"))))
                .hasMessageContaining("a2-01").hasMessageContaining("B2.P9.T1");
    }

    @Test
    void duplicateLessonId() {
        assertThatThrownBy(() -> load(file(lesson("a2-01", "hablar", "") + lesson("a2-01", "comer", ""))))
                .hasMessageContaining("a2-01").hasMessageContaining("duplicate");
    }

    @Test
    void unknownTenseAndPerson() {
        assertThatThrownBy(() -> load(file(lesson("a2-01", "hablar", "").replace("present_indicative", "presente"))))
                .hasMessageContaining("unknown tense presente");
        assertThatThrownBy(() -> load(file(lesson("a2-01", "hablar", "").replace("persons: all", "persons: [yo, vos]"))))
                .hasMessageContaining("unknown person vos");
    }

    @Test
    void pluralPersonsWithoutVosotrosAreRejected() {
        String yaml = file(lesson("a2-01", "hablar", "").replace("persons: all", "persons: [yo, nosotros, ellos]"));
        assertThatThrownBy(() -> load(yaml)).hasMessageContaining("a2-01").hasMessageContaining("vosotros");
    }

    @Test
    void imperativeForYoIsRejected() {
        String yaml = file(lesson("a2-01", "hablar", "")
                .replace("present_indicative, persons: all", "imperative_affirmative, persons: [yo]"));
        assertThatThrownBy(() -> load(yaml)).hasMessageContaining("no imperative_affirmative form for yo");
    }

    @Test
    void tenseWithoutCuesIsRejected() {
        String yaml = file(lesson("a2-01", "hablar", "").replace("present_indicative", "future"));
        assertThatThrownBy(() -> load(yaml)).hasMessageContaining("no cues for tense future");
    }

    @Test
    void levelsMustBeInOrder() {
        String yaml = """
                defaults: {minutes: 30, skill: reading}
                levels:
                  B1:
                """ + lesson("b1-01", "hablar", "") + "  A2:\n" + lesson("a2-01", "hablar", "");
        assertThatThrownBy(() -> load(yaml)).hasMessageContaining("level A2 must come after B1");
    }
}
