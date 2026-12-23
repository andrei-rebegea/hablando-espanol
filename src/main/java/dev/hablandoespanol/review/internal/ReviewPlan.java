package dev.hablandoespanol.review.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.drills.DrillService.Sourced;
import dev.hablandoespanol.progress.RecordedAnswer;
import dev.hablandoespanol.review.ReviewOverview;
import dev.hablandoespanol.review.TroubleVerb;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/** The cards of one profile, built by replaying its answers. */
public final class ReviewPlan {

    private final Collection<ReviewCard> cards;

    private ReviewPlan(Collection<ReviewCard> cards) {
        this.cards = cards;
    }

    /**
     * @param answers   the answers of one profile, oldest first, all from lessons that exist
     * @param castilian whether {@code vosotros} is practised
     */
    public static ReviewPlan of(List<RecordedAnswer> answers, LessonSentences sentences, boolean castilian,
                                ZoneId zone) {
        Map<ReviewCard.Key, ReviewCard> cards = new LinkedHashMap<>();
        for (RecordedAnswer a : answers) {
            if (castilian || a.person() != Person.VOSOTROS) {
                cards.computeIfAbsent(new ReviewCard.Key(a.lessonId(), a.tense(), a.person()),
                                key -> new ReviewCard(key, sentences))
                        .add(a, a.answeredAt().atZone(zone).toLocalDate());
            }
        }
        return new ReviewPlan(cards.values().stream().filter(ReviewCard::hasSentences).toList());
    }

    public ReviewOverview overview(LocalDate today) {
        LocalDate next = cards.stream().map(ReviewCard::due).filter(d -> d.isAfter(today))
                .min(Comparator.naturalOrder()).orElse(null);
        int nextCount = cards.stream().filter(c -> c.due().equals(next)).mapToInt(ReviewCard::size).sum();
        int due = due(today).stream().mapToInt(ReviewCard::size).sum();
        return new ReviewOverview(!cards.isEmpty(), due, next, nextCount, troubles());
    }

    /**
     * The sentences to review today, in random order. The cards most likely to be forgotten are taken first; a card
     * is taken whole, so that all its missed verbs are asked before it moves to a later day.
     */
    public List<Sourced> pick(LocalDate today, int max, RandomGenerator random) {
        List<Sourced> picked = new ArrayList<>();
        for (ReviewCard card : due(today)) {
            if (!picked.isEmpty() && picked.size() + card.size() > max) {
                break;
            }
            card.pick(random).forEach(s -> picked.add(new Sourced(card.key().lessonId(), s)));
        }
        Collections.shuffle(picked, random);
        return picked;
    }

    private List<ReviewCard> due(LocalDate today) {
        return cards.stream().filter(c -> !c.due().isAfter(today))
                .sorted(Comparator.comparingDouble(c -> c.retrievability(today))).toList();
    }

    private List<TroubleVerb> troubles() {
        List<TroubleVerb> list = new ArrayList<>();
        for (ReviewCard card : cards) {
            card.verbs().forEach((verb, h) -> {
                if (h.troubled()) {
                    list.add(new TroubleVerb(card.key().lessonId(), verb, card.key().tense(), card.key().person(),
                            h.missed(), h.answers()));
                }
            });
        }
        list.sort(Comparator.comparingInt(TroubleVerb::missed).reversed().thenComparing(TroubleVerb::verb)
                .thenComparing(TroubleVerb::tense).thenComparing(TroubleVerb::person));
        return list;
    }
}
