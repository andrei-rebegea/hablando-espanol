package dev.hablandoespanol.writing.internal;

/** Corrects one sentence. The only door to the language model. */
public interface SentenceCorrector {

    /** @throws CorrectionUnavailableException when there is no usable answer */
    ModelAnswer correct(String sentence);

    /** Loads the model in the background, so that the first correction does not wait for it. Never fails. */
    void prepare();
}
