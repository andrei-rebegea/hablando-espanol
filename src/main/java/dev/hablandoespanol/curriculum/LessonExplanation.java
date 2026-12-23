package dev.hablandoespanol.curriculum;

import java.util.List;

/**
 * What a learner reads before practising a lesson.
 *
 * @param rules    short rules in Romanian
 * @param tables   one conjugation table per tense of the lesson
 * @param examples Spanish sentences with the practised form highlighted, and their translation
 */
public record LessonExplanation(List<MarkedText> rules, List<Table> tables, List<Example> examples) {

    public LessonExplanation {
        rules = List.copyOf(rules);
        tables = List.copyOf(tables);
        examples = List.copyOf(examples);
    }

    /** One column per verb and one row per person. */
    public record Table(String tenseName, List<String> verbs, List<Row> rows) {
        public Table {
            verbs = List.copyOf(verbs);
            rows = List.copyOf(rows);
        }
    }

    public record Row(String person, List<MarkedText> forms) {
        public Row {
            forms = List.copyOf(forms);
        }
    }

    public record Example(MarkedText spanish, String romanian) {
    }
}
