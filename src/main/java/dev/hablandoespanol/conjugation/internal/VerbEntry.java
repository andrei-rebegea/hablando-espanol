package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What the catalog knows about one verb: its irregularity classes and, for very irregular verbs, explicit
 * forms. A verb with no attributes is a known regular verb.
 *
 * @param infinitive         the base infinitive (without {@code -se})
 * @param model              a verb whose forms this one copies with a prefix ({@code mantener -> tener})
 * @param stemChange         radical vowel change
 * @param verbClass          a shortcut for a family of irregularities
 * @param accentShift        whether the stem i/u carries a written accent when stressed (envío, reúno)
 * @param yo                 irregular {@code yo} form of the present indicative (tengo)
 * @param subjunctiveStem    stem of the present subjunctive when it cannot be taken from the {@code yo} form
 * @param preterite          strong preterite stem (tuv)
 * @param imperfectStem      stem for the imperfect indicative (ve for ver)
 * @param future             irregular future and conditional stem (tendr)
 * @param participle         irregular past participle (hecho)
 * @param gerund             irregular gerund (yendo)
 * @param imperativeTu       irregular affirmative imperative for tú (ten)
 * @param forms              explicit forms by tense, in person order; a {@code null} element keeps the
 *                           generated form
 */
public record VerbEntry(
        String infinitive,
        String model,
        StemChange stemChange,
        VerbClass verbClass,
        boolean accentShift,
        String yo,
        String subjunctiveStem,
        String preterite,
        String imperfectStem,
        String future,
        String participle,
        String gerund,
        String imperativeTu,
        Map<Tense, List<String>> forms) {

    public VerbEntry {
        forms = forms == null ? Map.of() : Map.copyOf(forms);
    }

    /** A known regular verb. */
    public static VerbEntry regular(String infinitive) {
        return new VerbEntry(infinitive, null, null, null, false, null, null, null, null, null, null, null, null,
                Map.of());
    }

    public Optional<String> override(Tense tense, Person person) {
        List<String> list = forms.get(tense);
        return list == null ? Optional.empty() : Optional.ofNullable(list.get(person.index()));
    }

    /** Families of irregular verbs that share a pattern. */
    public enum VerbClass {
        /** conocer: conozco, conozca. */
        ZCO,
        /** conducir: conduzco, conduje, condujeron. */
        DUCIR,
        /** construir: construyo, construyó, construyendo. */
        UIR
    }
}
