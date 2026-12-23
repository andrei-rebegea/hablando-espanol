package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.curriculum.internal.SentenceLoader;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The real sentence files, and startup validation on small changes to one lesson. */
class LessonSentencesTest {

    private static final Curriculum CURRICULUM = CurriculumFileTest.CURRICULUM;
    private static final SentenceLoader LOADER = new SentenceLoader(new ConjugationEngine());
    private static final LessonSentences REAL = LOADER.loadDefault(CURRICULUM);

    private static String a201() {
        try (InputStream in = LessonSentencesTest.class.getResourceAsStream("/curriculum/sentences-a2.yaml")) {
            String all = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return all.substring(all.indexOf("a2-01:"), all.indexOf("a2-02:"));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static LessonSentences load(String yaml) {
        Curriculum one = new Curriculum(List.of(CURRICULUM.lesson("a2-01").orElseThrow()));
        return LOADER.load(List.of(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))), one);
    }

    @Test
    void everyLessonHasAThemeAndTwentyFourSentences() {
        for (Lesson lesson : CURRICULUM.lessons()) {
            assertThat(REAL.theme(lesson.id())).as(lesson.id()).isNotBlank();
            assertThat(REAL.of(lesson.id())).as(lesson.id()).hasSize(24)
                    .extracting(Sentence::person).contains(Person.VOSOTROS);
        }
        assertThat(REAL.theme("a2-01")).isEqualTo("La bucătărie");
    }

    @Test
    void theSentenceDoesNotGiveAwayTheAnswer() {
        var engine = new ConjugationEngine();
        for (Lesson lesson : CURRICULUM.lessons()) {
            for (Sentence s : REAL.of(lesson.id())) {
                String form = engine.form(s.verb(), s.tense(), s.person()).text();
                assertThat(" " + (s.before() + " _ " + s.after()).toLowerCase().replaceAll("[^\\p{L}_]+", " ") + " ")
                        .as(lesson.id()).doesNotContain(" " + form + " ");
            }
        }
    }

    @Test
    void thePronounIsNotNeededWhenTheSentenceNamesItsSubject() {
        assertThat(REAL.of("a2-01")).filteredOn(s -> s.before().startsWith("Mi padre"))
                .singleElement().satisfies(s -> assertThat(s.namesSubject()).isTrue());
        assertThat(REAL.of("a2-05")).filteredOn(s -> s.before().startsWith("Yo "))
                .singleElement().satisfies(s -> assertThat(s.namesSubject()).isTrue());
        assertThat(REAL.of("a2-01")).filteredOn(s -> s.before().startsWith("Los domingos"))
                .singleElement().satisfies(s -> assertThat(s.namesSubject()).isFalse());
    }

    @Test
    void brokenFilesAreRejected() {
        String valid = a201();
        assertThat(load(valid).of("a2-01")).hasSize(24);
        String first = "yo cocinar | Los domingos _ para";
        assertThat(valid).contains(first);
        assertThatThrownBy(() -> load("{}")).hasMessageContaining("a2-01").hasMessageContaining("no sentences");
        assertThatThrownBy(() -> load(valid.replace(first, "yo bailar | Los domingos _ para")))
                .hasMessageContaining("a2-01").hasMessageContaining("bailar");
        assertThatThrownBy(() -> load(valid.replace(first, "yo cocinar | Los domingos para")))
                .hasMessageContaining("exactly one blank");
        assertThatThrownBy(() -> load(valid.replace(first, "yo cocinar | Los domingos no _ para")))
                .hasMessageContaining("right before the blank");
        assertThatThrownBy(() -> load(valid.replace(first, "yo cocinar subjuntivo | Los domingos _ para")))
                .hasMessageContaining("not in the lesson");
        assertThatThrownBy(() -> load(valid.lines().filter(l -> !l.contains("yo ")).reduce("", (a, b) -> a + b + "\n")))
                .hasMessageContaining("a2-01");
    }
}
