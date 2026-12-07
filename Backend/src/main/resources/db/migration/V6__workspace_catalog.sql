ALTER TABLE job_categories ADD active BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE recruitment_skills (
 code VARCHAR(40) PRIMARY KEY,
 name VARCHAR(100) NOT NULL UNIQUE,
 active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO recruitment_skills(code,name)
 SELECT UUID(),MIN(skill)
 FROM job_skills WHERE CHAR_LENGTH(skill)<=100 GROUP BY skill;

CREATE TABLE recruitment_catalog_lock (id INT PRIMARY KEY);
INSERT INTO recruitment_catalog_lock VALUES(1);
