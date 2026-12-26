-- TCM 自己的人员账号 + 问诊会话归属（2026-12-26）
-- Target: zysj database, zysj schema
CREATE TABLE IF NOT EXISTS zysj.tcm_user (
    user_id varchar(64) PRIMARY KEY,
    email varchar(255) NOT NULL UNIQUE,
    display_name varchar(80) NOT NULL,
    password_hash varchar(100) NOT NULL,
    role varchar(16) NOT NULL DEFAULT 'USER',
    enabled boolean NOT NULL DEFAULT TRUE,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT tcm_user_role_ck CHECK (role IN ('USER','ADMIN'))
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_tcm_user_email_lower ON zysj.tcm_user (lower(email));

ALTER TABLE zysj.tcm_consult_session ADD COLUMN IF NOT EXISTS owner_id varchar(64);
CREATE INDEX IF NOT EXISTS idx_tcm_consult_session_owner ON zysj.tcm_consult_session (owner_id, id DESC);
-- 2026-12-26 follow-up: revocation and more clinical roles
ALTER TABLE zysj.tcm_user ADD COLUMN IF NOT EXISTS token_version integer NOT NULL DEFAULT 0;
ALTER TABLE zysj.tcm_user DROP CONSTRAINT IF EXISTS tcm_user_role_ck;
ALTER TABLE zysj.tcm_user ADD CONSTRAINT tcm_user_role_ck CHECK (role IN ('USER','CLINICIAN','REVIEWER','ADMIN'));
