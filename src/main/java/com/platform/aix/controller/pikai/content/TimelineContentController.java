package com.platform.aix.controller.pikai.content;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent;
import com.platform.aix.common.datacommon.db.service.pikai.PikaiTimelineContentService;
import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.security.RequirePermission;
import com.platform.aix.controller.pikai.common.AuthResponse;
import com.platform.aix.controller.pikai.common.enums.ResponseCode;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.controller.pikai.common.request.PikaiTimelineContentReq;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.PikaiSensitiveWordFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 内容保存
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年04月29日 14:23
 */
@RestController
@RequirePermission("timeline:self")
@RequestMapping("pikai/api/timeline")
@RequiredArgsConstructor
@Tag(name = "小程序-时间线内容", description = "小程序时间线内容接口")
public class TimelineContentController {
    @Autowired
    private PikaiTimelineContentService pikaiTimelineContentService;
    @Operation(summary = "保存时间线内容")
    @PostMapping("content")
    public ApiResponse<String> saveContent(@RequestBody PikaiTimelineContentReq pikaiTimelineContentReq, HttpServletRequest request) {
        String current = currentUser(request);
        if (pikaiTimelineContentReq.getUserId() != null && !current.equals(pikaiTimelineContentReq.getUserId())) {
            throw new BusinessException(403, "无权操作其他用户的数据");
        }
        pikaiTimelineContentReq.setUserId(current);
        pikaiTimelineContentReq.setVisibility(normalizeVisibility(pikaiTimelineContentReq.getVisibility()));
        pikaiTimelineContentReq.setLocation(cleanText(pikaiTimelineContentReq.getLocation()));
        pikaiTimelineContentReq.setWeather(cleanText(pikaiTimelineContentReq.getWeather()));
        pikaiTimelineContentReq.setMood(cleanText(pikaiTimelineContentReq.getMood()));
        validateRecordMeta(pikaiTimelineContentReq);
        String sensitiveWord = PikaiSensitiveWordFilter.findFirst(pikaiTimelineContentReq.getTitle(), pikaiTimelineContentReq.getContent(), pikaiTimelineContentReq.getTag());
        if (sensitiveWord != null) {
            throw new BusinessException(400, "内容包含敏感词「" + sensitiveWord + "」，请修改后再保存");
        }
        pikaiTimelineContentService.savePikaiTimelineContent(pikaiTimelineContentReq);
        return ApiResponse.success("保存成功");
    }

    @Operation(summary = "查询用户全部时间线内容")
    @PostMapping("getUserAllContents")
    public ApiResponse<List<PikaiTimelineContent>> getUserAllContent(@RequestBody PikaiTimelineContentReq pikaiTimelineContentReq, HttpServletRequest request){
        String current = currentUser(request);
        if (pikaiTimelineContentReq.getUserId() != null && !current.equals(pikaiTimelineContentReq.getUserId())) {
            throw new BusinessException(403, "无权操作其他用户的数据");
        }
        pikaiTimelineContentReq.setUserId(current);
        return ApiResponse.success(pikaiTimelineContentService.queryAllContent(pikaiTimelineContentReq));
    }

    @Operation(summary = "编辑时间线内容")
    @PutMapping("content/{id}")
    public ApiResponse<String> updateContent(@PathVariable Integer id, @RequestBody PikaiTimelineContentReq pikaiTimelineContentReq, HttpServletRequest request) {
        String current = currentUser(request);
        PikaiTimelineContent existing = pikaiTimelineContentService.queryPikaiTimelineContentOne(id);
        if (existing == null || existing.getDeletedAt() != null) {
            throw new BusinessException(404, "内容不存在");
        }
        if (!current.equals(existing.getUserId())) {
            throw new BusinessException(403, "无权操作其他用户的数据");
        }
        if (pikaiTimelineContentReq.getTitle() != null) {
            existing.setTitle(pikaiTimelineContentReq.getTitle());
        }
        if (pikaiTimelineContentReq.getContent() != null) {
            existing.setContent(pikaiTimelineContentReq.getContent());
        }
        if (pikaiTimelineContentReq.getTag() != null) {
            existing.setTag(pikaiTimelineContentReq.getTag());
        }
        if (pikaiTimelineContentReq.getVisibility() != null) {
            existing.setVisibility(normalizeVisibility(pikaiTimelineContentReq.getVisibility()));
        }
        if (pikaiTimelineContentReq.getContentDate() != null) {
            existing.setContentDate(pikaiTimelineContentReq.getContentDate());
        }
        validateRecordMeta(pikaiTimelineContentReq);
        if (pikaiTimelineContentReq.getLocation() != null) existing.setLocation(cleanText(pikaiTimelineContentReq.getLocation()));
        if (pikaiTimelineContentReq.getWeather() != null) existing.setWeather(cleanText(pikaiTimelineContentReq.getWeather()));
        if (pikaiTimelineContentReq.getMood() != null) existing.setMood(cleanText(pikaiTimelineContentReq.getMood()));
        if (pikaiTimelineContentReq.getRating() != null) existing.setRating(pikaiTimelineContentReq.getRating());
        String sensitiveWord = PikaiSensitiveWordFilter.findFirst(existing.getTitle(), existing.getContent(), existing.getTag());
        if (sensitiveWord != null) {
            throw new BusinessException(400, "内容包含敏感词「" + sensitiveWord + "」，请修改后再保存");
        }
        existing.setUpdateTime(new Date());
        pikaiTimelineContentService.updatePikaiTimelineContent(existing);
        return ApiResponse.success("修改成功");
    }

    @Operation(summary = "删除时间线内容（移入回收站，可恢复）")
    @DeleteMapping("content/{id}")
    public ApiResponse<String> deleteContent(@PathVariable  Integer id, HttpServletRequest request){
        String current = currentUser(request);
        PikaiTimelineContent existing = pikaiTimelineContentService.queryPikaiTimelineContentOne(id);
        if (existing == null) {
            throw new BusinessException(404, "内容不存在");
        }
        if (!current.equals(existing.getUserId())) {
            throw new BusinessException(403, "无权操作其他用户的数据");
        }
        if (existing.getDeletedAt() == null) {
            pikaiTimelineContentService.softDeletePikaiTimelineContent(id);
        }
        return ApiResponse.success("已移到回收站");
    }

    @Operation(summary = "回收站列表")
    @PostMapping("trash")
    public ApiResponse<List<PikaiTimelineContent>> trash(HttpServletRequest request) {
        return ApiResponse.success(pikaiTimelineContentService.queryTrashContent(currentUser(request)));
    }

    @Operation(summary = "从回收站恢复内容")
    @PostMapping("content/{id}/restore")
    public ApiResponse<String> restoreContent(@PathVariable Integer id, HttpServletRequest request) {
        String current = currentUser(request);
        PikaiTimelineContent existing = pikaiTimelineContentService.queryPikaiTimelineContentOne(id);
        if (existing == null) {
            throw new BusinessException(404, "内容不存在");
        }
        if (!current.equals(existing.getUserId())) {
            throw new BusinessException(403, "无权操作其他用户的数据");
        }
        if (existing.getDeletedAt() != null) {
            pikaiTimelineContentService.restorePikaiTimelineContent(id);
        }
        return ApiResponse.success("恢复成功");
    }

    @Operation(summary = "彻底删除回收站内容（不可恢复）")
    @DeleteMapping("content/{id}/permanent")
    public ApiResponse<String> permanentDeleteContent(@PathVariable Integer id, HttpServletRequest request) {
        String current = currentUser(request);
        PikaiTimelineContent existing = pikaiTimelineContentService.queryPikaiTimelineContentOne(id);
        if (existing == null) {
            throw new BusinessException(404, "内容不存在");
        }
        if (!current.equals(existing.getUserId())) {
            throw new BusinessException(403, "无权操作其他用户的数据");
        }
        if (existing.getDeletedAt() == null) {
            throw new BusinessException(400, "只能彻底删除回收站中的内容");
        }
        pikaiTimelineContentService.deletPikaiTimelineContent(id);
        return ApiResponse.success("已彻底删除");
    }

    /**
     * 统计用户文章数量 - 首页贡献时间表展示
     * @author fuyanliang
     * @date 2025/5/9 17:49
     * @return com.platform.aix.controller.pikai.common.ApiResponse<java.lang.String>
     */
    @Operation(summary = "统计用户内容数量")
    @PostMapping("countUserContentNum")
    public ApiResponse<List<Map<String,Object>>> countUserContentNum(HttpServletRequest request){
        return ApiResponse.success(pikaiTimelineContentService.countUserContentNum(currentUser(request)));
    }
    
    @Operation(summary = "标签统计：当前用户各标签的记录数")
    @GetMapping("tags")
    public ApiResponse<List<Map<String,Object>>> tagStats(HttpServletRequest request) {
        return ApiResponse.success(pikaiTimelineContentService.countTagsByUser(currentUser(request)));
    }

    @Operation(summary = "重命名标签 / 合并到已有标签")
    @PostMapping("tags/rename")
    public ApiResponse<Integer> renameTag(@RequestBody Map<String, String> params, HttpServletRequest request) {
        String oldTag = params == null ? null : params.get("oldTag");
        String newTag = params == null ? null : params.get("newTag");
        if (oldTag == null || oldTag.trim().isEmpty()) {
            throw new BusinessException(400, "原标签不能为空");
        }
        oldTag = oldTag.trim();
        if (newTag == null) newTag = "";
        newTag = newTag.trim();
        while (newTag.startsWith("#")) newTag = newTag.substring(1).trim();
        if (newTag.isEmpty()) newTag = "default";
        if (newTag.length() > 30) {
            throw new BusinessException(400, "标签名不能超过 30 个字");
        }
        if (oldTag.equals(newTag)) {
            return ApiResponse.success(0);
        }
        int updated = pikaiTimelineContentService.renameTagByUser(currentUser(request), oldTag, newTag);
        if (updated == 0) {
            throw new BusinessException(404, "标签不存在或已无记录");
        }
        return ApiResponse.success(updated);
    }

    @Operation(summary = "批量设置可见范围")
    @PostMapping("content/batch-visibility")
    public ApiResponse<Integer> batchVisibility(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        String current = currentUser(request);
        if (params == null) {
            throw new BusinessException(400, "参数不能为空");
        }
        Object visibilityObj = params.get("visibility");
        String visibility = normalizeVisibility(visibilityObj == null ? null : String.valueOf(visibilityObj));
        if (visibility == null) {
            throw new BusinessException(400, "可见范围不能为空");
        }
        Object rawIds = params.get("ids");
        if (!(rawIds instanceof List)) {
            throw new BusinessException(400, "ids 必须是数组");
        }
        List<?> rawList = (List<?>) rawIds;
        if (rawList.isEmpty() || rawList.size() > 500) {
            throw new BusinessException(400, "一次可处理 1-500 条记录");
        }
        List<Integer> ids = new java.util.ArrayList<>();
        for (Object raw : rawList) {
            Integer id;
            if (raw instanceof Number) {
                id = ((Number) raw).intValue();
            } else {
                try {
                    id = Integer.valueOf(String.valueOf(raw));
                } catch (NumberFormatException e) {
                    throw new BusinessException(400, "ids 中包含非法记录 id");
                }
            }
            if (id <= 0) {
                throw new BusinessException(400, "ids 中包含非法记录 id");
            }
            if (!ids.contains(id)) ids.add(id);
        }
        List<PikaiTimelineContent> toUpdate = new java.util.ArrayList<>();
        for (Integer id : ids) {
            PikaiTimelineContent existing = pikaiTimelineContentService.queryPikaiTimelineContentOne(id);
            if (existing == null || existing.getDeletedAt() != null) {
                throw new BusinessException(404, "包含不存在或已删除的记录");
            }
            if (!current.equals(existing.getUserId())) {
                throw new BusinessException(403, "无权操作其他用户的数据");
            }
            if (!visibility.equals(existing.getVisibility())) {
                existing.setVisibility(visibility);
                existing.setUpdateTime(new Date());
                toUpdate.add(existing);
            }
        }
        for (PikaiTimelineContent item : toUpdate) {
            pikaiTimelineContentService.updatePikaiTimelineContent(item);
        }
        return ApiResponse.success(toUpdate.size());
    }

    @Operation(summary = "按关键字搜索时间线内容")
    @PostMapping("searchContent")
    public ApiResponse<List<PikaiTimelineContent>> searchContent(@RequestBody Map<String, String> params, HttpServletRequest request){
        String keyword = params == null ? null : params.get("keyword");
        return ApiResponse.success(pikaiTimelineContentService.queryContentByKeyword(keyword, currentUser(request)));
    }


    /** 可见范围：PRIVATE（仅自己）/ LOGIN（登录用户可见）/ PUBLIC（公开看板，游客可见）。 */
    private String normalizeVisibility(String visibility) {
        if (visibility == null) return null;
        String normalized = visibility.trim().toUpperCase();
        if (normalized.isEmpty()) return null;
        if (!"PRIVATE".equals(normalized) && !"LOGIN".equals(normalized) && !"PUBLIC".equals(normalized)) {
            throw new BusinessException(400, "可见范围只能是 PRIVATE、LOGIN 或 PUBLIC");
        }
        return normalized;
    }

    private void validateRecordMeta(PikaiTimelineContentReq req) {
        if (req.getLocation() != null && req.getLocation().trim().length() > 200) {
            throw new BusinessException(400, "地点不能超过 200 个字");
        }
        if (req.getWeather() != null && req.getWeather().trim().length() > 30) {
            throw new BusinessException(400, "天气不能超过 30 个字");
        }
        if (req.getMood() != null && req.getMood().trim().length() > 30) {
            throw new BusinessException(400, "心情不能超过 30 个字");
        }
        if (req.getRating() != null && (req.getRating() < 0 || req.getRating() > 5)) {
            throw new BusinessException(400, "评分只能是 0-5");
        }
    }

    private String cleanText(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String currentUser(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) {
            throw new BusinessException(ResponseCode.UNAUTHORIZED.getCode(), "未登录或登录已过期");
        }
        return id.toString();
    }
}