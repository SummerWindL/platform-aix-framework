package com.platform.aix.tcm.analyzer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 将问诊文本抽取为可检索的症状词。
 * 1. 优先命中 tcm/symptom-lexicon.json 的规范词（含同义词）；
 * 2. 再按标点/空白切分补充 2-20 字的原始短语音；
 * 3. 对输入长度和词数设上限，防止正则和查询过大。
 */
@Component
public class TcmSymptomExtractor {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern SPLIT = Pattern.compile("[,，。.;；:：!！?？、\\s/()（）\\[\\]【】]+");
    private static final Pattern CHINESE_PHRASE = Pattern.compile("[\\u4e00-\\u9fa5]{2,20}");
    private static final Pattern NON_WORD = Pattern.compile("[^\\u4e00-\\u9fa5a-zA-Z0-9]+");
    private static final int MAX_TERMS = 20;
    private static final int MAX_TEXT_FOR_EXTRACT = 12000;

    private static final Set<String> STOP_PHRASES = new HashSet<String>(Arrays.asList(
            "中医", "问诊", "医生", "您好", "你好", "请问", "怎么", "什么", "怎么办", "如何",
            "建议", "治疗", "看病", "身体", "不舒服", "谢谢", "帮助", "看一下", "想咨询",
            "想问问", "前段时间", "一直这样", "一下", "麻烦", "最近", "现在", "还是", "没有"
    ));

    private static final List<String> PREFIXES = Arrays.asList(
            "最近", "近期", "这段时间", "近来", "一直", "总是", "经常", "有点", "有些",
            "感觉", "觉得", "而且", "同时", "还有", "伴有", "并且", "另外", "本人", "我"
    );

    private final List<TermRule> rules = new ArrayList<TermRule>();
    private final Set<String> urgentSigns = new LinkedHashSet<String>();
    private final Set<String> allTerms = new LinkedHashSet<String>();
    private String version = "tcm-consult-lexicon-v1";

    @PostConstruct
    public void init() {
        try (InputStream in = new ClassPathResource("tcm/symptom-lexicon.json").getInputStream()) {
            JsonNode root = MAPPER.readTree(in);
            if (root.has("version")) {
                version = root.path("version").asText(version);
            }
            for (JsonNode sign : root.path("urgentSigns")) {
                if (sign.isTextual() && !sign.asText().trim().isEmpty()) {
                    urgentSigns.add(sign.asText().trim());
                }
            }
            for (JsonNode node : root.path("terms")) {
                String term = node.path("term").asText("").trim();
                if (term.isEmpty()) {
                    continue;
                }
                List<String> variants = new ArrayList<String>();
                variants.add(term);
                for (JsonNode synonym : node.path("synonyms")) {
                    String value = synonym.asText("").trim();
                    if (!value.isEmpty() && !variants.contains(value)) {
                        variants.add(value);
                    }
                }
                rules.add(new TermRule(term, variants));
                allTerms.add(term);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("加载 tcm/symptom-lexicon.json 失败", ex);
        }
    }

    public String getVersion() {
        return version;
    }

    public int getTermCount() {
        return allTerms.size();
    }

    public List<String> getAllTerms() {
        return new ArrayList<String>(allTerms);
    }

    public List<String> getUrgentSigns() {
        return new ArrayList<String>(urgentSigns);
    }

    public List<String> extract(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String value = text.length() > MAX_TEXT_FOR_EXTRACT ? text.substring(0, MAX_TEXT_FOR_EXTRACT) : text;
        String normalized = value.toLowerCase(Locale.ROOT);
        LinkedHashSet<String> result = new LinkedHashSet<String>();

        for (TermRule rule : rules) {
            for (String variant : rule.variants) {
                if (normalized.contains(variant.toLowerCase(Locale.ROOT))) {
                    result.add(rule.term);
                    break;
                }
            }
        }

        for (String raw : SPLIT.split(value)) {
            String phrase = raw.trim();
            boolean changed = true;
            while (changed) {
                changed = false;
                for (String prefix : PREFIXES) {
                    if (phrase.length() > prefix.length() + 1 && phrase.startsWith(prefix)) {
                        phrase = phrase.substring(prefix.length()).trim();
                        changed = true;
                    }
                }
            }
            phrase = phrase.replaceAll(NON_WORD.pattern(), "");
            if (phrase.length() < 2 || phrase.length() > 20
                    || !CHINESE_PHRASE.matcher(phrase).matches()
                    || STOP_PHRASES.contains(phrase)) {
                continue;
            }
            // 词典已经命中的短语不再作为冗余词加入：例如“失眠多梦”已经得到 [失眠, 多梦]。
            if (coveredByMatchedRules(phrase, result)) {
                continue;
            }
            result.add(phrase);
            if (result.size() >= MAX_TERMS) {
                break;
            }
        }

        if (result.isEmpty()) {
            String fallback = value.trim().replaceAll("[\\r\\n\\t]+", " ");
            if (fallback.length() > 30) {
                fallback = fallback.substring(0, 30);
            }
            if (!fallback.isEmpty()) {
                result.add(fallback);
            }
        }
        return new ArrayList<String>(result).subList(0, Math.min(result.size(), MAX_TERMS));
    }

    private boolean coveredByMatchedRules(String phrase, Set<String> matchedTerms) {
        for (TermRule rule : rules) {
            if (!matchedTerms.contains(rule.term)) {
                continue;
            }
            for (String variant : rule.variants) {
                if (phrase.contains(variant)) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<String> findUrgentSigns(List<String> matchedTerms) {
        if (matchedTerms == null || matchedTerms.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> found = new ArrayList<String>();
        for (String term : matchedTerms) {
            if (urgentSigns.contains(term)) {
                found.add(term);
            }
        }
        return found;
    }

    private static final class TermRule {
        private final String term;
        private final List<String> variants;

        private TermRule(String term, List<String> variants) {
            this.term = term;
            this.variants = variants;
        }
    }
}
