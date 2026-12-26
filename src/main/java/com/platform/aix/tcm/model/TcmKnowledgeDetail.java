package com.platform.aix.tcm.model;

import lombok.Data;

import java.util.Map;

/**
 * 知识详情。attributes 为该 source 对应 zysj 数据行的完整字段（to_jsonb 原列名）。
 */
@Data
public class TcmKnowledgeDetail {
    private String source;
    private Long id;
    private Integer categoryId;
    private String categoryName;
    private String title;
    private Map<String, Object> attributes;
}
