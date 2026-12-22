package dev.hablandoespanol.progress.internal;

import dev.hablandoespanol.progress.RecordedAnswer;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

import java.util.List;

public interface RecordedAnswerRepository extends ListCrudRepository<RecordedAnswer, Long> {

    @Query("SELECT * FROM drill_answer WHERE profile_id = :profileId ORDER BY answered_at, item_number")
    List<RecordedAnswer> findByProfile(long profileId);

    @Modifying
    @Query("DELETE FROM drill_answer WHERE profile_id = :profileId")
    void deleteByProfile(long profileId);
}
