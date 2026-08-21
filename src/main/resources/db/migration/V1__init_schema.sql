CREATE TABLE app_user (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(20)  NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    account_locked  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP
);

CREATE TABLE candidate (
    id                  BIGSERIAL PRIMARY KEY,
    full_name           VARCHAR(100) NOT NULL,
    email               VARCHAR(150) NOT NULL UNIQUE,
    phone               VARCHAR(15),
    position_applied    VARCHAR(100) NOT NULL,
    current_stage       VARCHAR(50),
    user_id             BIGINT REFERENCES app_user(id),
    resume_url          VARCHAR(500),
    created_at          TIMESTAMP NOT NULL,
    updated_at          TIMESTAMP
);

CREATE TABLE interview (
    id                  BIGSERIAL PRIMARY KEY,
    candidate_id        BIGINT NOT NULL REFERENCES candidate(id) ON DELETE CASCADE,
    interviewer_id      BIGINT NOT NULL REFERENCES app_user(id),
    round_name          VARCHAR(60) NOT NULL,
    mode                VARCHAR(20) NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    scheduled_start     TIMESTAMP NOT NULL,
    scheduled_end       TIMESTAMP NOT NULL,
    meeting_link        VARCHAR(500),
    location            VARCHAR(300),
    created_at          TIMESTAMP NOT NULL,
    updated_at          TIMESTAMP
);

CREATE INDEX idx_interview_interviewer_time ON interview (interviewer_id, scheduled_start);
CREATE INDEX idx_interview_candidate ON interview (candidate_id);

CREATE TABLE feedback (
    id                   BIGSERIAL PRIMARY KEY,
    interview_id         BIGINT NOT NULL UNIQUE REFERENCES interview(id) ON DELETE CASCADE,
    technical_score      INT NOT NULL,
    communication_score  INT NOT NULL,
    verdict              VARCHAR(20) NOT NULL,
    comments             VARCHAR(2000),
    submitted_at         TIMESTAMP NOT NULL
);
