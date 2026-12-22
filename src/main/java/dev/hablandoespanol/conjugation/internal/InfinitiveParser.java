package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.InvalidInfinitiveException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validates an infinitive and splits it into stem, group and reflexive marker.
 */
public final class InfinitiveParser {

    private static final Pattern INFINITIVE = Pattern.compile("^([a-záéíóúüñ]*)(ar|er|ir|ír)(se)?$");

    private InfinitiveParser() {
    }

    public static ParsedVerb parse(String input) {
        if (input == null) {
            throw new InvalidInfinitiveException("null");
        }
        String normalized = input.strip().toLowerCase(Locale.ROOT);
        var matcher = INFINITIVE.matcher(normalized);
        if (!matcher.matches()) {
            throw new InvalidInfinitiveException(input);
        }
        String stem = matcher.group(1);
        String ending = matcher.group(2);
        boolean pronominal = matcher.group(3) != null;
        if (stem.isEmpty() && !ending.equals("ir")) {
            // "ar", "er" and "ír" on their own are not verbs; "ir" is.
            throw new InvalidInfinitiveException(input);
        }
        VerbGroup group = switch (ending) {
            case "ar" -> VerbGroup.AR;
            case "er" -> VerbGroup.ER;
            default -> VerbGroup.IR;
        };
        return new ParsedVerb(normalized, stem + ending, stem, group, pronominal);
    }
}
