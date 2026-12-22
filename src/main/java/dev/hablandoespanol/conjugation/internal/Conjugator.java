package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.FormVariant;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.conjugation.VariantKind;
import dev.hablandoespanol.conjugation.internal.VerbEntry.VerbClass;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static dev.hablandoespanol.conjugation.Person.EL;
import static dev.hablandoespanol.conjugation.Person.ELLOS;
import static dev.hablandoespanol.conjugation.Person.NOSOTROS;
import static dev.hablandoespanol.conjugation.Person.TU;
import static dev.hablandoespanol.conjugation.Person.VOSOTROS;
import static dev.hablandoespanol.conjugation.Person.YO;

/**
 * Produces the bare (non-pronominal) forms of a verb from the regular rules and its catalog entry.
 */
public final class Conjugator {

    /** Persons whose present-tense forms stress the stem: pienso, piensas, piensa, piensan. */
    private static final Set<Person> STRESSED_STEM = EnumSet.of(YO, TU, EL, ELLOS);

    private final VerbCatalog catalog;

    public Conjugator(VerbCatalog catalog) {
        this.catalog = catalog;
    }

    /** All bare forms of a verb. The entry may be a plain regular entry for verbs not in the catalog. */
    public FormTable conjugate(ParsedVerb verb, VerbEntry entry) {
        FormTable table = entry.model() != null ? fromModel(verb, entry) : fromRules(verb, entry);
        applyOverrides(table, entry);
        table.mapAll(Conjugator::normalizeWords);
        return table;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Verbs built on a model: mantener = man + tener

    private FormTable fromModel(ParsedVerb verb, VerbEntry entry) {
        VerbEntry modelEntry = catalog.find(entry.model()).orElseThrow();
        ParsedVerb modelVerb = InfinitiveParser.parse(modelEntry.infinitive());
        FormTable table = conjugate(modelVerb, modelEntry);

        int common = commonSuffixLength(verb.base(), modelVerb.base());
        String prefix = verb.base().substring(0, verb.base().length() - common);
        int strip = modelVerb.base().length() - common;
        String modelStart = modelVerb.base().substring(0, strip);

        table.mapAll(text -> prefixLastWord(text, prefix, strip, modelStart, entry));
        // Attributes the derived verb sets itself replace the model's: bendecir has a regular future.
        if (entry.future() != null) {
            fillFuture(table, entry.future());
        }
        if (entry.participle() != null) {
            table.participle(entry.participle());
            fillCompound(table);
        }
        if (entry.imperativeTu() != null) {
            table.set(Tense.IMPERATIVE_AFFIRMATIVE, TU, entry.imperativeTu());
        }
        if (entry.gerund() != null) {
            table.gerund(entry.gerund());
        }
        return table;
    }

    private static String prefixLastWord(String text, String prefix, int strip, String modelStart, VerbEntry e) {
        int space = text.lastIndexOf(' ');
        String head = text.substring(0, space + 1);
        String word = text.substring(space + 1);
        if (!word.startsWith(modelStart)) {
            throw new IllegalStateException(e.infinitive() + ": model form '" + word + "' does not start with '"
                    + modelStart + "'");
        }
        int stressed = Accentuation.stressedVowelIndex(word) - strip + prefix.length();
        String joined = prefix + word.substring(strip);
        return head + Accentuation.reaccent(joined, stressed);
    }

    private static int commonSuffixLength(String a, String b) {
        int n = 0;
        while (n < a.length() && n < b.length()
                && a.charAt(a.length() - 1 - n) == b.charAt(b.length() - 1 - n)) {
            n++;
        }
        return n;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Verbs built from the rules

    private FormTable fromRules(ParsedVerb verb, VerbEntry entry) {
        FormTable t = new Rules(verb, entry).simpleTenses();
        fillImperative(t, verb, entry);
        fillCompound(t);
        return t;
    }

    private static void applyOverride(FormTable t, VerbEntry entry, Tense tense) {
        for (Person p : Person.values()) {
            entry.override(tense, p).ifPresent(text -> t.set(tense, p, text));
        }
    }

    private static void applyOverrides(FormTable t, VerbEntry entry) {
        for (Tense tense : entry.forms().keySet()) {
            applyOverride(t, entry, tense);
        }
    }

    private static void fillFuture(FormTable t, String stem) {
        List<String> future = Endings.future();
        List<String> conditional = Endings.conditional();
        for (Person p : Person.values()) {
            t.set(Tense.FUTURE, p, stem + future.get(p.index()));
            t.set(Tense.CONDITIONAL, p, stem + conditional.get(p.index()));
        }
    }

    /** The imperfect subjunctive comes from the third-person plural preterite: tuvieron -> tuviera, tuviese. */
    private static void fillImperfectSubjunctive(FormTable t) {
        String ellos = t.text(Tense.PRETERITE, ELLOS);
        if (!ellos.endsWith("ron")) {
            throw new IllegalStateException("Unexpected preterite form '" + ellos + "'");
        }
        String base = ellos.substring(0, ellos.length() - 3);
        String stressedBase = markLastVowel(base);
        String[] ra = {"ra", "ras", "ra", "ramos", "rais", "ran"};
        String[] se = {"se", "ses", "se", "semos", "seis", "sen"};
        for (Person p : Person.values()) {
            String b = p == NOSOTROS ? stressedBase : base;
            t.set(Tense.IMPERFECT_SUBJUNCTIVE, p, List.of(
                    new FormVariant(b + ra[p.index()], VariantKind.RA),
                    new FormVariant(b + se[p.index()], VariantKind.SE)));
        }
    }

    private static void fillImperative(FormTable t, ParsedVerb verb, VerbEntry entry) {
        t.none(Tense.IMPERATIVE_AFFIRMATIVE, YO);
        t.none(Tense.IMPERATIVE_NEGATIVE, YO);
        t.set(Tense.IMPERATIVE_AFFIRMATIVE, TU,
                entry.imperativeTu() != null ? entry.imperativeTu() : t.text(Tense.PRESENT_INDICATIVE, EL));
        t.set(Tense.IMPERATIVE_AFFIRMATIVE, VOSOTROS, verb.base().substring(0, verb.base().length() - 1) + "d");
        for (Person p : List.of(EL, NOSOTROS, ELLOS)) {
            t.set(Tense.IMPERATIVE_AFFIRMATIVE, p, t.text(Tense.PRESENT_SUBJUNCTIVE, p));
        }
        for (Person p : List.of(TU, EL, NOSOTROS, VOSOTROS, ELLOS)) {
            t.set(Tense.IMPERATIVE_NEGATIVE, p, "no " + t.text(Tense.PRESENT_SUBJUNCTIVE, p));
        }
    }

    /** Compound tenses: haber + participle. */
    private void fillCompound(FormTable t) {
        FormTable haber = haber();
        String participle = t.participle();
        fillCompound(t, haber, Tense.PRESENT_PERFECT, Tense.PRESENT_INDICATIVE, participle);
        fillCompound(t, haber, Tense.PLUPERFECT, Tense.IMPERFECT, participle);
        fillCompound(t, haber, Tense.FUTURE_PERFECT, Tense.FUTURE, participle);
        fillCompound(t, haber, Tense.CONDITIONAL_PERFECT, Tense.CONDITIONAL, participle);
        fillCompound(t, haber, Tense.PRESENT_PERFECT_SUBJUNCTIVE, Tense.PRESENT_SUBJUNCTIVE, participle);
        fillCompound(t, haber, Tense.PLUPERFECT_SUBJUNCTIVE, Tense.IMPERFECT_SUBJUNCTIVE, participle);
    }

    private static void fillCompound(FormTable t, FormTable haber, Tense compound, Tense auxiliary, String part) {
        for (Person p : Person.values()) {
            List<FormVariant> variants = new ArrayList<>();
            for (FormVariant aux : haber.get(auxiliary, p)) {
                variants.add(new FormVariant(aux.text() + " " + part, aux.kind()));
            }
            t.set(compound, p, variants);
        }
    }

    private FormTable haberTable;

    private FormTable haber() {
        if (haberTable == null) {
            VerbEntry entry = catalog.find("haber")
                    .orElseThrow(() -> new IllegalStateException("The catalog must define 'haber'"));
            // Only the simple tenses of haber are needed, so its own compound tenses are not built.
            FormTable t = new Rules(InfinitiveParser.parse("haber"), entry).simpleTenses();
            applyOverrides(t, entry);
            t.mapAll(Conjugator::normalizeWords);
            haberTable = t;
        }
        return haberTable;
    }

    private static String normalizeWords(String text) {
        if (text == null) {
            return null;
        }
        String[] words = text.split(" ");
        for (int i = 0; i < words.length; i++) {
            words[i] = Accentuation.normalizeMonosyllable(words[i]);
        }
        return String.join(" ", words);
    }

    static String markLastVowel(String s) {
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if ("aeiou".indexOf(c) >= 0) {
                return s.substring(0, i) + Accentuation.mark(c) + s.substring(i + 1);
            }
        }
        return s;
    }

    // ---------------------------------------------------------------------------------------------------------

    /** Rules for the simple tenses of one verb. */
    private static final class Rules {

        private final ParsedVerb verb;
        private final VerbEntry entry;
        private final VerbGroup group;
        private final String stem;
        private final boolean uir;

        Rules(ParsedVerb verb, VerbEntry entry) {
            this.verb = verb;
            this.entry = entry;
            this.group = verb.group();
            this.stem = verb.stem();
            this.uir = entry.verbClass() == VerbClass.UIR;
        }

        FormTable simpleTenses() {
            FormTable t = new FormTable();
            for (Person p : Person.values()) {
                t.set(Tense.PRESENT_INDICATIVE, p, presentIndicative(p));
                t.set(Tense.PRESENT_SUBJUNCTIVE, p, presentSubjunctive(p));
                t.set(Tense.PRETERITE, p, preterite(p));
                t.set(Tense.IMPERFECT, p, imperfect(p));
            }
            for (Tense tense : List.of(Tense.PRESENT_INDICATIVE, Tense.PRESENT_SUBJUNCTIVE, Tense.PRETERITE,
                    Tense.IMPERFECT)) {
                applyOverride(t, entry, tense);
            }
            fillFuture(t, entry.future() != null ? entry.future() : verb.unaccentedBase());
            applyOverride(t, entry, Tense.FUTURE);
            fillImperfectSubjunctive(t);
            t.gerund(entry.gerund() != null ? entry.gerund() : gerund());
            t.participle(entry.participle() != null ? entry.participle() : participle());
            return t;
        }

        String presentIndicative(Person p) {
            if (p == YO) {
                String yo = irregularYo();
                if (yo != null) {
                    return yo;
                }
            }
            boolean stressed = STRESSED_STEM.contains(p);
            String s = stressed ? strongStem() : stem;
            String form = Orthography.join(s, Endings.presentIndicative(group).get(p.index()), group, true, uir);
            return stressed && entry.accentShift() ? markStemVowel(form, s.length()) : form;
        }

        String presentSubjunctive(Person p) {
            String ending = Endings.presentSubjunctive(group).get(p.index());
            if (entry.subjunctiveStem() != null) {
                return Orthography.join(entry.subjunctiveStem(), ending, group, false, false);
            }
            String yo = irregularYo();
            if (yo != null && yo.endsWith("o")) {
                return Orthography.join(yo.substring(0, yo.length() - 1), ending, group, false, false);
            }
            boolean stressed = STRESSED_STEM.contains(p);
            String s = stressed ? strongStem() : weakStem();
            String form = Orthography.join(s, ending, group, true, uir);
            return stressed && entry.accentShift() ? markStemVowel(form, s.length()) : form;
        }

        String preterite(Person p) {
            String strong = strongPreterite();
            if (strong != null) {
                String ending = Endings.strongPreterite().get(p.index());
                if (p == ELLOS && strong.endsWith("j")) {
                    ending = "eron";                                    // dijeron, condujeron
                }
                return Orthography.join(strong, ending, group, true, false);
            }
            String s = (p == EL || p == ELLOS) ? weakStem() : stem;
            return Orthography.join(s, Endings.preterite(group).get(p.index()), group, true, uir);
        }

        String imperfect(Person p) {
            String s = entry.imperfectStem() != null ? entry.imperfectStem() : stem;
            return Orthography.join(s, Endings.imperfect(group).get(p.index()), group, false, false);
        }

        String gerund() {
            return Orthography.join(weakStem(), Endings.gerund(group), group, true, uir);
        }

        String participle() {
            return Orthography.join(stem, Endings.participle(group), group, true, false);
        }

        private String irregularYo() {
            if (entry.yo() != null) {
                return entry.yo();
            }
            if (entry.verbClass() == VerbClass.ZCO || entry.verbClass() == VerbClass.DUCIR) {
                return stem.substring(0, stem.length() - 1) + "zco";          // conoc -> conozco
            }
            return null;
        }

        private String strongPreterite() {
            if (entry.preterite() != null) {
                return entry.preterite();
            }
            if (entry.verbClass() == VerbClass.DUCIR) {
                return stem.substring(0, stem.length() - 1) + "j";            // conduc -> conduj
            }
            return null;
        }

        private String strongStem() {
            return entry.stemChange() == null ? stem : entry.stemChange().strong(stem);
        }

        /** The stem with the weak change of -ir radical-changing verbs (sintió, durmiendo, pidamos). */
        private String weakStem() {
            if (group != VerbGroup.IR || entry.stemChange() == null) {
                return stem;
            }
            return entry.stemChange().weak(stem);
        }

        /** Writes an accent on the last vowel of the stem part of a form: envio -> envío, reuno -> reúno. */
        private static String markStemVowel(String form, int stemLength) {
            for (int i = Math.min(stemLength, form.length()) - 1; i >= 0; i--) {
                char c = form.charAt(i);
                if (c == 'i' || c == 'u') {
                    return form.substring(0, i) + Accentuation.mark(c) + form.substring(i + 1);
                }
                if ("aeoáéó".indexOf(c) >= 0) {
                    break;
                }
            }
            return form;
        }
    }
}
