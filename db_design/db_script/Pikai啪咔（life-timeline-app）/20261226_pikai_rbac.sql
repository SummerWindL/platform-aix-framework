-- Pikai role-based access control migration (2026-12-26)
-- Target database: aixdb, schema aix. Safe to re-run.
CREATE TABLE IF NOT EXISTS aix.t_pikai_user_role (
    user_id varchar(255) NOT NULL,
    role_code varchar(32) NOT NULL DEFAULT 'USER',
    updated_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT t_pikai_user_role_pk PRIMARY KEY (user_id),
    CONSTRAINT t_pikai_user_role_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE,
    CONSTRAINT t_pikai_user_role_ck CHECK (role_code IN ('USER','ADMIN'))
);

-- Backfill optional but keeps reporting/queries explicit. Missing rows are treated as USER.
INSERT INTO aix.t_pikai_user_role (user_id, role_code)
SELECT user_id, 'USER' FROM aix.t_pikai_user
ON CONFLICT (user_id) DO NOTHING;

-- Bootstrap the first administrator: replace the email placeholder, then run.
-- INSERT INTO aix.t_pikai_user_role (user_id, role_code)
-- SELECT user_id, 'ADMIN' FROM aix.t_pikai_user WHERE account_id = 'admin@example.com'
-- ON CONFLICT (user_id) DO UPDATE SET role_code = 'ADMIN', updated_time = CURRENT_TIMESTAMP;
