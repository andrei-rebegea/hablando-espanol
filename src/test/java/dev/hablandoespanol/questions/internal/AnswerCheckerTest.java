package dev.hablandoespanol.questions.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.questions.internal.AnswerDetails.Form;
import dev.hablandoespanol.questions.internal.AnswerDetails.Part;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerCheckerTest {

    private final AnswerChecker checker = new AnswerChecker(new ConjugationEngine());

    private AnswerDetails details(String answer, String... calls) {
        return checker.details(answer, List.of(calls), true);
    }

    @Test
    void parts() {
        assertThat(details("Spui *hago*, nu **haco**.").parts()).containsExactly(new Part("Spui ", false),
                new Part("hago", true), new Part(", nu ", false), new Part("haco", true), new Part(".", false));
        assertThat(details("un * singur").parts()).containsExactly(new Part("un * singur", false));
    }

    @Test
    void theFormShowsItsPerson() {
        assertThat(details("Se traduce prin *habíamos llegado*.").forms()).containsExactly(
                new Form("habíamos llegado", List.of("llegar, pretérito pluscuamperfecto, nosotros")));
        assertThat(details("*Cuando llegué, el tren ya había salido*").forms()).extracting(Form::text)
                .containsExactly("llegué", "había salido");
        assertThat(details("*hablamos*").forms().getFirst().readings()).hasSize(2);
    }

    @Test
    void formsThatDoNotExist() {
        assertThat(details("Spui *los niños dormieron*.").warnings()).containsExactly("dormieron → durmieron");
        assertThat(details("Terminațiile sunt *-íamos*, *imos*, *habl-*.").warnings()).isEmpty();
    }

    @Test
    void tablesOfTheEngine() {
        var one = details("*tuve*, *era*", "tener PRETERITE", "mesa all", "tener PAST", "x");
        assertThat(one.tables()).singleElement().satisfies(t -> {
            assertThat(t.tenses()).containsExactly("pretérito indefinido");
            assertThat(t.rows().get(4).forms()).containsExactly("tuvisteis");
        });
        assertThat(one.forms()).as("not repeated").extracting(Form::text).containsExactly("era");
        assertThat(details("", "tener all").tables()).hasSize(5).allMatch(t -> t.tenses().size() == 3);
        assertThat(checker.details("", List.of("tener PRETERITE"), false).tables().getFirst().rows()).hasSize(5);
    }
}
