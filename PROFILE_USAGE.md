# 三方可选服务开关（Spring Profile）

`platform-aix-framework` 通过 Spring Profile 决定启动时加载哪些配置。

## 快速使用（IntelliJ IDEA）

1. `Run` → `Edit Configurations…`，选择 `Spring Boot` 类型的 `PlatformAixApplication`（没有就新建，Main class 填 `com.platform.aix.PlatformAixApplication`）。
2. 在 **Active profiles** 里填下表中的一个值：

| 值 | 启用内容 |
|---|---|
| `minimal` | 基础配置（`test,dataload,aix,rmdb`），只需要本地 PostgreSQL |
| `minimal,redis` | 基础 + Redis 缓存 |
| `cache` | 基础 + Redis + Ignite |
| `mq` | 基础 + Kafka + RabbitMQ |
| `sba` | 单独启用 Spring Boot Admin 客户端（`minimal,sba`） |
| `full` | 全部（等同原来用 `spring.profiles.include` 全开） |

3. Run / Debug。

> 不填 Active profiles 时，`application.yml` 里的 `spring.profiles.default: full` 会回到原来的全量加载行为。
> 请用 `PlatformAixApplication` 启动（之前临时加的 `DevApplication` 已删除）。
> 预设组后面还可以继续追加单个 profile，例如 `minimal,es`，用逗号分隔。

## 预设组定义

见 `src/main/resources/application.yml`：

```yaml
spring:
  profiles:
    default: full
    group:
      minimal: test,dataload,aix,rmdb
      cache: test,dataload,aix,rmdb,redis,ignite
      mq: test,dataload,aix,rmdb,kafka,rabbitmq
      full: test,dataload,aix,rmdb,redis,ignite,es,kafka,rabbitmq,sba
```

也可以不写组名，直接写 profile 名，例如 `test,dataload,aix,rmdb,redis`。

## 命令行 / 测试

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=minimal
java -jar target/xxx.jar --spring.profiles.active=minimal
```

JUnit：`@ActiveProfiles({"minimal"})`

## 各服务的实际开关

| 服务 | 开关 | 说明 |
|---|---|---|
| Redis | `redis` profile → `application-redis.yml` 的 `cacheType.useRedis: true`（基础配置里默认 `false`） | 关闭时缓存只走内存；`RedisCacheServiceImpl` 的更新、删除、读取路径都已判断 `useRedis`，不会再去连 Redis |
| ES | `es` profile → `application-es.yml` 的 `es.esEnabled: true` | `RestHighLevelClientConfig` 用 `@ConditionalOnProperty(prefix = "es", name = "esEnabled", havingValue = "true")` 条件创建 `RestHighLevelClient`；不启用 es 时不创建 |
| Ignite / Kafka / RabbitMQ | 目前 `pom.xml` 里对应依赖还是注释掉的 | 这三个 profile 只有 `application-*.yml` 属性配置，当前不会产生自动配置；要用需先把对应依赖放开 |
| sba | `sba` profile → `application-sba.yml` | Spring Boot Admin 客户端，地址 `http://localhost:9001`；不需要 admin server 时不要加 sba，就不会再打注册失败 WARN |
| test / dataload / aix / rmdb | 基础配置，已包含在 minimal / full 中 | 端口 8071、mybatis mapper、数据源等 |

## 注意

- `spring.autoconfigure.exclude` 里对 `ElasticsearchRestClientAutoConfiguration` 的排除保持原样即可。ES 客户端由 `RestHighLevelClientConfig` 按 `es.esEnabled` 自己创建，不需要再手动注释排除项。
- 如果 Active profiles 里带了 `redis` 但本机没有 Redis，启动时 `@PostConstruct` 预热缓存会报 `RedisConnectionFailureException`。这是预期行为：已经声明依赖 Redis。
- spring-boot-admin 客户端配置已从 `application-test.yml` 移到 `application-sba.yml`（`sba` profile）。没启用 sba 就不会有那条注册失败 WARN。

## 接口文档（Knife4j）

启动后访问 http://localhost:8071/doc.html（分组：`platform-aix`）。完整接口清单（含 Knife4j 扫描不到的 `cmd_xxx` 命令式接口）见 [api-docs/API_OVERVIEW.md](api-docs/API_OVERVIEW.md)。
