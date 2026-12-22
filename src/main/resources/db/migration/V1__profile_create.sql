-- Learner profiles (module: profile).
CREATE TABLE profile (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(40) NOT NULL,
    current_level VARCHAR(2)  NOT NULL CHECK (current_level IN ('A1', 'A2', 'B1', 'B2')),
    target_level  VARCHAR(2)  NOT NULL CHECK (target_level IN ('B1', 'B2', 'C1')),
    target_date   DATE        NOT NULL,
    castilian     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL
);

-- Names are unique ignoring case; the application also strips surrounding spaces before saving.
CREATE UNIQUE INDEX profile_name_unique ON profile (lower(name));
