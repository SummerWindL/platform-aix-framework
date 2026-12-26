package com.platform.aix.tcm.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

/**
 * 知识检索列表项。searchText 只用于算法匹配，不返回给调用方。
 */
@Data
public class TcmKnowledgeCard {
    private String source;
    private Long id;
    private Integer categoryId;
    private String categoryName;
    private String title;
    private String subtitle;
    private String excerpt;

    @JsonIgnore
    private String searchText;
}
