package dev.hablandoespanol.conjugation;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The form of a verb for one tense and person.
 * <p>
 * A form can have several variants (the {@code -ra} and {@code -se} subjunctive forms), or none at all when the
 * form does not exist in Spanish (the imperative for {@code yo}). Use {@link #exists()} to tell the cases apart.
 *
 * @param tense    the tense
 * @param person   the person
 * @param variants the spellings of the form; empty when the form does not exist
 */
public record ConjugatedForm(Tense tense, Person person, List<FormVariant> variants) {

    public ConjugatedForm {
        Objects.requireNonNull(tense, "tense");
        Objects.requireNonNull(person, "person");
        variants = List.copyOf(variants);
    }

    /** A form that does not exist, such as the imperative for {@code yo}. */
    public static ConjugatedForm none(Tense tense, Person person) {
        return new ConjugatedForm(tense, person, List.of());
    }

    /** A form with a single standard spelling. */
    public static ConjugatedForm of(Tense tense, Person person, String text) {
        return new ConjugatedForm(tense, person, List.of(new FormVariant(text, VariantKind.STANDARD)));
    }

    public boolean exists() {
        return !variants.isEmpty();
    }

    /**
     * The main spelling: the standard form, or the {@code -ra} form when there are two.
     *
     * @throws IllegalStateException if the form does not exist
     */
    public String text() {
        if (!exists()) {
            throw new IllegalStateException(
                    "There is no " + tense.spanishName() + " form for " + person.label());
        }
        return variants.getFirst().text();
    }

    /** The spelling of the given kind, if there is one. */
    public Optional<String> variant(VariantKind kind) {
        return variants.stream().filter(v -> v.kind() == kind).map(FormVariant::text).findFirst();
    }

    /** All spellings, in order. */
    public List<String> texts() {
        return variants.stream().map(FormVariant::text).toList();
    }
}
