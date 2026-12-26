# 05 集成验证记录

> 2026-12-21 · 隔离测试实例 http://127.0.0.1:18071（没有重启/影响用户已有的 8071 进程）

## 5.1 构建与启动

- 编译：<code>mvn -o -q -Dmaven.repo.local=$HOME/.m2/repository_aix -DskipTests compile</code> → exit 0（467 个源文件）。
- 测试实例启动参数：<code>--server.port=18071 --platform.aix.server.port=18090 --agent.cache.path=/tmp/platform-aix-tcm-cache</code>，profile minimal。
- 关键启动日志：<code>dynamic-datasource - add a datasource named [zysj] success</code>；<code>Started PlatformAixApplication in 17.987 seconds</code>。
- 环境注意：本机用 arm64 JDK 1.8.0_451 启动会被旧 RocksDB 的 native 库挡住，因此测试实例改用工程原有 8071 进程同样的 x86_64 JDK 1.8.0_271（Rosetta）；同时必须覆盖 agent.cache.path，避免两个实例争用 RocksDB LOCK。这两点是既有框架启动环境差异，与 TCM 模块代码无关。

## 5.2 接口回归结果（全部通过）

| 接口 | 实测 | 结果 |
|---|---|---|
| GET /stats | categoryCount=1229, formula=52055, herb=18295, theory=166423, article=80809, knowledgeTotal=317582, sourceTotal=318811, consultationCount=0 | ✅ |
| GET /categories | 10 个 CHANNEL，共 1229 个节点；三级 level（CHANNEL/SECTION/ITEM）正确 | ✅（最初 resultType 没映射驼峰，0 节点；已加 resultMap 修复） |
| GET /template | 3 sections；chief 下 2 个 field（chiefComplaint、presentIllness）；89 symptomHints、12 urgentSigns | ✅（发现 presentIllness 被放错层级后已修复） |
| GET /knowledge formula 头痛 | total=1411，pageSize=3，第 1 条 立止头痛散(id=35436) | ✅ |
| GET /knowledge article 失眠 | total=3578；herb 失眠=282；theory 失眠=1230 | ✅ |
| GET /knowledge/formula/122 | 麻黄汤，attributes 38 字段 | ✅ |
| GET /knowledge/{source}/{id} herb/theory/article | 411 刺五加 / 1269 心悸 / 2819 失眠文章，均带 categoryName 和原行 attributes | ✅ |
| GET /knowledge/formula/122/related?limit=3 | 返回 3 条同分类卡片，且排除 122 自身 | ✅ |
| POST /sessions | id=3（临时会话已删），status=ANALYZED，recommendationCount=20，耗时 7.36s；matchedTerms=11 个规范词 | ✅ |
| GET /sessions | pageNum/pageSize/total/items 结构正确；total=1 时含 1 条列表项 | ✅ |
| GET /sessions/1 | 返回完整四诊字段 + analysis 快照 | ✅ |
| PUT /sessions/1/intake | 200；reanalysis 7.31s；terms=11，updatedAt/analyzedAt 更新；字段保留 | ✅ |
| POST /sessions/1/reanalyze | 200；7.36s；重算后 matchedTerms 与 PUT 一致 | ✅ |
| POST /sessions/1/complete | 200；status=COMPLETED；completedAt=2026-12-21 09:50:41 | ✅ |
| COMPLETED 后 PUT intake / reanalyze | 均 400，message=问诊已完成，不能修改或重新分析 | ✅ |
| 急症警示 | 新会话 "突发胸痛伴呼吸困难半小时" → terms=[呼吸困难,胸痛]，urgentSigns 两个，safetyNotice 提示 120/急诊 | ✅ |
| DELETE /sessions/{id} | 200，data=删除成功；删除后 GET 404 | ✅ |
| 错误校验 | 空 {} 创建 → 400 chiefComplaint 不能为空；pageSize=51 → 400；非法 source → 400 | ✅ |
| 数据清理 | 2 条联调会话删除后，tcm_consult_session count(*)=0；stats consultationCount=0 | ✅ |

## 5.3 数据质量 / 范围确认

- zysj 原 4 表未被改动；新表仅写入临时联调数据后删除。
- 4 个 source 的条数合计 317,582；加分类 1,229 等于原库 318,811。
- 详情/搜索都不返回全文到列表：excerpt=LEFT(...,200)，searchText=4000 字且 @JsonIgnore；每 source 候选限制 120。
- 实测接口都返回 <code>{code,message,data,timestamp}</code>；200/400/404 分支与文档一致。
- 测试结束后已停止 18071 测试实例；没有动 8071 的既有实例。

## 5.4 后续建议

- 当前模糊匹配为无索引扫描（本地单次创建约 7.3 秒）；高并发前应增加 pg_trgm / 全文索引或异步化分析。
- 规则结果不构成医疗建议；人工复核 disclaimer 和 urgentSigns 的展示位置。
- 生产环境需给本地 zysj 数据源配置真实凭据/网络地址（当前沿用 localhost 的 ENC 密码配置）。
