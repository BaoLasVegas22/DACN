CREATE TABLE candidate_profiles (
    user_id CHAR(36) NOT NULL,
    desired_title VARCHAR(150) NULL,
    phone VARCHAR(30) NULL,
    location VARCHAR(150) NULL,
    skills VARCHAR(2000) NULL,
    bio VARCHAR(3000) NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_candidate_profile_user FOREIGN KEY (user_id) REFERENCES app_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE candidate_cvs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id CHAR(36) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(500) NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_candidate_cv_user FOREIGN KEY (user_id) REFERENCES app_users(id),
    INDEX ix_candidate_cv_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
