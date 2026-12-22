package dev.hablandoespanol.conjugation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes the conjugation engine to the other application modules. The engine itself has no Spring
 * dependency.
 */
@Configuration(proxyBeanMethods = false)
class ConjugationConfiguration {

    @Bean
    ConjugationEngine conjugationEngine() {
        return new ConjugationEngine();
    }
}
