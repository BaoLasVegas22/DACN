ALTER TABLE app_users DROP CONSTRAINT ck_app_users_account_type;
ALTER TABLE app_users ADD CONSTRAINT ck_app_users_account_type
    CHECK (account_type IN ('CANDIDATE', 'EMPLOYER', 'ADMIN'));
