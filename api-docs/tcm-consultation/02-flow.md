# 02 流程图

> 中医问诊模块 · 2026-12-21

## 2.1 问诊主流程

~~~mermaid
flowchart TD
    A["POST /api/tcm/consultation/sessions<br/>基本信息 + 主诉 + 可选四诊"] --> B["参数校验<br/>主诉必填 / 长度 / age / gender"]
    B -->|不合法| B1["ApiResponse code=400"]
    B -->|通过| C["TcmConsultationAnalyzer.analyze(session)"]
    C --> D["TcmSymptomExtractor.extract(文本)<br/>词表 + 同义词 + 标点短语，<=20 词"]
    D --> E["TcmTextUtils.buildAnyRegex(terms)<br/>转义后拼成 a|b|c"]
    E --> F["4 个 source 各查一次候选<br/>每 source LIMIT 120"]
    F --> G["打分：标题命中 +5，searchText 命中 +2<br/>同分按 id 升序，每 source 取前 5"]
    G --> H{"是否有急危重症词?"}
    H -->|是| I["urgentSigns + safetyNotice"]
    H -->|否| J["安全提示为 null"]
    I --> K["序列化 TcmConsultationAnalysis<br/>INSERT tcm_consult_session"]
    J --> K
    K --> L["返回 TcmConsultationDetail<br/>status=ANALYZED"]
    L --> M["PUT /sessions/{id}/intake<br/>补全/修改四诊"]
    M --> N["保存修改后的输入并重新 analyze<br/>status 仍为 ANALYZED"]
    N --> O["POST /sessions/{id}/complete"]
    O --> P["status=COMPLETED<br/>completed_at=now()"]
    P --> Q["完整结果只读<br/>intake/reanalyze 会返回 400"]
~~~

补充：

- 只填主诉也能创建（非空即可）；填写的四诊字段越多，抽到的症状词越多。
- 创建时即使没有命中任何 source，也会保存会话，<code>matchedTerms</code>/<code>recommendations</code> 为空数组。
- <code>PUT /sessions/{id}/intake</code> 是合并语义：请求里 null 的字段不修改；空串可把可选字段清空。
- <code>POST /sessions/{id}/reanalyze</code> 不修改输入，只重算分析快照。
- 只有 <code>ANALYZED</code> 可以 <code>intake</code> / <code>reanalyze</code>；<code>complete</code> 幂等；删除不受状态限制。

## 2.2 会话状态图

~~~mermaid
stateDiagram-v2
    [*] --> ANALYZED: POST /sessions
    ANALYZED --> ANALYZED: PUT /intake
    ANALYZED --> ANALYZED: POST /reanalyze
    ANALYZED --> COMPLETED: POST /complete
    COMPLETED --> COMPLETED: POST /complete（幂等）
    ANALYZED --> [*]: DELETE /sessions/{id}
    COMPLETED --> [*]: DELETE /sessions/{id}
~~~

## 2.3 关键时序（创建 -> 分析 -> 返回）

~~~mermaid
sequenceDiagram
    autonumber
    participant Client as 前端/调用方
    participant Ctl as TcmConsultationController
    participant Svc as TcmConsultationServiceImpl
    participant An as TcmConsultationAnalyzer
    participant Ex as TcmSymptomExtractor
    participant KM as TcmKnowledgeMapper
    participant CM as TcmConsultationMapper
    participant DB as PostgreSQL zysj

    Client->>Ctl: POST /sessions {chiefComplaint, inspection, ...}
    Ctl->>Svc: create(request)
    Svc->>Svc: applyRequest + validate + status=ANALYZED
    Svc->>An: analyze(consultation)
    An->>Ex: extract(主诉 + 四诊文本)
    Ex-->>An: matchedTerms, urgentSigns
    loop 每个 source: formula / herb / theory / article
        An->>KM: searchXxx(regex, categoryId=null, limit=120, offset=0)
        KM->>DB: SELECT ... WHERE ... ~* regex LIMIT 120
        DB-->>KM: candidate rows
        KM-->>An: List<TcmKnowledgeCard>
        An->>An: scoreCandidates + sort + subList(top 5)
    end
    An-->>Svc: TcmConsultationAnalysis
    Svc->>Svc: ObjectMapper.writeValueAsString(analysis)
    Svc->>CM: insert(consultation)
    CM->>DB: INSERT tcm_consult_session ... RETURNING / generated id
    Svc->>CM: selectById(newId)
    CM->>DB: SELECT ... analysis_json::text ...
    CM-->>Svc: TcmConsultation
    Svc-->>Ctl: TcmConsultationDetail
    Ctl-->>Client: ApiResponse code=200 data=detail
~~~

## 2.4 知识检索流程

~~~mermaid
flowchart LR
    A["GET /knowledge<br/>source, keyword, categoryId, pageNum, pageSize"] --> B["校验 source / pageSize<=50 / keyword<=100"]
    B --> C["关键按空格、逗号切词<br/>转义后 buildAnyRegex"]
    C --> D{"source"}
    D -->|formula| E["count + searchFormulas"]
    D -->|herb| F["count + searchHerbs"]
    D -->|theory| G["count + searchTheory"]
    D -->|article| H["count + searchArticles"]
    E --> I["总数 total + 当前页 items"]
    F --> I
    G --> I
    H --> I
    I --> J["TcmKnowledgeSearchResult"]
~~~

## 2.5 异常分支

~~~mermaid
flowchart TD
    A["任意接口"] --> B{"业务校验"}
    B -->|主诉为空 / 非法 source / 超大分页| C["throw BusinessException(400, message)"]
    B -->|会话或知识条目不存在| D["throw BusinessException(404, message)"]
    B -->|已完成再 intake/reanalyze| E["throw BusinessException(400, message)"]
    B -->|数据库 / 序列化异常| F["throw BusinessException(500, message)"]
    C --> G["GlobalExceptionHandler<br/>ApiResponse code/message"]
    D --> G
    E --> G
    F --> G
~~~
