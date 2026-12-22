package dev.hablandoespanol.profile.internal;

import dev.hablandoespanol.profile.Profile;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

import java.util.List;
import java.util.Optional;

public interface ProfileRepository extends ListCrudRepository<Profile, Long> {

    @Query("SELECT * FROM profile WHERE lower(name) = lower(:name)")
    Optional<Profile> findByNameIgnoringCase(String name);

    @Query("SELECT * FROM profile ORDER BY lower(name)")
    List<Profile> findAllByName();
}
