-- Grammar questions of learners and their answers (module: questions). Rows go with their profile (ON DELETE CASCADE).
CREATE TABLE grammar_question (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profile_id   BIGINT       NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    question     VARCHAR(300) NOT NULL,
    state        VARCHAR(20)  NOT NULL,
    answer       TEXT,
    lessons      TEXT,        -- ids of existing lessons that the answer names: "a2-04,b1-13"
    engine_calls TEXT,        -- what the model asked the conjugation engine: "tener all,ser PRETERITE"
    reported     BOOLEAN      NOT NULL DEFAULT FALSE,
    model        VARCHAR(80),
    instructions VARCHAR(10),
    raw_answer   TEXT,
    seconds      DOUBLE PRECISION,
    asked_at     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX grammar_question_profile ON grammar_question (profile_id, asked_at);
