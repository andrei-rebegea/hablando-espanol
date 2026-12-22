package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.InvalidInfinitiveException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InfinitiveParserTest {

    @Test
    void parsesRegularVerbs() {
        assertThat(InfinitiveParser.parse("hablar"))
                .isEqualTo(new ParsedVerb("hablar", "hablar", "habl", VerbGroup.AR, false));
        assertThat(InfinitiveParser.parse("comer").group()).isEqualTo(VerbGroup.ER);
        assertThat(InfinitiveParser.parse("vivir").group()).isEqualTo(VerbGroup.IR);
    }

    @Test
    void parsesPronominalVerbs() {
        assertThat(InfinitiveParser.parse("levantarse"))
                .isEqualTo(new ParsedVerb("levantarse", "levantar", "levant", VerbGroup.AR, true));
        assertThat(InfinitiveParser.parse("irse"))
                .isEqualTo(new ParsedVerb("irse", "ir", "", VerbGroup.IR, true));
    }

    @Test
    void parsesAccentedIrVerbs() {
        var reir = InfinitiveParser.parse("reír");
        assertThat(reir.stem()).isEqualTo("re");
        assertThat(reir.group()).isEqualTo(VerbGroup.IR);
        assertThat(reir.unaccentedBase()).isEqualTo("reir");
        assertThat(InfinitiveParser.parse("sonreírse").base()).isEqualTo("sonreír");
    }

    @Test
    void normalizesCaseAndWhitespace() {
        assertThat(InfinitiveParser.parse("  Hablar ").requested()).isEqualTo("hablar");
    }

    /** Spec scenario "Invalid input". */
    @Test
    void rejectsNonInfinitive() {
        assertThatThrownBy(() -> InfinitiveParser.parse("casa"))
                .isInstanceOf(InvalidInfinitiveException.class)
                .hasMessageContaining("'casa' is not a Spanish infinitive");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ar", "er", "ír", "habla", "hablo", "comiendo", "123", "hablar2", "to speak"})
    void rejectsOtherInvalidInput(String input) {
        assertThatThrownBy(() -> InfinitiveParser.parse(input)).isInstanceOf(InvalidInfinitiveException.class);
    }
}
