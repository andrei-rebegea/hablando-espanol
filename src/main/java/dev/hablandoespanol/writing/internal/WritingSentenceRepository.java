package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.writing.WritingSentence;
import org.springframework.data.repository.ListCrudRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface WritingSentenceRepository extends ListCrudRepository<WritingSentence, Long> {

    Optional<WritingSentence> findByIdAndProfileId(long id, long profileId);

    List<WritingSentence> findByProfileIdOrderByWrittenAtDescIdDesc(long profileId);

    List<WritingSentence> findByProfileIdAndLessonIdAndWrittenAtGreaterThanEqualOrderByWrittenAtAscIdAsc(
            long profileId, String lessonId, Instant from);
}
