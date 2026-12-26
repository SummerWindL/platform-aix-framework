# platform-aix-framework 接口总览

> 2026-12-21 更新。由 Knife4j（OpenAPI3 / springdoc）在线文档和源码整理。
> 中医问诊模块详版：[接口文档](TCM_CONSULTATION_API.md) · [设计图与设计文档](tcm-consultation/README.md)

## 1. Knife4j 在线接口文档

启动时激活 profile（例如 `minimal`）后访问：

- Knife4j UI：http://localhost:8071/doc.html
- OpenAPI JSON：http://localhost:8071/v3/api-docs/platform-aix
- 分组名称：`platform-aix`（在 Knife4j 左上角分组下拉里选择）

说明：端口是 `application-test.yml` 里的 `server.port`（8071）；如果是自定义端口请替换。

2026-12-20 的原始清单之上，本轮新增中医问诊 2 个 Controller、13 条路由（见下方“中医问诊”）；最新 path/operation 数量以 Knife4j 分组为准。

## 2. Spring MVC 接口清单（Knife4j 可查看）

### 中医药方（6，其中 2 条已停用）

| 方法 | 路径 | 说明 |
|---|---|---|
| PUT | `/api/tcm/{id}` | 更新药方（2026-12-26 已实现，原先直接返回 null） |
| GET | `/api/tcm` | 查询全部药方 |
| POST | `/api/tcm` | 新增药方 |
| DELETE | `/api/tcm` | 批量删除药方（2026-12-26 已实现，原先为空操作） |
| POST | `/api/tcm/upload` | **已停用，返回 501**；原实现为空且未做安全文件存储 |
| GET | `/api/tcm/download/{fileName}` | **已停用，返回 501**；原实现返回 null 会 NPE |

> 旧药方接口全部在 `/api/tcm/**` 的 TCM API-key 闸之后（默认无 key 401）。

### 中医问诊（15，2026-12-21 新增）

详版： [TCM_CONSULTATION_API.md](TCM_CONSULTATION_API.md) · 架构图/流程图/类图：[tcm-consultation/README.md](tcm-consultation/README.md)
前端服务： [tcm-web/README.md](../tcm-web/README.md) · [前端设计](../tcm-web/documentation/01-product-design.md) · [自验证](../tcm-web/documentation/04-self-verification.md)

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/tcm/consultation/stats` | zysj 数据覆盖统计 |
| GET | `/api/tcm/consultation/categories` | 三级分类树（contentCount / hasProfile） |
| GET | `/api/tcm/consultation/categories/{id}` | 分类档案详情（cell_jianjie / cell_neirong） |
| GET | `/api/tcm/consultation/template` | 四诊采集模板与症状提示词 |
| GET | `/api/tcm/consultation/knowledge` | 分页搜索知识库（source/keyword/categoryId） |
| GET | `/api/tcm/consultation/knowledge/{source}/{id}` | 知识条目详情 |
| GET | `/api/tcm/consultation/knowledge/{source}/{id}/related` | 同分类相关条目 |
| GET | `/api/tcm/consultation/knowledge/{source}/{id}/same-name` | 同名异出处条目 |
| POST | `/api/tcm/consultation/sessions` | 创建问诊并立即分析 |
| GET | `/api/tcm/consultation/sessions` | 分页查询问诊会话 |
| GET | `/api/tcm/consultation/sessions/{id}` | 问诊详情（含 analysis 快照） |
| PUT | `/api/tcm/consultation/sessions/{id}/intake` | 补充/修改四诊并重算 |
| POST | `/api/tcm/consultation/sessions/{id}/reanalyze` | 用当前输入重算 |
| POST | `/api/tcm/consultation/sessions/{id}/complete` | 完成/归档 |
| DELETE | `/api/tcm/consultation/sessions/{id}` | 删除会话 |

### 用户示例（2）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/user/add` | 批量新增/更新用户 |
| GET | `/user/getUser` | 获取当前登录用户（拦截器示例） |

### 小程序-用户资料（4）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/pikai/api/user/profile` | 更新用户资料 |
| POST | `/pikai/api/user/password` | 修改用户密码 |
| POST | `/pikai/api/user/avatar` | 上传用户头像 |
| GET | `/pikai/api/user/profile/{userId}` | 查询用户资料 |

### 小程序-用户配置（2）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/pikai/api/user/config` | 保存用户配置 |
| GET | `/pikai/api/user/config/{userId}/{confItemCode}` | 查询用户配置项 |

### 小程序-时间线内容（5）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/pikai/api/timeline/searchContent` | 按关键字搜索时间线内容 |
| POST | `/pikai/api/timeline/getUserAllContents` | 查询用户全部时间线内容 |
| POST | `/pikai/api/timeline/countUserContentNum` | 统计用户内容数量 |
| POST | `/pikai/api/timeline/content` | 保存时间线内容 |
| DELETE | `/pikai/api/timeline/content/{id}` | 删除时间线内容 |

### 小程序-邮箱验证（2）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/pikai/api/email/resend` | 重新发送邮箱验证邮件 |
| GET | `/pikai/api/email/verify` | 验证邮箱（302 跳转前端页面） |

### 小程序-认证（8）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/pikai/api/auth/wechat/check_login` | 轮询微信扫码登录结果 |
| POST | `/pikai/api/auth/register` | 邮箱注册 |
| POST | `/pikai/api/auth/refresh-token` | 刷新登录 token |
| POST | `/pikai/api/auth/login` | 邮箱密码登录 |
| GET | `/pikai/api/auth/weixin_qrcode_ticket` | 获取微信扫码登录 ticket |
| GET | `/pikai/api/auth/wechat/qrcode` | 获取微信登录二维码 |
| GET | `/pikai/api/auth/session` | 校验登录态并返回用户信息 |
| GET | `/pikai/api/auth/captcha` | 获取验证码 |

### 示例接口 Hello（9）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/hello/world` | Hello World 与缓存读写示例 |
| POST | `/hello/testRequest` | 校验 Request 请求体参数 |
| POST | `/hello/func` | 函数式结果处理示例 |
| POST | `/hello/api/queryUserInfo` | 查询用户信息（@DoDoor 门禁示例） |
| GET | `/hello/get` | 无参 GET 字符串测试 |
| GET | `/hello/demo` | Disruptor 队列事件发送示例 |
| GET | `/hello/demo3` | 发送用户消息与 Disruptor 事件示例 |
| GET | `/hello/demo2` | RegisterUserInfo 队列事件发送示例 |
| GET | `/hello/demo1` | Disruptor 指定生产者发送示例 |

### Word 转 PDF（8）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/wod2Pdf/upload` | 上传文件 |
| POST | `/api/wod2Pdf/batchDownLoad` | 批量下载并打包 ZIP |
| GET | `/api/wod2Pdf/downLoadFile` | 下载文件 |
| GET | `/api/wod2Pdf/wordUploadAndConvert2Pdf` | 上传并转换 Word 为 PDF |
| PUT | `/api/wod2Pdf/wordUploadAndConvert2Pdf` | 上传并转换 Word 为 PDF |
| POST | `/api/wod2Pdf/wordUploadAndConvert2Pdf` | 上传并转换 Word 为 PDF |
| DELETE | `/api/wod2Pdf/wordUploadAndConvert2Pdf` | 上传并转换 Word 为 PDF |
| PATCH | `/api/wod2Pdf/wordUploadAndConvert2Pdf` | 上传并转换 Word 为 PDF |

### 微信公众号回调（2）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/weixin/portal/receive` | 微信公众号服务器验签 |
| POST | `/api/v1/weixin/portal/receive` | 接收微信公众号消息回调 |

### 拼图游戏记录（4）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/puzzle` | 清空拼图历史记录 |
| POST | `/api/puzzle/savehistory` | 保存拼图历史记录 |
| GET | `/api/puzzle/history` | 查询拼图历史记录 |
| DELETE | `/api/puzzle/history/{id}` | 按 ID 删除拼图历史记录 |

### 测试接口 RestTest（1）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/testGet` | 无参 GET 测试 |

### 测试接口-线程池（2）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/start/{id}` | 启动模拟下单（线程池测试） |
| GET | `/end/{id}` | 停止测试线程池 |

### Redis 示例（1）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/redis/writePipeline` | 写入 Redis 用户参数测试数据 |

### RMI 远程调用（1）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/doInvoke` | 测试 RMI 数据解析调用 |

### 文档在线预览（5）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/preview` | 在线预览文件（图片/PDF/Office） |
| PUT | `/api/preview` | 在线预览文件（图片/PDF/Office） |
| POST | `/api/preview` | 在线预览文件（图片/PDF/Office） |
| DELETE | `/api/preview` | 在线预览文件（图片/PDF/Office） |
| PATCH | `/api/preview` | 在线预览文件（图片/PDF/Office） |

## 3. cmd_xxx 命令式接口（不在 Knife4j 中）

这些接口由 `ServerRunner` 启动的独立 Jetty（`platform.aix.server.port`，默认 16090）处理，
不走 Spring MVC，因此 Knife4j 扫描不到。`HandlerRequestRunnable` 用 URI 作为 bean 名查找 `CommandHandler`。

- 客户端前缀：`/aixapiplatform/api/v1/client`（`Constants.CLIENT_REQ_URL`）
- 管理端前缀：`/aixapiplatform/api/v1/manageclient`（`Constants.MANAGE_CLIENT_REQ_URL`）
- 只能 POST；公共参数：`sign`、`ts`、`auth`、`params`（上传接口 cmd_10011 从 Request Header 取）

| 命令 | 完整路径 | 说明 | 请求类 |
|---|---|---|---|
| `cmd_10000` | `/client/cmd_10000` | 登录 | —（getRequestClass() 返回 null） |
| `cmd_10001` | `/client/cmd_10001` | 心跳 | Cmd10001Req |
| `cmd_10010` | `/client/cmd_10010` | 用户登录 | Cmd10010Req |
| `cmd_10011` | `/manageclient/cmd_10011` | 接收终端上传的文件并保存本地（handler: Cmd11011Handler） | Cmd11011Request |
| `cmd_30010` | `/client/cmd_30010` | 登录 | Cmd30010Req |
| `cmd_30030` | `/client/cmd_30030` | 注销 | Cmd30030Req |
| `cmd_30040` | `/client/cmd_30040` | 修改密码 | Cmd30040Req |
| `cmd_31020` | `/client/cmd_31020` | 获取功能菜单 | Cmd31020Req |
| `cmd_40610` | `/client/cmd_40610` | 新增角色组 | Cmd40610Req |
| `cmd_40620` | `/client/cmd_40620` | 删除角色组 | Cmd40620Req |
| `cmd_40630` | `/client/cmd_40630` | 分页查询角色组 | Cmd40630Req |
| `cmd_40640` | `/client/cmd_40640` | 更新角色组 | Cmd40640Req |
| `cmd_40910` | `/client/cmd_40910` | 查询角色组功能 | Cmd40910Req |
| `cmd_40920` | `/client/cmd_40920` | 保存角色组功能 | Cmd40920Req |
| `cmd_40930` | `/client/cmd_40930` | 删除角色组功能 | Cmd40930Req |
| `cmd_41110` | `/client/cmd_41110` | 新增项目 | Cmd41110Req |
| `cmd_41120` | `/client/cmd_41120` | 删除项目 | Cmd41120Req |
| `cmd_41130` | `/client/cmd_41130` | 分页查询项目 | Cmd41130Req |
| `cmd_41140` | `/client/cmd_41140` | 更新项目 | Cmd41140Req |
| `cmd_41210` | `/client/cmd_41210` | 新增项目标题 | Cmd41210Req |
| `cmd_41220` | `/client/cmd_41220` | 删除项目标题 | Cmd41220Req |
| `cmd_41230` | `/client/cmd_41230` | 分页查询项目标题 | Cmd41230Req |
| `cmd_41240` | `/client/cmd_41240` | 更新项目标题 | Cmd41240Req |
| `cmd_41250` | `/client/cmd_41250` | 根据医院编码查询项目及标题 | Cmd41250Req |
| `cmd_44110` | `/client/cmd_44110` | 查询用户角色 | Cmd44110Req |

> 注：cmd_10011 的 Handler 类是 `Cmd11011Handler`，但 `@Controller` 注册的路径是 `cmd_10011`，以注解路径为准。

## 4. 文档入口 / 代码位置

- Knife4j 配置：`src/main/java/com/platform/aix/config/Knife4jConfig.java`
- 公共注解：Controller 上的 `@Tag` / 方法上的 `@Operation`（`io.swagger.v3.oas.annotations`）
- Knife4j 开关配置：`application.yml` 里的 `knife4j.enable: true`
