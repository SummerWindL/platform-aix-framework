# 岐黄问诊 · tcm-web

> 基于 zysj 知识库的中医四诊知识辅助前端 · platform-aix-framework · 2026-12-21

一个安静、克制、可追溯的中医问诊界面：写下主诉，补录望闻问切，让规则匹配把线索和出处摊开。
它**不是**诊断工具，**不**开处方，也不调用大模型。

![首页桌面端](documentation/screenshots/home-desktop.png)

## 快速开始

前置：Node >= 20（本机用 v26），并且 platform-aix-framework 后端已启动在 <code>http://127.0.0.1:8071</code>（包含 TCM 模块和 zysj 数据）。

~~~bash
cd platform-aix-framework/tcm-web
npm ci
npm run dev
# http://127.0.0.1:5173  → 未登录会跳到 /login
~~~

### TCM 账号与登录

TCM 有独立账号表 `zysj.tcm_user`（不是 Pikai 的 `t_pikai_user`）。先应用迁移：
`db_design/db_create/20261226_tcm_user_and_ownership.sql`，再在后端启动前设置首个管理员（只有表里没有用户时才会创建）：

```bash
export TCM_BOOTSTRAP_ADMIN_EMAIL='admin@example.com'
export TCM_BOOTSTRAP_ADMIN_PASSWORD='换成强密码'
```

启动后访问 /login，用该邮箱和密码登录；也可在 /register 自助注册普通用户。普通用户只读自己的问诊档案；临床医师（CLINICIAN）/质控审阅（REVIEWER）可只读查看全部；管理员在「角色管理」页（/admin）修改角色、启停账号、重置密码，并可在档案页勾选「查看全部用户的问诊」（API `all=true`）。
TCM JWT 带 `aud=tcm`、`role` 和 `tv`（token_version）claim，与 Pikai 的 `aud=pikai` token 不互通；改角色、停用、改密、重置密码、退出都会立即使旧 token 401。自己的密码在 /account/password 修改。

> 旧的安全闸仍在：`/api/tcm/**` 也接受 `X-TCM-API-Key`（服务自动化/兼容，按管理员处理）。
> dev 的 Vite proxy 会从 `TCM_API_KEY` 注入该 header；普通浏览器登录不需要它。生产优先走 TCM 登录 JWT，不要再把 API key 暴露到浏览器 bundle。

- 默认 proxy 目标 <code>http://127.0.0.1:8071</code>；如果后端在别的端口：
  <code>TCM_API_PROXY_TARGET=http://127.0.0.1:18071 TCM_API_KEY=… npm run dev</code>
- 生产构建：<code>npm run build</code> → <code>dist/</code>；<code>npm run preview</code> 预览。
- 前后端同源部署时直接用相对 /api；不同域名时设 <code>VITE_API_BASE_URL</code> 并把前端域加入后端 CorsConfig（或走同源反向代理）。
- 本机 npm 缓存权限异常时用 <code>NPM_CONFIG_CACHE=/tmp/tcm-npm-cache npm ci</code>。

### 端口/CORS 的已踩坑

后端 CorsConfig 只允许固定 origin，Vite 代理转发浏览器 Origin 会使 POST/PUT 返回 “Invalid CORS request”。
<code>vite.config.ts</code> 的 proxy.configure 已在 proxyReq 上移除 origin/referer 作为 dev 同源代理方案。若直连跨域，请改后端 allowedOrigins。

## 脚本

| 命令 | 说明 |
|---|---|
| <code>npm run dev</code> | Vite dev server :5173，/api 代理 |
| <code>npm run build</code> | tsc 严格检查 + Vite 生产构建（页面按路由 lazy split） |
| <code>npm run preview</code> | 预览 dist :4173 |
| <code>npm run typecheck</code> | tsc --noEmit |
| <code>npm run lint</code> | ESLint 9 flat config，0 warning |
| <code>npm test</code> | Vitest 2 文件 / 9 测试 |
| <code>npm run test:e2e</code> | Playwright 4 journeys（需要后端、Chrome 和 TCM_E2E_EMAIL/PASSWORD） |

E2E 示例：

~~~bash
TCM_E2E_EMAIL=tcm-e2e@example.test TCM_E2E_PASSWORD='TcmE2E#2026!' \
TCM_API_PROXY_TARGET=http://127.0.0.1:18071 npx playwright test
# 后端启动时需设 TCM_BOOTSTRAP_ADMIN_EMAIL/PASSWORD（空表时创建管理员）；TCM_API_KEY 仍用于 afterEach cleanup 回退
~~~

## 页面与路由

| 路由 | 页面 | 做什么 |
|---|---|---|
| /login | LoginPage | TCM 独立账号登录（JWT） |
| /register | RegisterPage | 自助注册普通 TCM 账号并自动登录 |
| /account/password | ChangePasswordPage | 修改自己的密码并撤销旧 token |
| / | HomePage | 一句箴言、四诊圆盘、实时 stats、三步流程、四类 source |
| /consult | ConsultPage | 主诉 + 基本信息 + 望闻问切；localStorage 草稿 |
| /consultations | ConsultationsPage | URL 状态驱动的搜索/筛选/分页档案 |
| /consultations/:id | ConsultationDetailPage | terms、四类 tabs、评分、补四诊 sheet、重算、完成、删除 |
| /knowledge | KnowledgePage | source tabs、大搜索条、分类树 + 分类档案、分页、URL 深链 |
| /knowledge/:source/:id | KnowledgeDetailPage | source-aware 原文、raw attributes、相关、同名异出处 |
| /guide | GuidePage | 模板、89 个症状词、12 个急危词、怎么读结果 |
| * | NotFoundPage | 404 空态 |

## 技术架构

- React 19.3 + TypeScript 5.9 + Vite 7.3
- React Router 7：路由 = UI 状态；知识搜索/分类/分页/档案筛选全在 URL query。
- TanStack Query 5：所有 server state；cache key、placeholderData、mutation invalidate。
- React Hook Form + Zod 4：字段级校验、错误提示。
- Zustand persist：只存 /consult 的草稿；提交/清空清除。
- 原生 CSS variables 设计系统：paper / pine / cinnabar；无巨型 UI 库。
- React.lazy 页面级代码分割；Playwright + Vitest + ESLint。
- 安全：旧网页内容用 DOMParser 去标签/解实体及 normalizeSourceText 后作为 React 文本节点渲染，不用 dangerouslySetInnerHTML。
- 关联：分类树节点带 `contentCount / hasProfile / preferredSource`；带 cell_neirong 的“名医”等分类会显示档案（如 沈丕安）；同名多出处用 same-name 关系（如 一字散）。用户界面统一使用「岐黄知识库」品牌，不出现 zysj。

目录：

~~~text
src/{api,components,pages,lib,stores,styles,test}
e2e/tcm.spec.ts
documentation/  设计 + 自验证 + screenshots
~~~

## 设计与验收文档

1. [01 产品与体验设计](documentation/01-product-design.md) — 用户旅程、信息架构、逐页内容与状态矩阵
2. [02 设计系统](documentation/02-design-system.md) — color tokens、字体、组件、动效、响应式
3. [03 技术架构](documentation/03-technical-architecture.md) — 分层、路由、接口映射、query cache、表单/错误/测试策略
4. [04 自验证记录](documentation/04-self-verification.md) — 质量门结果、E2E、发现并修的问题、截图复核
5. 后端接口文档：[TCM_CONSULTATION_API.md](../api-docs/TCM_CONSULTATION_API.md)
6. 后端设计入口：[api-docs/tcm-consultation/README.md](../api-docs/tcm-consultation/README.md)
7. [参考站 API 关联分析](../api-docs/tcm-consultation/06-source-relation-analysis.md) — 公开接口观察 → 分类档案 / 同名关系的落地

## 设计稿/截图

- [home-desktop.png](documentation/screenshots/home-desktop.png)
- [consult-workbench-desktop.png](documentation/screenshots/consult-workbench-desktop.png)
- [consult-detail-desktop.png](documentation/screenshots/consult-detail-desktop.png)
- [knowledge-desktop.png](documentation/screenshots/knowledge-desktop.png)
- [knowledge-detail-desktop.png](documentation/screenshots/knowledge-detail-desktop.png)
- [category-profile-desktop.png](documentation/screenshots/category-profile-desktop.png) — 「沈丕安」分类档案（新）
- [home-mobile.png](documentation/screenshots/home-mobile.png)
- [consult-workbench-mobile.png](documentation/screenshots/consult-workbench-mobile.png)

## 边界

- 这是规则检索的中医知识辅助工具；所有结果带 disclaimer，命中急症词时出现 safetyNotice。
- 不发真实处方、不做疗效承诺；分数是相关度，不是患病概率。
- 无登录/用户系统（后端未接鉴权），草稿仅存本机浏览器。
