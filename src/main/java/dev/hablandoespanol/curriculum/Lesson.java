package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.dele.Skill;
import dev.hablandoespanol.profile.CefrLevel;

import java.util.List;
import java.util.Objects;

/**
 * One lesson of the fixed curriculum.
 *
 * @param id        a stable identifier, for example {@code a2-01}
 * @param position  the 1-based position in the whole sequence
 * @param level     the level the lesson belongs to
 * @param title     the Romanian title shown to learners
 * @param minutes   the planned duration (30)
 * @param grammar   the tenses and persons practised
 * @param verbs     the verbs used, as infinitives (pronominal ones with {@code -se})
 * @param skill     the skill the lesson practises
 * @param deleTasks identifiers of DELE tasks the lesson resembles, possibly empty
 */
public record Lesson(String id, int position, CefrLevel level, String title, int minutes, List<GrammarTarget> grammar,
                     List<String> verbs, Skill skill, List<String> deleTasks) {
    public Lesson {
        Objects.requireNonNull(id);
        Objects.requireNonNull(level);
        Objects.requireNonNull(title);
        grammar = List.copyOf(grammar);
        verbs = List.copyOf(verbs);
        Objects.requireNonNull(skill);
        deleTasks = List.copyOf(deleTasks);
    }

    /** The tenses of the grammar target, in order. */
    public List<Tense> tenses() {
        return grammar.stream().map(GrammarTarget::tense).toList();
    }
}
