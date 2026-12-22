package dev.hablandoespanol.dele;

import java.util.Objects;

/**
 * Where an entry of the exam structure comes from, and whether it was checked against an official
 * Instituto Cervantes document.
 *
 * @param source   a short human-readable description of the source
 * @param url      the source's address, or an empty string
 * @param verified true when checked against an official Instituto Cervantes document
 */
public record Provenance(String source, String url, boolean verified) {
    public Provenance {
        Objects.requireNonNull(source);
        Objects.requireNonNull(url);
    }
}
