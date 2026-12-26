# 01 架构图与分层说明

> 中医问诊模块（TCM Consultation） · platform-aix-framework · 2026-12-21

## 1.1 组件架构图

~~~mermaid
flowchart TB
    Client["前端 / API 调用方<br/>HTTP + JSON"] -->|"/api/tcm/consultation/**"| API

    subgraph API["接口层 · com.platform.aix.tcm.controller"]
        CC["TcmConsultationController<br/>问诊会话"]
        KC["TcmKnowledgeController<br/>知识库 / 分类 / 模板"]
    end

    subgraph APP["应用层 · com.platform.aix.tcm.service"]
        CS["TcmConsultationService<br/>TcmConsultationServiceImpl"]
        KS["TcmKnowledgeService<br/>TcmKnowledgeServiceImpl"]
    end

    subgraph ANA["问诊分析 · com.platform.aix.tcm.analyzer"]
        AN["TcmConsultationAnalyzer<br/>规则匹配 / 打分 / 快照"]
        EX["TcmSymptomExtractor<br/>症状词表 + 同义词"]
        TX["TcmTextUtils<br/>regex / LIKE 转义"]
    end

    subgraph MAP["持久层 · com.platform.aix.tcm.mapper + mapper XML"]
        CM["TcmConsultationMapper"]
        KM["TcmKnowledgeMapper"]
    end

    subgraph PG["PostgreSQL 本地实例"]
        MASTER[("aixdb / aix<br/>原平台 master 数据源")]
        ZY[("postgres / zysj<br/>zysjcell · zysjllsj · zysjyj · zysjzhsj<br/>+ 新表 tcm_consult_session")]
    end

    CC --> CS
    KC --> KS
    CS --> AN
    CS --> CM
    AN --> KM
    AN --> EX
    AN --> TX
    KS --> KM
    KS --> EX
    KS --> TX
    KM -->|"@DS(&quot;zysj&quot;)"| ZY
    CM -->|"@DS(&quot;zysj&quot;)"| ZY
    MASTER -.->|"master（原业务库，不被本模块访问）"| MASTER
~~~

> 图中虚线只表达两个数据源并存；问诊模块只访问 zysj 数据源，不碰 aixdb 的 master 业务表。

## 1.2 分层职责

| 层 | 类 | 职责 |
|---|---|---|
| 接口层 | <code>TcmConsultationController</code> | 问诊会话 7 个接口：创建、列表、详情、四诊补充、重算、完成、删除 |
| 接口层 | <code>TcmKnowledgeController</code> | 6 个知识接口：分类树、统计、模板、搜索、详情、相关条目 |
| 应用层 | <code>TcmConsultationService</code> / <code>Impl</code> | 参数校验、状态机、调用分析器、读写 <code>tcm_consult_session</code>、JSON 快照转换 |
| 应用层 | <code>TcmKnowledgeService</code> / <code>Impl</code> | zysj 知识检索与分页、知识详情、分类树、统计、问诊模板 |
| 分析层 | <code>TcmConsultationAnalyzer</code> | 把问诊输入抽取成症状词，按 source 检索候选、打分、排序、生成安全提示与免责声明 |
| 分析层 | <code>TcmSymptomExtractor</code> | 89 个规范症状词 + 同义词归一；余下按标点切分 2-20 字短语；最多 20 个词 |
| 通用 | <code>TcmTextUtils</code> | 正则元字符转义、多词 alternation、LIKE 转义 |
| 持久层 | <code>TcmConsultationMapper</code> / <code>TcmKnowledgeMapper</code> | MyBatis 接口；对应的 XML 位于 <code>src/main/resources/mapper</code> |
| 数据 | zysj 原 4 表 | 只读知识源；迁移后位于数据库 postgres 的 zysj schema |
| 数据 | <code>zysj.tcm_consult_session</code> | 本模块新增；存问诊输入、状态和 <code>analysis_json</code> 快照 |

## 1.3 数据源路由

- 项目原 master 数据源：<code>jdbc:postgresql://localhost:5432/aixdb?stringtype=unspecified&amp;currentSchema=aix</code>，保持不变。
- 新增 dynamic-datasource 数据源 <code>zysj</code>：<code>jdbc:postgresql://localhost:5432/postgres?stringtype=unspecified&amp;currentSchema=zysj</code>，用户名 <code>postgres</code>，密码沿用 application-rmdb.yml 里同一 PostgreSQL 实例的 ENC 加密串。
- 两个服务实现类及两个 Mapper 接口均标注 <code>@DS("zysj")</code>。服务调用从进入 <code>TcmConsultationService</code> 起就在 zysj 数据源上，不存在误读 master 库的风险。
- 路由依据：<code>zysj</code> 在数据库 postgres（第 1 轮已迁移并切换成功），不是 aixdb 的一个 schema；所以不能复用 master 连接。

## 1.4 主要依赖（均已在工程内）

| 能力 | 依赖 / 组件 |
|---|---|
| HTTP / JSON | Spring Boot 2.5.4（Jetty） + Jackson 2.13 |
| ORM | mybatis-spring-boot-starter 2.1.0，XML Mapper |
| 多数据源 | dynamic-datasource-spring-boot-starter 3.4.1（<code>@DS</code>） |
| 数据源池 | 项目现有 Druid（zysj 与 master 均成功在启动日志初始化） |
| 接口文档 | Knife4j / springdoc OpenAPI3（两个 @Tag：中医问诊-会话、中医问诊-知识库） |
| 代码简化 | Lombok（<code>@Data</code>、<code>@Builder</code>、<code>@RequiredArgsConstructor</code>） |

## 1.5 关键架构决策

1. **读原表 + 只新增一张会话表**：不改 zysj 原 4 张知识表的结构；新表独立放在 zysj schema，DDL 在 <code>db_design/db_create/20261221_tcm_consultation.sql</code>。
2. **分析结果快照化**：<code>analysis_json</code> 存完整的 <code>TcmConsultationAnalysis</code>；即使将来词典或匹配参数变化，<code>GET /sessions/{id}</code> 仍与创建时的结果一致。重算会覆盖快照。
3. **规则可解释**：没有调用外部 LLM；返回 <code>matchedTerms</code>、<code>score</code> 和规则版本 <code>tcm-consult-rule-v1</code>，前端/医生能追溯命中来源。
4. **接口全部走 <code>ApiResponse</code>**：与最近新增的 pikai 接口一样使用 <code>{code,message,data,timestamp}</code>；业务异常由项目现有 <code>GlobalExceptionHandler</code> 转成同构的 <code>code/message</code>。
5. **安全边界**：仅作中医知识参考，不构成诊断/处方；<code>urgentSigns</code> 会单独给出就医警示；输入文本长度、分词数、分页大小、候选数都有上限。
6. **低内存**：列表接口每页最多 50 条；分析阶段对每个 source 只取 120 条候选，不在服务端做全表排序或大对象回传（15 个接口见接口文档）。
