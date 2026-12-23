-- Sentences written by learners and their mistakes (module: writing). Rows go with their profile (ON DELETE CASCADE).
CREATE TABLE writing_sentence (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profile_id   BIGINT       NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    lesson_id    VARCHAR(20)  NOT NULL,
    original     VARCHAR(200) NOT NULL,
    corrected    TEXT,
    explanation  TEXT,
    state        VARCHAR(20)  NOT NULL,
    hint         TEXT,
    reported     BOOLEAN      NOT NULL DEFAULT FALSE,
    model        VARCHAR(80),
    instructions VARCHAR(10),
    raw_answer   TEXT,
    seconds      DOUBLE PRECISION,
    written_at   TIMESTAMPTZ  NOT NULL
);
CREATE INDEX writing_sentence_profile ON writing_sentence (profile_id, written_at);

-- Tense and person use the same names as drill_answer.
CREATE TABLE writing_mistake (
    sentence_id BIGINT      NOT NULL REFERENCES writing_sentence (id) ON DELETE CASCADE,
    position    INT         NOT NULL,
    original    TEXT        NOT NULL,
    corrected   TEXT        NOT NULL,
    category    VARCHAR(20) NOT NULL,
    infinitive  VARCHAR(40),
    tense       VARCHAR(40),
    person      VARCHAR(10),
    form_check  VARCHAR(20) NOT NULL,
    suggestion  VARCHAR(100),
    PRIMARY KEY (sentence_id, position)
);
