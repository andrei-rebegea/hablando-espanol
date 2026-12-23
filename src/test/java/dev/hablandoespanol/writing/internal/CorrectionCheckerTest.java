package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.writing.FormCheck;
import dev.hablandoespanol.writing.MistakeCategory;
import dev.hablandoespanol.writing.WritingMistake;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Scenarios of "Verbs checked by the conjugation engine", "Invented verb forms" and the categories. */
class CorrectionCheckerTest {

    private final CorrectionChecker checker = new CorrectionChecker(new ConjugationEngine());

    private static ModelAnswer.Change change(String from, String to, String verb, String tense, String person,
                                             String category) {
        return new ModelAnswer.Change(from, to, verb, tense, person, category);
    }

    private List<WritingMistake> check(String original, String corrected, ModelAnswer.Change... changes) {
        return checker.mistakes(original, new ModelAnswer(corrected, List.of(changes), "", "", 1, 1));
    }

    @Test
    void formConfirmedWithTheNamesOfTheEngine() {
        // The model gives a wrong tense and person; the engine's are used.
        assertThat(check("Anoche los niños dicieron la verdad.", "Anoche los niños dijeron la verdad.",
                change("dicieron", "dijeron", "decir", "PRESENT_PERFECT", "TU", "TENSE"))).containsExactly(
                new WritingMistake("dicieron", "dijeron", MistakeCategory.VERB_FORM, "decir", Tense.PRETERITE,
                        Person.ELLOS, FormCheck.CONFIRMED, null));
    }

    @Test
    void theModelProposesAFormThatDoesNotExist() {
        assertThat(check("Anoche dormí mal y ellos dormían bien.", "Anoche dormí mal y ellos dormieron bien.",
                change("dormían", "dormieron", "dormir", "PRETERITE", "ELLOS", "TENSE"))).singleElement()
                .satisfies(m -> {
                    assertThat(m.formCheck()).isEqualTo(FormCheck.UNCERTAIN);
                    assertThat(m.suggestion()).isEqualTo("durmieron");
                });
    }

    @Test
    void aPrepositionIsNeverVerified() {
        // "para" is also a form of parar, and the model names verbs that govern a preposition.
        for (var c : List.of(change("por", "para", "parar", "NONE", "NONE", "PREPOSITION"),
                change("por", "para", "ser", "PRESENT_INDICATIVE", "EL", "PREPOSITION"))) {
            assertThat(check("Esta carta es por ti.", "Esta carta es para ti.", c)).containsExactly(new WritingMistake(
                    "por", "para", MistakeCategory.PREPOSITION, null, null, null, FormCheck.NOT_CHECKED, null));
        }
        assertThat(check("Ayer vi tu hermana.", "Ayer vi a tu hermana.",
                change("vi tu", "vi a tu", "ver", "PRETERITE", "YO", "PERSONAL_A"))).containsExactly(new WritingMistake(
                "", "a", MistakeCategory.PERSONAL_A, null, null, null, FormCheck.NOT_CHECKED, null));
    }

    @Test
    void ambiguousFormsKeepWhatTheirReadingsShare() {
        assertThat(check("No creo que tiene razón.", "No creo que tenga razón.")).singleElement().satisfies(m -> {
            assertThat(m.infinitive()).isEqualTo("tener");
            assertThat(m.tense()).isEqualTo(Tense.PRESENT_SUBJUNCTIVE);
            assertThat(m.person()).as("yo or él").isNull();
        });
        assertThat(check("Mi casa es aquí.", "Mi casa está aquí.", change("es", "está", "estar", "", "", null)))
                .singleElement().satisfies(m -> assertThat(m.person()).as("not an order").isEqualTo(Person.EL));
    }

    /** Decided by code, whatever the model says. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Mi casa es aquí.            | Mi casa está aquí.          | estar    | SER_ESTAR
            Ayer he ido al cine.        | Ayer fui al cine.           | ir       | TENSE
            Quiero que vienes.          | Quiero que vengas.          | venir    | SUBJUNCTIVE
            Nosotros hablan mucho.      | Nosotros hablamos mucho.    | hablar   | VERB_FORM
            Mi hermano ha escribido.    | Mi hermano ha escrito.      | escribir | VERB_FORM
            Mis padres levantan pronto. | Mis padres se levantan pronto. | ''    | PRONOUN
            Yo gusto la música.         | Me gusta la música.         | gustar   | PRONOUN
            Bebo un cafe.               | Bebo un café.               | ''       | SPELLING
            """)
    void categoriesSetByCode(String original, String corrected, String verb, MistakeCategory expected) {
        assertThat(check(original, corrected, change(original, corrected, verb, "NONE", "NONE", "OTHER")))
                .extracting(WritingMistake::category).containsExactly(expected);
    }

    @Test
    void twoMistakesInOneSentence() {
        assertThat(check("Ayer veo tu hermana.", "Ayer vi a tu hermana.",
                change("veo", "vi", "ver", "PRETERITE", "YO", "TENSE"),
                change("", "a", "", "NONE", "NONE", "PERSONAL_A"))).as("next to each other")
                .extracting(WritingMistake::category)
                .containsExactly(MistakeCategory.TENSE, MistakeCategory.PERSONAL_A);
        assertThat(check("Ayer visito en Madrid a mi tía y vi tu hermana.",
                "Ayer visité en Madrid a mi tía y vi a tu hermana.",
                change("visito", "visité", "visitar", "PRETERITE", "YO", "TENSE"),
                change("", "a", "", "NONE", "NONE", "PERSONAL_A"))).extracting(WritingMistake::category)
                .containsExactly(MistakeCategory.TENSE, MistakeCategory.PERSONAL_A);
    }

    @Test
    void hintForInventedForms() {
        assertThat(checker.hint("Los niños dormieron toda la noche.")).contains("dormieron → durmieron");
        assertThat(checker.hint("Los niños durmieron toda la noche.")).isEmpty();
        assertThat(checker.hint("Bebo un jugo con el señor Cerra.")).as("a noun and a name").isEmpty();
    }

    @Test
    void changedPartsAreMarked() {
        TextDiff d = new TextDiff("Señor García es alto.", "El señor García es alto.");
        assertThat(d.correctedSegments()).containsExactly(new TextDiff.Segment("El", true),
                new TextDiff.Segment(" señor García es alto.", false));
        assertThat(d.originalSegments()).extracting(TextDiff.Segment::changed).containsOnly(false);
    }
}
