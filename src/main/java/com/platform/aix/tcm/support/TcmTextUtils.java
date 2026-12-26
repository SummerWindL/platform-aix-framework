package com.platform.aix.tcm.support;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 文本规范化的小工具：PostgreSQL 正则需要自行转义，ILIKE 的 %/_ 也需要转义。
 */
public final class TcmTextUtils {

    private static final Pattern REGEX_META = Pattern.compile("([\\\\.^$|?*+()\\[\\]{}])");

    private TcmTextUtils() {
    }

    public static String escapeRegex(String text) {
        if (text == null) {
            return "";
        }
        return REGEX_META.matcher(text).replaceAll("\\\\$1");
    }

    /**
     * 把多个症状词拼成 PostgreSQL ARE 的 alternation，例如：失眠|心悸|乏力。
     * 每个词都先做正则转义，避免用户输入中的括号、点号等改变查询语义。
     */
    public static String buildAnyRegex(Collection<String> terms) {
        if (terms == null || terms.isEmpty()) {
            return "";
        }
        Set<String> distinct = new LinkedHashSet<String>();
        for (String term : terms) {
            if (term != null) {
                String trimmed = term.trim();
                if (!trimmed.isEmpty()) {
                    distinct.add(escapeRegex(trimmed));
                }
            }
        }
        return String.join("|", distinct);
    }

    public static String toLikePattern(String keyword) {
        if (keyword == null) {
            return null;
        }
        String value = keyword.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return null;
        }
        value = value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + value + "%";
    }

    public static List<String> splitTerms(String keyword) {
        List<String> result = new ArrayList<String>();
        if (keyword == null) {
            return result;
        }
        for (String part : keyword.trim().split("[\\s,，、;；]+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}
