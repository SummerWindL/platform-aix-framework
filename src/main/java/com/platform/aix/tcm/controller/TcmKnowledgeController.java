package com.platform.aix.tcm.controller;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.security.RequirePermission;
import com.platform.aix.tcm.model.TcmCategoryDetail;
import com.platform.aix.tcm.model.TcmCategoryNode;
import com.platform.aix.tcm.model.TcmKnowledgeCard;
import com.platform.aix.tcm.model.TcmKnowledgeDetail;
import com.platform.aix.tcm.model.TcmKnowledgeSearchResult;
import com.platform.aix.tcm.model.TcmModuleStats;
import com.platform.aix.tcm.service.TcmKnowledgeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 中医知识库与问诊模板接口（只读知识原表 + 统计）。
 */
@RestController
@RequirePermission("tcm:consult")
@RequestMapping("/api/tcm/consultation")
@RequiredArgsConstructor
@Tag(name = "中医问诊-知识库", description = "中医知识分类、检索、详情、统计与四诊采集模板")
public class TcmKnowledgeController {

    private final TcmKnowledgeService knowledgeService;

    @Operation(summary = "获取知识分类树",
            description = "由分类目录的 cell_0/cell_1/cell_2 构造成 CHANNEL -> SECTION -> ITEM 三级树；ITEM 的 id 可作 categoryId。")
    @GetMapping("/categories")
    public ApiResponse<List<TcmCategoryNode>> categories() {
        return ApiResponse.success(knowledgeService.getCategoryTree());
    }

    @Operation(summary = "获取分类档案详情",
            description = "返回分类目录自身的 cell_jianjie / cell_neirong（例如名医人物页）；hasProfile =false 表示没有独立档案。")
    @GetMapping("/categories/{id}")
    public ApiResponse<TcmCategoryDetail> categoryDetail(@PathVariable Integer id) {
        return ApiResponse.success(knowledgeService.categoryDetail(id));
    }

    @Operation(summary = "获取知识库数据覆盖统计")
    @GetMapping("/stats")
    public ApiResponse<TcmModuleStats> stats() {
        return ApiResponse.success(knowledgeService.getStats());
    }

    @Operation(summary = "获取四诊信息采集模板与症状提示词")
    @GetMapping("/template")
    public ApiResponse<Map<String, Object>> template() {
        return ApiResponse.success(knowledgeService.getIntakeTemplate());
    }

    @Operation(summary = "分页搜索知识库",
            description = "source 必填：formula（方剂）/ herb（中药材）/ theory（典籍理论）/ article（综合知识）。"
                    + "keyword 支持空格分隔的多个词（OR）；categoryId 对应 typeid 精确过滤。")
    @GetMapping("/knowledge")
    public ApiResponse<TcmKnowledgeSearchResult> search(
            @Parameter(description = "知识源：formula / herb / theory / article")
            @RequestParam(required = false) String source,
            @Parameter(description = "关键字；多个词用空格或逗号分隔")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "分类目录的 cell_id（精确 typeid 过滤）")
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(knowledgeService.search(source, keyword, categoryId, pageNum, pageSize));
    }

    @Operation(summary = "获取知识条目详情",
            description = "attributes 是对应原始知识表的完整字段（小写下划线原列名）。")
    @GetMapping("/knowledge/{source}/{id}")
    public ApiResponse<TcmKnowledgeDetail> detail(@PathVariable String source,
                                                    @PathVariable Long id) {
        return ApiResponse.success(knowledgeService.detail(source, id));
    }

    @Operation(summary = "获取同名知识条目", description = "同一 source 内标题完全相同的其他出处在此外列，用于同名方剂/药材对照。")
    @GetMapping("/knowledge/{source}/{id}/same-name")
    public ApiResponse<List<TcmKnowledgeCard>> sameName(@PathVariable String source,
                                                          @PathVariable Long id,
                                                          @RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.success(knowledgeService.sameName(source, id, limit));
    }

    @Operation(summary = "获取同分类的相关知识条目")
    @GetMapping("/knowledge/{source}/{id}/related")
    public ApiResponse<List<TcmKnowledgeCard>> related(@PathVariable String source,
                                                         @PathVariable Long id,
                                                         @RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.success(knowledgeService.related(source, id, limit));
    }
}
