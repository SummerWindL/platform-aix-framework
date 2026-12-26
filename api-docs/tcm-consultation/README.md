# 中医问诊模块（TCM Consultation）

> platform-aix-framework · 基于已从 MySQL 迁移到 PostgreSQL 的 zysj 数据 · 2026-12-21

## 阅读顺序

1. [01 架构图与分层说明](01-architecture.md)
2. [02 流程图、状态图、时序图](02-flow.md)
3. [03 类图与领域模型（含 ER）](03-class-diagram.md)
4. [04 详细设计](04-design.md)
5. [接口文档 / API Reference](../TCM_CONSULTATION_API.md)
6. [05 集成验证记录](05-verification.md)
7. 接口总览：[API_OVERVIEW.md](../API_OVERVIEW.md)
8. 参考站 API 关联分析：[06-source-relation-analysis.md](06-source-relation-analysis.md)
9. 前端服务（React + TypeScript + Vite）：[tcm-web/README.md](../../tcm-web/README.md)
   - 前端产品设计：[01-product-design](../../tcm-web/documentation/01-product-design.md) · 设计系统：[02-design-system](../../tcm-web/documentation/02-design-system.md) · 架构：[03-technical-architecture](../../tcm-web/documentation/03-technical-architecture.md) · 自验证：[04-self-verification](../../tcm-web/documentation/04-self-verification.md)

## 一句话

基于 zysj 的四张知识表（分类 1,229、典籍 166,423、方药 70,350、综合文章 80,809）提供“中医问诊”后端：四诊信息采集 → 症状词抽取 → zysj 知识检索/打分 → 可追溯的参考结果快照 → 会话归档；所有接口均带免责声明和急危重症警示。

## 交付一览

| 交付 | 位置 |
|---|---|
| 会话接口（7） | <code>TcmConsultationController</code> → <code>/api/tcm/consultation/sessions</code> |
| 知识接口（6） | <code>TcmKnowledgeController</code> → <code>/api/tcm/consultation/{categories,stats,template,knowledge...}</code> |
| 新增表 | <code>zysj.tcm_consult_session</code>；DDL：<code>db_design/db_create/20261221_tcm_consultation.sql</code> |
| 词典 | <code>src/main/resources/tcm/symptom-lexicon.json</code>（89 个规范词 + 同义词 + 12 个急症词） |
| Mapper | <code>src/main/java/com/platform/aix/tcm/mapper</code>、<code>src/main/resources/mapper/Tcm*Mapper.xml</code> |
| 动态数据源 | <code>application-rmdb.yml</code> 的 <code>spring.datasource.dynamic.datasource.zysj</code> |
| 接口文档 | [TCM_CONSULTATION_API.md](../TCM_CONSULTATION_API.md) |

## 当前流程

- 主流程：POST /sessions（主诉必填 + 可选四诊）→ 服务端立即做规则匹配（ANALYZED）→ PUT /sessions/{id}/intake 可补四诊重算 → POST /sessions/{id}/complete 归档（COMPLETED，之后只读）。
- 知识库：source=formula（52,055）/ herb（18,295）/ theory（166,423）/ article（80,809）；分页搜索、详情（返回原行完整 attributes）、同分类相关、分类树、统计、采集模板。
- 匹配：词表同义词归一 → 逐词正则转义 → 4 个 source 各 120 候选 → 标题 +5 / 文本 +2 → 每源前 5；全程返回 matchedTerms、score、algorithmVersion，便于解释。

## 重要边界

- 不是诊断，不是处方，不调用大模型；结果仅用于中医知识参考。
- 输入含急危重症词（如胸痛、呼吸困难、意识模糊、抽搐、大出血等）会给出 safetyNotice，建议立即急诊/120。
- 原始 zysj 四表未改；新增表可回滚。
- 原项目的已有未提交改动（Knife4j、pom 等）在本轮前已在工作区，未撤销。
