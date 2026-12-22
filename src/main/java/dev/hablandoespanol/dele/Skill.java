package dev.hablandoespanol.dele;

import java.util.Locale;

/** The four communicative skills the DELE exams assess. */
public enum Skill {
    READING, LISTENING, WRITING, SPEAKING;

    /** The lower-case key used in data files, for example {@code reading}. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Skill fromKey(String key) {
        for (Skill s : values()) {
            if (s.key().equals(key)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown skill: " + key);
    }
}
