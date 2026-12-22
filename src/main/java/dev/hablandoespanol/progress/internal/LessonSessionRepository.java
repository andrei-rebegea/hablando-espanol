package dev.hablandoespanol.progress.internal;

import dev.hablandoespanol.progress.LessonSession;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

import java.util.List;

public interface LessonSessionRepository extends ListCrudRepository<LessonSession, Long> {

    @Query("SELECT * FROM lesson_session WHERE profile_id = :profileId ORDER BY finished_at")
    List<LessonSession> findByProfile(long profileId);

    @Modifying
    @Query("DELETE FROM lesson_session WHERE profile_id = :profileId")
    void deleteByProfile(long profileId);
}
