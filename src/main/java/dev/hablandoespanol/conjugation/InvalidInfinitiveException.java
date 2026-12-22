package dev.hablandoespanol.conjugation;

/**
 * Thrown when the input is not a Spanish infinitive.
 */
public class InvalidInfinitiveException extends IllegalArgumentException {

    private final String input;

    public InvalidInfinitiveException(String input) {
        super("'" + input + "' is not a Spanish infinitive (expected a word ending in -ar, -er, -ir or -ír,"
                + " optionally followed by -se)");
        this.input = input;
    }

    public String input() {
        return input;
    }
}
