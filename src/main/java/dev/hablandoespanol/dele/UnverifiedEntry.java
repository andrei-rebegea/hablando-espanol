package dev.hablandoespanol.dele;

/**
 * An entry of the exam structure that was not checked against an official document.
 *
 * @param path   which entry, for example {@code B1}, {@code B1.P2} or {@code B1.P2.T3}
 * @param source where the entry was taken from instead
 */
public record UnverifiedEntry(String path, Provenance source) {
}
