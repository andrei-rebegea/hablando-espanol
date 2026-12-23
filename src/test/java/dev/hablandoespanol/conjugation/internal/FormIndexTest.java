package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.RecognisedForm;
import dev.hablandoespanol.conjugation.RegularisedForm;
import dev.hablandoespanol.conjugation.Tense;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Scenarios of "Recognising a written form" and "Recognising regularised forms". */
class FormIndexTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();

    @Test
    void oneFormTwoTenses() {
        assertThat(ENGINE.recognise("Hablamos")).containsExactlyInAnyOrder(
                new RecognisedForm("hablar", Tense.PRESENT_INDICATIVE, Person.NOSOTROS),
                new RecognisedForm("hablar", Tense.PRETERITE, Person.NOSOTROS));
    }

    @Test
    void twoVerbs() {
        assertThat(ENGINE.recognise("fui")).extracting(RecognisedForm::infinitive)
                .containsExactlyInAnyOrder("ser", "ir");
    }

    @Test
    void compoundForm() {
        assertThat(ENGINE.recognise("he  escrito"))
                .containsExactly(new RecognisedForm("escribir", Tense.PRESENT_PERFECT, Person.YO));
    }

    @Test
    void unknownForm() {
        assertThat(ENGINE.recognise("dormieron")).isEmpty();
        assertThat(ENGINE.recognise("mesa")).isEmpty();
    }

    @Test
    void everyFormFindsItsVerb() {
        for (String verb : VerbCatalog.loadDefault().infinitives()) {
            var paradigm = ENGINE.paradigm(verb);
            for (Tense tense : Tense.values()) {
                for (Person person : Person.values()) {
                    for (String text : paradigm.form(tense, person).texts()) {
                        assertThat(ENGINE.recognise(text)).contains(new RecognisedForm(verb, tense, person));
                        assertThat(ENGINE.regularised(text)).isEmpty();
                    }
                }
            }
        }
    }

    @Test
    void irregularPreteriteMadeRegular() {
        assertThat(ENGINE.regularised("dormieron")).containsExactly(
                new RegularisedForm("dormir", Tense.PRETERITE, Person.ELLOS, "durmieron"));
    }

    @ParameterizedTest
    @CsvSource({"hazo, hago", "conozo, conozco", "podí, pude", "salo, salgo", "pedieron, pidieron", "hacido, hecho",
            "escribido, escrito", "tení, tuve", "andé, anduve", "poneré, pondré", "conducí, conduje"})
    void typicalMistakes(String wrong, String right) {
        assertThat(ENGINE.regularised(wrong)).extracting(RegularisedForm::right).contains(right);
    }

    @ParameterizedTest
    @ValueSource(strings = {"jugo", "solo", "varias", "esta", "costa", "cerro", "podemos", "hablo", "predecirá", "mente"})
    void realWords(String word) {
        assertThat(ENGINE.regularised(word)).isEmpty();
    }
}
