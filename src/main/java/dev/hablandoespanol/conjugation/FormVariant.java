package dev.hablandoespanol.conjugation;

import java.util.Objects;

/**
 * One spelling of a conjugated form, e.g. {@code hablarais} tagged {@link VariantKind#RA}.
 *
 * @param text the form exactly as written, including pronouns and the negation where they belong
 *             ({@code "me levanto"}, {@code "no habléis"})
 * @param kind which variant this is
 */
public record FormVariant(String text, VariantKind kind) {

    public FormVariant {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(kind, "kind");
        if (text.isBlank()) {
            throw new IllegalArgumentException("A form variant must not be blank");
        }
    }
}
