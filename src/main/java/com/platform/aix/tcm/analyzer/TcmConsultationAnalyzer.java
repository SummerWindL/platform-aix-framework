package com.platform.aix.tcm.analyzer;

import com.platform.aix.tcm.mapper.TcmKnowledgeMapper;
import com.platform.aix.tcm.model.TcmConsultation;
import com.platform.aix.tcm.model.TcmConsultationAnalysis;
import com.platform.aix.tcm.model.TcmKnowledgeCard;
import com.platform.aix.tcm.model.TcmRecommendation;
import com.platform.aix.tcm.model.enums.TcmKnowledgeSource;
import com.platform.aix.tcm.support.TcmTextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于 zysj 知识库的规则匹配器。
 *
 * 这不是辨证论治模型，也没有使用外部大模型：
 *   1. TcmSymptomExtractor 从主诉和四诊文本抽取规范症状词；
 *   2. 每个来源用正则 OR 在标题/摘要/正文里找候选，每来源最多 120 条；
 *   3. 词在标题命中 +5，在 searchText（含标题）命中 +2；
 *   4. 每来源按分数降序、id 升序取前 5 条。
 */
@Component
@RequiredArgsConstructor
public class TcmConsultationAnalyzer {

    public static final String ALGORITHM_VERSION = "tcm-consult-rule-v1";
    public static final int CANDIDATE_LIMIT = 120;
    public static final int MAX_PER_SOURCE = 5;

    public static final String DISCLAIMER =
            "本结果仅基于岐黄知识库的症状词命中做规则检索，供中医知识学习参考，不构成诊断、处方或用药建议；"
                    + "请在执业医师指导下辨证使用，急危重症请立即就医。";

    private static final long ANALYSIS_CACHE_TTL_MS = 5 * 60_000L;
    private static final int ANALYSIS_CACHE_MAX = 128;

    private final TcmKnowledgeMapper knowledgeMapper;
    private final TcmSymptomExtractor symptomExtractor;
    // 相同规范症状词组合在短时间内复用规则匹配结果；缓存的是只读快照（service 只做 JSON 序列化）。
    private final Map<String, CachedAnalysis> analysisCache = new ConcurrentHashMap<String, CachedAnalysis>();

    public TcmConsultationAnalysis analyze(TcmConsultation consultation) {
        String text = buildText(consultation);
        List<String> terms = symptomExtractor.extract(text);
        String cacheKey = terms.isEmpty() ? null : String.join("\u0001", terms);
        if (cacheKey != null) {
            CachedAnalysis cached = analysisCache.get(cacheKey);
            if (cached != null && System.currentTimeMillis() - cached.createdAt < ANALYSIS_CACHE_TTL_MS) {
                return cached.analysis;
            }
        }
        List<String> urgentSigns = symptomExtractor.findUrgentSigns(terms);
        List<TcmRecommendation> recommendations = new ArrayList<TcmRecommendation>();

        if (!terms.isEmpty()) {
            String regex = TcmTextUtils.buildAnyRegex(terms);
            for (TcmKnowledgeSource source : TcmKnowledgeSource.values()) {
                List<TcmKnowledgeCard> candidates = search(source, regex);
                List<TcmRecommendation> scored = scoreCandidates(source, candidates, terms);
                scored.sort(Comparator.comparing(TcmRecommendation::getScore).reversed()
                        .thenComparing(TcmRecommendation::getId));
                recommendations.addAll(scored.subList(0, Math.min(MAX_PER_SOURCE, scored.size())));
            }
        }

        String safetyNotice = null;
        if (!urgentSigns.isEmpty()) {
            safetyNotice = "输入中包含急危重症警示信号：" + String.join("、", urgentSigns)
                    + "。请不要等待本站匹配结果，立即拨打 120 或前往急诊；本工具不能用于急诊分诊。";
        }

        TcmConsultationAnalysis result = TcmConsultationAnalysis.builder()
                .algorithmVersion(ALGORITHM_VERSION)
                .matchedTerms(terms)
                .urgentSigns(urgentSigns)
                .safetyNotice(safetyNotice)
                .recommendations(recommendations)
                .disclaimer(DISCLAIMER)
                .build();
        if (cacheKey != null) {
            if (analysisCache.size() >= ANALYSIS_CACHE_MAX) {
                analysisCache.clear();
            }
            analysisCache.put(cacheKey, new CachedAnalysis(result));
        }
        return result;
    }

    private static final class CachedAnalysis {
        private final TcmConsultationAnalysis analysis;
        private final long createdAt = System.currentTimeMillis();

        private CachedAnalysis(TcmConsultationAnalysis analysis) {
            this.analysis = analysis;
        }
    }

    private List<TcmKnowledgeCard> search(TcmKnowledgeSource source, String regex) {
        switch (source) {
            case FORMULA:
                return knowledgeMapper.searchFormulas(regex, null, CANDIDATE_LIMIT, 0);
            case HERB:
                return knowledgeMapper.searchHerbs(regex, null, CANDIDATE_LIMIT, 0);
            case THEORY:
                return knowledgeMapper.searchTheory(regex, null, CANDIDATE_LIMIT, 0);
            case ARTICLE:
                return knowledgeMapper.searchArticles(regex, null, CANDIDATE_LIMIT, 0);
            default:
                return Collections.emptyList();
        }
    }

    private List<TcmRecommendation> scoreCandidates(TcmKnowledgeSource source,
                                                     List<TcmKnowledgeCard> candidates,
                                                     List<String> terms) {
        List<TcmRecommendation> result = new ArrayList<TcmRecommendation>();
        for (TcmKnowledgeCard card : candidates) {
            String title = card.getTitle() == null ? "" : card.getTitle().toLowerCase(Locale.ROOT);
            String searchText = card.getSearchText() == null ? "" : card.getSearchText().toLowerCase(Locale.ROOT);
            LinkedHashSet<String> matched = new LinkedHashSet<String>();
            int score = 0;
            for (String term : terms) {
                String lowerTerm = term.toLowerCase(Locale.ROOT);
                if (title.contains(lowerTerm)) {
                    score += 5;
                    matched.add(term);
                }
                if (searchText.contains(lowerTerm)) {
                    score += 2;
                    matched.add(term);
                }
            }
            if (score <= 0) {
                continue;
            }
            result.add(TcmRecommendation.builder()
                    .source(source.getCode())
                    .id(card.getId())
                    .categoryId(card.getCategoryId())
                    .categoryName(card.getCategoryName())
                    .title(card.getTitle())
                    .score(score)
                    .matchedTerms(new ArrayList<String>(matched))
                    .excerpt(compact(card.getExcerpt()))
                    .build());
        }
        return result;
    }

    private String buildText(TcmConsultation c) {
        List<String> parts = new ArrayList<String>();
        addPart(parts, c.getChiefComplaint());
        addPart(parts, c.getPresentIllness());
        addPart(parts, c.getInspection());
        addPart(parts, c.getAuscultation());
        addPart(parts, c.getInquiry());
        addPart(parts, c.getPalpation());
        return String.join("\n", parts);
    }

    private void addPart(List<String> parts, String value) {
        if (value != null && !value.trim().isEmpty()) {
            parts.add(value.trim());
        }
    }

    private String compact(String value) {
        if (value == null) {
            return null;
        }
        return value.replaceAll("[\\r\\n\\t]+", " ").replaceAll("\\s{2,}", " ").trim();
    }
}
