# TCM 独立登录 + 角色控制（2026-12-26）

## 账号与数据

- TCM 账号表：`zysj.tcm_user`（独立于 Pikai 的 `aix.t_pikai_user`）。
  - `user_id`, `email`, `display_name`, `password_hash` (BCrypt), `role`, `enabled`, `token_version`, 时间字段。
- 角色（同一 `PikaiRole` 枚举，权限为服务端硬编码）：
  - `USER` 普通用户：`tcm:consult`，只看自己创建的会话；
  - `CLINICIAN` 临床医师：`tcm:consult + tcm:view_all`，可只读查看全部会话，但不能改/删他人；
  - `REVIEWER` 质控审阅：同 CLINICIAN，另有 `tcm:review`；
  - `ADMIN` 管理员：`*`，包含 `rbac:manage`，可管理账号。
- 每个问诊会话有 `owner_id`：创建时写入当前登录账号；不可见（他人且无 `tcm:view_all`）的详情、修改统一按 **404** 隐藏存在性。
- 查看全部：`GET /api/tcm/consultation/sessions?all=true`；USER 即使传 all=true 仍只见自己的。前端档案页的「查看全部用户的问诊」仅对可 `tcm:view_all` 的角色显示。
- 修改/删除/重算/完成始终要求**本人或 ADMIN**（CLINICIAN/REVIEWER 只读全部，不能改他人）。
- 历史 `owner_id IS NULL` 的记录：普通用户看不到；管理员 all=true 可见。

迁移：`db_design/db_create/20261226_tcm_user_and_ownership.sql`。

## 登录/注册/密码/退出

- `POST /api/tcm/auth/login`：`{"email","password"}` → `AuthResponse`（含 role/token/expireTime，24h）。
- `POST /api/tcm/auth/register`：`{"email","displayName","password"}`，默认创建 `USER`；前端 `/register` 自助注册并自动登录。
- `POST /api/tcm/auth/logout`（Bearer）：退出并撤销该用户所有旧 TCM token。
- `POST /api/tcm/auth/change-password`（Bearer）：`{"oldPassword","newPassword"}`；前端 `/account/password`。成功后旧 token 全部失效，需重新登录。
- token：`aud="tcm"` 与 Pikai `aud="pikai"` 隔离；带 `role` 与 `tv=token_version`。每次请求会检查账号 enabled；**所有** JWT 请求都会按 DB 的 token_version 校验，角色修改、停用、密码修改、管理员重置、logout 都会 `token_version+1`，旧 token 立即 401。
- 首个管理员：表为空且设置 `TCM_BOOTSTRAP_ADMIN_EMAIL` + `TCM_BOOTSTRAP_ADMIN_PASSWORD` 自动创建；已有用户不覆盖。
  本机测试管理员：`tcm-e2e@example.test` / `TcmE2E#2026!`（仅本地开发，建议改密）。
- 生产建议：设置 `TCM_BOOTSTRAP_ADMIN_*` 后启动一次；之后移除环境变量。

## 管理员接口（`/admin` 页面）

- `GET /api/tcm/consultation/admin/users`（不返回密码哈希）
- `PUT /api/tcm/consultation/admin/users/{userId}/role` — 改角色（`USER/CLINICIAN/REVIEWER/ADMIN`）
- `PUT /api/tcm/consultation/admin/users/{userId}/enabled` — `{"enabled":true|false}`
- `POST /api/tcm/consultation/admin/users/{userId}/reset-password` — `{"newPassword":"..."}`
- `DELETE /api/tcm/consultation/admin/users/{userId}` — 删除账号（不能删自己；旧 token 立即失效；历史问诊 owner 保留给管理员审计）
- 不能改自己的角色/停用自己；管理员重置密码不需要旧密码。
- 前端 `/admin` 有角色下拉、启用/停用、内嵌重置密码表单。

## 兼容旧访问

- `TCM_API_KEY` + `X-TCM-API-Key` 仍可用，视作服务管理员（`api-key` 身份）；仅给自动化/服务调用。
- 浏览器用户应使用 TCM JWT；生产不要把 API key 注入前端 bundle。

## 现有边界

- 没有 TCM 自助找回密码（需管理员重置）；账号创建可通过 /register 或 bootstrap/SQL，管理员可删除账号。
- 角色/权限矩阵仍在代码中扩展；未做细粒度按科室/患者关系授权。
- 登录没有验证码/限速（可继续加 TCM 登录失败限制）。
