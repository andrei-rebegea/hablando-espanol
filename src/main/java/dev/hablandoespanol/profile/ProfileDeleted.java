package dev.hablandoespanol.profile;

/**
 * Published after a profile was deleted. Rows that reference the profile in the database are deleted with it
 * ({@code ON DELETE CASCADE}); modules that keep other data about the profile listen to this event.
 */
public record ProfileDeleted(long profileId) {
}
