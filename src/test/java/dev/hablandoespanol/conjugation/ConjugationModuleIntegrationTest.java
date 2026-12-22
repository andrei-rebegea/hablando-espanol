package dev.hablandoespanol.conjugation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Bootstraps the conjugation module on its own and uses the engine bean.
 */
@ApplicationModuleTest
class ConjugationModuleIntegrationTest {

    @Autowired
    ConjugationEngine engine;

    @Test
    void engineBeanConjugates() {
        assertThat(engine.form("ir", Tense.PRETERITE, Person.VOSOTROS).text()).isEqualTo("fuisteis");
    }
}
