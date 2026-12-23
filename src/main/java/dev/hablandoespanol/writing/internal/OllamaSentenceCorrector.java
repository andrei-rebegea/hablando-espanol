package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.writing.WritingSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/** The corrector of the application. Contacts Ollama only when a learner opens the writing page or sends a sentence. */
@Component
class OllamaSentenceCorrector implements SentenceCorrector {

    private static final Logger log = LoggerFactory.getLogger(OllamaSentenceCorrector.class);

    private final OllamaClient client;
    private final AtomicBoolean loading = new AtomicBoolean();

    OllamaSentenceCorrector(WritingSettings settings) {
        this.client = new OllamaClient(settings.url(), settings.model(), settings.timeout());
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
        if (loading.compareAndSet(false, true)) {
            Thread.ofVirtual().name("load-model").start(() -> {
                try {
                    client.load();
                } catch (RuntimeException e) {
                    log.info("The model could not be loaded in advance: {}", e.toString());
                } finally {
                    loading.set(false);
                }
            });
        }
    }
}
