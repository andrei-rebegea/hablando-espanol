package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.Curriculum;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class DrillsConfiguration {

    @Bean
    DrillGenerator drillGenerator(Curriculum curriculum) {
        return new DrillGenerator(curriculum);
    }

    @Bean
    AnswerChecker answerChecker(ConjugationEngine engine) {
        return new AnswerChecker(engine);
    }
}
