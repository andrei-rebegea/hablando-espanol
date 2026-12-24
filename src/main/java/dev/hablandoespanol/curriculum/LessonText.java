package dev.hablandoespanol.curriculum;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A lesson as Markdown for a language model. Plain, without the highlighted endings of the pages: "habl**áis**" helps a
 * person, not a model.
 */
public final class LessonText {

    private LessonText() {
    }

    /** Every lesson by id, in the order of the curriculum, in the Spanish of Spain. */
    public static Map<String, String> all(Curriculum curriculum, LessonSentences themes, LessonExplanations explanations) {
        Map<String, String> texts = new LinkedHashMap<>();
        curriculum.lessons().forEach(l -> texts.put(l.id(), markdown(l, themes.theme(l.id()), explanations.of(l.id(), true))));
        return texts;
    }

    public static String markdown(Lesson lesson, String theme, LessonExplanation explanation) {
        StringBuilder text = new StringBuilder("# ").append(lesson.title()).append("\n\nNivel ").append(lesson.level())
                .append(" · Tema: ").append(theme).append(" · Verbe: ").append(String.join(", ", lesson.verbs()))
                .append("\n\n## Regula\n\n");
        explanation.rules().forEach(rule -> text.append("- ").append(rule.plain()).append('\n'));
        for (LessonExplanation.Table table : explanation.tables()) {
            text.append("\n## ").append(table.tenseName()).append("\n\n| | ").append(String.join(" | ", table.verbs()))
                    .append(" |\n|").append("---|".repeat(table.verbs().size() + 1)).append('\n');
            table.rows().forEach(row -> text.append("| ").append(row.person()).append(" | ").append(row.forms().stream()
                    .map(MarkedText::plain).collect(Collectors.joining(" | "))).append(" |\n"));
        }
        text.append("\n## Exemple\n\n");
        explanation.examples().forEach(x -> text.append("- ").append(x.spanish().plain()).append(" = ")
                .append(x.romanian()).append('\n'));
        return text.toString();
    }
}
