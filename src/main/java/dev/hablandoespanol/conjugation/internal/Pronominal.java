package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

/**
 * Adds reflexive pronouns to the bare forms of a pronominal verb.
 * <p>
 * Conjugated forms, compound tenses and the negative imperative take the pronoun before the verb
 * ({@code me levanto}, {@code me he levantado}, {@code no te levantes}). The affirmative imperative and the
 * gerund take it attached at the end, with a written accent where needed ({@code levántate},
 * {@code levantándose}).
 */
public final class Pronominal {

    private Pronominal() {
    }

    static String pronoun(Person person) {
        return switch (person) {
            case YO -> "me";
            case TU -> "te";
            case EL, ELLOS -> "se";
            case NOSOTROS -> "nos";
            case VOSOTROS -> "os";
        };
    }

    public static void decorate(FormTable table, ParsedVerb verb) {
        for (Tense tense : Tense.values()) {
            for (Person person : Person.values()) {
                String pronoun = pronoun(person);
                switch (tense) {
                    case IMPERATIVE_AFFIRMATIVE -> table.mapForm(tense, person, f -> enclitic(f, person, verb));
                    case IMPERATIVE_NEGATIVE ->
                            table.mapForm(tense, person, f -> "no " + pronoun + " " + f.substring("no ".length()));
                    default -> table.mapForm(tense, person, f -> pronoun + " " + f);
                }
            }
        }
        table.gerund(Accentuation.append(table.gerund(), 0, "se"));
    }

    private static String enclitic(String form, Person person, ParsedVerb verb) {
        return switch (person) {
            // sentemos + nos -> sentémonos
            case NOSOTROS -> Accentuation.append(form, form.endsWith("s") ? 1 : 0, "nos");
            // sentad + os -> sentaos, but id + os -> idos
            case VOSOTROS -> verb.base().equals("ir")
                    ? Accentuation.append(form, 0, "os")
                    : Accentuation.append(form, form.endsWith("d") ? 1 : 0, "os");
            default -> Accentuation.append(form, 0, pronoun(person));
        };
    }
}
