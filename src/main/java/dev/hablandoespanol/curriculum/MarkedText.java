package dev.hablandoespanol.curriculum;

import java.util.ArrayList;
import java.util.List;

/** Text with highlighted parts, written in content files as {@code "Ayer *hablé* con Ana."}. */
public record MarkedText(List<Part> parts) {

    public record Part(String text, boolean highlighted) {
    }

    public MarkedText {
        parts = List.copyOf(parts);
    }

    /** @throws IllegalArgumentException if an asterisk has no pair */
    public static MarkedText parse(String source) {
        String[] pieces = source.split("\\*", -1);
        if (pieces.length % 2 == 0) {
            throw new IllegalArgumentException("unpaired * in: " + source);
        }
        List<Part> parts = new ArrayList<>();
        for (int i = 0; i < pieces.length; i++) {
            if (!pieces[i].isEmpty()) {
                parts.add(new Part(pieces[i], i % 2 == 1));
            }
        }
        return new MarkedText(parts);
    }

    /** The highlighted parts, in order. */
    public List<String> highlights() {
        return parts.stream().filter(Part::highlighted).map(Part::text).toList();
    }

    /** The text without markup. */
    public String plain() {
        return String.join("", parts.stream().map(Part::text).toList());
    }
}
