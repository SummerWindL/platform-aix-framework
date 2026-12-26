package com.platform.aix.tcm.model;

import lombok.Data;

/**
 * 分类档案详情：zysjcell 自己带的简介 / 正文（例如 名医 “沈丕安” 页面）。
 * 这类内容不在 zysjllsj/zysjzhsj/zysjyj 的 typeid 关系中，需单独取回。
 */
@Data
public class TcmCategoryDetail {
    private Integer id;
    private Integer channelCode;
    private String channelTitle;
    private String sectionTitle;
    private String title;
    private String pinyin;
    private String level;
    private String folderPath;
    private String summary;
    private String content;
    private long contentLength;
    private boolean hasProfile;
}
