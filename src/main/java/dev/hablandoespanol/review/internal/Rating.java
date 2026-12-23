package dev.hablandoespanol.review.internal;

import dev.hablandoespanol.drills.Outcome;

/** How well a form was remembered, on the FSRS scale. FSRS also has "easy" (4), which an answer cannot show. */
enum Rating {
    AGAIN(1), HARD(2), GOOD(3);

    final int grade;

    Rating(int grade) {
        this.grade = grade;
    }

    static Rating of(Outcome outcome) {
        return switch (outcome) {
            case CORRECT -> GOOD;
            case ACCENT_ONLY -> HARD;
            case OTHER_FORM, WRONG -> AGAIN;
        };
    }
}
