package com.platform.aix.tcm.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类树节点。level = CHANNEL / SECTION / ITEM；叶节点 id 即 zysjcell.cell_id，
 * 也是 zysjllsj/zysjzhsj/zysjyj 的 typeid 可用的 categoryId。
 */
@Data
public class TcmCategoryNode {
    private Integer id;
    private Integer channelCode;
    private String title;
    private String pinyin;
    private String level;

    /** 该 cell_id 作为 typeid 在四个内容源中的直接命中行数之和（非子树合计；0 表示目录空项）。 */
    private long contentCount;

    /** 只包含非零的 source -> 行数，用于标注分类或决定自动切换来源。 */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private Map<String, Long> contentCounts = new LinkedHashMap<>();

    /** 直接命中数最多的 source code；空分类为 null。 */
    private String preferredSource;

    /** zysjcell 自身带 cell_jianjie / cell_neirong 档案页（名医等）。 */
    private boolean hasProfile;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<TcmCategoryNode> children = new ArrayList<>();
}
