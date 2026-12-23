package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.writing.internal.Instructions;

import java.util.List;

/**
 * The instructions used in earlier runs, kept so that those runs can be repeated. Version 2 was used for the first
 * comparison; 3 adds a list of things to check; 4 also asks for the check in writing, before the correction. Newer
 * versions are in {@link Instructions}.
 */
final class TriedInstructions {

    private static final String BASE = """
            You correct Spanish sentences written by adult Romanian speakers who are learning Spanish as spoken in Spain.

            Rules:
            - The sentence may be correct or may contain a mistake. If it is correct, return it exactly as it is, \
            with an empty list of changes.
            - Correct only real mistakes of grammar, spelling or word choice, with the smallest possible change. \
            Do not improve the style and do not replace words that are already correct.
            - Forms with "vosotros" are correct, as is the present perfect for things that happened today.
            - "changes" lists each part you changed. When you changed a verb form, also give the infinitive, the tense \
            and the person of the new form; otherwise use an empty infinitive and NONE.
            - "explanation" explains the rule to the learner in Romanian, in one or two short sentences. If the \
            sentence is correct, say so in Romanian.

            Answer only with JSON.""";

    private static final String CHECKLIST = """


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
            Keep the person, the number and the meaning of the sentence. If every point is fine, change nothing.""";

    private static final String WRITTEN_CHECK = """


            Write the field "check" first, in English and in at most 40 words: name each verb with its infinitive, \
            tense and person and say if the form and the tense are right, then any other point that is wrong.""";

    static final List<Instructions> ALL = List.of(
            new Instructions("2", BASE, Instructions.format(false, false)),
            new Instructions("3", BASE + CHECKLIST, Instructions.format(false, false)),
            new Instructions("4", BASE + CHECKLIST + WRITTEN_CHECK, Instructions.format(false, true)),
            Instructions.CURRENT);

    private TriedInstructions() {
    }

    static Instructions version(String version) {
        return ALL.stream().filter(i -> i.version().equals(version)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown instructions " + version));
    }
}
