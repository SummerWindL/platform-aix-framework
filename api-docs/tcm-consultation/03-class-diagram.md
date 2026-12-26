# 03 类图与领域模型

> 中医问诊模块 · 2026-12-21 · 与源码包 <code>com.platform.aix.tcm</code> 对齐

## 3.1 核心类图

~~~mermaid
classDiagram
    direction LR

    class TcmConsultationController {
      -TcmConsultationService consultationService
      +create(request)
      +list(status, keyword, pageNum, pageSize)
      +detail(id)
      +updateIntake(id, request)
      +reanalyze(id)
      +complete(id)
      +delete(id)
    }
    class TcmKnowledgeController {
      -TcmKnowledgeService knowledgeService
      +categories()
      +stats()
      +template()
      +search(source, keyword, categoryId, pageNum, pageSize)
      +detail(source, id)
      +related(source, id, limit)
    }

    class TcmConsultationService {
      <<interface>>
      +create(request) TcmConsultationDetail
      +getDetail(id) TcmConsultationDetail
      +list(status, keyword, pageNum, pageSize) TcmConsultationPage
      +updateIntake(id, request) TcmConsultationDetail
      +reanalyze(id) TcmConsultationDetail
      +complete(id) TcmConsultationDetail
      +delete(id) void
    }
    class TcmKnowledgeService {
      <<interface>>
      +getCategoryTree() List~TcmCategoryNode~
      +getStats() TcmModuleStats
      +search(source, keyword, categoryId, pageNum, pageSize) TcmKnowledgeSearchResult
      +detail(source, id) TcmKnowledgeDetail
      +related(source, id, limit) List~TcmKnowledgeCard~
      +getIntakeTemplate() Map
    }

    class TcmConsultationServiceImpl
    class TcmKnowledgeServiceImpl
    class TcmConsultationAnalyzer {
      <<component>>
      +analyze(consultation) TcmConsultationAnalysis
    }
    class TcmSymptomExtractor {
      <<component>>
      +extract(text) List~String~
      +findUrgentSigns(terms) List~String~
      +getAllTerms() List~String~
    }
    class TcmTextUtils {
      <<utility>>
      +buildAnyRegex(terms) String
      +escapeRegex(text) String
      +toLikePattern(keyword) String
    }

    class TcmConsultationMapper {
      <<mapper>>
      +insert(c) int
      +selectById(id) TcmConsultation
      +selectPage(status, keywordPattern, limit, offset) List
      +countPage(status, keywordPattern) long
      +updateIntakeAndAnalysis(c) int
      +updateAnalysis(id, json, count) int
      +markCompleted(id) int
      +deleteById(id) int
    }
    class TcmKnowledgeMapper {
      <<mapper>>
      +searchFormulas(...) List
      +countFormulas(...) long
      +searchHerbs(...) List
      +countHerbs(...) long
      +searchTheory(...) List
      +countTheory(...) long
      +searchArticles(...) List
      +countArticles(...) long
      +selectFormulaDetail(id) Map
      +selectHerbDetail(id) Map
      +selectTheoryDetail(id) Map
      +selectArticleDetail(id) Map
      +selectCategoryRows() List~TcmCategoryRow~
      +selectStats() List~TcmStatCount~
    }

    class TcmConsultation {
      +Long id
      +String patientName
      +String gender
      +Integer age
      +String chiefComplaint
      +String presentIllness
      +String inspection
      +String auscultation
      +String inquiry
      +String palpation
      +String status
      +String analysisJson
      +Integer recommendationCount
      +Date createdAt / updatedAt / analyzedAt / completedAt
    }
    class TcmConsultationDetail {
      +TcmConsultationAnalysis analysis
    }
    class TcmConsultationRequest {
      +String patientName
      +String gender
      +Integer age
      +String chiefComplaint
      +String presentIllness
      +String inspection
      +String auscultation
      +String inquiry
      +String palpation
    }
    class TcmConsultationAnalysis {
      +String algorithmVersion
      +List~String~ matchedTerms
      +List~String~ urgentSigns
      +String safetyNotice
      +List~TcmRecommendation~ recommendations
      +String disclaimer
    }
    class TcmRecommendation {
      +String source
      +Long id
      +Integer categoryId
      +String categoryName
      +String title
      +Integer score
      +List~String~ matchedTerms
      +String excerpt
    }
    class TcmKnowledgeCard {
      +String source
      +Long id
      +Integer categoryId
      +String categoryName
      +String title
      +String subtitle
      +String excerpt
      +String searchText
    }
    class TcmKnowledgeDetail {
      +String source
      +Long id
      +Integer categoryId
      +String categoryName
      +String title
      +Map attributes
    }
    class TcmKnowledgeSearchResult {
      +String source
      +String keyword
      +Integer categoryId
      +int pageNum
      +int pageSize
      +long total
      +List~TcmKnowledgeCard~ items
    }
    class TcmCategoryNode {
      +Integer id
      +Integer channelCode
      +String title
      +String pinyin
      +String level
      +List~TcmCategoryNode~ children
    }
    class TcmModuleStats {
      +long categoryCount
      +long formulaCount
      +long herbCount
      +long theoryCount
      +long articleCount
      +long knowledgeTotal
      +long sourceTotal
      +long consultationCount
      +long completedCount
    }
    class TcmKnowledgeSource {
      <<enumeration>>
      FORMULA
      HERB
      THEORY
      ARTICLE
      +fromCode(code)
    }
    class TcmConsultationStatus {
      <<enumeration>>
      ANALYZED
      COMPLETED
      +fromCode(code)
    }

    TcmConsultationController --> TcmConsultationService
    TcmKnowledgeController --> TcmKnowledgeService
    TcmConsultationService <|.. TcmConsultationServiceImpl
    TcmKnowledgeService <|.. TcmKnowledgeServiceImpl
    TcmConsultationServiceImpl --> TcmConsultationMapper
    TcmConsultationServiceImpl --> TcmConsultationAnalyzer
    TcmKnowledgeServiceImpl --> TcmKnowledgeMapper
    TcmKnowledgeServiceImpl --> TcmSymptomExtractor
    TcmConsultationAnalyzer --> TcmKnowledgeMapper
    TcmConsultationAnalyzer --> TcmSymptomExtractor
    TcmConsultationAnalyzer --> TcmTextUtils
    TcmKnowledgeServiceImpl --> TcmTextUtils
    TcmConsultationAnalyzer ..> TcmConsultationAnalysis
    TcmConsultationServiceImpl ..> TcmConsultationDetail
    TcmConsultationServiceImpl ..> TcmConsultation
    TcmConsultationDetail --|> TcmConsultation
    TcmConsultationDetail --> TcmConsultationAnalysis
    TcmConsultationAnalysis --> TcmRecommendation
    TcmKnowledgeService ..> TcmKnowledgeCard
    TcmKnowledgeService ..> TcmKnowledgeDetail
    TcmKnowledgeService ..> TcmCategoryNode
    TcmKnowledgeService ..> TcmModuleStats
    TcmKnowledgeCard ..> TcmKnowledgeSource
    TcmConsultation ..> TcmConsultationStatus
~~~

## 3.2 核心模型说明

| 类型 | 说明 |
|---|---|
| <code>TcmConsultation</code> | 对应 zysj.tcm_consult_session 的实体。analysisJson 加 <code>@JsonIgnore</code>，不直接返回原始 JSONB |
| <code>TcmConsultationDetail</code> | 继承 TcmConsultation，加已反序列化的 <code>analysis</code>；详情接口返回它 |
| <code>TcmConsultationListItem</code> | 列表精简投影（不含四诊长文本/分析快照），由 MyBatis resultMap 直接映射 |
| <code>TcmConsultationPage</code> | pageNum、pageSize、total、items |
| <code>TcmConsultationAnalysis</code> | 存进 analysis_json 的完整快照：规则版本、词、急症词、安全提示、推荐列表、免责声明 |
| <code>TcmRecommendation</code> | 每条推荐的 source/id/分类/标题/分数/命中的词/摘要 |
| <code>TcmKnowledgeCard</code> | 列表卡片；<code>searchText</code> 为匹配用临时文本（<code>@JsonIgnore</code>，最多 4000 字） |
| <code>TcmKnowledgeDetail</code> | 知识详情：attributes 来自 PostgreSQL <code>to_jsonb(原表行)</code>，保留原列名 |
| <code>TcmCategoryNode</code> | 三级分类树：CHANNEL → SECTION → ITEM；ITEM.id = zysjcell.cell_id |
| <code>TcmKnowledgeSource</code> | formula / herb / theory / article 四个对外 source code |
| <code>TcmConsultationStatus</code> | ANALYZED → COMPLETED |

## 3.3 数据表关系（ER）

~~~mermaid
erDiagram
    ZYSJCELL {
        int cell_id PK
        int cell_0
        int cell_1
        int cell_2
        varchar cell_biaoti
        varchar cell_pinyin
        text cell_jianjie
        varchar cell_wenjianjia
    }
    ZYSJLLSJ {
        int id
        int typeid
        varchar biaoti
        text neirong
        int bm1
        int bm2
        int bm3
        int bm4
    }
    ZYSJYJ {
        int id PK
        int typeid
        varchar mingcheng
        text gongnengzz
        text yongfayl
        text chufang
        text xingwei
        text guijing
        varchar chuchu
        varchar pinyin
        timestamp shijian
    }
    ZYSJZHSJ {
        int id
        int typeid
        varchar biaoti
        text neirong
        varchar keyword
        varchar zhailu
        timestamp shijian
    }
    TCM_CONSULT_SESSION {
        bigint id PK
        varchar patient_name
        varchar gender
        smallint age
        text chief_complaint
        text present_illness
        text inspection
        text auscultation
        text inquiry
        text palpation
        varchar status
        jsonb analysis_json
        int recommendation_count
        timestamptz created_at
        timestamptz updated_at
        timestamptz analyzed_at
        timestamptz completed_at
    }

    ZYSJCELL ||--o{ ZYSJLLSJ : "cell_id = typeid（2 条无匹配）"
    ZYSJCELL ||--o{ ZYSJZHSJ : "cell_id = typeid（5,122 条无匹配）"
    ZYSJCELL ||--o{ ZYSJYJ : "cell_id = typeid（0 条无匹配）"
~~~

- zysjllsj 与 zysjzhsj 的 id 在各自表内唯一（已验证，无重复 id），所以详情路径 source/id 可定位唯一行。
- zysj 原表没有外键；上图的 <code>||--o{</code> 是语义关联（LEFT JOIN），不是物理外键。
- <code>tcm_consult_session</code> 与 zysj 原表没有物理关联，analysis_json 里的 recommendation.source + id 是快照引用。
