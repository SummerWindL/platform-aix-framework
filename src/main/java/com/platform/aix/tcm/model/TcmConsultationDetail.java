package com.platform.aix.tcm.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 问诊详情 = 会话字段 + 解析后的分析快照。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TcmConsultationDetail extends TcmConsultation {
    private TcmConsultationAnalysis analysis;
}
