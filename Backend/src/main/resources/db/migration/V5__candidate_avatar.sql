ALTER TABLE candidate_profiles
 ADD avatar MEDIUMBLOB NULL,
 ADD avatar_version BIGINT NOT NULL DEFAULT 0;
