package dev.hablandoespanol.conjugation.reference;

/**
 * Identifies one compared form: {@code levantarse|PRETERITE|VOSOTROS|STANDARD}, or
 * {@code hablar|GERUND} / {@code hablar|PARTICIPLE} for the non-finite forms.
 */
public record FormKey(String verb, String slot) {

    public static FormKey parse(String text) {
        int bar = text.indexOf('|');
        if (bar < 0) {
            throw new IllegalArgumentException("Expected 'verb|slot', got '" + text + "'");
        }
        return new FormKey(text.substring(0, bar), text.substring(bar + 1));
    }

    @Override
    public String toString() {
        return verb + "|" + slot;
    }
}
