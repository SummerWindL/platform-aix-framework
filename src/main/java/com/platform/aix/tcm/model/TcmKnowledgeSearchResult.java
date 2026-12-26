package com.platform.aix.tcm.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TcmKnowledgeSearchResult {
    private String source;
    private String keyword;
    private Integer categoryId;
    private int pageNum;
    private int pageSize;
    private long total;
    private List<TcmKnowledgeCard> items;
}
