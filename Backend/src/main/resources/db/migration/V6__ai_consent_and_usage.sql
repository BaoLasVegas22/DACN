ALTER TABLE applications ADD ai_consent BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE ai_settings (
 id INT PRIMARY KEY,
 enabled BOOLEAN NOT NULL DEFAULT TRUE,
 skill_weight INT NOT NULL DEFAULT 60,
 display_threshold INT NOT NULL DEFAULT 0,
 CHECK(skill_weight BETWEEN 10 AND 90),
 CHECK(display_threshold BETWEEN 0 AND 100)
) ENGINE=InnoDB;
INSERT INTO ai_settings(id) VALUES(1);

CREATE TABLE ai_monthly_usage (
 period CHAR(7) PRIMARY KEY,
 committed_usd DECIMAL(14,8) NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE ai_requests (
 id CHAR(36) PRIMARY KEY,
 user_id CHAR(36) NOT NULL,
 period CHAR(7) NOT NULL,
 kind VARCHAR(30) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'pending',
 reserved_usd DECIMAL(14,8) NOT NULL,
 charged_usd DECIMAL(14,8) NULL,
 prompt_tokens INT NULL,
 completion_tokens INT NULL,
 created_at DATETIME(6) NOT NULL,
 finished_at DATETIME(6) NULL,
 FOREIGN KEY(user_id) REFERENCES app_users(id),
 FOREIGN KEY(period) REFERENCES ai_monthly_usage(period),
 INDEX ix_ai_user_time(user_id,created_at),
 INDEX ix_ai_period(period,status)
) ENGINE=InnoDB;
