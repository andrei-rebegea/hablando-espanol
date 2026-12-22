package dev.hablandoespanol.dele;

/** A task together with the exam and test it belongs to. */
public record TaskReference(DeleExam exam, DeleTest test, DeleTask task) {
}
