CREATE TABLE job_categories (
 code VARCHAR(40) PRIMARY KEY, name VARCHAR(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO job_categories VALUES
 ('sales','Kinh doanh / Bán hàng'),('marketing','Marketing / Truyền thông'),('accounting','Kế toán / Kiểm toán'),
 ('office','Hành chính / Văn phòng'),('hr','Nhân sự'),('it','Công nghệ thông tin'),('engineering','Kỹ thuật'),
 ('manufacturing','Sản xuất / Vận hành'),('logistics','Vận tải / Kho vận'),('retail','Bán lẻ'),
 ('hospitality','Nhà hàng / Khách sạn'),('education','Giáo dục'),('healthcare','Y tế'),
 ('finance','Tài chính / Ngân hàng'),('construction','Xây dựng'),('other','Ngành nghề khác');
ALTER TABLE companies
 ADD owner_id CHAR(36) NULL UNIQUE,
 ADD industry VARCHAR(100) NOT NULL DEFAULT '', ADD size VARCHAR(80) NOT NULL DEFAULT '',
 ADD address VARCHAR(300) NOT NULL DEFAULT '', ADD website VARCHAR(300) NOT NULL DEFAULT '',
 ADD introduction TEXT NULL, ADD verified BOOLEAN NOT NULL DEFAULT FALSE,
 ADD review_status VARCHAR(20) NOT NULL DEFAULT 'submitted', ADD review_note VARCHAR(1000) NOT NULL DEFAULT '',
 ADD CONSTRAINT fk_company_owner FOREIGN KEY (owner_id) REFERENCES app_users(id);
ALTER TABLE job_postings
 ADD category_code VARCHAR(40) NOT NULL DEFAULT 'other',
 ADD job_level VARCHAR(30) NOT NULL DEFAULT 'staff', ADD work_mode VARCHAR(20) NOT NULL DEFAULT 'onsite',
 ADD cv_required BOOLEAN NOT NULL DEFAULT TRUE, ADD review_status VARCHAR(20) NOT NULL DEFAULT 'legacy',
 ADD review_note VARCHAR(1000) NOT NULL DEFAULT '',
 ADD CONSTRAINT fk_job_category FOREIGN KEY (category_code) REFERENCES job_categories(code),
 ADD INDEX ix_job_category (category_code, published, expires_at);
CREATE TABLE candidate_profiles (
 user_id CHAR(36) PRIMARY KEY, title VARCHAR(120) NOT NULL DEFAULT '', phone VARCHAR(30) NOT NULL DEFAULT '',
 location VARCHAR(160) NOT NULL DEFAULT '', summary TEXT NULL, skills TEXT NULL,
 searchable BOOLEAN NOT NULL DEFAULT FALSE, job_alerts BOOLEAN NOT NULL DEFAULT FALSE,
 alert_category VARCHAR(40) NOT NULL DEFAULT '', alert_location VARCHAR(100) NOT NULL DEFAULT '',
 alert_keyword VARCHAR(200) NOT NULL DEFAULT '',
 FOREIGN KEY (user_id) REFERENCES app_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE resumes (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id CHAR(36) NOT NULL, name VARCHAR(150) NOT NULL,
 payload TEXT NOT NULL, is_default BOOLEAN NOT NULL DEFAULT FALSE, pdf MEDIUMBLOB NULL,
 updated_at DATETIME(6) NOT NULL,
 FOREIGN KEY (user_id) REFERENCES app_users(id), INDEX ix_resume_owner (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE applications (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id CHAR(36) NOT NULL, job_id BIGINT NOT NULL,
 full_name VARCHAR(150) NOT NULL, phone VARCHAR(30) NOT NULL, message TEXT NOT NULL,
 resume_snapshot TEXT NULL, pdf_snapshot MEDIUMBLOB NULL,
 status VARCHAR(30) NOT NULL DEFAULT 'submitted', created_at DATETIME(6) NOT NULL, updated_at DATETIME(6) NOT NULL,
 FOREIGN KEY (user_id) REFERENCES app_users(id), FOREIGN KEY (job_id) REFERENCES job_postings(id),
 UNIQUE KEY uk_application_user_job (user_id, job_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE interviews (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, application_id BIGINT NOT NULL, starts_at DATETIME(6) NOT NULL,
 location VARCHAR(300) NOT NULL, note VARCHAR(1000) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'pending',
 FOREIGN KEY (application_id) REFERENCES applications(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE notifications (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id CHAR(36) NOT NULL, message VARCHAR(500) NOT NULL,
 target_type VARCHAR(30) NOT NULL, target_id BIGINT NULL, is_read BOOLEAN NOT NULL DEFAULT FALSE,
 created_at DATETIME(6) NOT NULL, FOREIGN KEY (user_id) REFERENCES app_users(id),
 INDEX ix_notification_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE job_reports (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id CHAR(36) NOT NULL, job_id BIGINT NOT NULL,
 reason VARCHAR(2000) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'open', created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (user_id) REFERENCES app_users(id), FOREIGN KEY (job_id) REFERENCES job_postings(id),
 UNIQUE KEY uk_report_user_job (user_id, job_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE recruitment_audit (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id CHAR(36) NOT NULL, action VARCHAR(100) NOT NULL,
 target_id VARCHAR(80) NOT NULL, created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (user_id) REFERENCES app_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE account_recovery_tokens (
 token_hash CHAR(64) PRIMARY KEY, user_id CHAR(36) NOT NULL, purpose VARCHAR(20) NOT NULL,
 expires_at DATETIME(6) NOT NULL, used_at DATETIME(6) NULL,
 FOREIGN KEY (user_id) REFERENCES app_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE app_users DROP CHECK ck_app_users_status, ADD CONSTRAINT ck_app_users_status CHECK (status IN ('PENDING_VERIFICATION','ACTIVE','SUSPENDED'));

ALTER TABLE app_users ADD credential_version INT NOT NULL DEFAULT 0;
