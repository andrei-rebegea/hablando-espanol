package dev.hablandoespanol.conjugation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static dev.hablandoespanol.conjugation.Person.NOSOTROS;
import static dev.hablandoespanol.conjugation.Person.TU;
import static dev.hablandoespanol.conjugation.Person.VOSOTROS;
import static dev.hablandoespanol.conjugation.Person.YO;
import static dev.hablandoespanol.conjugation.Tense.IMPERATIVE_AFFIRMATIVE;
import static dev.hablandoespanol.conjugation.Tense.IMPERATIVE_NEGATIVE;
import static dev.hablandoespanol.conjugation.Tense.PRESENT_INDICATIVE;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Hand-written table of pronominal forms. The reference database has some pronominal verbs but is
 * inconsistent with them, so these forms are checked independently.
 */
class PronominalVerbsTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            // verb        | yo present        | tú imperative | nosotros imperative | vosotros imperative | negative tú         | gerund
            "levantarse    | me levanto        | levántate     | levantémonos        | levantaos           | no te levantes      | levantándose",
            "sentarse      | me siento         | siéntate      | sentémonos          | sentaos             | no te sientes       | sentándose",
            "vestirse      | me visto          | vístete       | vistámonos          | vestíos             | no te vistas        | vistiéndose",
            "acostarse     | me acuesto        | acuéstate     | acostémonos         | acostaos            | no te acuestes      | acostándose",
            "divertirse    | me divierto       | diviértete    | divirtámonos        | divertíos           | no te diviertas     | divirtiéndose",
            "ducharse      | me ducho          | dúchate       | duchémonos          | duchaos             | no te duches        | duchándose",
            "despertarse   | me despierto      | despiértate   | despertémonos       | despertaos          | no te despiertes    | despertándose",
            "ponerse       | me pongo          | ponte         | pongámonos          | poneos              | no te pongas        | poniéndose",
            "quedarse      | me quedo          | quédate       | quedémonos          | quedaos             | no te quedes        | quedándose",
            "irse          | me voy            | vete          | vámonos             | idos                | no te vayas         | yéndose",
            "dormirse      | me duermo         | duérmete      | durmámonos          | dormíos             | no te duermas       | durmiéndose",
            "llamarse      | me llamo          | llámate       | llamémonos          | llamaos             | no te llames        | llamándose",
            "reírse        | me río            | ríete         | riámonos            | reíos               | no te rías          | riéndose",
    })
    void pronominalForms(String verb, String yo, String tu, String nosotros, String vosotros, String negativeTu,
                         String gerund) {
        Paradigm p = ENGINE.paradigm(verb);
        assertThat(p.form(PRESENT_INDICATIVE, YO).text()).isEqualTo(yo);
        assertThat(p.form(IMPERATIVE_AFFIRMATIVE, TU).text()).isEqualTo(tu);
        assertThat(p.form(IMPERATIVE_AFFIRMATIVE, NOSOTROS).text()).isEqualTo(nosotros);
        assertThat(p.form(IMPERATIVE_AFFIRMATIVE, VOSOTROS).text()).isEqualTo(vosotros);
        assertThat(p.form(IMPERATIVE_NEGATIVE, TU).text()).isEqualTo(negativeTu);
        assertThat(p.gerund()).isEqualTo(gerund);
    }
}
