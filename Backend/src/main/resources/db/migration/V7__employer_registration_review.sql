ALTER TABLE app_users DROP CHECK ck_app_users_status,
    ADD CONSTRAINT ck_app_users_status CHECK (status IN
        ('PENDING_COMPANY_REVIEW','COMPANY_REJECTED','PENDING_VERIFICATION','ACTIVE','SUSPENDED'));

ALTER TABLE companies ADD registration_number VARCHAR(40) NULL;
