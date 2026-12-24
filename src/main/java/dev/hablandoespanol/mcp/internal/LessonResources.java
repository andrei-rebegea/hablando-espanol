package dev.hablandoespanol.mcp.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.LessonExplanations;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.LessonText;
import dev.hablandoespanol.profile.Profile;
import io.modelcontextprotocol.modern.McpSchema.ReadResourceResult;
import io.modelcontextprotocol.modern.McpSchema.Resource;
import io.modelcontextprotocol.modern.McpSchema.TextResourceContents;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import org.springframework.ai.mcp.modern.SyncResourceRegistration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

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
                String text = LessonText.markdown(lesson, theme, explanations.of(lesson.id(), castilian));
                return McpSyncResponse.result(ReadResourceResult.builder(
                        List.of(TextResourceContents.builder(uri, text).mimeType(MARKDOWN).build())).build());
            });
        }).toList();
    }
}
