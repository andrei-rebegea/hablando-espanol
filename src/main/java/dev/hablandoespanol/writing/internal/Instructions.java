package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.writing.MistakeCategory;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The instructions for the model and the JSON format of its answer. Any change needs a new version and new results of
 * the correction benchmark; the build fails otherwise.
 */
public record Instructions(String version, String text, Map<String, Object> format) {

    /** What the application uses. */
    public static final Instructions CURRENT = new Instructions("5", """
            You correct Spanish sentences written by adult Romanian speakers who are learning Spanish as spoken in Spain.

            Rules:
            - The sentence may be correct or may contain a mistake. If it is correct, return it exactly as it is, \
            with an empty list of changes.
            - Correct only real mistakes of grammar, spelling or word choice, with the smallest possible change. \
            Do not improve the style and do not replace words that are already correct.
            - Forms with "vosotros" are correct, as is the present perfect for things that happened today.
            - "changes" lists each part you changed. When you changed a verb form, also give the infinitive, the tense \
            and the person of the new form; otherwise use an empty infinitive and NONE. "category" is the kind of \
            mistake: VERB_FORM (a verb form that is misspelled, does not exist or has the wrong person), SER_ESTAR, \
            TENSE, SUBJUNCTIVE, PREPOSITION, PERSONAL_A (missing or extra "a" before a person), ARTICLE_GENDER \
            (article, gender or number), PRONOUN, SPELLING or OTHER.
            - "explanation" explains the rule to the learner in Romanian, in one or two short sentences. Do not write \
            the names of Spanish tenses: the learner sees them separately. If the sentence is correct, say so in \
            Romanian.

            Answer only with JSON.

            Many mistakes are easy to overlook, because the sentence still sounds natural. Before you decide that a \
            sentence is correct, check each of these points:
            1. Every verb form exists and is spelled as in a conjugation table, including stem changes and irregular \
            preterites and participles.
            2. "ser" or "estar": where a person or thing is, a state or a profession; when and where an event happens.
            3. The tense fits the time expression and the other verbs, also in conditions with "si".
            4. Indicative or subjunctive after "que", "cuando", "para que" and similar words.
            5. The preposition that the verb or adjective needs, and "a" before a direct object that is a specific person.
            6. Articles, also before days and titles, and agreement in gender and number.
            7. Pronouns: missing, extra, in the wrong form or in the wrong combination.
            Keep the person, the number and the meaning of the sentence. If every point is fine, change nothing.""",
            format(true, false));

    /**
     * The JSON schema of an answer. Models write the fields in the order of the schema, so the order is fixed:
     * {@code Map.of} would change it from one run to the next.
     */
    public static Map<String, Object> format(boolean category, boolean check) {
        Map<String, Object> text = Map.of("type", "string");
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("from", text);
        change.put("to", text);
        change.put("infinitive", text);
        change.put("tense", options(Stream.concat(Stream.of("NONE"), names(Tense.values()))));
        change.put("person", options(Stream.concat(Stream.of("NONE"), names(Person.values()))));
        if (category) {
            change.put("category", options(names(MistakeCategory.values())));
        }
        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("type", "array");
        changes.put("items", object(change));
        Map<String, Object> answer = new LinkedHashMap<>();
        if (check) {
            answer.put("check", text);
        }
        answer.put("corrected", text);
        answer.put("changes", changes);
        answer.put("explanation", text);
        return object(answer);
    }

    private static Stream<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name);
    }

    private static Map<String, Object> options(Stream<String> values) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "string");
        m.put("enum", values.toList());
        return m;
    }

    private static Map<String, Object> object(Map<String, Object> properties) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "object");
        m.put("properties", properties);
        m.put("required", List.copyOf(properties.keySet()));
        return m;
    }
}
