# 04 · 自验证记录

> 2026-12-21 · 岐黄问诊 tcm-web · Node v26.15.1 / npm 11.21.3

## 4.1 验证环境

- 前端：Vite dev server <code>127.0.0.1:5173</code>，<code>/api</code> 代理到真实 TCM 后端。
- 后端：隔离实例 <code>127.0.0.1:18071</code>（platform-aix-framework + TCM 模块，真实 PostgreSQL zysj，318,811 行知识）。
- 浏览器：Playwright + 系统 Google Chrome（headless），locale zh-CN，timezone Asia/Shanghai。
- 初始轮：测试前 zysj.tcm_consult_session 为空；测试后 consultationCount=0 / completedCount=0（清理成功）。4.7 回归后有 3 条用户手动建的 patientName=null 会话，不是 E2E 产物。

## 4.2 质量门结果

| 命令 | 结果 |
|---|---|
| <code>npx tsc --noEmit</code> | 通过，0 个错误 |
| <code>npm run lint</code> | 通过，0 error / 0 warning |
| <code>npm test</code> | 2 个 test file / 9 个测试全部通过（+1 条 BBCode normalize 测试） |
| <code>npm run build</code> | 通过；入口 chunk 358.68 KB（gzip 115.06 KB），页面按路由 lazy split；构建有 zod 依赖注释的非阻断 Rollup 提示 |
| <code>npx playwright test</code> | 3 个 E2E journey 全部通过（1.8m）；真实后端数据；结束后已清理 |

最后一次完整 E2E 输出：

~~~text
Running 3 tests using 1 worker
[1/3] 问诊闭环：首页 → 问诊台 → 结果 → 补四诊 → 归档 → 档案 → 删除
[2/3] 知识库：搜索过滤 → 详情 → 返回 → 分类树 → source 切换
[3/3] 指南、404 和移动端：信息完整且无横向溢出
  3 passed (1.8m)
~~~

## 4.3 E2E 覆盖的真实流程

### 路径 A — 问诊闭环

1. 首页加载：318,811 数据（stats 请求）、source cards=4；截图 home-desktop。
2. 点主按钮 → /consult；点快捷 chip “失眠”写入主诉；填主诉、基本信息、望闻问切；显示“草稿已自动保存”。
3. 点 “开始分析” → POST /sessions（真实请求，7 秒左右的规则匹配）；页面跳转 /consultations/:id。
4. 详情页：H1 是主诉；11 个 matchedTerms；4 个 reference tabs；20 条 recommendation；显示“已收录这份问诊”。
5. 点 “补充四诊” → 原生 dialog 打开；修改问诊后 PUT /intake → dialog 关闭；线索仍含“失眠”。
6. 点 “重新分析” → POST /reanalyze；200；术语保持。
7. 点 “标记为完成” → POST /complete；状态“已归档”，补充四诊按钮消失。
8. /consultations：按姓名/主诉搜索，状态 Chip、列表卡片含 “已归档”。
9. 从列表回到详情，点 “删除此次问诊”接受 confirm → DELETE；回列表出现“已删除这份问诊记录。”；API 再 GET 该 id 返回 code 404。
10. 测试结束由 afterEach 清理保险再次尝试删除（已删，忽略）。

### 路径 B — 知识库

1. /knowledge 显示 4 个 source tab（52,055 / 18,295 / 166,423 / 80,809）。
2. 搜 “头痛”：GET /knowledge → total=1,411；首条 “立止头痛散”。
3. 点卡片 → GET /knowledge/formula/35436；显示“功能主治”“处方组成”“用法用量”；展开 raw fields 有 open 属性；相关条目区域加载。
4. browser back 后 keyword input 仍为 “头痛”（URL state 回填）。
5. 清空 keyword → 切到 典籍理论 → 展开分类树 中医世家 → 家传医书 → 《瘟疫方论》→ URL categoryId=26 + active filter。
6. 切到 综合知识 → source=article 且 categoryId 被清空。

### 路径 C — 指南 / 404 / 移动端

1. /guide：symptom cloud 89 个 span、guide urgent signs 12 个。
2. /this-page-does-not-exist → 404 页 “这一页，没有被收录。”。
3. 390×844：home、knowledge、consult 三个页面 <code>document.documentElement.scrollWidth - window.innerWidth <= 1</code>（实际为 0）；移动导航可展开；截图 home-mobile、consult-workbench-mobile。

### 15 个接口覆盖矩阵

| 接口 | 覆盖路径 |
|---|---|
| GET /stats | 首页 hero-stats / 知识库 tabs |
| GET /categories | 知识库 classification tree（hasProfile / contentCount） |
| GET /categories/{id} | 沈丕安分类档案（cell_neirong 2,133 字） |
| GET /template | 问诊台 placeholder / Guide |
| GET /knowledge | 知识库搜索 |
| GET /knowledge/{source}/{id} | 知识详情 |
| GET /knowledge/.../related | 知识详情相关条目 |
| GET /knowledge/.../same-name | 一字散同名异出处 2 条 |
| POST /sessions | 创建问诊 |
| GET /sessions | 档案列表 + 搜索 |
| GET /sessions/{id} | 详情 / 回到详情 |
| PUT /sessions/{id}/intake | 侧滑补录 |
| POST /sessions/{id}/reanalyze | 重新分析 |
| POST /sessions/{id}/complete | 标记完成 |
| DELETE /sessions/{id} | 删除确认 + 列表通知 |

## 4.4 自验证中发现并修复的问题

| 问题 | 根因 | 修复 |
|---|---|---|
| 首次 E2E 找不到 #patientName | 基本信息 <code>details</code> 默认折叠 | E2E 先点 summary 打开；实际 UI 故意默认折叠。 |
| 390px 页面 scrollWidth=393 | 四诊圆盘两侧竖排 decoration note 超出 ±46px | <=760px 隐藏 orbit note，重测 overflow=0 |
| 桌面 top nav 出现两个“开始问诊”按钮 | layout.css 的 .primary-nav__mobile-cta display:none 被后加载的 .btn display:inline-flex 覆盖 | 提高 specificity：.primary-nav .primary-nav__mobile-cta；移动 header CTA 同理 |
| 浏览器 POST 返回 “Invalid CORS request” | 后端 CorsConfig 只允许 localhost:3000 / pikai.cloud；Vite 代理转发原 Origin | vite.config.ts proxy.configure removeHeader('origin'/'referer')；文档记录生产 CORS 要求 |
| 跳转详情后 fullPage 截图里 sticky header 出现在页面中段 | 路由切换时窗口仍停在原表单 scroll；smooth scroll 让复位延后 | ScrollToTop 改 useLayoutEffect + history.scrollRestoration='manual' + scrollBehavior auto 瞬时复位；E2E 等待 scrollY=0 |
| ESLint 4 个 setState-in-effect error | 旧写法在 effect 中同步 setState | AppShell 去掉 effect 改 nav click 关菜单；CategoryTree 改 derived pendingPath；keyword 用 render-time prop adjustment |
| 路由大 chunk >500k 警告 | 静态 import 全部页面 | React.lazy 全部页面 + Suspense fallback + 移除 route error 组件到单独文件，主包 358.65 kB |
| 诊断脚本引起 lint errors | 临时 Node 脚本使用 window/document 未配置 globals | 已删除临时脚本；lint 0 issue |

## 4.5 截图复核

截图位于 <code>documentation/screenshots/</code>。它们是 Playwright 真实页面在 1280px / 390px 下 fullPage 截图，经 read_image 人工复核：

| 截图 | 观察 |
|---|---|
| [home-desktop.png](screenshots/home-desktop.png) | 标题/四诊盘/318,811 数据/流程/四类 source/深绿 CTA/页脚层级清楚；没有控件溢出 |
| [consult-workbench-desktop.png](screenshots/consult-workbench-desktop.png) | 左右两栏、表单和 sticky 案边卡对齐；密集字段有呼吸感；进度/摘要正确 |
| [consult-detail-desktop.png](screenshots/consult-detail-desktop.png) | 11 个线索、tabs、评分条、20 条卡片；header 位于顶部，无布局错位 |
| [knowledge-desktop.png](screenshots/knowledge-desktop.png) | 4 source tabs、total=1,411、2 column cards、分类树窄侧栏正常 |
| [knowledge-detail-desktop.png](screenshots/knowledge-detail-desktop.png) | 大标题、功能主治先行、raw fields 折叠、相关条目 4 条 |
| [home-mobile.png](screenshots/home-mobile.png) | 390px 移动导航展开；no overflow；source cards 2 列 |
| [consult-workbench-mobile.png](screenshots/consult-workbench-mobile.png) | 表单单栏、四诊单列、按钮全宽；无水平溢出 |
| [category-profile-desktop.png](screenshots/category-profile-desktop.png) | 沈丕安分类档案「药食同源」；已展开正文；无同分类条目的 ARCHIVE ONLY 空态；未出现 zysj 文案 |

## 4.6 尚未覆盖 / 已知限制

- 只在 Chrome（Playwright channel=chrome）运行过 E2E；没有 Safari/Firefox、没有真实读屏软件测试。
- 没有视觉回归基线（只做了截图人工复核），后续可在 CI 加 Playwright snapshot。
- 没有测网络很慢、断网后重试的自动化路径；查询重试按钮已实现但未由 E2E 触发。
- 数据依赖后端 18071 实际启动；CI 需先启动后端（含 DDL）再运行 <code>npm run test:e2e</code>。
- 后端 CORS 仍只允许固定 origin；生产同源代理或改 CorsConfig 是部署步骤，不在前端代码里冒充全自动。
- 设计稿与实现同源 token；未要求 100% pixel-perfect 对标外部设计稿（v1 为从零设计）。

---

## 4.7 分类索引 0 条的最终结论：漏算了 cell_neirong 分类档案（2026-12-21 晚）

### 起因

用户截图：分类选中「沈丕安」但右上为 <code>INDEX · FORMULA / 浏览 方剂</code>，结果 0 条。

### 中间结论（已被复核推翻，保留教训）

- 沈丕安：<code>zysjcell.cell_id=1178</code>，<code>cell_0=701 名医</code> → <code>cell_1=2 当代名医</code>，目录 <code>/mingyi/shenpian/</code>；
- 三张内容表 <code>typeid=1178</code> 的计数都为 0；按 contentCount 口径 1,229 节点里 230 个为 0（名医 429 中 173 个）；
- 当时据此将这 230 个分类标“暂无”并禁用，还写了“目录空项”文案——**这是漏算，必须撤回**：zysjcell 自己带 cell_jianjie / cell_neirong 正文，不是只有目录。

### 按参考站 API 复核后的修正

- 详见 [06 参考站 API 关联分析](../../api-docs/tcm-consultation/06-source-relation-analysis.md)。
- <code>POST https://www.zysjw.com.cn/api/search</code> q=沈丕安 → total=1，唯一结果 <code>category_code=mingyi</code>、<code>url=/mingyi/shenpian/index.html</code>。
- 该页面标题「沈丕安 - 名医 - 中医世家」，正文开头「沈丕安：药食同源　医养天下」与本地 <code>zysjcell.cell_neirong</code>（cell_id=1178，2,133 字）一致；<code>cell_wenjianjia=/mingyi/shenpian/</code>。结论：<strong>分类档案是内容，不是目录空项。</strong>
- 复核：1,229 个节点中 <code>hasProfile</code>（cell_jianjie 或 cell_neirong 非空）=1,177；所有 ITEM 级分类都有 contentCount 或 hasProfile。ITEM 级 contentCount=0 且 hasProfile=false 为 **0**。原先的“230 空目录”是只算 typeid 的误判，已纠正文档。
- 参考站同页合并同名多出处：<code>/zhongyaofang/yizisan/index.html</code> 有 3 个出处 section，对应本地 zysjyj 的 3 行一字散；沉淀为“同名条目”关系。

### 最终修复

- 后端：<code>GET /categories</code> 节点新增 <code>hasProfile</code>；新增 <code>GET /categories/{id}</code>（channelTitle/sectionTitle/summary/content/contentLength/hasProfile）；<code>GET /stats</code> 加 <code>profileCount=1,177</code>。
- 后端：新增 <code>GET /knowledge/{source}/{id}/same-name</code>（同 source 内标题完全相同的其他出处，最多 limit 条）；实测一字散 1324 → 19186、19187 两条。
- 前端：纯档案分类标“档案”且可点击（不再禁用）；选中后显示 CategoryProfile 档案卡，支持展开正文（BBCode/旧 HTML 经 normalizeSourceText 转纯文本）。像沈丕安这样无同分类条目的，文案改为“这个分类没有额外的同分类条目。”，不再说“暂未收录”。
- 保留上一轮正确部分：contentCount/preferredSource 自动切 source（《中医基础理论》150→theory）；typeid 直接命中为 0 但 hasProfile=true 的 ITEM 不参与禁用。
- 文案：用户可见的 zysj/ZYSJ/zysjcell 全部去掉，改「岐黄知识库 / 岐黄 / 分类档案 / 知识分类」；包含 aria-label 与后端 disclaimer 默认文案。
- 新增截图 [category-profile-desktop.png](screenshots/category-profile-desktop.png)：沈丕安档案（2,133 字）与「档案」树项。

### 回归

- 后端 <code>mvn -o -q -DskipTests compile</code> 通过；18071 API：categories/1178 → hasProfile=true、contentLength=2133；stats.profileCount=1177；same-name 1324 → 2 条。
- 前端 tsc / lint / unit / build 通过；Playwright <strong>3 passed (1.8m)</strong>。
- E2E 新增：沈丕安档案可展开正文「标本虚实论病机」；分类树沈丕安 enabled 且标“档案”；头部 1,177 份分类档案；一字散同名条目 2 条；自动 source 切换保留。
- 回归后 DB 里另有 3 条 patientName=null 的会话（id 11–13，17:02–17:11，是用户手动测试），不属于 E2E 产物，未删除。E2E 的“端到端-林女士”记录均被清理。
