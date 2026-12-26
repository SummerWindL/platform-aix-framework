# 04 中医问诊模块详细设计

> 版本 v1 · 2026-12-21 · platform-aix-framework / zysj

## 4.1 目标与非目标

**目标**

- 在现有 Spring Boot 2.5.4 工程里新增中医问诊模块：<code>/api/tcm/consultation/**</code>。
- 以已迁移到 PostgreSQL 的 zysj 数据作为中医知识源，提供分类、搜索、详情、统计、问诊会话、四诊补录和规则匹配。
- 问诊结果可复现、可解释（规则版本 + 命中词 + 分数 + 来源 + 条目 id），并保存快照。
- 沿用工程现有的 MyBatis、dynamic-datasource、Knife4j / OpenAPI3、<code>ApiResponse</code> 约定。

**非目标**

- 不做医疗诊断、不开具真实处方、不替代执业医师。
- 不调用大模型或外部服务；当前是可解释的词典 + 规则检索。
- 不改原 zysj 四张知识表的结构与数据。
- 不改原有 <code>/api/tcm</code> 中医药方 CRUD（<code>TCMController</code> / <code>Prescription</code> 原样保留）。

## 4.2 zysj 数据基础（2026-12-20 迁移后）

### 4.2.1 四张原表

| 表 | 行数 | 用途 | 关键字段 |
|---|---:|---|---|
| zysjcell | 1,229 | 栏目/分类索引，构建分类树 | cell_id, cell_0, cell_1, cell_2, cell_biaoti, cell_pinyin |
| zysjllsj | 166,423 | 中医典籍、教材、理论文章 | typeid, id, biaoti, neirong |
| zysjyj | 70,350 | 中药方剂 + 中药材 | typeid, id, mingcheng, gongnengzz, yongfayl, chufang, xingwei, guijing ... |
| zysjzhsj | 80,809 | 综合医学知识/健康文章 | typeid, id, biaoti, neirong, keyword, zhailu, shijian |

四表合计 **318,811** 行。原表没有 zysj.tcm_consult_session 之外的新增字段。

### 4.2.2 对外逻辑 source 与数据库映射

| source | 显示名 | SQL 过滤 | 条数 |
|---|---|---|---:|
| formula | 方剂 | zysjyj WHERE typeid IN (39,84) | 52,055 |
| herb | 中药材 | zysjyj WHERE typeid = 40 | 18,295 |
| theory | 典籍理论 | 全部 zysjllsj | 166,423 |
| article | 综合知识 | 全部 zysjzhsj | 80,809 |
| **合计** | | 不包含 1,229 个分类 | **317,582** |

- 加分类（zysjcell 1,229）后 sourceTotal = 318,811。
- <code>TYPEID</code> 语义上是 <code>zysjcell.cell_id</code>：zysjyj 70,350/70,350 可关联；zysjllsj 166,421/166,423 可关联（2 条 typeid 不在 cell 表）；zysjzhsj 75,687/80,809 可关联（5,122 条不匹配，其中多数 typeid=0）。所有查询用 LEFT JOIN，categoryName 可为 null，不丢数据。
- 原表 id 在各表内唯一（zysjllsj/zhsj/yj 均 count(distinct id)=count(*)），所以 (<code>source</code>, <code>id</code>) 可作为详情定位键；跨 source 会重复使用 id，接口路径必须带 source。
- zysjyj 中 formula 包含 typeid 39 和 84 两个“中药方剂”分类（39 为 52,050 条；84 为 5 条）。

### 4.2.3 zysjcell 到分类树

<code>zysjcell</code> 没有显式父子外键，采用实测可解释的三层结构：

- <code>cell_1 = 0</code> 的行是 CHANNEL（10 个频道：中医世家、业内相关、中医书籍、中药材、中药方剂、名医、医案心得、专栏、杂集、友情链接）。
- 同一 <code>cell_0</code> 下 <code>cell_1 &gt; 0</code> 的行按 <code>cell_1</code> 分组；组内 <code>cell_2 = 0</code> 的行（如“中医教材”“中医著作”“当代名医”）是 SECTION。
- 组内 <code>cell_2 &gt; 0</code> 的行是 ITEM（书/词条等）；ITEM 的 <code>cell_id</code> 对应内容表的 <code>typeid</code>，可直接作为搜索的 <code>categoryId</code>。
- 分类树接口不返回 zysjcell 的示例长文，只返回 id/channelCode/title/pinyin/level/children，以及 contentCount/contentCounts/preferredSource/hasProfile，防止一次响应过大。
- **不能只按 typeid 判断空分类**：zysjcell 自己还带 cell_jianjie / cell_neirong 分类档案（名医人物页等）。2026-12-21 参考站复核后：1,229 个节点中 hasProfile=1,177，所有 ITEM 级分类都有 contentCount 或 hasProfile（ITEM 级两者皆无为 0）。此前只看 typeid 得到的“230 个空目录”口径已纠正。
- 例：沈丕安 cell_id=1178（名医/当代名医），三个内容表 typeid 命中都是 0，但 hasProfile=true、cell_neirong 2,133 字，对应参考站 /mingyi/shenpian/index.html。
- 新增 GET /categories/{id} 返回 summary(cell_jianjie)/content(cell_neirong)/contentLength/channelTitle/sectionTitle 等；前端 CategoryProfile 展示并可展开正文。
- 前端：ITEM 有数字显示 contentCount、纯档案显示“档案”，不再禁用；点击有内容的 ITEM 时若当前 source 无直接命中，使用 preferredSource 自动切 source（如 中医书籍→theory）；另有 GET /knowledge/{source}/{id}/same-name 沉淀参考站“同名多出处”关系（如 一字散 3 条合并一页 → 我们显示另外 2 条）。

### 4.2.4 文本与字段语义

- zysjzhsj.keyword、zysjllsj.bm1~bm4 是源站分类/关键词辅助信息，未消费成新的业务逻辑。
- zysjzhsj.shijian / zysjyj.shijian 是发布日期，只用于详情 attributes，不参与排序。
- zysjllsj 的 neirong 平均约 581 字符、最大 309,972 字符；列表不返回全文，只返回 LEFT(...,200) 的 excerpt；详情接口才通过 <code>to_jsonb(row)</code> 返回完整行。
- 注意：原文里含 <code>[br]</code> 等旧网站 HTML 片段，模块按原文返回，未做 HTML 清洗（前端需按纯文本渲染/转义，防止 XSS）。

## 4.3 新表：zysj.tcm_consult_session

DDL 文件：<code>db_design/db_create/20261221_tcm_consultation.sql</code>，并已在本地 postgres 数据库的 zysj schema 执行。

| 列 | 类型 | 说明 |
|---|---|---|
| id | BIGSERIAL PK | 主键 |
| patient_name | VARCHAR(64) | 患者姓名（可选） |
| gender | VARCHAR(16) | MALE / FEMALE / OTHER / UNKNOWN（服务层会归一“男/女”等） |
| age | SMALLINT | 0-150，可空 |
| chief_complaint | TEXT NOT NULL | 主诉，≤2000 字 |
| present_illness | TEXT | 现病史，≤5000 字 |
| inspection | TEXT | 望诊，≤5000 字 |
| auscultation | TEXT | 闻诊，≤5000 字 |
| inquiry | TEXT | 问诊，≤5000 字 |
| palpation | TEXT | 切诊，≤5000 字 |
| status | VARCHAR(16) NOT NULL | ANALYZED / COMPLETED（CHECK 约束） |
| analysis_json | JSONB | TcmConsultationAnalysis 的完整快照 |
| recommendation_count | INTEGER | 推荐条数缓存；0-20 |
| created_at | TIMESTAMPTZ | 创建时间 |
| updated_at | TIMESTAMPTZ | 更新时间 |
| analyzed_at | TIMESTAMPTZ | 最近一次分析时间 |
| completed_at | TIMESTAMPTZ | 完成时间；未完成 null |

约束与索引：<code>ck_tcm_consult_session_status</code>、<code>ck_tcm_consult_session_age</code>；<code>idx_tcm_consult_session_status</code>、<code>idx_tcm_consult_session_created_at</code>。

为什么把完整分析放 JSONB 而不是拆稿 10 张推荐表：当前只有“一次问诊一份快照、按 id 读取”需求；JSONB 更简单，且不受未来 source 变化影响。若后续需要对推荐做统计/审计查询，可再加 tcm_consult_recommendation 关系表，不影响现有 API。

## 4.4 会话生命周期

1. <code>POST /sessions</code>：校验 → 分析 → INSERT → 返回详情，status=ANALYZED。
2. <code>PUT /sessions/{id}/intake</code>：合并请求中非 null 字段 → 再校验 → 重算 analysis → UPDATE → status 重新置 ANALYZED（若之前是 ANALYZED）。
3. <code>POST /sessions/{id}/reanalyze</code>：不改输入，只重算快照。
4. <code>POST /sessions/{id}/complete</code>：status=COMPLETED，completed_at=now；重复 complete 幂等。
5. <code>DELETE /sessions/{id}</code>：物理删除该 id 的会话；返回成功字符串。
6. 已完成（COMPLETED）后 intake/reanalyze 返回 400；只能查询或删除。

## 4.5 症状词提取（TcmSymptomExtractor）

词表：<code>src/main/resources/tcm/symptom-lexicon.json</code>，version=tcm-consult-lexicon-v1，共 **89** 个规范词，带同义词，另有 12 个 urgentSigns。

1. 输入文本按 chiefComplaint、presentIllness、inspection、auscultation、inquiry、palpation 用换行拼起来；超过 12,000 字截断（防止恶意大文本）。
2. 词表优先：文本包含 term 或任一 synonym（不区分大小写）就加入规范 term。例：睡不着 → 失眠、拉肚子 → 腹泻、没胃口 → 食欲不振、胸口疼 → 胸痛。
3. 再按空白/中英文标点切段；去掉“最近/有点/感觉/我”等前缀；保留 2-20 字、全中文的短语；如果该短语已被词表命中覆盖（包含已抽中的词或同义词）则不重复加入；合计最多 20 个。
4. 如果还一个词都没有，用整段前 30 字作为兜底。
5. <code>urgentSigns</code> 与抽到的 term 求交集；非空时在分析中写 safetyNotice，提示立即就医/120。
6. 算法版本：<code>tcm-consult-rule-v1</code>。

限制：最多 20 个词 × 每个词 20 字，保证构造的正则可控。

## 4.6 候选召回 + 打分

对每个 source 独立执行：

- 输入：<code>regex = term1|term2|...|termN</code>（TcmTextUtils 对每个 term 的正则元字符做 escape，PostgreSQL ARE 不支持 Java 的 \Q\E，所以采用逐字符转义）。
- WHERE 字段（PostgreSQL <code>CONCAT_WS(' ', ...)</code> 再 <code>~*</code>）：
  - formula：mingcheng, pinyin, gongnengzz, yongfayl, chufang
  - herb：mingcheng, pinyin, xingwei, guijing, gongnengzz, yongfayl, zhuyi, yaolizy, chufang
  - theory：biaoti, neirong
  - article：biaoti, keyword, zhailu, neirong
- 候选：每 source <code>LIMIT 120 OFFSET 0</code>，ORDER BY 标题命中优先 + id 升序。
- Java 打分：某 term 在 title 命中 +5，在 searchText（SQL LOWER(LEFT(...,4000))）命中 +2；并收集 matchedTerms。
- 过滤 score=0，按 score DESC、id ASC 排序，每 source 取前 5。
- 最终 recommendations = formula 5 + herb 5 + theory 5 + article 5，最多 20；recommendation_count 同步存。

注意：searchText 仅 4,000 字（内存/带宽保护）；候选召回使用完整字段的正则，因此可能“召回但得分低/没命中 text”的差异不会影响大部分常见输入。这是当前明确的性能折中，后续可升级为全文/trigram 索引。

## 4.7 接口搜索的规则

- 只有 <code>source</code> 必填；<code>keyword</code> 可空。keyword 支持空格或逗号分隔的多个词（OR，正则转义），最长 100 字。
- <code>categoryId</code> 为对 <code>typeid</code> 的精确过滤（建议传分类树 ITEM 的 id，也可传 39/40 等顶层分类）。
- 分页 pageNum ≥1，pageSize 1-50（默认 1/10，列表默认 10）；返回总数 + 当前页。
- count 与 search 使用相同 WHERE。keyword 非空时用 CASE WHEN title ~* regex THEN 0 ELSE 1 END, id 排序，无 keyword 时按 id。
- 详情/相关接口的 source 同样只能是 formula/herb/theory/article；非法 source → 400，条目不存在 → 404。

## 4.8 参数校验与错误

- 主诉必填（trim 后非空）、≤2000 字；其他文本分别 ≤5000；patientName ≤64；age 0-150；gender 归一后只能是 4 个枚举。
- PUT intake 的 null 表示“不修改”；可选字段传 <code>""</code> 可清空为 null；主诉传空串会失败。
- 用 <code>BusinessException(int rcode, String message)</code> 抛错，现有 <code>GlobalExceptionHandler</code> 捕获 → <code>{code, message, data:null, timestamp}</code>；没有专门新增全局异常处理，避免与现有 pikai 模块的 advice 冲突。
- 业务码：200 成功（<code>ApiResponse.success</code>），400 参数/状态错误，404 会话或知识不存在，500 序列化/解析/数据库失败。
- 成功 envelope：<code>code</code>=200，<code>message</code>="成功"，<code>timestamp</code>=毫秒；HTTP 状态仍为 200，调用方按 <code>code</code> 判断。

## 4.9 数据源与配置

<code>application-rmdb.yml</code> 的 <code>spring.datasource.dynamic.datasource</code> 下新增 <code>zysj</code>：

~~~yaml
zysj:
  url: jdbc:postgresql://localhost:5432/postgres?stringtype=unspecified&currentSchema=zysj
  username: postgres
  password: ENC(xFiozk5HD0j56fydUg2o+g==)
  driver-class-name: org.postgresql.Driver
~~~

- 密码串与 master 相同（同一个本地 PostgreSQL 实例），没有另造明文配置。
- <code>@DS("zysj")</code> 标在 TcmConsultationServiceImpl、TcmKnowledgeServiceImpl 两个类和两个 Mapper 接口上。
- <code>@MapperScan</code> 新增 <code>com.platform.aix.tcm.mapper</code> 包，原有 common.datacommon.db.dao 不动。
- mapper XML 均匹配现有 <code>mybatis.mapper-locations: classpath:mapper/*Mapper.xml</code>，不新增扫描路径。
- 新代码不依赖新的 Maven 依赖（全部使用已有的 MyBatis / Jackson / SpringDoc / Lombok）。

## 4.10 性能、内存与安全

- 列表最大 50 条/页，卡片 excerpt 200 字，searchText 4000 字且 @JsonIgnore（仅内部打分），不把全文回传到调用方。
- 分析：4 次候选查询（每 source 最多 120 行），不把 318,811 行大表拉进 JVM。
- LIKE/regex 未加专用索引：zysj 原表 553 MB，第一次匹配可能需要秒级扫描；当前是本地/低并发模块。后续如高并发可加 pg_trgm 或 FTS 索引，不改变接口。
- 输入文本/关键词/分页有上限；正则逐词转义（含 . ^ $ | ( ) [ ] { } 等）避免注入式元字符。
- 不记录问诊全文日志（服务未打 request body）；数据库本机，遵循项目现有鉴权（项目当前未在此模块加额外验证）。
- 医疗安全：每次分析都带固定 disclaimer；urgentSigns 引发单独 safetyNotice，建议 120/急诊；不构成诊断或处方。

## 4.11 已知限制 / 后续

- 规则匹配是“关键词命中 + 来源权重”，未做真正的中医辨证分型；需要使用专业医师审核/更大专家词典。
- 原表无结构化的证候/症状关系；不能把方剂直接叫“处方推荐”，API 名字为 recommendation、页面必须显示“知识参考”。
- 未迁移 MySQL ON UPDATE CURRENT_TIMESTAMP 语义（与原迁移结果一致）；本模块不依赖该行为。
- source 的 categoryId 是 typeid 精确匹配；选择 SECTION/CHANNEL 的 id 目前不会自动带其下全部 ITEM。前端应让用户从 ITEM 选择或直接按 keyword 搜。
- 新表的备份、清理策略沿用现有项目；建议 1 周观察后对 zysj_partial_bak 做处置（与第 1 轮迁移方案一致）。

## 4.12 部署步骤

1. 执行 <code>db_design/db_create/20261221_tcm_consultation.sql</code>（幂等）。
2. 启动应用：<code>mvn spring-boot:run -Dspring-boot.run.profiles=minimal</code>，或 Java 启动参数 <code>--spring.profiles.active=minimal</code>。
3. 打开 Knife4j：<code>http://localhost:8071/doc.html</code> → 分组 platform-aix → Tag “中医问诊-会话”、“中医问诊-知识库”。
4. 浏览器/curl 验证：GET stats → GET categories → GET knowledge → POST sessions → GET detail → PUT intake → complete。
5. 本机若已有应用实例，二次验证请使用 <code>--server.port=18071 --platform.aix.server.port=18090</code> 并覆盖 agent.cache.path，避免 RocksDB cache 锁；这与模块代码无关，是框架启动环境问题。

回滚：接口是增量新增；出问题可停用模块/回退 git 变更，新表可 <code>DROP TABLE zysj.tcm_consult_session</code>，原 4 张 zysj 表未改。
