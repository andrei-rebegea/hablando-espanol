-- Finished lessons and drill answers (module: progress). Rows go with their profile (ON DELETE CASCADE).
CREATE TABLE lesson_session (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profile_id  BIGINT      NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    lesson_id   VARCHAR(20) NOT NULL,
    started_at  TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ NOT NULL,
    correct     INT         NOT NULL,
    accent_only INT         NOT NULL,
    other_form  INT         NOT NULL,
    wrong       INT         NOT NULL
);
CREATE INDEX lesson_session_profile ON lesson_session (profile_id, finished_at);

CREATE TABLE drill_answer (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profile_id  BIGINT       NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    lesson_id   VARCHAR(20)  NOT NULL,
    item_number INT          NOT NULL,
    verb        VARCHAR(40)  NOT NULL,
    tense       VARCHAR(40)  NOT NULL,
    person      VARCHAR(10)  NOT NULL,
    answer      VARCHAR(100) NOT NULL,
    outcome     VARCHAR(20)  NOT NULL,
    expected    VARCHAR(100) NOT NULL,
    answered_at TIMESTAMPTZ  NOT NULL
);
CREATE INDEX drill_answer_profile ON drill_answer (profile_id, answered_at);
