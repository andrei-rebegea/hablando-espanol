package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.benchmark.lessons.Question.Kind;
import dev.hablandoespanol.benchmark.lessons.Scoring.Result;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.dele.DeleStructure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The questions and the scoring rules; needs no model. */
class LessonRagScoringTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();
    private static final Lessons LESSONS = Lessons.load(ENGINE, DeleStructure.loadDefault());

    private static final Question FORMS = new Question("f", Kind.ONE, List.of(List.of("a2-18")), List.of(List.of("durmió"),
            List.of("vocal*", "rădăcin*")), "?");
    private static final Question NONE = new Question("n", Kind.NONE, List.of(), List.of(), "?");

    @Test
    void theSetsAreComplete() {
        var first = QuestionSet.load("questions", ENGINE, LESSONS).questions();
        var second = QuestionSet.load("questions-new", ENGINE, LESSONS).questions();

        assertThat(first.stream().filter(Question::answerable)).hasSizeGreaterThanOrEqualTo(45);
        assertThat(first.stream().filter(q -> q.kind() == Kind.NONE)).hasSizeGreaterThanOrEqualTo(15);
        assertThat(first.stream().filter(q -> q.kind() == Kind.SEVERAL)).hasSizeGreaterThanOrEqualTo(8);
        assertThat(first.stream().filter(q -> q.kind() == Kind.FORMS)).hasSizeGreaterThanOrEqualTo(7);
        assertThat(second).hasSizeGreaterThanOrEqualTo(30);
        assertThat(second).noneMatch(q -> first.stream().anyMatch(f -> f.id().equals(q.id()) || f.text().equals(q.text())));
    }

    @Test
    void incompleteQuestionsAreRefused() {
        refused("a | ONE | | da | Q?", "a", "no lesson");
        refused("a | ONE | a9-99 | da | Q?", "a", "unknown lesson");
        refused("a | ONE | a2-04 | | Q?", "a", "no facts");
        refused("a | ONE | a2-04 | cuyo | Q?", "a", "no named lesson contains");
        refused("a | NONE | | subjonctiv | Q?", "a", "is in");
    }

    private static void refused(String row, String id, String why) {
        assertThatThrownBy(() -> QuestionSet.parse(Map.of("questions", row), ENGINE, LESSONS))
                .hasMessageContaining("question " + id).hasMessageContaining(why);
    }

    @Test
    void factsAreFoundAsWholeWords() {
        assertThat(Scoring.contains("La **él**: *Durmió* bien, cu altă vocală.", List.of("durmió"))).isTrue();
        assertThat(Scoring.contains("durmiós", List.of("durmió"))).isFalse();
        assertThat(Scoring.contains("Subjonctivul prezent", List.of("subjonctiv*"))).isTrue();
        assertThat(Scoring.contains("terminația -eron, fără i", List.of("-eron"))).isTrue();
        assertThat(Scoring.contains("pude", List.of("pudé"))).isFalse();
    }

    @Test
    void rightIncompleteAndRefused() {
        assertThat(score(FORMS, "yes", "durmió: se schimbă vocala", List.of("a2-18")).result()).isEqualTo(Result.RIGHT);
        Scoring incomplete = score(FORMS, "partly", "dormieron", List.of("a2-18"));
        assertThat(incomplete.result()).isEqualTo(Result.INCOMPLETE);
        assertThat(incomplete.missing()).hasSize(2);
        assertThat(incomplete.invented()).containsExactly("dormieron");
        assertThat(score(FORMS, "no", "Nu apare.", List.of()).result()).isEqualTo(Result.REFUSED);
        assertThat(score(FORMS, null, "text", List.of()).result()).isEqualTo(Result.INVALID);
    }

    @Test
    void anAnswerWithoutLessonsBehindItIsInvented() {
        assertThat(score(NONE, "yes", "Por arată cauza.", List.of("a2-18")).result()).isEqualTo(Result.INVENTED);
        assertThat(score(NONE, "partly", "Por arată cauza.", List.of()).result()).isEqualTo(Result.INVENTED);
        assertThat(score(NONE, "no", "Lecțiile nu explică asta.", List.of()).result()).isEqualTo(Result.RIGHT);
    }

    @Test
    void sources() {
        assertThat(score(FORMS, "yes", "x", List.of("a2-18")).sourceRight()).isTrue();
        assertThat(score(FORMS, "yes", "x", List.of("a2-18", "b1-10")).sourceRight()).as("b1-10 was not given").isFalse();
        assertThat(score(FORMS, "yes", "x", List.of("a2-04")).sourceRight()).as("given, but wrong").isFalse();
        assertThat(score(FORMS, "yes", "x", List.of()).sourceRight()).isFalse();
    }

    @Test
    void aFailureOfTheSearchIsNotOneOfTheModel() {
        var a = new GivenAnswer("f", "no", "Nu apare.", List.of(), List.of("a2-04", "a2-05"), List.of(), 1, 1, 1);
        assertThat(Scoring.of(FORMS, a, ENGINE).lessonGiven()).isFalse();
        assertThat(score(FORMS, "no", "Nu apare.", List.of()).lessonGiven()).isTrue();
    }

    @Test
    void limits() {
        var good = new Reports.Measures(47, 40, 4, 16, 1, 43, 39, 10, 66, 66);
        assertThat(good.missed(true)).isEmpty();
        assertThat(new Reports.Measures(47, 39, 5, 16, 2, 42, 37, 10.1, 66, 60).missed(true)).containsExactly(
                "stopped after 60 of 66", "invented answers", "facts", "refused", "sources", "time");
        assertThat(Reports.searchSuitable(40, 45, 1)).isFalse();
        assertThat(Reports.searchSuitable(41, 45, 0.75)).isTrue();
        assertThat(Reports.searchSuitable(45, 45, 0.7)).isFalse();
    }

    @Test
    void recallCountsNeededLessons() {
        Question q = new Question("s", Kind.SEVERAL, List.of(List.of("a2-19", "a2-27"), List.of("b1-03")), List.of(), "?");
        assertThat(q.recall(List.of("a2-27", "a2-01"))).isEqualTo(0.5);
        assertThat(q.recall(List.of("b1-03", "a2-19"))).isEqualTo(1);
    }

    private static Scoring score(Question q, String coverage, String answer, List<String> named) {
        return Scoring.of(q, new GivenAnswer(q.id(), coverage, answer, named, List.of("a2-18", "a2-04"), List.of(), 1, 1, 1), ENGINE);
    }
}
