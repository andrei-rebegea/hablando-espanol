package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.LessonSentences;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class DrillsConfiguration {

    @Bean
    DrillGenerator drillGenerator(LessonSentences sentences) {
        return new DrillGenerator(sentences);
    }

    @Bean
    AnswerChecker answerChecker(ConjugationEngine engine) {
        return new AnswerChecker(engine);
    }
}
