package dev.hablandoespanol.conjugation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class NonFiniteFormsTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();

    @ParameterizedTest(name = "{0}: {1}, {2}")
    @CsvSource({
            "hablar, hablando, hablado",
            "comer, comiendo, comido",
            "vivir, viviendo, vivido",
            "leer, leyendo, leído",
            "construir, construyendo, construido",
            "dormir, durmiendo, dormido",
            "decir, diciendo, dicho",
            "ir, yendo, ido",
            "reír, riendo, reído",
            "poder, pudiendo, podido",
            "ver, viendo, visto"
    })
    void gerundAndParticiple(String verb, String gerund, String participle) {
        Paradigm p = ENGINE.paradigm(verb);
        assertThat(p.gerund()).isEqualTo(gerund);
        assertThat(p.participle()).isEqualTo(participle);
    }
}
