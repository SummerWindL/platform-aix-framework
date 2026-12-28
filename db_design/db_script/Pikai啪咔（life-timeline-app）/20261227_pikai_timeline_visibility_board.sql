-- 时间线可见范围（公开看板）
-- 默认 PRIVATE：仅自己可见；PUBLIC：公开到看板，游客可见
ALTER TABLE aix.t_pikai_timeline_content
    ADD COLUMN IF NOT EXISTS visibility varchar(20) NOT NULL DEFAULT 'PRIVATE';

CREATE INDEX IF NOT EXISTS t_pikai_timeline_content_visibility_idx
    ON aix.t_pikai_timeline_content (visibility, create_time DESC);

-- 示例：把一条记录公开到看板（应由用户在界面中主动设置）
-- UPDATE aix.t_pikai_timeline_content SET visibility = 'PUBLIC' WHERE id = ? AND user_id = ?;
