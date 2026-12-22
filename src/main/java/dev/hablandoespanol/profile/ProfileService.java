package dev.hablandoespanol.profile;

import dev.hablandoespanol.profile.internal.ProfileRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Creates, edits, lists and deletes learner profiles. */
@Service
public class ProfileService {

    /** The longest display name accepted. */
    public static final int MAX_NAME_LENGTH = 40;

    private final ProfileRepository profiles;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    ProfileService(ProfileRepository profiles, ApplicationEventPublisher events, Clock clock) {
        this.profiles = profiles;
        this.events = events;
        this.clock = clock;
    }

    /** All profiles, ordered by name. */
    public List<Profile> all() {
        return profiles.findAllByName();
    }

    public boolean anyExists() {
        return profiles.count() > 0;
    }

    public Optional<Profile> find(long id) {
        return profiles.findById(id);
    }

    /**
     * @throws ProfileValidationException when the draft is not valid
     */
    @Transactional
    public Profile create(ProfileDraft draft) {
        check(draft, null);
        // PostgreSQL keeps microseconds; truncating keeps the saved and the returned profile equal.
        Profile profile = new Profile(null, null, null, null, null, true,
                clock.instant().truncatedTo(ChronoUnit.MICROS)).with(draft);
        return profiles.save(profile);
    }

    /**
     * Changes a profile's values; its recorded progress is kept.
     *
     * @throws ProfileValidationException when the draft is not valid
     * @throws ProfileNotFoundException   when the profile does not exist
     */
    @Transactional
    public Profile update(long id, ProfileDraft draft) {
        Profile existing = profiles.findById(id).orElseThrow(() -> new ProfileNotFoundException(id));
        check(draft, id);
        return profiles.save(existing.with(draft));
    }

    /**
     * Deletes a profile and, through the database, everything recorded for it. Publishes {@link ProfileDeleted}.
     *
     * @throws ProfileNotFoundException when the profile does not exist
     */
    @Transactional
    public void delete(long id) {
        if (!profiles.existsById(id)) {
            throw new ProfileNotFoundException(id);
        }
        profiles.deleteById(id);
        events.publishEvent(new ProfileDeleted(id));
    }

    /** The validation errors of a draft; empty when it is valid. {@code selfId} is the edited profile, if any. */
    public List<ProfileError> validate(ProfileDraft draft, Long selfId) {
        List<ProfileError> errors = new ArrayList<>();
        String name = draft.name() == null ? "" : draft.name().strip();
        if (name.isEmpty()) {
            errors.add(new ProfileError("name", "profile.name.required"));
        } else if (name.length() > MAX_NAME_LENGTH) {
            errors.add(new ProfileError("name", "profile.name.tooLong"));
        } else {
            profiles.findByNameIgnoringCase(name)
                    .filter(other -> !other.id().equals(selfId))
                    .ifPresent(other -> errors.add(new ProfileError("name", "profile.name.taken")));
        }
        if (draft.currentLevel() == null) {
            errors.add(new ProfileError("currentLevel", "profile.currentLevel.required"));
        } else if (!draft.currentLevel().allowedAsCurrent()) {
            errors.add(new ProfileError("currentLevel", "profile.currentLevel.invalid"));
        }
        if (draft.targetLevel() == null) {
            errors.add(new ProfileError("targetLevel", "profile.targetLevel.required"));
        } else if (!draft.targetLevel().allowedAsTarget()) {
            errors.add(new ProfileError("targetLevel", "profile.targetLevel.invalid"));
        } else if (draft.currentLevel() != null && !draft.targetLevel().isAbove(draft.currentLevel())) {
            errors.add(new ProfileError("targetLevel", "profile.targetLevel.notAbove"));
        }
        LocalDate today = LocalDate.now(clock);
        if (draft.targetDate() == null) {
            errors.add(new ProfileError("targetDate", "profile.targetDate.required"));
        } else if (!draft.targetDate().isAfter(today)) {
            errors.add(new ProfileError("targetDate", "profile.targetDate.notFuture"));
        }
        return errors;
    }

    private void check(ProfileDraft draft, Long selfId) {
        List<ProfileError> errors = validate(draft, selfId);
        if (!errors.isEmpty()) {
            throw new ProfileValidationException(errors);
        }
    }
}
