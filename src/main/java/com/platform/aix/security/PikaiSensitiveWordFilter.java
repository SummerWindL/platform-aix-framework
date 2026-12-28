package com.platform.aix.security;

import java.util.Locale;

/** 最小可用敏感词过滤：内容保存 / 编辑 / 评论时进行包含匹配。 */
public final class PikaiSensitiveWordFilter {
    private static final String[] WORDS = new String[]{
            "赌博", "诈骗", "代开发票", "办证", "裸聊", "毒品", "枪支", "刷单", "色情", "违禁品"
    };

    private PikaiSensitiveWordFilter() {}

    public static String findFirst(String... texts) {
        if (texts == null) return null;
        for (String text : texts) {
            if (text == null) continue;
            String normalized = text.toLowerCase(Locale.ROOT);
            for (String word : WORDS) {
                if (normalized.contains(word)) return word;
            }
        }
        return null;
    }
}
