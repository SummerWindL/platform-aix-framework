package com.platform.aix.tcm.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 问诊分析给出的知识库参考条目（只做知识检索，不是处方）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TcmRecommendation {
    private String source;
    private Long id;
    private Integer categoryId;
    private String categoryName;
    private String title;
    private Integer score;
    private List<String> matchedTerms;
    private String excerpt;
}
