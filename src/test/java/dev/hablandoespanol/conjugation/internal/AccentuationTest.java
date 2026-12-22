package dev.hablandoespanol.conjugation.internal;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class AccentuationTest {

    @Nested
    class Syllables {

        @ParameterizedTest(name = "{0} has {1} syllable(s)")
        @CsvSource({
                // plain words
                "hablar, 2", "comíamos, 4", "levantándose, 5",
                // diphthongs and triphthongs count as one nucleus
                "piensa, 2", "duermo, 2", "estudiáis, 3", "fiais, 1", "buey, 1",
                // hiatus: two strong vowels, or an accented i/u next to a strong vowel
                "leer, 2", "reír, 2", "oír, 2", "país, 2", "río, 2", "envío, 3", "reúne, 3", "leíste, 3",
                // -uir verbs: ui is a diphthong even with an accent mark
                "huir, 1", "huí, 1", "huis, 1", "construir, 2", "construí, 2", "construyó, 3",
                // silent u in qu / gu
                "que, 1", "busqué, 2", "sigue, 2", "guion, 1", "guio, 1", "averigüe, 4",
                // final y after a vowel is a vowel, otherwise a consonant
                "hoy, 1", "estoy, 2", "leyó, 2", "yo, 1",
                // monosyllables of the 2010 rules
                "rio, 1", "fie, 1", "fio, 1", "crie, 1", "dio, 1", "vio, 1", "fui, 1"
        })
        void countsSyllables(String word, int expected) {
            assertThat(Accentuation.syllableCount(word)).isEqualTo(expected);
        }
    }

    @Nested
    class Stress {

        @ParameterizedTest(name = "stressed vowel of {0} is at {1}")
        @CsvSource({
                "hablo, 1", "hablan, 1", "hablar, 4", "habló, 4", "levanta, 3", "levantad, 6",
                "durmiendo, 5", "estoy, 3", "piensa, 2", "sentaos, 4", "vamos, 1"
        })
        void findsStressedVowel(String word, int expected) {
            assertThat(Accentuation.stressedVowelIndex(word)).isEqualTo(expected);
        }
    }

    @Nested
    class Marks {

        @Test
        void monosyllablesLoseTheirAccent() {
            assertThat(Accentuation.normalizeMonosyllable("rió")).isEqualTo("rio");
            assertThat(Accentuation.normalizeMonosyllable("fié")).isEqualTo("fie");
            assertThat(Accentuation.normalizeMonosyllable("guión")).isEqualTo("guion");
            assertThat(Accentuation.normalizeMonosyllable("huís")).isEqualTo("huis");
            assertThat(Accentuation.normalizeMonosyllable("fiáis")).isEqualTo("fiais");
        }

        @Test
        void diacriticMonosyllablesAndPolysyllablesKeepTheirAccent() {
            assertThat(Accentuation.normalizeMonosyllable("dé")).isEqualTo("dé");
            assertThat(Accentuation.normalizeMonosyllable("sé")).isEqualTo("sé");
            assertThat(Accentuation.normalizeMonosyllable("oí")).isEqualTo("oí");
            assertThat(Accentuation.normalizeMonosyllable("leí")).isEqualTo("leí");
            assertThat(Accentuation.normalizeMonosyllable("habló")).isEqualTo("habló");
        }

        @ParameterizedTest(name = "{0} + {2} (drop {1}) = {3}")
        @CsvSource({
                "levanta, 0, te, levántate",
                "levantando, 0, se, levantándose",
                "levante, 0, se, levántese",
                "levanten, 0, se, levántense",
                "sentad, 1, os, sentaos",
                "sentemos, 1, nos, sentémonos",
                "vestid, 1, os, vestíos",
                "poned, 1, os, poneos",
                "id, 0, os, idos",
                "pon, 0, te, ponte",
                "durmiendo, 0, se, durmiéndose",
                "vamos, 1, nos, vámonos",
                "dame, 0, lo, dámelo"
        })
        void enclitics(String word, int drop, String suffix, String expected) {
            assertThat(Accentuation.append(word, drop, suffix)).isEqualTo(expected);
        }

        @ParameterizedTest(name = "{0} + {1} = {2}")
        @CsvSource({
                "man, ten, mantén", "com, pon, compón", "des, haz, deshaz", "con, ven, convén",
                "pre, ves, prevés", "pre, veis, prevéis", "pre, vio, previó", "pre, vi, preví",
                "son, rio, sonrió", "man, tuvo, mantuvo", "pro, pongo, propongo"
        })
        void prefixesKeepTheStress(String prefix, String word, String expected) {
            assertThat(Accentuation.prefix(prefix, word)).isEqualTo(expected);
        }

        @Test
        void reaccentMovesTheMark() {
            assertThat(Accentuation.reaccent("envio", 3)).isEqualTo("envío");
            assertThat(Accentuation.reaccent("habló", 1)).isEqualTo("hablo");
            assertThat(Accentuation.reaccent("comiamos", 3)).isEqualTo("comíamos");
        }
    }
}
