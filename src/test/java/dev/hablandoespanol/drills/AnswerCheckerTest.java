package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.drills.internal.AnswerChecker;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Scenarios of the conjugation-drills spec for answer checking. */
class AnswerCheckerTest {

    private final AnswerChecker checker = new AnswerChecker(new ConjugationEngine());

    private CheckResult check(String verb, Tense tense, Person person, String answer) {
        return checker.check(new DrillItem(1, "a2-01", verb, tense, person, "Ayer ", ".", "Ieri.", false), answer);
    }

    @Test
    void correctAnswer() {
        CheckResult r = check("ir", Tense.PRETERITE, Person.VOSOTROS, " Fuisteis ");
        assertThat(r.outcome()).isEqualTo(Outcome.CORRECT);
        assertThat(r.expected()).isEqualTo("fuisteis");
    }

    @Test
    void missingAccentMark() {
        CheckResult r = check("hablar", Tense.PRESENT_INDICATIVE, Person.VOSOTROS, "hablais");
        assertThat(r.outcome()).isEqualTo(Outcome.ACCENT_ONLY);
        assertThat(r.expected()).isEqualTo("habláis");
    }

    @Test
    void anotherPersonOfTheSameVerb() {
        CheckResult r = check("ir", Tense.PRETERITE, Person.VOSOTROS, "fuiste");
        assertThat(r.outcome()).isEqualTo(Outcome.OTHER_FORM);
        assertThat(r.otherPerson()).isEqualTo(Person.TU);
        assertThat(r.otherTense()).isEqualTo(Tense.PRETERITE);
        assertThat(r.expected()).isEqualTo("fuisteis");
    }

    @Test
    void anotherTenseIsReportedWithItsTense() {
        CheckResult r = check("hablar", Tense.PRETERITE, Person.EL, "hablo");
        assertThat(r.outcome()).isEqualTo(Outcome.OTHER_FORM);
        assertThat(r.otherTense()).isEqualTo(Tense.PRESENT_INDICATIVE);
        assertThat(r.otherPerson()).isEqualTo(Person.YO);
        assertThat(r.expected()).isEqualTo("habló");
    }

    @Test
    void bothImperfectSubjunctiveForms() {
        assertThat(check("hablar", Tense.IMPERFECT_SUBJUNCTIVE, Person.YO, "hablase").outcome())
                .isEqualTo(Outcome.CORRECT);
        assertThat(check("hablar", Tense.IMPERFECT_SUBJUNCTIVE, Person.YO, "hablara").outcome())
                .isEqualTo(Outcome.CORRECT);
    }

    @Test
    void wrongAnswer() {
        CheckResult r = check("tener", Tense.PRETERITE, Person.YO, "tení");
        assertThat(r.outcome()).isEqualTo(Outcome.WRONG);
        assertThat(r.expected()).isEqualTo("tuve");
        assertThat(r.missingPronoun()).isNull();
    }

    @Test
    void missingReflexivePronoun() {
        CheckResult r = check("levantarse", Tense.PRESENT_INDICATIVE, Person.YO, "levanto");
        assertThat(r.outcome()).isEqualTo(Outcome.WRONG);
        assertThat(r.missingPronoun()).isEqualTo("me");
        assertThat(r.expected()).isEqualTo("me levanto");
    }

    @Test
    void pronominalAnswersWithThePronounAreCorrect() {
        assertThat(check("levantarse", Tense.PRESENT_INDICATIVE, Person.VOSOTROS, "os  levantáis").outcome())
                .isEqualTo(Outcome.CORRECT);
        assertThat(check("sentarse", Tense.IMPERATIVE_AFFIRMATIVE, Person.VOSOTROS, "Sentaos").outcome())
                .isEqualTo(Outcome.CORRECT);
        assertThat(check("levantarse", Tense.IMPERATIVE_NEGATIVE, Person.TU, "no levantes").missingPronoun())
                .isEqualTo("te");
    }

    @Test
    void emptyAnswerIsWrong() {
        assertThat(check("ser", Tense.PRESENT_INDICATIVE, Person.YO, "   ").outcome()).isEqualTo(Outcome.WRONG);
    }
}
