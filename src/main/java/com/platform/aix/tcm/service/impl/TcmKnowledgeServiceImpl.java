package com.platform.aix.tcm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.tcm.analyzer.TcmConsultationAnalyzer;
import com.platform.aix.tcm.analyzer.TcmSymptomExtractor;
import com.platform.aix.tcm.mapper.TcmKnowledgeMapper;
import com.platform.aix.tcm.model.TcmCategoryCount;
import com.platform.aix.tcm.model.TcmCategoryDetail;
import com.platform.aix.tcm.model.TcmCategoryNode;
import com.platform.aix.tcm.model.TcmCategoryRow;
import com.platform.aix.tcm.model.TcmKnowledgeCard;
import com.platform.aix.tcm.model.TcmKnowledgeDetail;
import com.platform.aix.tcm.model.TcmKnowledgeSearchResult;
import com.platform.aix.tcm.model.TcmModuleStats;
import com.platform.aix.tcm.model.TcmStatCount;
import com.platform.aix.tcm.model.enums.TcmKnowledgeSource;
import com.platform.aix.tcm.service.TcmKnowledgeService;
import com.platform.aix.tcm.support.TcmTextUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@DS("zysj")
@RequiredArgsConstructor
@Slf4j
public class TcmKnowledgeServiceImpl implements TcmKnowledgeService {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int DEFAULT_MAX_PAGE_SIZE = 50;
    private static final int MAX_KEYWORD_LENGTH = 100;

    private final TcmKnowledgeMapper knowledgeMapper;
    private final TcmSymptomExtractor symptomExtractor;

    @Override
    public List<TcmCategoryNode> getCategoryTree() {
        List<TcmCategoryRow> rows = knowledgeMapper.selectCategoryRows();
        Map<Integer, TcmCategoryNode> channels = new LinkedHashMap<Integer, TcmCategoryNode>();
        Map<String, TcmCategoryNode> sections = new LinkedHashMap<String, TcmCategoryNode>();

        for (TcmCategoryRow row : rows) {
            if (row.getGroupCode() != null && row.getGroupCode() == 0) {
                TcmCategoryNode node = new TcmCategoryNode();
                node.setId(row.getId());
                node.setChannelCode(row.getChannelCode());
                node.setTitle(row.getTitle());
                node.setPinyin(row.getPinyin());
                node.setLevel("CHANNEL");
                channels.put(row.getChannelCode(), node);
            }
        }

        for (TcmCategoryRow row : rows) {
            if (row.getGroupCode() == null || row.getGroupCode() == 0) {
                continue;
            }
            TcmCategoryNode channel = channels.get(row.getChannelCode());
            if (channel == null) {
                channel = new TcmCategoryNode();
                channel.setChannelCode(row.getChannelCode());
                channel.setTitle("未命名频道 " + row.getChannelCode());
                channel.setLevel("CHANNEL");
                channels.put(row.getChannelCode(), channel);
            }
            String key = row.getChannelCode() + ":" + row.getGroupCode();
            TcmCategoryNode section = sections.get(key);
            if (section == null) {
                section = new TcmCategoryNode();
                section.setChannelCode(row.getChannelCode());
                section.setTitle(row.getTitle());
                section.setPinyin(row.getPinyin());
                section.setLevel("SECTION");
                sections.put(key, section);
                channel.getChildren().add(section);
            }
            if (row.getSortOrder() != null && row.getSortOrder() > 0) {
                TcmCategoryNode item = new TcmCategoryNode();
                item.setId(row.getId());
                item.setChannelCode(row.getChannelCode());
                item.setTitle(row.getTitle());
                item.setPinyin(row.getPinyin());
                item.setLevel("ITEM");
                section.getChildren().add(item);
            } else {
                // cell_2=0 是分组标题行，用它自己的 cell_id 作为该分组的标识
                section.setId(row.getId());
                if (section.getTitle() == null || section.getTitle().trim().isEmpty()) {
                    section.setTitle(row.getTitle());
                    section.setPinyin(row.getPinyin());
                }
            }
        }
        Map<Integer, Boolean> profileFlags = new LinkedHashMap<Integer, Boolean>();
        for (TcmCategoryRow row : rows) {
            if (row.getId() != null) {
                profileFlags.put(row.getId(), Boolean.TRUE.equals(row.getHasProfile()));
            }
        }
        applyCategoryProfileFlags(channels.values(), profileFlags);
        attachCategoryCounts(channels.values());
        return new ArrayList<TcmCategoryNode>(channels.values());
    }

    private void applyCategoryProfileFlags(java.util.Collection<TcmCategoryNode> nodes,
                                            Map<Integer, Boolean> profileFlags) {
        for (TcmCategoryNode node : nodes) {
            if (node.getId() != null) {
                node.setHasProfile(Boolean.TRUE.equals(profileFlags.get(node.getId())));
            }
            if (!node.getChildren().isEmpty()) {
                applyCategoryProfileFlags(node.getChildren(), profileFlags);
            }
        }
    }

    @Override
    public TcmCategoryDetail categoryDetail(Integer id) {
        if (id == null) {
            throw new BusinessException(400, "分类 id 必填");
        }
        TcmCategoryRow row = knowledgeMapper.selectCategoryProfile(id);
        if (row == null) {
            throw new BusinessException(404, "知识分类不存在：" + id);
        }
        TcmCategoryDetail detail = new TcmCategoryDetail();
        detail.setId(row.getId());
        detail.setChannelCode(row.getChannelCode());
        detail.setTitle(row.getTitle());
        detail.setPinyin(row.getPinyin());
        detail.setFolderPath(row.getFolderPath());
        detail.setSummary(row.getSummary());
        detail.setContent(row.getContent());
        detail.setContentLength(row.getContent() == null ? 0L : row.getContent().length());
        detail.setHasProfile(Boolean.TRUE.equals(row.getHasProfile()));
        if (row.getGroupCode() == null || row.getGroupCode() == 0) {
            detail.setLevel("CHANNEL");
        } else if (row.getSortOrder() == null || row.getSortOrder() == 0) {
            detail.setLevel("SECTION");
        } else {
            detail.setLevel("ITEM");
        }
        boolean isChannel = "CHANNEL".equals(detail.getLevel());
        for (TcmCategoryRow other : knowledgeMapper.selectCategoryRows()) {
            if (!Objects.equals(other.getChannelCode(), row.getChannelCode())) {
                continue;
            }
            if (other.getGroupCode() != null && other.getGroupCode() == 0) {
                detail.setChannelTitle(other.getTitle());
            }
            if (!isChannel && other.getGroupCode() != null && other.getGroupCode() > 0
                    && other.getSortOrder() != null && other.getSortOrder() == 0
                    && Objects.equals(other.getGroupCode(), row.getGroupCode())) {
                detail.setSectionTitle(other.getTitle());
            }
        }
        return detail;
    }

    /**
     * 从 zysj 内容表的 typeid 聚合出每个分类的直接命中数。
     * 很多 zysjcell 是目录/索引节点，内容表没有任何行 typeid 指向它；
     * 把这些节点标成 contentCount=0，前端可告知用户“目录空项”，而不是把它当成检索失败。
     */
    private void attachCategoryCounts(java.util.Collection<TcmCategoryNode> channels) {
        Map<Integer, Map<String, Long>> countsByCategory = new LinkedHashMap<Integer, Map<String, Long>>();
        for (TcmCategoryCount row : knowledgeMapper.selectCategoryCounts()) {
            if (row.getCategoryId() == null || row.getSource() == null) {
                continue;
            }
            Map<String, Long> counts = countsByCategory.get(row.getCategoryId());
            if (counts == null) {
                counts = new LinkedHashMap<String, Long>();
                countsByCategory.put(row.getCategoryId(), counts);
            }
            counts.put(row.getSource(), row.getCount() == null ? 0L : row.getCount());
        }
        for (TcmCategoryNode channel : channels) {
            applyCategoryCounts(channel, countsByCategory);
        }
    }

    private void applyCategoryCounts(TcmCategoryNode node, Map<Integer, Map<String, Long>> countsByCategory) {
        if (node.getId() != null) {
            Map<String, Long> own = countsByCategory.get(node.getId());
            if (own != null) {
                LinkedHashMap<String, Long> nonZero = new LinkedHashMap<String, Long>();
                long total = 0L;
                String preferred = null;
                long bestCount = 0L;
                for (TcmKnowledgeSource source : TcmKnowledgeSource.values()) {
                    Long count = own.get(source.getCode());
                    if (count != null && count > 0) {
                        nonZero.put(source.getCode(), count);
                        total += count;
                        if (count > bestCount) {
                            preferred = source.getCode();
                            bestCount = count;
                        }
                    }
                }
                node.setContentCounts(nonZero);
                node.setContentCount(total);
                node.setPreferredSource(preferred);
            }
        }
        for (TcmCategoryNode child : node.getChildren()) {
            applyCategoryCounts(child, countsByCategory);
        }
    }

    @Override
    public TcmModuleStats getStats() {
        Long category = 0L;
        Long formula = 0L;
        Long herb = 0L;
        Long theory = 0L;
        Long article = 0L;
        Long consultation = 0L;
        Long completed = 0L;
        Long profile = 0L;
        for (TcmStatCount row : knowledgeMapper.selectStats()) {
            String metric = row.getMetric();
            Long value = row.getValue() == null ? 0L : row.getValue();
            if ("category".equals(metric)) {
                category = value;
            } else if ("formula".equals(metric)) {
                formula = value;
            } else if ("herb".equals(metric)) {
                herb = value;
            } else if ("theory".equals(metric)) {
                theory = value;
            } else if ("article".equals(metric)) {
                article = value;
            } else if ("consultation".equals(metric)) {
                consultation = value;
            } else if ("completed".equals(metric)) {
                completed = value;
            } else if ("profile".equals(metric)) {
                profile = value;
            }
        }
        long knowledgeTotal = formula + herb + theory + article;
        return TcmModuleStats.builder()
                .schema("zysj")
                .categoryCount(category)
                .formulaCount(formula)
                .herbCount(herb)
                .theoryCount(theory)
                .articleCount(article)
                .knowledgeTotal(knowledgeTotal)
                .sourceTotal(category + knowledgeTotal)
                .consultationCount(consultation)
                .completedCount(completed)
                .profileCount(profile)
                .disclaimer(TcmConsultationAnalyzer.DISCLAIMER)
                .generatedAt(new Date())
                .build();
    }

    @Override
    public TcmKnowledgeSearchResult search(String sourceCode, String keyword, Integer categoryId,
                                           int pageNum, int pageSize) {
        TcmKnowledgeSource source = parseSource(sourceCode);
        if (pageNum < 1) {
            throw new BusinessException(400, "pageNum 必须 >= 1");
        }
        if (pageSize < 1 || pageSize > DEFAULT_MAX_PAGE_SIZE) {
            throw new BusinessException(400, "pageSize 必须在 1-" + DEFAULT_MAX_PAGE_SIZE + " 之间");
        }
        if (categoryId != null && categoryId < 0) {
            throw new BusinessException(400, "categoryId 不能为负数");
        }
        String trimmed = keyword == null ? null : keyword.trim();
        if (trimmed != null && trimmed.length() > MAX_KEYWORD_LENGTH) {
            throw new BusinessException(400, "keyword 不能超过 " + MAX_KEYWORD_LENGTH + " 字");
        }
        if (trimmed != null && trimmed.isEmpty()) {
            trimmed = null;
        }
        String regex = null;
        if (trimmed != null) {
            List<String> parts = TcmTextUtils.splitTerms(trimmed);
            regex = TcmTextUtils.buildAnyRegex(parts);
            if (regex.isEmpty()) {
                regex = null;
            }
        }
        long offsetLong = ((long) pageNum - 1L) * (long) pageSize;
        if (offsetLong > Integer.MAX_VALUE) {
            throw new BusinessException(400, "分页偏移过大");
        }
        int offset = (int) offsetLong;

        long total;
        List<TcmKnowledgeCard> items;
        switch (source) {
            case FORMULA:
                total = knowledgeMapper.countFormulas(regex, categoryId);
                items = total > 0 ? knowledgeMapper.searchFormulas(regex, categoryId, pageSize, offset) : Collections.<TcmKnowledgeCard>emptyList();
                break;
            case HERB:
                total = knowledgeMapper.countHerbs(regex, categoryId);
                items = total > 0 ? knowledgeMapper.searchHerbs(regex, categoryId, pageSize, offset) : Collections.<TcmKnowledgeCard>emptyList();
                break;
            case THEORY:
                total = knowledgeMapper.countTheory(regex, categoryId);
                items = total > 0 ? knowledgeMapper.searchTheory(regex, categoryId, pageSize, offset) : Collections.<TcmKnowledgeCard>emptyList();
                break;
            case ARTICLE:
                total = knowledgeMapper.countArticles(regex, categoryId);
                items = total > 0 ? knowledgeMapper.searchArticles(regex, categoryId, pageSize, offset) : Collections.<TcmKnowledgeCard>emptyList();
                break;
            default:
                throw new BusinessException(400, "不支持的 source");
        }
        return TcmKnowledgeSearchResult.builder()
                .source(source.getCode())
                .keyword(trimmed)
                .categoryId(categoryId)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .total(total)
                .items(items)
                .build();
    }

    @Override
    public TcmKnowledgeDetail detail(String sourceCode, Long id) {
        TcmKnowledgeSource source = parseSource(sourceCode);
        if (id == null) {
            throw new BusinessException(400, "id 不能为空");
        }
        Map<String, Object> row;
        switch (source) {
            case FORMULA:
                row = knowledgeMapper.selectFormulaDetail(id);
                break;
            case HERB:
                row = knowledgeMapper.selectHerbDetail(id);
                break;
            case THEORY:
                row = knowledgeMapper.selectTheoryDetail(id);
                break;
            case ARTICLE:
                row = knowledgeMapper.selectArticleDetail(id);
                break;
            default:
                row = null;
        }
        if (row == null || row.isEmpty()) {
            throw new BusinessException(404, "知识条目不存在：" + source.getCode() + "/" + id);
        }
        TcmKnowledgeDetail detail = new TcmKnowledgeDetail();
        detail.setSource(source.getCode());
        detail.setId(id);
        Object categoryId = valueOf(row, "category_id");
        if (categoryId instanceof Number) {
            detail.setCategoryId(((Number) categoryId).intValue());
        }
        Object categoryName = valueOf(row, "category_name");
        detail.setCategoryName(categoryName == null ? null : String.valueOf(categoryName));
        Object title = valueOf(row, "title");
        detail.setTitle(title == null ? null : String.valueOf(title));
        Object data = valueOf(row, "data");
        if (data != null) {
            try {
                detail.setAttributes(JSON.readValue(String.valueOf(data),
                        new TypeReference<LinkedHashMap<String, Object>>() { }));
            } catch (Exception ex) {
                throw new BusinessException(500, "知识条目详情解析失败");
            }
        } else {
            detail.setAttributes(new LinkedHashMap<String, Object>());
        }
        return detail;
    }

    @Override
    public List<TcmKnowledgeCard> related(String sourceCode, Long id, int limit) {
        if (limit < 1 || limit > 20) {
            throw new BusinessException(400, "limit 必须在 1-20 之间");
        }
        TcmKnowledgeDetail detail = detail(sourceCode, id);
        if (detail.getCategoryId() == null) {
            return Collections.emptyList();
        }
        TcmKnowledgeSearchResult page = search(sourceCode, null, detail.getCategoryId(), 1, Math.min(limit + 1, DEFAULT_MAX_PAGE_SIZE));
        List<TcmKnowledgeCard> result = new ArrayList<TcmKnowledgeCard>();
        for (TcmKnowledgeCard card : page.getItems()) {
            if (card.getId() != null && card.getId().equals(id)) {
                continue;
            }
            result.add(card);
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    @Override
    public List<TcmKnowledgeCard> sameName(String sourceCode, Long id, int limit) {
        if (limit < 1 || limit > 20) {
            throw new BusinessException(400, "limit 必须在 1-20 之间");
        }
        TcmKnowledgeDetail detail = detail(sourceCode, id);
        String title = detail.getTitle();
        if (title == null || title.trim().isEmpty()) {
            return Collections.emptyList();
        }
        // 站点把同名多来源条目合并在同一页（如“一字散”的三个出处版本）。
        // 这里在单个 source 内按标题精确复核，返回同名的其他记录，给详情页“同名条目”对照。
        // search 的 keyword 上限 100，超长标题不能直接当 keyword，否则整个 /same-name 返回 400。
        String searchTitle = title.length() > MAX_KEYWORD_LENGTH ? title.substring(0, MAX_KEYWORD_LENGTH) : title;
        int pageSize = Math.min(DEFAULT_MAX_PAGE_SIZE, Math.max(limit * 3, 10));
        TcmKnowledgeSearchResult page = search(sourceCode, searchTitle, null, 1, pageSize);
        List<TcmKnowledgeCard> result = new ArrayList<TcmKnowledgeCard>();
        for (TcmKnowledgeCard card : page.getItems()) {
            if (card.getId() != null && card.getId().equals(id)) {
                continue;
            }
            if (card.getTitle() != null && card.getTitle().equals(title)) {
                result.add(card);
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public Map<String, Object> getIntakeTemplate() {
        Map<String, Object> template = new LinkedHashMap<String, Object>();
        template.put("version", symptomExtractor.getVersion());
        template.put("title", "中医四诊信息采集模板");
        template.put("disclaimer", TcmConsultationAnalyzer.DISCLAIMER);
        List<Map<String, Object>> sections = new ArrayList<Map<String, Object>>();
        sections.add(section("basic", "基本信息", "可选；用于展示与随访，不参与规则评分。",
                field("patientName", "姓名", "string", false, null, 64),
                field("gender", "性别", "enum(MALE/FEMALE/OTHER/UNKNOWN)", false, null, 16),
                field("age", "年龄", "integer", false, null, 3)));
        sections.add(section("chief", "主诉与现病史", "主诉必填；用一句话描述本次最想解决的问题，现病史可选。",
                field("chiefComplaint", "主诉", "text", true, "例如：入睡困难、心悸乏力、纳差两周", 2000),
                field("presentIllness", "现病史", "text", false, "发病经过、症状变化", 5000)));
        sections.add(section("four-diagnosis", "望闻问切四诊", "建议尽量填写；填得越完整，症状词越多。",
                field("inspection", "望诊", "text", false, "面色、舌象、舌苔等", 5000),
                field("auscultation", "闻诊", "text", false, "语声、呼吸、气味等", 5000),
                field("inquiry", "问诊", "text", false, "寒热、汗、饮食、睡眠、二便等", 5000),
                field("palpation", "切诊", "text", false, "脉象、腹诊等", 5000)));
        template.put("sections", sections);
        template.put("symptomHints", symptomExtractor.getAllTerms());
        template.put("urgentSigns", symptomExtractor.getUrgentSigns());
        template.put("notes", java.util.Arrays.asList(
                "只用主诉即可创建问诊；之后可用 PUT intake 补充四诊并重新分析。",
                "主诉必填；未提交的字段留空即可。",
                "同义词会在服务端归一为症状词，例如 睡不着 -> 失眠。",
                "这是一项知识检索辅助工具，不是诊断、处方或用药建议。"));
        return template;
    }

    private Map<String, Object> section(String code, String title, String description,
                                        Map<String, Object>... fields) {
        Map<String, Object> section = new LinkedHashMap<String, Object>();
        section.put("code", code);
        section.put("title", title);
        section.put("description", description);
        List<Map<String, Object>> fieldList = new ArrayList<Map<String, Object>>();
        Collections.addAll(fieldList, fields);
        section.put("fields", fieldList);
        return section;
    }

    private Map<String, Object> field(String name, String label, String type, boolean required,
                                      String placeholder, int maxLength) {
        Map<String, Object> field = new LinkedHashMap<String, Object>();
        field.put("name", name);
        field.put("label", label);
        field.put("type", type);
        field.put("required", required);
        field.put("placeholder", placeholder);
        field.put("maxLength", maxLength);
        return field;
    }

    private TcmKnowledgeSource parseSource(String sourceCode) {
        try {
            return TcmKnowledgeSource.fromCode(sourceCode);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(400, ex.getMessage());
        }
    }

    private Object valueOf(Map<String, Object> row, String key) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
