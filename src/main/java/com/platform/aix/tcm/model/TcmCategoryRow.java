package com.platform.aix.tcm.model;

import lombok.Data;

/**
 * zysj.zysjcell 原始层级行：channelCode=cell_0，groupCode=cell_1，sortOrder=cell_2。
 */
@Data
public class TcmCategoryRow {
    private Integer id;
    private Integer channelCode;
    private Integer groupCode;
    private Integer sortOrder;
    private String title;
    private String pinyin;
    private String folderPath;
    /** 该 cell 自身是否带可读档案（cell_jianjie 或 cell_neirong 非空）。 */
    private Boolean hasProfile;
    /** 仅分类详情接口会填充：cell_jianjie / cell_neirong 原文。 */
    private String summary;
    private String content;
}
