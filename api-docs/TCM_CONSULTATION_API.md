# 中医问诊模块接口文档

> 版本 v1 · 2026-12-21 · platform-aix-framework
> 设计文档：[tcm-consultation/04-design.md](tcm-consultation/04-design.md)

## 1. 基础信息

| 项 | 值 |
|---|---|
| 本地地址（test profile） | <code>http://localhost:8071</code> |
| 路径前缀 | <code>/api/tcm/consultation</code> |
| 在线文档 | <code>http://localhost:8071/doc.html</code> → Knife4j 分组 <code>platform-aix</code> → Tag <code>中医问诊-会话</code> / <code>中医问诊-知识库</code> |
| OpenAPI JSON | <code>http://localhost:8071/v3/api-docs/platform-aix</code> |
| 请求/响应 | UTF-8 JSON；请求 Content-Type: application/json（GET 除外） |
| 鉴权 | 沿用工程现有全局配置；本模块未新增登录/鉴权注解 |

## 2. 通用约定

### 2.1 响应信封

成功（HTTP 200）：

~~~json
{
  "code": 200,
  "message": "成功",
  "data": {},
  "timestamp": 1797817674448
}
~~~

失败由项目现有 GlobalExceptionHandler 返回同构的 <code>code/message</code>；HTTP 状态通常仍为 200，**调用方要判断 body 里的 code**。

| code | 含义 |
|---:|---|
| 200 | 成功 |
| 400 | 参数错误、非法 source、已完成会话再修改、分页/词长超限等 |
| 404 | 问诊会话或知识条目不存在 |
| 500 | 序列化/解析/数据库等内部错误 |

### 2.2 枚举与约定

- <code>source</code>：<code>formula</code>（方剂）、<code>herb</code>（中药材）、<code>theory</code>（典籍理论）、<code>article</code>（综合知识）。路径/查询参数大小写不敏感，返回统一小写。
- <code>status</code>：<code>ANALYZED</code>（已分析）、<code>COMPLETED</code>（已完成）。返回为大写。
- <code>gender</code>：<code>MALE / FEMALE / OTHER / UNKNOWN</code>；服务层也接受 男/女/其他/未知。
- <code>pageNum</code> 从 1 开始；<code>pageSize</code> 默认 10，最大 50。
- 日期时间：从实测输出看是服务器时区的 <code>yyyy-MM-dd HH:mm:ss</code> 字符串（Jackson 全局配置）。
- <code>id</code>：会话/知识条目的 BIGINT/INTEGER，JSON 数字。
- 缺失值：字段可空时返回 <code>null</code>；知识详情 attributes 保留原表小写下划线列名。

### 2.3 限额

| 字段 | 约束 |
|---|---|
| chiefComplaint | 必填，trim 后非空，≤2000 字 |
| presentIllness / inspection / auscultation / inquiry / palpation | ≤5000 字 |
| patientName | ≤64 字 |
| age | 0-150 |
| keyword | ≤100 字；用空格/逗号分隔多个词，服务端按 OR 匹配 |
| pageSize | 1-50 |
| 知识详情相关 limit | 1-20（默认 5） |

## 3. 接口清单（15 个）

| # | 方法 | 路径 | 说明 |
|---:|---|---|---|
| 1 | GET | <code>/api/tcm/consultation/stats</code> | 知识覆盖统计 + 会话统计 |
| 2 | GET | <code>/api/tcm/consultation/categories</code> | 三级分类树（带 contentCount / hasProfile） |
| 3 | GET | <code>/api/tcm/consultation/categories/{id}</code> | 分类档案详情（cell_jianjie / cell_neirong） |
| 4 | GET | <code>/api/tcm/consultation/template</code> | 问诊采集模板 + 症状提示词 |
| 5 | GET | <code>/api/tcm/consultation/knowledge</code> | 分页搜索知识库 |
| 6 | GET | <code>/api/tcm/consultation/knowledge/{source}/{id}</code> | 知识详情 |
| 7 | GET | <code>/api/tcm/consultation/knowledge/{source}/{id}/related</code> | 同分类相关条目 |
| 8 | GET | <code>/api/tcm/consultation/knowledge/{source}/{id}/same-name</code> | 同名多出处条目 |
| 9 | POST | <code>/api/tcm/consultation/sessions</code> | 创建会话并立即分析 |
| 10 | GET | <code>/api/tcm/consultation/sessions</code> | 分页查询会话 |
| 11 | GET | <code>/api/tcm/consultation/sessions/{id}</code> | 会话详情（含 analysis） |
| 12 | PUT | <code>/api/tcm/consultation/sessions/{id}/intake</code> | 补充/修改四诊并重算 |
| 13 | POST | <code>/api/tcm/consultation/sessions/{id}/reanalyze</code> | 用当前输入重算 |
| 14 | POST | <code>/api/tcm/consultation/sessions/{id}/complete</code> | 完成/归档 |
| 15 | DELETE | <code>/api/tcm/consultation/sessions/{id}</code> | 删除会话 |

---

## 4. 知识库接口

### 4.1 GET /stats

**请求**：无参数

**响应 data**：

| 字段 | 说明 |
|---|---|
| schema | 固定 <code>zysj</code> |
| categoryCount | 1,229 |
| formulaCount / herbCount / theoryCount / articleCount | 52,055 / 18,295 / 166,423 / 80,809 |
| knowledgeTotal | 317,582（四个 source） |
| sourceTotal | 318,811（含分类） |
| consultationCount / completedCount | 当前 tcm_consult_session 计数 |
| disclaimer | 医疗免责声明 |
| generatedAt | 生成时间 |

~~~bash
curl -sS http://localhost:8071/api/tcm/consultation/stats
~~~

### 4.2 GET /categories

返回由 zysjcell 派生出的三级树：CHANNEL → SECTION → ITEM。节点字段：

| 字段 | 说明 |
|---|---|
| id | zysjcell.cell_id；ITEM 的 id 可作为 categoryId |
| channelCode | 原 cell_0 |
| title / pinyin | 分类标题 / 拼音 |
| level | CHANNEL / SECTION / ITEM |
| contentCount | 该 cell_id 作为 typeid 在四个内容源里的直接命中行数之和（非子树合计）；0 = 目录空项 |
| contentCounts | 仅非零 source -> 行数（空对象省略） |
| preferredSource | 直接命中数最多的 source code；空分类为 null |
| hasProfile | 该分类自身带 cell_jianjie / cell_neirong 档案（名医人物页等）；contentCount 为 0 时仍可点开 |
| children | 仅非空时序列化（叶子项省略 children） |

示例（截断）：

~~~json
{
  "code": 200, "message": "成功",
  "data": [
    {
      "id": 12, "channelCode": 301, "title": "中医书籍", "pinyin": "zhongyishuji", "level": "CHANNEL",
      "contentCount": 0, "preferredSource": null,
      "children": [
        {"id": 96, "channelCode": 301, "title": "中医教材", "pinyin": "...", "level": "SECTION",
         "contentCount": 0, "preferredSource": null,
         "children": [{"id": 44, "channelCode": 301, "title": "《中医基础理论》", "pinyin": "...", "level": "ITEM",
                      "contentCount": 150, "contentCounts": {"theory": 150}, "preferredSource": "theory"}]}
      ]
    }
  ],
  "timestamp": 1797817674448
}
~~~

- 说明：cell_1=0 为频道、cell_2=0 为分组标题、其余 cell_2>0 为条目。分类树的顶层频道数 10。
- categoryId 做的是 typeid 精确过滤，推荐传 ITEM 的 id；传 CHANNEL/SECTION id 目前不会自动包含子树。

### 4.2.1 GET /categories/{id}

返回分类档案详情（分类目录自己的简介/正文）：

| 字段 | 说明 |
|---|---|
| id / channelCode | cell_id / cell_0 |
| channelTitle / sectionTitle | 祖先频道、分组标题 |
| title / pinyin / level / folderPath | 分类标题、拼音、CHANNEL/SECTION/ITEM、原目录路径 |
| summary | cell_jianjie（可为 null） |
| content | cell_neirong 原文（可为 null；可能带旧 BBCode，前端 normalizeSourceText 后按文本渲染） |
| contentLength | cell_neirong 字符数 |
| hasProfile | 两者任一非空即 true |

不存在返回 404。实测 <code>GET /categories/1178</code>：沈丕安、名医/当代名医、hasProfile=true、contentLength=2133。
- **不能只按 typeid 判断空分类**：zysjcell 自己还带 cell_jianjie / cell_neirong 分类档案。例：沈丕安 cell_id=1178（名医/当代名医）的 typeid 命中 zysjllsj / zysjzhsj / zysjyj 都为 0，但 hasProfile=true，cell_neirong 有 2,133 字人物档案（从 2026-12-21 参考站 /api/search → category_code=mingyi → /mingyi/shenpian/index.html 反查确认）。
- 复核后全量：1,229 个节点里 1,177 个 hasProfile=true；所有 ITEM 级分类都有 contentCount 或 hasProfile。先前“230 个空目录”的口径漏算 cell_neirong，已纠正。
- 前端处理：ITEM 有数字显示 contentCount、纯档案显示“档案”且可点击（加载 /categories/{id} 正文）；点击有内容的 ITEM 时若当前 source 无直接命中，会自动切到 preferredSource；typeid count=0 且 hasProfile=true 不再被禁成“暂无”。

### 4.3 GET /template

无参数。返回给前端渲染的中医四诊采集模板，不落库。

- <code>version</code>：tcm-consult-lexicon-v1
- <code>title</code>：中医四诊信息采集模板
- <code>disclaimer</code>：医疗免责声明
- <code>sections</code>：3 组（basic 基本信息、chief 主诉与现病史、four-diagnosis 望闻问切四诊）；每个 field 有 name/label/type/required/placeholder/maxLength
- <code>symptomHints</code>：89 个规范症状词
- <code>urgentSigns</code>：12 个急危重症警示词
- <code>notes</code>：使用提示

### 4.4 GET /knowledge

**查询参数**

| 参数 | 必填 | 说明 |
|---|---|---|
| source | 是 | formula / herb / theory / article |
| keyword | 否 | ≤100 字；空格/逗号分隔多个词→OR；服务端转义后匹配；多词 | 
| categoryId | 否 | typeid 精确过滤（来自 categories 的 ITEM.id，或 typeid 39/40 等） |
| pageNum | 否 | 默认 1，≥1 |
| pageSize | 否 | 默认 10，1-50 |

**响应 data**：<code>source, keyword, categoryId, pageNum, pageSize, total, items[]</code>

items 是 TcmKnowledgeCard：<code>source, id, categoryId, categoryName, title, subtitle, excerpt</code>。excerpt 是源内容 LEFT 200 字；不返回全文。
keyword 为空时按 id 升序；非空时标题命中优先，再按 id 升序。

~~~bash
curl -sS --get 'http://localhost:8071/api/tcm/consultation/knowledge' \
  --data-urlencode 'source=formula' --data-urlencode 'keyword=头痛' --data-urlencode 'pageSize=3'
~~~

实测响应（截断）：

~~~json
{
  "code": 200, "message": "成功",
  "data": {
    "source": "formula", "keyword": "头痛", "categoryId": null,
    "pageNum": 1, "pageSize": 3, "total": 1411,
    "items": [
      {"source": "formula", "id": 35436, "categoryId": 39, "categoryName": "中药方剂",
       "title": "立止头痛散", "subtitle": null, "excerpt": "清热，通窍，止痛。主由风热上攻引起的头晕头痛..."}
    ]
  },
  "timestamp": 1797817678418
}
~~~

### 4.5 GET /knowledge/{source}/{id}

路径参数 source、id（例如 <code>/knowledge/formula/122</code>）。

**响应 data**：<code>source, id, categoryId, categoryName, title, attributes</code>。
attributes 用对应 zysj 原表的 <code>to_jsonb(row)</code>，保留原列名（小写下划线）：
- formula / herb：38 列的 zysjyj 原始行（mingcheng, gongnengzz, yongfayl, chufang, xingwei, guijing, duxing, ...）
- theory：zysjllsj 的 typeid/id/biaoti/neirong/bm1..bm4
- article：zysjzhsj 的 typeid/id/biaoti/neirong/tupian/zhailu/shijian/keyword

不存在返回 404；source 非法或 id 类型不对返回 400/框架 400。

~~~bash
curl -sS http://localhost:8071/api/tcm/consultation/knowledge/formula/122
~~~

实测：返回 formula 122 麻黄汤，attributes 38 个字段（含 chufang、gongnengzz、yongfayl 等）。

### 4.6 GET /knowledge/{source}/{id}/related

| 参数 | 说明 |
|---|---|
| limit | 默认 5，1-20 |

返回 <code>List&lt;TcmKnowledgeCard&gt;</code>：同 source 同 categoryId 的其他条目（按 id 排序、排除自身、取前 limit 条）。categoryId 为 null 时返回空数组；条目不存在 404。

### 4.6.1 GET /knowledge/{source}/{id}/same-name

| 参数 | 说明 |
|---|---|
| limit | 默认 5，1-20 |

返回 <code>List&lt;TcmKnowledgeCard&gt;</code>：同一 source 内标题完全相同的其他条目（排除自身、最多 limit 条）。依据参考站把多个出处版本合并为同一页的做法（例：一字散 3 个出处版本）。实测 formula 1324（一字散）返回 id 19186、19187 两条同名异出处记录。

---

## 5. 问诊会话接口

### 5.1 POST /sessions — 创建并立即分析

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| chiefComplaint | string | 是 | 主诉，≤2000 |
| patientName | string | 否 | ≤64 |
| gender | string | 否 | MALE/FEMALE/OTHER/UNKNOWN（或 男/女/其他/未知） |
| age | integer | 否 | 0-150 |
| presentIllness | string | 否 | 现病史，≤5000 |
| inspection | string | 否 | 望诊，≤5000 |
| auscultation | string | 否 | 闻诊，≤5000 |
| inquiry | string | 否 | 问诊，≤5000 |
| palpation | string | 否 | 切诊，≤5000 |

**示例请求**

~~~json
{
  "patientName": "接口联调-张女士",
  "gender": "FEMALE",
  "age": 35,
  "chiefComplaint": "入睡困难、心悸乏力、纳差两周",
  "presentIllness": "近两周工作劳累后出现入睡困难，夜间易醒，白天乏力。",
  "inspection": "面色少华，舌淡，苔薄白",
  "auscultation": "语声低微",
  "inquiry": "失眠多梦，心悸，乏力，食欲不振，大便稀",
  "palpation": "脉细弱"
}
~~~

**响应 data**：TcmConsultationDetail。除了上面的输入字段还包括：

| 字段 | 说明 |
|---|---|
| id | 新会话 id |
| status | <code>ANALYZED</code> |
| recommendationCount | 推荐条数（0-20） |
| createdAt / updatedAt / analyzedAt / completedAt | 时间（未完成为 null） |
| analysis | 见下 |

<code>analysis</code> 结构：

| 字段 | 说明 |
|---|---|
| algorithmVersion | <code>tcm-consult-rule-v1</code> |
| matchedTerms | 抽到的症状规范词/短语，最多 20 |
| urgentSigns | 命中的急危重症词（数组，可为空） |
| safetyNotice | urgentSigns 非空时的就医提示；否则 null |
| recommendations | 推荐数组（最多 20） |
| disclaimer | 固定免责声明 |

recommendations 元素：<code>source, id, categoryId, categoryName, title, score, matchedTerms, excerpt</code>。
score = term 在标题命中 +5 / 在 searchText 命中 +2；按 score DESC、id ASC；每 source 取前 5。

**实测（2026-12-21）**：上述请求约 7.36 秒（本地 553 MB zysj 无索引模糊匹配），id=3（联调临时会话，已删除），status=ANALYZED，recommendationCount=20：
- matchedTerms 示例（11 个）：乏力、心悸、食欲不振、腹泻、失眠、多梦、面色苍白、舌淡、苔白、脉细、语声低微；
- recommendations 前 5 个 formula：复方扶芳藤合剂(12)、八珍汤/八珍散(10)、归脾丸(10)、刺五加浸膏(8)、小儿腹泻外敷散(7)；
- theory/article 同样各取前 5；**这只是知识匹配，不是诊断/处方**。

### 5.2 GET /sessions — 分页列表

| 参数 | 说明 |
|---|---|
| status | 可选：ANALYZED / COMPLETED |
| keyword | 可选：患者姓名或主诉中子串（≤100） |
| pageNum | 默认 1 |
| pageSize | 默认 10，最大 50 |

返回 <code>TcmConsultationPage</code>：<code>pageNum, pageSize, total, items[]</code>。
items 为 TcmConsultationListItem：id, patientName, gender, age, chiefComplaint, status, recommendationCount, createdAt, updatedAt, analyzedAt, completedAt（不含四诊长文本/分析快照）。

### 5.3 GET /sessions/{id} — 详情

返回 <code>TcmConsultationDetail</code>（字段全部 + analysis）。不存在 → 404 code。

### 5.4 PUT /sessions/{id}/intake — 提交/修改四诊并重新分析

请求体与 POST /sessions 相同，但所有字段都可省略：**null/未传=不修改；可选字符串传 "" = 清空为 null**；chiefComplaint 传空/空白 → 400。
只允许 status=ANALYZED；已完成 → 400。执行后 updatedAt/analyzedAt 刷新，status 仍为 ANALYZED，快照被覆盖。

~~~bash
curl -sS -X PUT -H 'Content-Type: application/json' \
  -d '{"inquiry":"失眠多梦，心悸，乏力，食欲不振","palpation":"脉细弱"}' \
  http://localhost:8071/api/tcm/consultation/sessions/1/intake
~~~

### 5.5 POST /sessions/{id}/reanalyze — 用当前输入重算

无请求体。只重算 analysis_json / recommendation_count，不修改输入。已完成 → 400。响应也是 TcmConsultationDetail。

### 5.6 POST /sessions/{id}/complete — 完成/归档

无请求体。把 status 置 COMPLETED、completed_at 置 now；重复调用幂等。之后 intake/reanalyze 会被 400 拒绝；查询/删除仍可用。

### 5.7 DELETE /sessions/{id} — 删除

成功返回 <code>{"code":200,"message":"成功","data":"删除成功",...}</code>；不存在 404。物理删除不可恢复。

---

## 6. 调用链建议（前端/客户端）

1. <code>GET /template</code> 渲染表单；<code>GET /categories</code> 做分类选择；<code>GET /knowledge</code> 可做按需知识搜索。
2. <code>POST /sessions</code>（至少 chiefComplaint）→ 得到 id 和 analysis。
3. <code>GET /sessions/{id}</code> 展示结果/命中词/来源/免责声明；若 urgentSigns 非空，立即显示 safetyNotice。
4. 补录四诊后 <code>PUT /sessions/{id}/intake</code> 重算；如匹配口径变化，<code>POST /reanalyze</code>。
5. <code>POST /sessions/{id}/complete</code> 归档。不要将 <code>recommendations</code> 当作处方；需展示 disclaimer。

## 7. 示例：最小 curl 联调

~~~bash
BASE=http://localhost:8071/api/tcm/consultation
curl -sS "$BASE/stats"
curl -sS --get "$BASE/knowledge" --data-urlencode source=formula --data-urlencode keyword=咳嗽 --data-urlencode pageSize=2
curl -sS -X POST -H 'Content-Type: application/json' \
  -d '{"chiefComplaint":"咳嗽有痰，发热，头痛"}' "$BASE/sessions"
curl -sS "$BASE/sessions/1"
curl -sS -X PUT -H 'Content-Type: application/json' \
  -d '{"inspection":"舌红，苔黄","inquiry":"咳嗽，咳痰，口干"}' "$BASE/sessions/1/intake"
curl -sS -X POST "$BASE/sessions/1/reanalyze"
curl -sS -X POST "$BASE/sessions/1/complete"
curl -sS -X DELETE "$BASE/sessions/1"
~~~

> 注意：联调时创建的会话是临时数据，请完成后用 DELETE 清理；本次本地测试会话已删除。
