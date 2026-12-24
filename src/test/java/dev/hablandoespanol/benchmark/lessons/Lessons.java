package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.LessonExplanation;
import dev.hablandoespanol.curriculum.LessonExplanations;
import dev.hablandoespanol.curriculum.LessonText;
import dev.hablandoespanol.curriculum.internal.CurriculumLoader;
import dev.hablandoespanol.curriculum.internal.ExplanationLoader;
import dev.hablandoespanol.curriculum.internal.SentenceLoader;
import dev.hablandoespanol.dele.DeleStructure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The text of all lessons, whole and cut into single rules. */
record Lessons(Map<String, String> texts, List<Piece> whole, List<Piece> rules) {

    /** A text to search in; a hit counts for its lesson. */
    record Piece(String lesson, String title, String text) {
    }

    static Lessons load(ConjugationEngine engine, DeleStructure dele) {
        Curriculum curriculum = new CurriculumLoader(engine, dele).loadDefault();
        LessonExplanations explanations = new ExplanationLoader(engine).loadDefault(curriculum);
        var sentences = new SentenceLoader(engine).loadDefault(curriculum);
        Map<String, String> texts = new LinkedHashMap<>();
        List<Piece> whole = new ArrayList<>();
        List<Piece> rules = new ArrayList<>();
        for (var lesson : curriculum.lessons()) {
            LessonExplanation x = explanations.of(lesson.id(), true);
            String text = LessonText.markdown(lesson, sentences.theme(lesson.id()), x);
            texts.put(lesson.id(), text);
            whole.add(new Piece(lesson.id(), lesson.title(), text));
            x.rules().forEach(r -> rules.add(new Piece(lesson.id(), lesson.title(), r.plain())));
        }
        return new Lessons(texts, whole, rules);
    }
}
