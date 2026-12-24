package dev.hablandoespanol.questions.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.LessonExplanations;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.LessonText;
import dev.hablandoespanol.llm.BackgroundLoad;
import dev.hablandoespanol.llm.Ollama;
import dev.hablandoespanol.llm.OllamaSettings;
import dev.hablandoespanol.questions.QuestionSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Asks as the benchmark measured it: with all lessons, in the Spanish of Spain, and the conjugation engine. Contacts
 * Ollama only when a learner opens the page or asks.
 */
@Component
class OllamaQuestionAnswerer implements QuestionAnswerer {

    private static final Logger log = LoggerFactory.getLogger(OllamaQuestionAnswerer.class);

    private final LessonModel model;
    private final Map<String, String> lessons;
    private final BackgroundLoad loading;

    OllamaQuestionAnswerer(OllamaSettings ollama, QuestionSettings settings, ConjugationEngine engine,
                           Curriculum curriculum, LessonSentences themes, LessonExplanations explanations) {
        this.model = new LessonModel(new Ollama(ollama.url(), ollama.timeout()), settings.model(),
                AnswerInstructions.CURRENT, Ollama.SHARED_CONTEXT, engine);
        this.lessons = LessonText.all(curriculum, themes, explanations);
        this.loading = new BackgroundLoad(() -> model.load(lessons));
    }

    @Override
    public ModelReply answer(String question) {
        ModelReply reply;
        try {
            reply = model.ask(question, lessons);
        } catch (RuntimeException e) {   // the HTTP client and the JSON reader throw different ones
            log.warn("No answer from the model: {}", e.toString());
            throw new AnswerUnavailableException("The model did not answer", e);
        }
        if (reply.coverage() == null || reply.answer().isBlank()) {
            log.warn("The answer of the model does not follow the format");
            throw new AnswerUnavailableException("The answer does not follow the format", null);
        }
        return reply;
    }

    @Override
    public void prepare() {
        loading.start();
    }
}
