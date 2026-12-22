package dev.hablandoespanol.profile;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.profile.internal.ProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.PublishedEvents;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Scenarios of the learner-profiles spec at service level, against PostgreSQL. */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class ProfileServiceTest {

    private static final LocalDate END_2027 = LocalDate.of(2027, 12, 31);

    @Autowired
    ProfileService service;

    @Autowired
    ProfileRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private static ProfileDraft draft(String name, CefrLevel current, CefrLevel target) {
        return new ProfileDraft(name, current, target, END_2027, true);
    }

    @Test
    void profileWithDefaults() {
        Profile saved = service.create(draft("Andrei", CefrLevel.A2, CefrLevel.B2));
        Profile loaded = repository.findById(saved.id()).orElseThrow();
        assertThat(loaded.name()).isEqualTo("Andrei");
        assertThat(loaded.currentLevel()).isEqualTo(CefrLevel.A2);
        assertThat(loaded.targetLevel()).isEqualTo(CefrLevel.B2);
        assertThat(loaded.targetDate()).isEqualTo(END_2027);
        assertThat(loaded.castilian()).isTrue();
        assertThat(loaded.createdAt()).isNotNull();
    }

    @Test
    void targetNotAboveCurrentLevel() {
        assertThatThrownBy(() -> service.create(draft("Andrei", CefrLevel.B1, CefrLevel.B1)))
                .isInstanceOfSatisfying(ProfileValidationException.class, e -> assertThat(e.errors())
                        .containsExactly(new ProfileError("targetLevel", "profile.targetLevel.notAbove")));
        assertThat(repository.count()).isZero();
    }

    @Test
    void targetDateInThePast() {
        var draft = new ProfileDraft("Andrei", CefrLevel.A2, CefrLevel.B2, LocalDate.now().minusDays(1), true);
        assertThatThrownBy(() -> service.create(draft))
                .isInstanceOfSatisfying(ProfileValidationException.class, e -> assertThat(e.errors())
                        .containsExactly(new ProfileError("targetDate", "profile.targetDate.notFuture")));
        var todayDraft = new ProfileDraft("Andrei", CefrLevel.A2, CefrLevel.B2, LocalDate.now(), true);
        assertThat(service.validate(todayDraft, null)).extracting(ProfileError::code)
                .containsExactly("profile.targetDate.notFuture");
    }

    @Test
    void duplicateName() {
        service.create(draft("Andrei", CefrLevel.A2, CefrLevel.B2));
        assertThatThrownBy(() -> service.create(draft(" andrei ", CefrLevel.A1, CefrLevel.B1)))
                .isInstanceOfSatisfying(ProfileValidationException.class, e -> assertThat(e.errors())
                        .containsExactly(new ProfileError("name", "profile.name.taken")));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void emptyNameAndInvalidLevels() {
        assertThat(service.validate(new ProfileDraft("  ", CefrLevel.C1, CefrLevel.A2, null, true), null))
                .extracting(ProfileError::code)
                .containsExactly("profile.name.required", "profile.currentLevel.invalid",
                        "profile.targetLevel.invalid", "profile.targetDate.required");
    }

    @Test
    void namesAreStoredWithoutSurroundingSpaces() {
        assertThat(service.create(draft("  Maria ", CefrLevel.A1, CefrLevel.B1)).name()).isEqualTo("Maria");
    }

    @Test
    void raisingTheCurrentLevel() {
        Profile andrei = service.create(draft("Andrei", CefrLevel.A2, CefrLevel.B2));
        Profile updated = service.update(andrei.id(), draft("Andrei", CefrLevel.B1, CefrLevel.B2));
        assertThat(updated.id()).isEqualTo(andrei.id());
        assertThat(repository.findById(andrei.id()).orElseThrow().currentLevel()).isEqualTo(CefrLevel.B1);
        assertThat(updated.createdAt()).isEqualTo(andrei.createdAt());
        // Progress kept: checked again with recorded progress in the progress module tests.
    }

    @Test
    void editingKeepsTheOwnNameAvailable() {
        Profile andrei = service.create(draft("Andrei", CefrLevel.A2, CefrLevel.B2));
        assertThat(service.update(andrei.id(), draft("ANDREI", CefrLevel.A2, CefrLevel.C1)).name()).isEqualTo("ANDREI");
    }

    @Test
    void deletingOneOfTwoProfiles(PublishedEvents events) {
        Profile andrei = service.create(draft("Andrei", CefrLevel.A2, CefrLevel.B2));
        Profile maria = service.create(draft("Maria", CefrLevel.A1, CefrLevel.B1));
        service.delete(maria.id());
        assertThat(repository.findById(maria.id())).isEmpty();
        assertThat(repository.findById(andrei.id())).contains(andrei);
        assertThat(events.ofType(ProfileDeleted.class).matching(e -> e.profileId() == maria.id())).hasSize(1);
    }

    @Test
    void deletingAnUnknownProfile() {
        assertThatThrownBy(() -> service.delete(999_999)).isInstanceOf(ProfileNotFoundException.class);
    }

    @Test
    void profilesAreListedByName() {
        service.create(draft("maria", CefrLevel.A1, CefrLevel.B1));
        service.create(draft("Andrei", CefrLevel.A2, CefrLevel.B2));
        assertThat(service.all()).extracting(Profile::name).containsExactly("Andrei", "maria");
    }
}
