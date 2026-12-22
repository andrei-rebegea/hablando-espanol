package dev.hablandoespanol.conjugation;

/**
 * The six grammatical persons of a Spanish verb form.
 */
public enum Person {
    YO("yo"),
    TU("tú"),
    EL("él/ella/usted"),
    NOSOTROS("nosotros"),
    VOSOTROS("vosotros"),
    ELLOS("ellos/ellas/ustedes");

    private final String label;

    Person(String label) {
        this.label = label;
    }

    /** Spanish label of the person, e.g. {@code "él/ella/usted"}. */
    public String label() {
        return label;
    }

    /** Index 0..5 in the conventional order yo, tú, él, nosotros, vosotros, ellos. */
    public int index() {
        return ordinal();
    }
}
