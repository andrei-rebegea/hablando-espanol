package dev.hablandoespanol.profile;

/**
 * A validation error of a profile draft.
 *
 * @param field the draft field it is about ({@code name}, {@code currentLevel}, {@code targetLevel},
 *              {@code targetDate})
 * @param code  a message key in the localization files, for example {@code profile.name.taken}
 */
public record ProfileError(String field, String code) {
}
