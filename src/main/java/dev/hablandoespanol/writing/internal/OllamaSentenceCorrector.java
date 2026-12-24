package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.llm.BackgroundLoad;
import dev.hablandoespanol.llm.OllamaSettings;
import dev.hablandoespanol.writing.WritingSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** The corrector of the application. Contacts Ollama only when a learner opens the writing page or sends a sentence. */
@Component
class OllamaSentenceCorrector implements SentenceCorrector {

    private static final Logger log = LoggerFactory.getLogger(OllamaSentenceCorrector.class);

    private final OllamaClient client;
    private final BackgroundLoad loading;

    OllamaSentenceCorrector(OllamaSettings ollama, WritingSettings settings) {
        this.client = new OllamaClient(ollama.url(), settings.model(), ollama.timeout());
        this.loading = new BackgroundLoad(client::load);
    }

    @Override
    public ModelAnswer correct(String sentence) {
        ModelAnswer answer;
        try {
            answer = client.correct(Instructions.CURRENT, sentence, OllamaClient.Mode.DEFAULT);
        } catch (RuntimeException e) {   // Spring AI, the HTTP client and the JSON reader throw different ones
            log.warn("No correction from the model: {}", e.toString());
            throw new CorrectionUnavailableException("The model did not answer", e);
        }
        if (answer.corrected() == null || answer.corrected().isBlank()) {
            log.warn("The answer of the model does not follow the format");
            throw new CorrectionUnavailableException("The answer does not follow the format", null);
        }
        return answer;
    }

    @Override
    public void prepare() {
        loading.start();
    }
}
