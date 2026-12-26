package com.platform.aix.tcm.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TcmModuleStats {
    private String schema;
    private long categoryCount;
    private long formulaCount;
    private long herbCount;
    private long theoryCount;
    private long articleCount;
    private long knowledgeTotal;
    private long sourceTotal;
    private long consultationCount;
    private long completedCount;
    private long profileCount;
    private String disclaimer;
    private Date generatedAt;
}
