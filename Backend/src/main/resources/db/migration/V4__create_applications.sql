ALTER TABLE companies ADD COLUMN owner_id CHAR(36) NULL;
ALTER TABLE companies ADD CONSTRAINT fk_company_owner FOREIGN KEY (owner_id) REFERENCES app_users(id);
CREATE INDEX ix_company_owner ON companies(owner_id);

CREATE TABLE applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    candidate_id CHAR(36) NOT NULL,
    job_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SUBMITTED',
    cover_letter TEXT NULL,
    resume_url VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_application_candidate_job UNIQUE (candidate_id, job_id),
    CONSTRAINT fk_application_candidate FOREIGN KEY (candidate_id) REFERENCES app_users(id),
    CONSTRAINT fk_application_job FOREIGN KEY (job_id) REFERENCES job_postings(id),
    CONSTRAINT ck_application_status CHECK (status IN ('SUBMITTED', 'REVIEWING', 'INTERVIEW', 'ACCEPTED', 'REJECTED', 'WITHDRAWN')),
    INDEX ix_application_candidate (candidate_id, created_at),
    INDEX ix_application_job (job_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
