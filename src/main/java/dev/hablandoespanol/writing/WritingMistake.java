package dev.hablandoespanol.writing;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import org.springframework.data.relational.core.mapping.Table;

/**
 * One corrected mistake of a sentence.
 *
 * @param original   the wrong part, empty when a word was missing
 * @param corrected  the new part, empty when a word was removed
 * @param infinitive the verb of the new form, or {@code null}
 * @param tense      the tense according to the engine, or {@code null} when unknown or ambiguous
 * @param person     the person according to the engine, or {@code null} when unknown or ambiguous
 * @param suggestion the engine's form when the check is {@link FormCheck#UNCERTAIN}, or {@code null}
 */
@Table("writing_mistake")
public record WritingMistake(String original, String corrected, MistakeCategory category, String infinitive,
                             Tense tense, Person person, FormCheck formCheck, String suggestion) {
}
