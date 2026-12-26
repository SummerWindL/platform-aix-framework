package com.platform.aix.controller.pikai.content;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent;
import com.platform.aix.common.datacommon.db.service.pikai.PikaiTimelineContentService;
import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.AuthResponse;
import com.platform.aix.controller.pikai.common.request.PikaiTimelineContentReq;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 内容保存
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年04月29日 14:23
 */
@RestController
@RequestMapping("pikai/api/timeline")
@RequiredArgsConstructor
@Tag(name = "小程序-时间线内容", description = "小程序时间线内容接口")
public class TimelineContentController {
    @Autowired
    private PikaiTimelineContentService pikaiTimelineContentService;
    @Operation(summary = "保存时间线内容")
    @PostMapping("content")
    public ApiResponse<String> saveContent(@RequestBody PikaiTimelineContentReq pikaiTimelineContentReq) {
        pikaiTimelineContentService.savePikaiTimelineContent(pikaiTimelineContentReq);
        return ApiResponse.success("保存成功");
    }

    @Operation(summary = "查询用户全部时间线内容")
    @PostMapping("getUserAllContents")
    public ApiResponse<List<PikaiTimelineContent>> getUserAllContent(@RequestBody PikaiTimelineContentReq pikaiTimelineContentReq){
        return ApiResponse.success(pikaiTimelineContentService.queryAllContent(pikaiTimelineContentReq));
    }

    @Operation(summary = "删除时间线内容")
    @DeleteMapping("content/{id}")
    public ApiResponse<String> deleteContent(@PathVariable  Integer id){
        int i = pikaiTimelineContentService.deletPikaiTimelineContent(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 统计用户文章数量 - 首页贡献时间表展示
     * @author fuyanliang
     * @date 2025/5/9 17:49
     * @return com.platform.aix.controller.pikai.common.ApiResponse<java.lang.String>
     */
    @Operation(summary = "统计用户内容数量")
    @PostMapping("countUserContentNum")
    public ApiResponse<List<Map<String,Object>>> countUserContentNum(){
        return ApiResponse.success(pikaiTimelineContentService.countUserContentNum());
    }
    
    @Operation(summary = "按关键字搜索时间线内容")
    @PostMapping("searchContent")
    public ApiResponse<List<PikaiTimelineContent>> searchContent(@RequestBody Map<String, String> params){
        String keyword = params.get("keyword");
        return ApiResponse.success(pikaiTimelineContentService.queryContentByKeyword(keyword));
    }

}
