package dev.hablandoespanol.conjugation.internal;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerbCatalogTest {

    private static VerbCatalog parse(String yaml) {
        return VerbCatalog.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void loadsTheDefaultCatalog() {
        VerbCatalog catalog = VerbCatalog.loadDefault();
        assertThat(catalog.contains("haber")).isTrue();
        assertThat(catalog.find("tener")).hasValueSatisfying(tener -> {
            assertThat(tener.stemChange()).isEqualTo(StemChange.E_IE);
            assertThat(tener.yo()).isEqualTo("tengo");
            assertThat(tener.preterite()).isEqualTo("tuv");
        });
    }

    @Test
    void verbWithoutAttributesIsRegular() {
        VerbCatalog catalog = parse("hablar:\n");
        assertThat(catalog.find("hablar")).contains(VerbEntry.regular("hablar"));
    }

    @Test
    void readsExplicitForms() {
        VerbCatalog catalog = parse("ir:\n  forms:\n    imperative_affirmative: [~, ~, ~, vamos, ~, ~]\n");
        VerbEntry ir = catalog.find("ir").orElseThrow();
        assertThat(ir.override(dev.hablandoespanol.conjugation.Tense.IMPERATIVE_AFFIRMATIVE,
                dev.hablandoespanol.conjugation.Person.NOSOTROS)).contains("vamos");
        assertThat(ir.override(dev.hablandoespanol.conjugation.Tense.IMPERATIVE_AFFIRMATIVE,
                dev.hablandoespanol.conjugation.Person.TU)).isEmpty();
    }

    @Test
    void rejectsUnknownAttributes() {
        assertThatThrownBy(() -> parse("hablar:\n  stme: e>ie\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown attribute 'stme'");
    }

    @Test
    void rejectsWrongNumberOfForms() {
        assertThatThrownBy(() -> parse("ser:\n  forms:\n    preterite: [fui, fuiste]\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must list 6 forms");
    }

    @Test
    void rejectsUnknownModel() {
        assertThatThrownBy(() -> parse("mantener:\n  model: tener\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("model 'tener' is not in the catalog");
    }
}
