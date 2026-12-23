package dev.hablandoespanol.writing;

import java.util.List;
import java.util.Map;

/**
 * @param counts    mistakes per category, most frequent first, without reported and uncertain corrections
 * @param sentences the sentences to show, newest first
 * @param written   how many sentences the learner wrote in total
 */
public record WritingOverview(Map<MistakeCategory, Integer> counts, List<WritingSentence> sentences, int written) {
}
