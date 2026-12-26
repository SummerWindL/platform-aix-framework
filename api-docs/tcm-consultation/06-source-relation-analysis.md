# 06 · 参考站 API 关联分析 → 本平台知识关系（2026-12-21）

参考站：<https://www.zysjw.com.cn/index.html>（中医世家）。只做了公开页面的只读抓取与公开 JSON API 的只读调用，没有登录、写操作或复制站内用户数据。

## 6.1 抓到的接口

| 请求 | 用途 | 响应字段 / 关键证据 |
|---|---|---|
| POST `/api/search` | 站内标题搜索；表单是 q（关键字）、p（页）、s（每页）、c（栏目 code，可选） | `{"e":0,"d":{"total","page","per_page","results":[{"title","url","category_code","category_name","dynasty","tags"}]}}` |
| GET `/api/hot?cat=zhongyaofang` | 栏目内热门推荐 | `d:[{url,title,views}]`，例如 四君子汤 1057 views |
| POST / GET `/api/interact` | 阅读互动计数 | `views / likes / shares / comments / last_view` |
| GET `/api/correction?url=...` | 页面纠错状态 | `{"e":0,"d":[]}` |
| `/api/bookmark`、`/api/home-comment` | 用户书签 / 首页评论（脚本里存在） | 未用于我们的知识关系 |

页面 HTML 里还有 `category_code` 对应栏目（`/so.html` 的栏目筛选）：`guji`、`zhongyaocai`、`zhongyaofang`、`lilunshuji`、`mingyi`、`bingzheng`、`yianxinde`、`zonghexinwen`、`zhengcefagui`、`zaji`、`ach`、`zhongyixueyuan`、`zhongyiyiyuan`、`benzhanxiangguan`。

## 6.2 关键发现：分类页本身也是内容

- `POST /api/search` 搜 `沈丕安`：`total=1`，唯一结果 `category_code=mingyi, category_name=名医, url=/mingyi/shenpian/index.html`。
- 打开该页面：`<title>沈丕安 - 名医 - 中医世家</title>`，正文开头是「沈丕安：药食同源　医养天下」，与本地 `zysj.zysjcell.cell_neirong`（cell_id=1178，2,133 字）一致；`cell_wenjianjia=/mingyi/shenpian/`。
- 结论：`zysjcell` 不只是目录。名医/专栏等分类的 `cell_neirong` 是独立可读内容，`cell_jianjie` 是简介；它们不在 `zysjllsj/zysjzhsj/zysjyj` 的 typeid 关系里。
- 全量：1,229 个 zysjcell 节点，`hasProfile`（`cell_jianjie` 或 `cell_neirong` 非空）=1,177 个；所有 ITEM 级分类都有 `contentCount>0` 或 `hasProfile=true`。所以“内容为 0”的叶子分类数为 **0**。之前只看 contentCount 得到的“230 个空目录”是口径漏算，已纠正。
- 反例：`沈丕安` contentCount=0、hasProfile=true、contentLength=2133；`《瘟疫方论》` contentCount=0、hasProfile=true（cell_jianjie 306 字）；`《中医基础理论》` contentCount=150、hasProfile=true、preferredSource=theory。

## 6.3 关键发现：同名多出处

- `GET /zhongyaofang/yizisan/index.html` 有 3 个 `<div class="section" id="ci...">`，每个 h2 各写一个出处（明·方贤着《奇效良方》 / 《杨氏家藏方》卷十一 / 《杨氏家藏方》卷二）；对应本地 `zysjyj` 里 `mingcheng='一字散'` 的 3 行（id 1324 / 19186 / 19187，chufang 各不同）。
- 站点做法 = 同 `mingcheng` 的多条来源版本合并在一个 canonical 页面；不是把 3 条当 3 篇孤立的文章。
- 本地沉淀为“同名条目”关系：`GET /knowledge/{source}/{id}/same-name`。实测 1324 返回 19186、19187 两条；页面显示“同名条目，另有这些出处。”，并提醒“同名不等于同方：不同出处的药味与主治可能不同，请逐条对读。”

## 6.4 栏目 → 本平台 source 映射

| 站点栏目 code | 本地表/条件 | 本平台 source |
|---|---|---|
| `zhongyaofang` | zysjyj.typeid IN (39,84) | formula |
| `zhongyaocai` | zysjyj.typeid = 40 | herb |
| `lilunshuji` / `guji` | zysjllsj | theory |
| `zonghexinwen` / `zaji` / `yianxinde` / `bingzheng` 等 | zysjzhsj | article（综合知识） |
| `mingyi` / 专栏等 | zysjcell.cell_neirong / cell_jianjie | 分类档案（hasProfile / categories/{id}） |

## 6.5 沉淀到本平台的改动

1. `GET /categories` 节点新增 `hasProfile`；同时保留 contentCount / contentCounts / preferredSource。档案为 0 的 typeid 不再被误判成“暂无”。
2. 新增 `GET /categories/{id}`：返回 channelTitle/sectionTitle/title/summary/content/contentLength/hasProfile。前端在知识页显示 <strong>CategoryProfile</strong> 档案卡（全文可展开，BBCode/旧 HTML 仅通过 normalizeSourceText 变文本）。
3. 新增 `GET /knowledge/{source}/{id}/same-name`，详情页展示同名异出处关系。
4. `GET /stats` 新增 `profileCount=1177`；知识页头部显示“1,177 份分类档案”。
5. 前端所有用户可见的 “zysj/ZYSJ/zysjcell” 文案改成「岐黄知识库 / 岐黄 / 知识分类档案」等；类型名、内部路径、数据库注释不动。

## 6.6 没有照搬的部分（避免伪关系）

- `views / likes / shares / comments` 是站点实时计数、会变化，未复制为我们的分值或热度。
- `/api/hot` 只是浏览量排行，不是知识关联；未引入作为“相关关系”。
- `/api/bookmark`、`/api/home-comment` 不涉及知识图谱；未调用。
- 站点搜索是标题搜索（q），不是我们的全文检索；我们保留本地正则全文检索与 typeid 精确过滤的语义。
- 未复制站点图片 / 未绕过 robots；本次仅读公开页面和 JSON API。

## 6.7 验证

- 2026-12-21 请求 `/api/search` q=沈丕安 → total1 → mingyi → 页面正文与 cell_neirong 对照；curl /api/categories/1178 → contentLength=2133。
- `/api/categories` 全量 1,229 节点：hasProfile 1,177；ITEM 级 contentCount=0 且 hasProfile=false = 0。
- E2E：沈丕安档案显示 + 展开正文「标本虚实论病机」；一字散同名 2 条；档案计数 1,177；自动切 source；3 passed (1.8m)。
