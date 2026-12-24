package dev.hablandoespanol.mcp.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.LessonExplanation;
import dev.hablandoespanol.curriculum.LessonExplanations;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.MarkedText;
import dev.hablandoespanol.profile.Profile;
import io.modelcontextprotocol.modern.McpSchema.ReadResourceResult;
import io.modelcontextprotocol.modern.McpSchema.Resource;
import io.modelcontextprotocol.modern.McpSchema.TextResourceContents;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import org.springframework.ai.mcp.modern.SyncResourceRegistration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.stream.Collectors;

/** Every lesson as a Markdown document that a person can attach to a conversation. */
@Configuration(proxyBeanMethods = false)
class LessonResources {

    private static final String MARKDOWN = "text/markdown";

    @Bean
    List<SyncResourceRegistration> lessons(Curriculum curriculum, LessonExplanations explanations,
                                           LessonSentences sentences, ConnectedLearner learner) {
        return curriculum.lessons().stream().map(lesson -> {
            String uri = "lesson://" + lesson.id();
            String theme = sentences.theme(lesson.id());
            return SyncResourceRegistration.of(Resource.builder(uri, lesson.id()).title(lesson.title())
                    .description("Spanish lesson, level " + lesson.level() + ", explained in Romanian. Theme: " + theme)
                    .mimeType(MARKDOWN).build(), (context, request) -> {
                // Without a learner: the Spanish of Spain, with vosotros.
                boolean castilian = learner.find(context).map(Profile::castilian).orElse(true);
                String text = markdown(lesson, theme, explanations.of(lesson.id(), castilian));
                return McpSyncResponse.result(ReadResourceResult.builder(
                        List.of(TextResourceContents.builder(uri, text).mimeType(MARKDOWN).build())).build());
            });
        }).toList();
    }

    /** Plain, without the highlighted endings of the pages: "habl**áis**" helps a person, not a model. */
    static String markdown(Lesson lesson, String theme, LessonExplanation explanation) {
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
