CREATE TABLE companies (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    logo_text VARCHAR(20) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE job_postings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    company_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    location VARCHAR(100) NOT NULL,
    employment_type VARCHAR(60) NOT NULL,
    salary_min BIGINT NULL,
    salary_max BIGINT NULL,
    experience_years INT NOT NULL DEFAULT 0,
    description TEXT NOT NULL,
    requirements TEXT NOT NULL,
    benefits TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_job_company FOREIGN KEY (company_id) REFERENCES companies(id),
    CONSTRAINT ck_job_salary CHECK ((salary_min IS NULL OR salary_min >= 0) AND
        (salary_max IS NULL OR salary_max >= 0) AND
        (salary_min IS NULL OR salary_max IS NULL OR salary_max >= salary_min)),
    CONSTRAINT ck_job_experience CHECK (experience_years >= 0),
    INDEX ix_job_publication (published, expires_at, featured, created_at),
    INDEX ix_job_location (location)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE job_skills (
    job_id BIGINT NOT NULL,
    skill VARCHAR(80) NOT NULL,
    skill_order INT NOT NULL,
    PRIMARY KEY (job_id, skill_order),
    CONSTRAINT fk_skill_job FOREIGN KEY (job_id) REFERENCES job_postings(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE saved_jobs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id CHAR(36) NOT NULL,
    job_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_saved_user_job UNIQUE (user_id, job_id),
    CONSTRAINT fk_saved_user FOREIGN KEY (user_id) REFERENCES app_users(id),
    CONSTRAINT fk_saved_job FOREIGN KEY (job_id) REFERENCES job_postings(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
