package dev.hablandoespanol.conjugation;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static dev.hablandoespanol.conjugation.Person.EL;
import static dev.hablandoespanol.conjugation.Person.ELLOS;
import static dev.hablandoespanol.conjugation.Person.NOSOTROS;
import static dev.hablandoespanol.conjugation.Person.TU;
import static dev.hablandoespanol.conjugation.Person.VOSOTROS;
import static dev.hablandoespanol.conjugation.Person.YO;
import static dev.hablandoespanol.conjugation.Tense.CONDITIONAL;
import static dev.hablandoespanol.conjugation.Tense.FUTURE;
import static dev.hablandoespanol.conjugation.Tense.IMPERATIVE_AFFIRMATIVE;
import static dev.hablandoespanol.conjugation.Tense.IMPERATIVE_NEGATIVE;
import static dev.hablandoespanol.conjugation.Tense.IMPERFECT;
import static dev.hablandoespanol.conjugation.Tense.IMPERFECT_SUBJUNCTIVE;
import static dev.hablandoespanol.conjugation.Tense.PLUPERFECT_SUBJUNCTIVE;
import static dev.hablandoespanol.conjugation.Tense.PRESENT_INDICATIVE;
import static dev.hablandoespanol.conjugation.Tense.PRESENT_PERFECT;
import static dev.hablandoespanol.conjugation.Tense.PRESENT_SUBJUNCTIVE;
import static dev.hablandoespanol.conjugation.Tense.PRETERITE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * One test per scenario of {@code openspec/changes/conjugation-engine/specs/verb-conjugation/spec.md}.
 * Independent of the reference database.
 */
class SpecScenariosTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();

    private static String form(String verb, Tense tense, Person person) {
        return ENGINE.form(verb, tense, person).text();
    }

    private static List<String> forms(String verb, Tense tense) {
        Paradigm p = ENGINE.paradigm(verb);
        return Arrays.stream(Person.values()).map(person -> p.form(tense, person).text()).toList();
    }

    @Nested
    class FullParadigm {

        @Test
        void paradigmOfARegularArVerb() {
            Paradigm hablar = ENGINE.paradigm("hablar");
            for (Tense tense : Tense.values()) {
                for (Person person : Person.values()) {
                    boolean imperativeYo = tense.mood() == Mood.IMPERATIVE && person == YO;
                    assertThat(hablar.form(tense, person).exists())
                            .as("%s %s", tense, person).isEqualTo(!imperativeYo);
                }
            }
            assertThat(forms("hablar", PRESENT_INDICATIVE))
                    .containsExactly("hablo", "hablas", "habla", "hablamos", "habláis", "hablan");
            assertThat(hablar.gerund()).isEqualTo("hablando");
            assertThat(hablar.participle()).isEqualTo("hablado");
        }

        @Test
        void singleFormLookup() {
            assertThat(form("comer", PRETERITE, VOSOTROS)).isEqualTo("comisteis");
        }
    }

    @Nested
    class VosotrosForms {

        @Test
        void vosotrosPresent() {
            assertThat(form("vivir", PRESENT_INDICATIVE, VOSOTROS)).isEqualTo("vivís");
        }

        @Test
        void vosotrosPresentSubjunctive() {
            assertThat(form("hablar", PRESENT_SUBJUNCTIVE, VOSOTROS)).isEqualTo("habléis");
        }
    }

    @Nested
    class RegularConjugation {

        @Test
        void regularErImperfect() {
            assertThat(forms("comer", IMPERFECT))
                    .containsExactly("comía", "comías", "comía", "comíamos", "comíais", "comían");
        }

        @Test
        void regularIrFuture() {
            assertThat(forms("vivir", FUTURE))
                    .containsExactly("viviré", "vivirás", "vivirá", "viviremos", "viviréis", "vivirán");
        }
    }

    @Nested
    class StemChangingVerbs {

        @Test
        void eToIeInThePresent() {
            assertThat(forms("pensar", PRESENT_INDICATIVE))
                    .containsExactly("pienso", "piensas", "piensa", "pensamos", "pensáis", "piensan");
        }

        @Test
        void oToUeAndOToUInDormir() {
            Paradigm dormir = ENGINE.paradigm("dormir");
            assertThat(dormir.form(PRESENT_INDICATIVE, YO).text()).isEqualTo("duermo");
            assertThat(dormir.form(PRESENT_INDICATIVE, NOSOTROS).text()).isEqualTo("dormimos");
            assertThat(dormir.form(PRETERITE, EL).text()).isEqualTo("durmió");
            assertThat(dormir.gerund()).isEqualTo("durmiendo");
        }

        @Test
        void uToUeInJugar() {
            assertThat(form("jugar", PRESENT_INDICATIVE, YO)).isEqualTo("juego");
        }
    }

    @Nested
    class SpellingChanges {

        @Test
        void preteriteSpellingChanges() {
            assertThat(form("buscar", PRETERITE, YO)).isEqualTo("busqué");
            assertThat(form("llegar", PRETERITE, YO)).isEqualTo("llegué");
            assertThat(form("empezar", PRETERITE, YO)).isEqualTo("empecé");
            assertThat(form("averiguar", PRETERITE, YO)).isEqualTo("averigüé");
        }

        @Test
        void presentSpellingChanges() {
            assertThat(form("coger", PRESENT_INDICATIVE, YO)).isEqualTo("cojo");
            assertThat(form("seguir", PRESENT_INDICATIVE, YO)).isEqualTo("sigo");
        }

        @Test
        void iToYBetweenVowels() {
            assertThat(form("leer", PRETERITE, EL)).isEqualTo("leyó");
            assertThat(form("leer", PRETERITE, ELLOS)).isEqualTo("leyeron");
        }
    }

    @Nested
    class AccentShiftingVerbs {

        @Test
        void accentedStemVowel() {
            assertThat(form("enviar", PRESENT_INDICATIVE, YO)).isEqualTo("envío");
            assertThat(form("actuar", PRESENT_INDICATIVE, YO)).isEqualTo("actúo");
            assertThat(form("reunir", PRESENT_INDICATIVE, YO)).isEqualTo("reúno");
            assertThat(form("enviar", PRESENT_INDICATIVE, NOSOTROS)).isEqualTo("enviamos");
        }
    }

    @Nested
    class IrregularFirstPersonPresent {

        @Test
        void goAndZcoVerbs() {
            assertThat(form("tener", PRESENT_INDICATIVE, YO)).isEqualTo("tengo");
            assertThat(form("salir", PRESENT_INDICATIVE, YO)).isEqualTo("salgo");
            assertThat(form("conocer", PRESENT_INDICATIVE, YO)).isEqualTo("conozco");
        }

        @Test
        void irregularStemInTheSubjunctive() {
            assertThat(form("conocer", PRESENT_SUBJUNCTIVE, VOSOTROS)).isEqualTo("conozcáis");
        }
    }

    @Nested
    class StrongPreterites {

        @Test
        void strongPreteriteWithVosotros() {
            assertThat(forms("tener", PRETERITE))
                    .containsExactly("tuve", "tuviste", "tuvo", "tuvimos", "tuvisteis", "tuvieron");
        }

        @Test
        void jStemPreterite() {
            assertThat(form("decir", PRETERITE, ELLOS)).isEqualTo("dijeron");
        }
    }

    @Nested
    class IrregularFutureAndConditional {

        @Test
        void irregularFutureAndConditional() {
            assertThat(form("tener", FUTURE, YO)).isEqualTo("tendré");
            assertThat(form("hacer", CONDITIONAL, VOSOTROS)).isEqualTo("haríais");
        }
    }

    @Nested
    class CompoundTenses {

        @Test
        void preteritoPerfectoWithAnIrregularParticiple() {
            assertThat(form("hacer", PRESENT_PERFECT, VOSOTROS)).isEqualTo("habéis hecho");
        }

        @Test
        void pluscuamperfectoDeSubjuntivo() {
            assertThat(ENGINE.form("escribir", PLUPERFECT_SUBJUNCTIVE, YO).texts()).contains("hubiera escrito");
        }
    }

    @Nested
    class BothImperfectSubjunctiveForms {

        @Test
        void raAndSeForms() {
            ConjugatedForm form = ENGINE.form("hablar", IMPERFECT_SUBJUNCTIVE, VOSOTROS);
            assertThat(form.variant(VariantKind.RA)).contains("hablarais");
            assertThat(form.variant(VariantKind.SE)).contains("hablaseis");
        }
    }

    @Nested
    class FullyIrregularVerbs {

        @Test
        void serAndIrSharePreteriteForms() {
            assertThat(form("ser", PRETERITE, VOSOTROS)).isEqualTo("fuisteis");
            assertThat(form("ir", PRETERITE, VOSOTROS)).isEqualTo("fuisteis");
        }

        @Test
        void irregularPresentOfIr() {
            assertThat(forms("ir", PRESENT_INDICATIVE)).containsExactly("voy", "vas", "va", "vamos", "vais", "van");
        }
    }

    @Nested
    class ImperativeForms {

        @Test
        void regularImperativeWithVosotros() {
            assertThat(form("hablar", IMPERATIVE_AFFIRMATIVE, VOSOTROS)).isEqualTo("hablad");
            assertThat(form("hablar", IMPERATIVE_NEGATIVE, VOSOTROS)).isEqualTo("no habléis");
        }

        @Test
        void irregularTuImperatives() {
            List<String> verbs = List.of("tener", "hacer", "decir", "ir", "salir", "poner", "venir", "ser");
            assertThat(verbs.stream().map(v -> form(v, IMPERATIVE_AFFIRMATIVE, TU)))
                    .containsExactly("ten", "haz", "di", "ve", "sal", "pon", "ven", "sé");
        }

        @Test
        void noImperativeForYo() {
            for (String verb : List.of("hablar", "ser", "irse")) {
                for (Tense tense : List.of(IMPERATIVE_AFFIRMATIVE, IMPERATIVE_NEGATIVE)) {
                    ConjugatedForm form = ENGINE.form(verb, tense, YO);
                    assertThat(form.exists()).isFalse();
                    assertThatThrownBy(form::text).isInstanceOf(IllegalStateException.class);
                }
            }
        }
    }

    @Nested
    class PronominalVerbs {

        @Test
        void pronounBeforeTheVerb() {
            assertThat(form("levantarse", PRESENT_INDICATIVE, YO)).isEqualTo("me levanto");
            assertThat(form("levantarse", PRESENT_INDICATIVE, VOSOTROS)).isEqualTo("os levantáis");
        }

        @Test
        void pronounInCompoundTenseAndNegativeImperative() {
            assertThat(form("levantarse", PRESENT_PERFECT, YO)).isEqualTo("me he levantado");
            assertThat(form("levantarse", IMPERATIVE_NEGATIVE, TU)).isEqualTo("no te levantes");
        }
    }

    @Nested
    class EncliticPronouns {

        @Test
        void accentAddedByAnEnclitic() {
            assertThat(form("levantarse", IMPERATIVE_AFFIRMATIVE, TU)).isEqualTo("levántate");
            assertThat(ENGINE.paradigm("levantarse").gerund()).isEqualTo("levantándose");
        }

        @Test
        void droppedConsonants() {
            assertThat(form("sentarse", IMPERATIVE_AFFIRMATIVE, VOSOTROS)).isEqualTo("sentaos");
            assertThat(form("sentarse", IMPERATIVE_AFFIRMATIVE, NOSOTROS)).isEqualTo("sentémonos");
        }

        @Test
        void idosException() {
            assertThat(form("irse", IMPERATIVE_AFFIRMATIVE, VOSOTROS)).isEqualTo("idos");
        }
    }

    @Nested
    class CurrentRaeOrthography {

        @Test
        void monosyllabicPreteritesWithoutAccent() {
            assertThat(form("reír", PRETERITE, EL)).isEqualTo("rio");
            assertThat(form("fiar", PRETERITE, YO)).isEqualTo("fie");
        }
    }

    @Nested
    class InputValidationAndUnknownVerbs {

        @Test
        void invalidInput() {
            assertThatThrownBy(() -> ENGINE.paradigm("casa"))
                    .isInstanceOf(InvalidInfinitiveException.class)
                    .hasMessageContaining("'casa' is not a Spanish infinitive");
        }

        @Test
        void unknownButWellFormedVerb() {
            Paradigm p = ENGINE.paradigm("blogear");
            assertThat(p.inCatalog()).isFalse();
            assertThat(p.form(PRESENT_INDICATIVE, YO).text()).isEqualTo("blogeo");
            assertThat(p.form(PRETERITE, YO).text()).isEqualTo("blogeé");
            assertThat(ENGINE.paradigm("hablar").inCatalog()).isTrue();
        }
    }
}
