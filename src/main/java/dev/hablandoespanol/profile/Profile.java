package dev.hablandoespanol.profile;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.time.LocalDate;

/**
 * A learner profile.
 *
 * @param id           the database id, {@code null} before the profile is saved
 * @param name         the display name, without surrounding spaces
 * @param currentLevel the self-assessed current level (A1 to B2)
 * @param targetLevel  the level the learner wants to reach (B1 to C1, above the current level)
 * @param targetDate   by when the learner wants to reach the target
 * @param castilian    whether the learner practises Castilian Spanish with {@code vosotros}
 * @param createdAt    when the profile was created
 */
@Table("profile")
public record Profile(@Id Long id, String name, CefrLevel currentLevel, CefrLevel targetLevel, LocalDate targetDate,
                      boolean castilian, Instant createdAt) {

    public Profile withId(Long id) {
        return new Profile(id, name, currentLevel, targetLevel, targetDate, castilian, createdAt);
    }

    Profile with(ProfileDraft draft) {
        return new Profile(id, draft.name().strip(), draft.currentLevel(), draft.targetLevel(), draft.targetDate(),
                draft.castilian(), createdAt);
    }
}
