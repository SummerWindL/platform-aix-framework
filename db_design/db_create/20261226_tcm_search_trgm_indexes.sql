-- TCM knowledge substring search indexes (2026-12-26)
-- These expressions MUST match the WHERE expressions in TcmKnowledgeMapper.xml.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_tcm_theory_search_trgm
    ON zysj.zysjllsj USING gin
    ((COALESCE(biaoti, '') || ' ' || COALESCE(neirong, '')) gin_trgm_ops);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_tcm_article_search_trgm
    ON zysj.zysjzhsj USING gin
    ((COALESCE(biaoti, '') || ' ' || COALESCE(keyword, '') || ' ' || COALESCE(zhailu, '') || ' ' || COALESCE(neirong, '')) gin_trgm_ops);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_tcm_formula_search_trgm
    ON zysj.zysjyj USING gin
    ((COALESCE(mingcheng, '') || ' ' || COALESCE(pinyin, '') || ' ' || COALESCE(gongnengzz, '') || ' ' || COALESCE(yongfayl, '') || ' ' || COALESCE(chufang, '')) gin_trgm_ops);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_tcm_herb_search_trgm
    ON zysj.zysjyj USING gin
    ((COALESCE(mingcheng, '') || ' ' || COALESCE(pinyin, '') || ' ' || COALESCE(xingwei, '') || ' ' || COALESCE(guijing, '') || ' ' || COALESCE(gongnengzz, '') || ' ' || COALESCE(yongfayl, '') || ' ' || COALESCE(zhuyi, '') || ' ' || COALESCE(yaolizy, '') || ' ' || COALESCE(chufang, '')) gin_trgm_ops);

ANALYZE zysj.zysjllsj;
ANALYZE zysj.zysjzhsj;
ANALYZE zysj.zysjyj;
