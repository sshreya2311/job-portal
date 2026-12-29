CREATE TABLE users (
    id        BIGINT NOT NULL AUTO_INCREMENT,
    name      VARCHAR(255) NOT NULL,
    email     VARCHAR(255) NOT NULL,
    password  VARCHAR(255) NOT NULL,
    role      VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE jobs (
    id              BIGINT NOT NULL AUTO_INCREMENT,
    title           VARCHAR(255) NOT NULL,
    description     VARCHAR(4000) NOT NULL,
    company         VARCHAR(255) NOT NULL,
    location        VARCHAR(255) NOT NULL,
    skills          VARCHAR(255) NOT NULL,
    min_experience  INT NOT NULL,
    active          BIT(1) NOT NULL,
    created_at      DATETIME(6) NOT NULL,
    posted_by       BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_job_posted_by FOREIGN KEY (posted_by) REFERENCES users (id),
    INDEX idx_job_location (location),
    INDEX idx_job_active (active)
);

CREATE TABLE applications (
    id            BIGINT NOT NULL AUTO_INCREMENT,
    job_id        BIGINT NOT NULL,
    candidate_id  BIGINT NOT NULL,
    resume_path   VARCHAR(255),
    status        VARCHAR(255) NOT NULL,
    match_score   INT,
    match_reason  VARCHAR(1000),
    applied_at    DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_application_job_candidate UNIQUE (job_id, candidate_id),
    CONSTRAINT fk_application_job FOREIGN KEY (job_id) REFERENCES jobs (id),
    CONSTRAINT fk_application_candidate FOREIGN KEY (candidate_id) REFERENCES users (id)
);