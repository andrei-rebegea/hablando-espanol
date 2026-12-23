/**
 * Curriculum module: the fixed skeleton of 30-minute lessons (A2 to B1 for now), loaded from
 * {@code curriculum/a2-b1.yaml} and validated against the conjugation catalog and the DELE structure, plus the
 * table of Spanish time and context cues per tense used to build drill items, and the explanation of each lesson. The planning functions (starting
 * point, next lesson, level completed) are pure: callers pass the finished lesson ids.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Curriculum")
package dev.hablandoespanol.curriculum;
