package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.internal.CurriculumLoader;
import dev.hablandoespanol.dele.DeleStructure;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Loads and validates the curriculum at startup; a broken file fails startup. */
@Configuration(proxyBeanMethods = false)
class CurriculumConfiguration {

    @Bean
    Curriculum curriculum(ConjugationEngine engine, DeleStructure dele) {
        return new CurriculumLoader(engine, dele).loadDefault();
    }
}
