-- 中医问诊模块：问诊会话表（PostgreSQL 13+，zysj schema）
-- 2026-12-21
-- 说明：原 zysj 四张表为只读知识源；此表仅保存应用侧的问诊会话和匹配结果快照。

CREATE TABLE IF NOT EXISTS zysj.tcm_consult_session (
    id                    BIGSERIAL PRIMARY KEY,
    patient_name          VARCHAR(64),
    gender                VARCHAR(16),
    age                   SMALLINT,
    chief_complaint       TEXT NOT NULL,
    present_illness       TEXT,
    inspection            TEXT,
    auscultation          TEXT,
    inquiry               TEXT,
    palpation             TEXT,
    status                VARCHAR(16) NOT NULL DEFAULT 'ANALYZED',
    analysis_json         JSONB,
    recommendation_count  INTEGER NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    analyzed_at           TIMESTAMPTZ,
    completed_at          TIMESTAMPTZ,
    CONSTRAINT ck_tcm_consult_session_status CHECK (status IN ('ANALYZED', 'COMPLETED')),
    CONSTRAINT ck_tcm_consult_session_age CHECK (age IS NULL OR (age >= 0 AND age <= 150))
);

COMMENT ON TABLE zysj.tcm_consult_session IS '中医问诊会话：主诉、四诊输入及规则匹配快照';
COMMENT ON COLUMN zysj.tcm_consult_session.id IS '会话主键，BIGSERIAL';
COMMENT ON COLUMN zysj.tcm_consult_session.patient_name IS '患者姓名（可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.gender IS '性别代码：MALE/FEMALE/OTHER/UNKNOWN（可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.age IS '年龄（0-150，可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.chief_complaint IS '主诉（必填）';
COMMENT ON COLUMN zysj.tcm_consult_session.present_illness IS '现病史/发病经过（可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.inspection IS '望诊（面色、舌象等，可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.auscultation IS '闻诊（语声、气味等，可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.inquiry IS '问诊（寒热、汗、饮食、睡眠、二便等，可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.palpation IS '切诊（脉象、腹诊等，可选）';
COMMENT ON COLUMN zysj.tcm_consult_session.status IS 'ANALYZED=已分析；COMPLETED=已完成';
COMMENT ON COLUMN zysj.tcm_consult_session.analysis_json IS 'TcmConsultationAnalysis 的 JSON 快照';
COMMENT ON COLUMN zysj.tcm_consult_session.recommendation_count IS 'analysis_json.recommendations 的条数缓存';
COMMENT ON COLUMN zysj.tcm_consult_session.created_at IS '创建时间';
COMMENT ON COLUMN zysj.tcm_consult_session.updated_at IS '最后更新时间';
COMMENT ON COLUMN zysj.tcm_consult_session.analyzed_at IS '最近一次规则匹配时间';
COMMENT ON COLUMN zysj.tcm_consult_session.completed_at IS '完成时间';

CREATE INDEX IF NOT EXISTS idx_tcm_consult_session_status
    ON zysj.tcm_consult_session (status);
CREATE INDEX IF NOT EXISTS idx_tcm_consult_session_created_at
    ON zysj.tcm_consult_session (created_at DESC);
