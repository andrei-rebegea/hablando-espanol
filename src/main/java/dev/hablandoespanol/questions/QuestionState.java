package dev.hablandoespanol.questions;

public enum QuestionState {
    /** Saved, not answered yet: the model did not answer. */
    WAITING,
    ANSWERED,
    /** The lessons answer only a part of the question. */
    PARTLY,
    NOT_IN_LESSONS
}
