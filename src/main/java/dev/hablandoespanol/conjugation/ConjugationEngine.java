package dev.hablandoespanol.conjugation;

import dev.hablandoespanol.conjugation.internal.Conjugator;
import dev.hablandoespanol.conjugation.internal.FormIndex;
import dev.hablandoespanol.conjugation.internal.FormTable;
import dev.hablandoespanol.conjugation.internal.InfinitiveParser;
import dev.hablandoespanol.conjugation.internal.ParsedVerb;
import dev.hablandoespanol.conjugation.internal.Pronominal;
import dev.hablandoespanol.conjugation.internal.VerbCatalog;
import dev.hablandoespanol.conjugation.internal.VerbEntry;

import java.util.List;

/**
 * Deterministic conjugation of Spanish verbs: Castilian norm, 2010 RAE orthography, every tense and mood
 * needed up to DELE B2, {@code vosotros} included.
 * <p>
 * Thread-safe. Plain Java: usable with or without Spring.
 */
public final class ConjugationEngine {

    private final VerbCatalog catalog;
    private final Conjugator conjugator;
    /** Built on first use: it conjugates every verb of the catalog. */
    private volatile FormIndex index;

    /** An engine backed by the built-in verb catalog. */
    public ConjugationEngine() {
        this(VerbCatalog.loadDefault());
    }

    ConjugationEngine(VerbCatalog catalog) {
        this.catalog = catalog;
        this.conjugator = new Conjugator(catalog);
    }

    /**
     * The complete paradigm of a verb.
     *
     * @param infinitive a Spanish infinitive, optionally pronominal ({@code levantarse})
     * @throws InvalidInfinitiveException if the input is not an infinitive
     */
    public Paradigm paradigm(String infinitive) {
        ParsedVerb verb = InfinitiveParser.parse(infinitive);
        boolean known = catalog.contains(verb.base());
        return paradigm(verb, catalog.find(verb.base()).orElseGet(() -> VerbEntry.regular(verb.base())), known);
    }

    private Paradigm paradigm(ParsedVerb verb, VerbEntry entry, boolean known) {
        FormTable table = conjugator.conjugate(verb, entry);
        if (verb.pronominal()) {
            Pronominal.decorate(table, verb);
        }
        return new Paradigm(verb.requested(), table.gerund(), table.participle(), known, table.toForms());
    }

    /** One form of a verb. */
    public ConjugatedForm form(String infinitive, Tense tense, Person person) {
        return paradigm(infinitive).form(tense, person);
    }

    /** Whether the verb (without {@code -se}) is in the catalog. */
    public boolean knows(String infinitive) {
        return catalog.contains(InfinitiveParser.parse(infinitive).base());
    }

    /**
     * Every verb of the catalog, tense and person that a written form can stand for, ignoring letter case. Compound
     * forms are looked up whole ("he escrito"). Forms with an attached pronoun ("dime") are not found.
     */
    public List<RecognisedForm> recognise(String form) {
        return index().recognise(form);
    }

    /**
     * The irregular verbs for which a word would be right if they were regular ("dormieron"). Empty for real verb
     * forms and for other known Spanish words. The result is a hint: the list of other words is not complete.
     */
    public List<RegularisedForm> regularised(String word) {
        return index().regularised(word);
    }

    private FormIndex index() {
        FormIndex result = index;
        if (result == null) {
            synchronized (this) {
                result = index;
                if (result == null) {
                    result = new FormIndex(catalog.infinitives(), this::paradigm, v -> {
                        ParsedVerb verb = InfinitiveParser.parse(v);
                        return paradigm(verb, VerbEntry.regular(verb.base()), true);
                    });
                    index = result;
                }
            }
        }
        return result;
    }
}
