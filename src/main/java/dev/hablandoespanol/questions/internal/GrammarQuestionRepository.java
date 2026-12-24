package dev.hablandoespanol.questions.internal;

import dev.hablandoespanol.questions.GrammarQuestion;
import org.springframework.data.repository.ListCrudRepository;

import java.util.List;
import java.util.Optional;

public interface GrammarQuestionRepository extends ListCrudRepository<GrammarQuestion, Long> {

    Optional<GrammarQuestion> findByIdAndProfileId(long id, long profileId);

    List<GrammarQuestion> findByProfileIdOrderByAskedAtDescIdDesc(long profileId);
}
