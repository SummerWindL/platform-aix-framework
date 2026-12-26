# 03 · 前端技术架构

> 岐黄问诊 · tcm-web · 2026-12-21

## 3.1 技术栈

| 领域 | 选型 | 理由 |
|---|---|---|
| 视图 | React 19 + TypeScript 5.9 | 组件化；strict 类型让接口/状态少出错 |
| 构建 | Vite 7 + @vitejs/plugin-react | 秒级 HMR；原生 TS/ESM；dev proxy |
| 路由 | React Router 7 (createBrowserRouter) | 路由即页面状态；可深链；可扩展嵌套路由 |
| 服务端状态 | TanStack Query 5 | cache/staleTime/retry/keepPreviousData；避免手写 loading 状态机 |
| 表单 | React Hook Form + Zod 4 + @hookform/resolvers | 小而快，共享 schema 做字段级校验 |
| 本地状态 | Zustand 5 (persist) | 只存“问诊草稿”，与服务端缓存解耦；刷新不丢字 |
| 图标 | lucide-react | 树摇、一致线性风格 |
| 样式 | 原生 CSS variables + CSS layers | 无运行时开销；token 唯一维护；不依赖 UI 库 |
| 单测 | Vitest + Testing Library + jsdom | 与 Vite 共用 transform；测 helper 和表单校验 |
| E2E | Playwright (channel=chrome) | 真浏览器跑完整创建/结果/知识库流程 + 截图 |
| 规范 | ESLint 9 + typescript-eslint | 与 TS 严格模式互补 |

## 3.2 分层架构图

~~~mermaid
flowchart TB
    subgraph Browser["浏览器"]
        Router["React Router 7<br/>routes / URL 参数"]
        Pages["pages/*<br/>Home · Consult · Consultations · Knowledge · Guide"]
        Components["components/*<br/>布局 / 表单 / 卡片 / 状态组件"]
        RHF["React Hook Form + Zod<br/>表单局部状态"]
        Zustand["Zustand persist<br/>问诊草稿 localStorage"]
        Query["TanStack Query<br/>server state cache"]
        API["api/client.ts<br/>fetch + ApiError"]
        CSS["styles/*.css<br/>design tokens"]
    end
    Backend["Spring Boot platform-aix-framework<br/>/api/tcm/consultation/**"]

    Router --> Pages
    Pages --> Components
    Pages --> RHF
    RHF --> Zustand
    Pages --> Query
    Query --> API
    API -->|"same-origin /api<br/>Vite dev proxy"| Backend
    Components --> CSS
    Pages --> CSS
~~~

**状态归属**

- URL / React Router：route id、source、keyword、categoryId、pageNum、status —— 可分享、可刷新、可后退。
- TanStack Query：所有服务端数据 / mutation 后的 cache 更新。
- React Hook Form：表单输入值和字段级 errors。
- Zustand persist：仅 /consult 的草稿；localStorage key 为 qihuang-consult-draft-v1。
- 普通 useState：tab、sheet 开关等局部 UI。

## 3.3 目录结构

~~~text
tcm-web/
  package.json
  vite.config.ts
  tsconfig.json
  eslint.config.js
  index.html
  .env.example
  documentation/                         # 设计 + 自验证记录
  public/favicon.svg
  src/
    main.tsx
    router.tsx
    api/{client.ts,types.ts,queries.ts}
    components/layout/AppShell.tsx
    components/ui/{StateBlock,SourceBadge,StatusBadge,UrgentBanner,Decorative}.tsx
    components/consultation/{ConsultationForm,RecommendationCard,IntakeSheet}.tsx
    components/knowledge/{KnowledgeCard,CategoryTree}.tsx
    pages/{HomePage,ConsultPage,ConsultationsPage,ConsultationDetailPage,KnowledgePage,KnowledgeDetailPage,GuidePage,NotFoundPage}.tsx
    lib/{constants,format,form,labels,validation,useDocumentTitle}.ts
    stores/draftStore.ts
    styles/{tokens,base,layout,components,pages}.css
    test/{setup.ts,format.test.ts,validation.test.ts}
  e2e/tcm.spec.ts
  playwright.config.ts
~~~

## 3.4 路由表

| Path | Page | 说明 |
|---|---|---|
| / | HomePage | 产品介绍、实时 stats、四诊盘、source cards |
| /consult | ConsultPage | 问诊工作台（新建）；draft persist |
| /consultations | ConsultationsPage | 档案列表（URL 保存 status/keyword/page） |
| /consultations/:id | ConsultationDetailPage | 结果详情 + tabs + 侧滑编辑 + 完成/删除 |
| /knowledge | KnowledgePage | 分类树 + source tabs + 分类档案 + 搜索 + 分页（全在 URL） |
| /knowledge/:source/:id | KnowledgeDetailPage | 原表详情 + 相关 + 同名异出处 |
| /guide | GuidePage | 采集模板、词典、急症提示 |
| * | NotFoundPage | 404 |

AppShell 的 Outlet 套在所有页面外：sticky TopNav + footer + skip link + ScrollToTop。

## 3.5 接口映射

| # | 接口 | 前端 API 函数 | 使用处 |
|---:|---|---|---|
| 1 | GET /stats | getStats | 首页 stats、知识页 source 计数、profileCount |
| 2 | GET /categories | getCategories | 知识页侧栏分类树（contentCount / hasProfile） |
| 3 | GET /categories/{id} | getCategoryDetail | 分类档案卡（沈丕安等 cell_neirong） |
| 4 | GET /template | getTemplate | 问诊台 placeholder、指南页 |
| 5 | GET /knowledge | searchKnowledge | 知识库结果、无 keyword 的探索列表 |
| 6 | GET /knowledge/{source}/{id} | getKnowledgeDetail | 知识详情页 |
| 7 | GET /knowledge/{source}/{id}/related | getRelated | 详情页相关条目 |
| 8 | GET /knowledge/{source}/{id}/same-name | getSameName | 详情页同名异出处（一字散） |
| 9 | POST /sessions | createConsultation | 问诊台提交 |
| 10 | GET /sessions | listConsultations | 问诊档案列表 |
| 11 | GET /sessions/{id} | getConsultation | 会话详情 |
| 12 | PUT /sessions/{id}/intake | updateIntake | 详情侧滑补录 |
| 13 | POST /sessions/{id}/reanalyze | reanalyzeConsultation | 详情 “重新分析” |
| 14 | POST /sessions/{id}/complete | completeConsultation | 详情 “完成问诊” |
| 15 | DELETE /sessions/{id} | deleteConsultation | 详情 “删除”；确认后清缓存跳列表 |

### Query keys

~~~ts
queryKeys = {
  stats: ['tcm','stats'],
  template: ['tcm','template'],
  categories: ['tcm','categories'],
  categoryDetail: (id) => ['tcm','category-detail',id],
  knowledge: (params) => ['tcm','knowledge', params],
  knowledgeDetail: (source,id) => ['tcm','knowledge-detail',source,id],
  knowledgeRelated: (source,id,limit) => ['tcm','knowledge-related',source,id,limit],
  knowledgeSameName: (source,id,limit) => ['tcm','knowledge-same-name',source,id,limit],
  consultations: (params) => ['tcm','consultations',params],
  consultation: (id) => ['tcm','consultation',id],
}
~~~

- stats/template/categories/categoryDetail：staleTime 5 分钟，无窗口聚焦刷新；详情页同分类相关与同名条目 staleTime 60 秒。
- 参考站 API 的语义分析与落地：[06-source-relation-analysis.md](../../api-docs/tcm-consultation/06-source-relation-analysis.md)。
- knowledge / list：staleTime 30s；placeholderData: keepPreviousData，翻页不闪空。
- 创建成功：setQueryData → invalidate consultations 根 → navigate 详情。
- 更新 intake：setQueryData(consultation(id), data) → invalidate 列表；重算、完成同理。
- 删除成功：invalidate 列表 → navigate /consultations，带 state notice。

## 3.6 API client 约定

- 统一入口 request<T>(path, options)，拼 VITE_API_BASE_URL（可选，默认空）+ /api/tcm/consultation。
- 解析信封 {code,message,data,timestamp}：HTTP 非 2xx 或 code != 200 → 抛 ApiError(code,message,timestamp)。
- 网络失败 → ApiError(0, “无法连接问诊服务，请确认本地后端已启动”)。
- 读 query 时传入 AbortSignal；组件 unmount 会 cancel fetch。
- 查询参数：undefined / null / 空串不发送；所有都通过 URLSearchParams 编码。
- Vite dev/test server 代理 /api 到 TCM_API_PROXY_TARGET（默认 http://127.0.0.1:8071），避免跨域。
- 生产下同源部署即可；分离域名时设 VITE_API_BASE_URL。
- 实测踩坑：后端 CorsConfig 只允许 localhost:3000、pikai.cloud，Vite 代理默认携带浏览器 Origin 会让 POST/PUT 返回 “Invalid CORS request”。vite.config.ts 的 proxy.configure 在 proxyReq 上 removeHeader origin/referer，dev 代理视为同源请求；生产同源部署不用处理。若前后端不同域，需把前端域加入 CorsConfig.allowedOrigins 或用同源 Nginx 代理。

## 3.7 表单 / 校验

- Zod schema：主诉必填 <=2000；其余文本 <=5000；patientName <=64；age 为空或 0-150 整数；gender 枚举或空。
- zod 错误经 zodResolver 注入 RHF field errors；字段错误通过 aria-describedby 关联。
- 提交：toRequest(values) 把 age string → number | undefined，空字符串 trim 成 undefined。
- PUT intake 时从现有详情 detailToFormValues 预填，发送完整请求。
- /consult：watch → 写 Zustand persist draft；提交成功 form.reset + clear。
- 编辑表单位于 Sheet：key 绑定 updatedAt 重置实例；错误留表单。

## 3.8 错误、加载、空态

| 模块 | 组件 | 策略 |
|---|---|---|
| Query loading | Skeleton / LoadingState | 按组件形状占位，aria-busy |
| Query error | ErrorState | 显示 ApiError message，onRetry=refetch |
| Empty | EmptyState | 叶脉纹、title、description、CTA |
| Mutation | useMutation.isPending | 按钮 loading + disabled；error inline |
| 404 | EmptyState / NotFound | ApiError.code===404 区分 |
| 急症 | UrgentBanner | 置于 analysis 顶部，role=alert |
| 删除 | window.confirm | 文案写清不可恢复；成功跳列表 |

## 3.9 可测试性

- 纯函数：format.ts（legacy 文本清洗/数字）、validation.ts（zod schema）→ Vitest。
- 组件测试：状态组件 + 表单校验（Testing Library + jsdom）。
- E2E（Playwright，channel=chrome）：
  1. 首页 → 问诊台填主诉/四诊 → 提交 → 详情验证 matchedTerms/recommendations → 补充四诊 → 完成 → 列表可见。
  2. 知识库 → 搜索 “头痛” → 选 source → 打开详情 → 返回；验证 categories 侧栏和 total。
  3. 404 和 mobile viewport 截图、无横向溢出。
- 通过标准：npm run typecheck / lint / build / test / test:e2e 全绿；对 Playwright 截图做 read_image 人工复核。

## 3.10 命令与环境

~~~bash
cd platform-aix-framework/tcm-web
npm ci
npm run dev            # http://127.0.0.1:5173；/api 代理到 127.0.0.1:8071
TCM_API_PROXY_TARGET=http://127.0.0.1:18071 npm run dev
npm run build
npm run preview
npm run typecheck
npm run lint
npm test
npm run test:e2e
~~~

.env.example 提供 VITE_API_BASE_URL / TCM_API_PROXY_TARGET 两个可选项。
npm 本机 ~/.npm 缓存权限异常时，用 NPM_CONFIG_CACHE=/tmp/tcm-npm-cache。

## 3.11 性能与安全

- 首页 stats/template 可并行请求；列表搜索用 query cache + keepPreviousData；不轮询。
- Zod/zustand 订阅局部化；category tree 一次查询复用 Query 缓存。
- 防止 XSS：zysj 原内容含 [br] 与 &nbsp;，用 DOMParser 转为纯文本后由 React 文本节点渲染，不用 dangerouslySetInnerHTML。
- 只在 localStorage 存用户主动输入的草稿；成功提交或清空按钮会清除，不存 token。
- 输入长度与后端一致；API 错误信息原样展示前做常量文案，不拼接脚本。
- 依赖锁定 package-lock；可后续做依赖审计。

## 3.12 演进

v1 只覆盖当前 API：无需登录、无需上传、无需 LLM。
新增 source：改 SOURCE_META + types；新增页面：router + AppShell nav；主题通过 token 覆盖。
