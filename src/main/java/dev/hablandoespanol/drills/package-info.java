/**
 * Drills module: fill-in-the-verb exercises generated from a lesson's grammar target and verbs, checked by the
 * conjugation engine, without an LLM. The attempt in progress lives in the HTTP session. Reviews of past lessons use
 * the same {@link dev.hablandoespanol.drills.DrillService}. Publishes
 * {@link dev.hablandoespanol.drills.AnswerChecked} and {@link dev.hablandoespanol.drills.DrillFinished}.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Conjugation drills")
package dev.hablandoespanol.drills;
