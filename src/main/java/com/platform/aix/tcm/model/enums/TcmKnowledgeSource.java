package com.platform.aix.tcm.model.enums;

/**
 * zysj 知识源。source 字段是对外稳定的英文代码。
 */
public enum TcmKnowledgeSource {

    /** 中药方剂：zysjyj typeid in (39,84)，共 52,055 条 */
    FORMULA("formula", "方剂"),
    /** 中药材：zysjyj typeid = 40，共 18,295 条 */
    HERB("herb", "中药材"),
    /** 中医书籍/理论文章：zysjllsj，共 166,423 条 */
    THEORY("theory", "典籍理论"),
    /** 综合医学知识文章：zysjzhsj，共 80,809 条 */
    ARTICLE("article", "综合知识");

    private final String code;
    private final String label;

    TcmKnowledgeSource(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static TcmKnowledgeSource fromCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("source 不能为空，可选：formula / herb / theory / article");
        }
        for (TcmKnowledgeSource value : values()) {
            if (value.code.equalsIgnoreCase(code.trim())) {
                return value;
            }
        }
        throw new IllegalArgumentException("不支持的 source：" + code + "，可选：formula / herb / theory / article");
    }
}
