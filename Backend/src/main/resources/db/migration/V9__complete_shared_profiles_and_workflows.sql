ALTER TABLE candidate_profiles
 ADD desired_title VARCHAR(150) NULL,
 ADD bio VARCHAR(3000) NULL;

ALTER TABLE applications
 MODIFY full_name VARCHAR(150) NULL,
 MODIFY phone VARCHAR(30) NULL,
 MODIFY message TEXT NULL,
 ADD cover_letter TEXT NULL,
 ADD resume_url VARCHAR(500) NULL;

ALTER TABLE interviews
 ADD scheduled_at DATETIME(6) NULL,
 ADD mode VARCHAR(40) NULL,
 ADD created_at DATETIME(6) NULL,
 ADD updated_at DATETIME(6) NULL;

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
