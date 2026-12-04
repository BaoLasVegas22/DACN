CREATE TABLE interviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    scheduled_at DATETIME(6) NOT NULL,
    mode VARCHAR(40) NOT NULL,
    location VARCHAR(255) NULL,
    note VARCHAR(2000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'INVITED',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_interview_application FOREIGN KEY (application_id) REFERENCES applications(id),
    CONSTRAINT ck_interview_status CHECK (status IN ('INVITED', 'CONFIRMED', 'DECLINED', 'CANCELLED')),
    INDEX ix_interview_application (application_id, scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
