package dev.hablandoespanol.conjugation.internal;

import java.util.List;

/**
 * Regular endings, in person order yo, tú, él, nosotros, vosotros, ellos.
 */
final class Endings {

    private Endings() {
    }

    static List<String> presentIndicative(VerbGroup group) {
        return switch (group) {
            case AR -> List.of("o", "as", "a", "amos", "áis", "an");
            case ER -> List.of("o", "es", "e", "emos", "éis", "en");
            case IR -> List.of("o", "es", "e", "imos", "ís", "en");
        };
    }

    static List<String> presentSubjunctive(VerbGroup group) {
        return switch (group) {
            case AR -> List.of("e", "es", "e", "emos", "éis", "en");
            case ER, IR -> List.of("a", "as", "a", "amos", "áis", "an");
        };
    }

    static List<String> preterite(VerbGroup group) {
        return switch (group) {
            case AR -> List.of("é", "aste", "ó", "amos", "asteis", "aron");
            case ER, IR -> List.of("í", "iste", "ió", "imos", "isteis", "ieron");
        };
    }

    /** Endings of strong (irregular-stem) preterites: tuve, tuviste, tuvo, ... */
    static List<String> strongPreterite() {
        return List.of("e", "iste", "o", "imos", "isteis", "ieron");
    }

    static List<String> imperfect(VerbGroup group) {
        return switch (group) {
            case AR -> List.of("aba", "abas", "aba", "ábamos", "abais", "aban");
            case ER, IR -> List.of("ía", "ías", "ía", "íamos", "íais", "ían");
        };
    }

    /** Future endings, added to the future stem (the infinitive for regular verbs). */
    static List<String> future() {
        return List.of("é", "ás", "á", "emos", "éis", "án");
    }

    /** Conditional endings, added to the future stem. */
    static List<String> conditional() {
        return List.of("ía", "ías", "ía", "íamos", "íais", "ían");
    }

    static String gerund(VerbGroup group) {
        return group == VerbGroup.AR ? "ando" : "iendo";
    }

    static String participle(VerbGroup group) {
        return group == VerbGroup.AR ? "ado" : "ido";
    }
}
