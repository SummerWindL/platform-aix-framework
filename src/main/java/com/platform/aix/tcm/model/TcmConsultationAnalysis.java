package com.platform.aix.tcm.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 一次规则匹配的完整快照，序列化后存到 tcm_consult_session.analysis_json。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TcmConsultationAnalysis {
    private String algorithmVersion;
    private List<String> matchedTerms;
    private List<String> urgentSigns;
    private String safetyNotice;
    private List<TcmRecommendation> recommendations;
    private String disclaimer;
}
