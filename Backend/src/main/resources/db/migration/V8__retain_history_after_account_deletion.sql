ALTER TABLE applications DROP FOREIGN KEY applications_ibfk_1,
    MODIFY user_id CHAR(36) NULL,
    ADD CONSTRAINT fk_application_candidate FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE SET NULL;
ALTER TABLE recruitment_audit DROP FOREIGN KEY recruitment_audit_ibfk_1,
    MODIFY user_id CHAR(36) NULL,
    ADD CONSTRAINT fk_audit_actor FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE SET NULL;
ALTER TABLE job_reports DROP FOREIGN KEY job_reports_ibfk_1,
    MODIFY user_id CHAR(36) NULL,
    ADD CONSTRAINT fk_job_report_author FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE SET NULL;
ALTER TABLE ai_requests DROP FOREIGN KEY ai_requests_ibfk_1,
    MODIFY user_id CHAR(36) NULL,
    ADD CONSTRAINT fk_ai_request_user FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE SET NULL;
