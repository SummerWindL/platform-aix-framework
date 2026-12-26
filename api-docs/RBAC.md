# Pikai 角色级 RBAC（2026-12-26）

## 模型

- 角色枚举：`PikaiRole` — `USER`、`CLINICIAN`、`REVIEWER`、`ADMIN`（后两个临床角色主要用于 TCM，见 [TCM_LOGIN_RBAC.md](TCM_LOGIN_RBAC.md)）。
- 权限矩阵写在 `PikaiRole` 代码里；`ADMIN` 为通配权限 `*`。
- 用户角色存于 `aix.t_pikai_user_role(user_id primary key, role_code, updated_time)`。**没有记录按最小权限 `USER` 兜底**。
- 与旧医疗系统 `t_mb_role_group*` 不是同一套用户体系，未混用。

## 权限点与端点

| 权限 | 端点 | 说明 |
|---|---|---|
| `account:self` | `/pikai/api/user/**` | 自己的资料/配置/头像/密码，另有 userId 所有权校验 |
| `timeline:self` | `/pikai/api/timeline/**` | 自己的时间线，另有 userId 所有权校验 |
| `rbac:manage` | `/pikai/api/admin/**` | 仅 ADMIN |

管理员接口：

- `GET /pikai/api/admin/roles` — 列出角色与权限
- `GET /pikai/api/admin/users/{userId}/role` — 查看角色
- `PUT /pikai/api/admin/users/{userId}/role` body `{"role":"USER"|"ADMIN"}` — 设置角色

## 认证如何串起来

1. 登录/刷新 token 时从 DB 读角色，写入签名 JWT 的 `role` claim 与 `AuthResponse.role`；
2. `PikaiJwtAuthFilter` 验签后把 subject 写入 `pikaiUserId`、role 写入 `pikaiRole`；
3. `PikaiPermissionInterceptor` 读 controller/方法上的 `@RequirePermission` 并校验角色；
4. 旧 token 无 role claim 时按 `USER` 兜底；角色变更在下次登录/刷新 token 后生效。

## 上线

1. 执行 [20261226_pikai_rbac.sql](../db_design/db_script/Pikai%E5%95%AA%E5%92%94%EF%BC%88life-timeline-app%EF%BC%89/20261226_pikai_rbac.sql)。
   `PikaiRbacSchemaInitializer` 默认也会启动时 `CREATE TABLE IF NOT EXISTS`（`PIKAI_RBAC_AUTO_MIGRATE=false` 可关）；
2. 显式把首个管理员账号提升为 `ADMIN`（SQL 注释有模板），
3. 该账号重新登录/刷新 token，拿到带 `role=ADMIN` 的新 token，才能调用 `/pikai/api/admin/**`。

## 仍需注意

- 角色存在 JWT claim 里，**降级/禁用账号不会立即撤销已签发 token**（需等 token 过期/刷新；如要立即生效需加 token version/黑名单）。
- `/api/tcm/**` 由服务间 API-key 闸控制，不在这套用户角色 JWT 内；两者边界独立。
