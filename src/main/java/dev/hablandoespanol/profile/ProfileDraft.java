package dev.hablandoespanol.profile;

import java.time.LocalDate;

/**
 * The values a user enters to create or edit a profile. Fields may be missing or invalid; the
 * {@link ProfileService} validates them.
 */
public record ProfileDraft(String name, CefrLevel currentLevel, CefrLevel targetLevel, LocalDate targetDate,
                           boolean castilian) {
}
