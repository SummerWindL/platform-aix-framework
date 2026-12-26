package com.platform.aix.tcm.model;

import lombok.Data;

/**
 * zysjcell 分类的直接 typeid 内容计数（按 source 拆分，用于分类树标注与推荐来源）。
 */
@Data
public class TcmCategoryCount {
    private String source;
    private Integer categoryId;
    private Long count;
}
