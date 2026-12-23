package dev.hablandoespanol.review.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.Sentence;
import dev.hablandoespanol.progress.RecordedAnswer;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/** What is scheduled: a tense and person of a lesson, with the answers given for each verb. */
final class ReviewCard {

    record Key(String lessonId, Tense tense, Person person) {
    }

    /** The answers for one verb; {@code troubled} when the latest was missed. */
    record VerbHistory(Instant lastAsked, boolean troubled, int missed, int answers) {
    }

    private final Key key;
    private final List<Sentence> sentences;
    private final Map<String, VerbHistory> verbs = new HashMap<>();
    private Memory memory;

    ReviewCard(Key key, LessonSentences all) {
        this.key = key;
        this.sentences = all.of(key.lessonId()).stream()
                .filter(s -> s.tense() == key.tense() && s.person() == key.person()).toList();
    }

    /** Adds an answer; answers come oldest first. */
    void add(RecordedAnswer answer, LocalDate day) {
        Rating rating = Rating.of(answer.outcome());
        boolean missed = rating == Rating.AGAIN;
        memory = Fsrs.review(memory, rating, day);
        verbs.merge(answer.verb(), new VerbHistory(answer.answeredAt(), missed, missed ? 1 : 0, 1),
                (old, latest) -> new VerbHistory(latest.lastAsked(), missed, old.missed() + latest.missed(),
                        old.answers() + 1));
    }

    Key key() {
        return key;
    }

    Map<String, VerbHistory> verbs() {
        return verbs;
    }

    boolean hasSentences() {
        return !sentences.isEmpty();
    }

    LocalDate due() {
        return Fsrs.due(memory);
    }

    double retrievability(LocalDate day) {
        return Fsrs.retrievability(memory, day);
    }

    /** How many exercises the card asks: one per missed verb, at least one. */
    int size() {
        return Math.max(1, troubled().size());
    }

    /** A sentence for each missed verb; without any, one for the verb asked longest ago (never asked first). */
    List<Sentence> pick(RandomGenerator random) {
        List<Sentence> shuffled = new ArrayList<>(sentences);
        Collections.shuffle(shuffled, random);
        List<String> troubled = troubled();
        if (!troubled.isEmpty()) {
            return troubled.stream()
                    .map(verb -> shuffled.stream().filter(s -> s.verb().equals(verb)).findFirst().orElseThrow())
                    .toList();
        }
        return List.of(Collections.min(shuffled, Comparator.comparing(this::lastAsked)));
    }

    /** The missed verbs that still have a sentence. */
    private List<String> troubled() {
        return sentences.stream().map(Sentence::verb).distinct()
                .filter(v -> verbs.containsKey(v) && verbs.get(v).troubled()).toList();
    }

    private Instant lastAsked(Sentence s) {
        VerbHistory history = verbs.get(s.verb());
        return history == null ? Instant.MIN : history.lastAsked();
    }
}
