package com.platform.aix.controller.pikai.admin;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 内容举报审核：仅管理员可查看 / 处理。 */
@RestController
@RequestMapping("/pikai/api/admin/content-reports")
@RequirePermission("content:moderate")
@Tag(name = "内容举报审核", description = "管理员处理公开内容举报")
public class PikaiContentReportController {
    private final JdbcTemplate jdbcTemplate;

    public PikaiContentReportController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Operation(summary = "内容举报列表（默认 PENDING）")
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(value = "status", required = false, defaultValue = "PENDING") String status) {
        String safe = status == null ? "PENDING" : status.trim().toUpperCase();
        String filter = "";
        if (!"ALL".equals(safe)) {
            if (!"PENDING".equals(safe) && !"DISMISSED".equals(safe)) safe = "PENDING";
            filter = "where r.status = ? ";
        }
        String sql = "select r.id as \"id\", r.content_id as \"contentId\", r.reporter_id as \"reporterId\", "
                + "coalesce(ru.user_name, '用户') as \"reporterName\", r.reason as \"reason\", r.status as \"status\", "
                + "r.create_time as \"createTime\", r.handled_time as \"handledTime\", r.handler_id as \"handlerId\", "
                + "c.title as \"contentTitle\", c.content as \"contentPreview\", c.user_id as \"contentUserId\", "
                + "coalesce(cu.user_name, '用户') as \"contentUserName\", c.visibility as \"visibility\" "
                + "from aix.t_pikai_timeline_content_report r "
                + "left join aix.t_pikai_timeline_content c on c.id = r.content_id "
                + "left join aix.t_pikai_user ru on ru.user_id = r.reporter_id "
                + "left join aix.t_pikai_user cu on cu.user_id = c.user_id "
                + filter
                + "order by r.create_time desc, r.id desc limit 200";
        if (filter.isEmpty()) return ApiResponse.success(jdbcTemplate.queryForList(sql));
        return ApiResponse.success(jdbcTemplate.queryForList(sql, safe));
    }

    @Operation(summary = "处理内容举报：action=delete 软删内容，action=dismiss 忽略")
    @PostMapping("{id}/resolve")
    public ApiResponse<String> resolve(@PathVariable Integer id, @RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        String action = body == null || body.get("action") == null ? "" : String.valueOf(body.get("action")).trim().toLowerCase();
        List<Map<String, Object>> reports = jdbcTemplate.queryForList(
                "select content_id from aix.t_pikai_timeline_content_report where id = ?", id);
        if (reports.isEmpty()) throw new BusinessException(404, "举报不存在");
        if (!"delete".equals(action) && !"dismiss".equals(action)) throw new BusinessException(400, "action 只能是 delete 或 dismiss");
        if ("dismiss".equals(action)) {
            String uid = String.valueOf(request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR));
            jdbcTemplate.update("update aix.t_pikai_timeline_content_report set status = 'DISMISSED', handled_time = CURRENT_TIMESTAMP, handler_id = ? where id = ?", uid, id);
            return ApiResponse.success("已忽略举报");
        }
        Integer contentId = ((Number) reports.get(0).get("content_id")).intValue();
        String uid = String.valueOf(request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR));
        jdbcTemplate.update("update aix.t_pikai_timeline_content set deleted_at = COALESCE(deleted_at, CURRENT_TIMESTAMP) where id = ?", contentId);
        jdbcTemplate.update("update aix.t_pikai_timeline_content_report set status = 'RESOLVED', handled_time = CURRENT_TIMESTAMP, handler_id = ? where id = ?", uid, id);
        return ApiResponse.success("已下架被举报内容");
    }
}