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

/** 评论举报审核：仅管理员可查看 / 处理举报。 */
@RestController
@RequestMapping("/pikai/api/admin/comment-reports")
@RequirePermission("comment:moderate")
@Tag(name = "评论举报审核", description = "管理员处理评论举报")
public class PikaiCommentModerationController {

    private final JdbcTemplate jdbcTemplate;

    public PikaiCommentModerationController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Operation(summary = "举报列表（默认 PENDING；可传 ALL 或 DISMISSED）")
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(value = "status", required = false, defaultValue = "PENDING") String status) {
        String safeStatus = status == null ? "PENDING" : status.trim().toUpperCase();
        String filter = "";
        if (!"ALL".equals(safeStatus)) {
            if (!"PENDING".equals(safeStatus) && !"DISMISSED".equals(safeStatus)) {
                safeStatus = "PENDING";
            }
            filter = "where r.status = ? ";
        }
        String sql = "select r.id as \"id\", r.comment_id as \"commentId\", r.reporter_id as \"reporterId\", "
                + "coalesce(ru.user_name, '用户') as \"reporterName\", r.reason as \"reason\", r.status as \"status\", "
                + "r.create_time as \"createTime\", r.handled_time as \"handledTime\", r.handler_id as \"handlerId\", "
                + "c.content as \"commentContent\", c.user_id as \"commentUserId\", "
                + "coalesce(cu.user_name, '用户') as \"commentUserName\", c.content_id as \"contentId\", "
                + "tc.title as \"contentTitle\" "
                + "from aix.t_pikai_timeline_comment_report r "
                + "left join aix.t_pikai_timeline_comment c on c.id = r.comment_id "
                + "left join aix.t_pikai_user ru on ru.user_id = r.reporter_id "
                + "left join aix.t_pikai_user cu on cu.user_id = c.user_id "
                + "left join aix.t_pikai_timeline_content tc on tc.id = c.content_id "
                + filter
                + "order by r.create_time desc, r.id desc limit 200";
        if (filter.isEmpty()) {
            return ApiResponse.success(jdbcTemplate.queryForList(sql));
        }
        return ApiResponse.success(jdbcTemplate.queryForList(sql, safeStatus));
    }

    @Operation(summary = "处理举报：action=delete 删除被举报评论（级联删除举报），action=dismiss 忽略")
    @PostMapping("{id}/resolve")
    public ApiResponse<String> resolve(@PathVariable Integer id,
                                       @RequestBody(required = false) Map<String, Object> body,
                                       HttpServletRequest request) {
        String action = body == null || body.get("action") == null ? "" : String.valueOf(body.get("action")).trim().toLowerCase();
        List<Map<String, Object>> reports = jdbcTemplate.queryForList(
                "select comment_id, status from aix.t_pikai_timeline_comment_report where id = ?", id);
        if (reports.isEmpty()) {
            throw new BusinessException(404, "举报不存在");
        }
        if (!"delete".equals(action) && !"dismiss".equals(action)) {
            throw new BusinessException(400, "action 只能是 delete 或 dismiss");
        }
        if ("dismiss".equals(action)) {
            String uid = String.valueOf(request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR));
            jdbcTemplate.update("update aix.t_pikai_timeline_comment_report set status = 'DISMISSED', "
                    + "handled_time = CURRENT_TIMESTAMP, handler_id = ? where id = ?", uid, id);
            return ApiResponse.success("已忽略举报");
        }
        Object raw = reports.get(0).get("comment_id");
        if (raw == null) {
            throw new BusinessException(404, "被举报的评论已不存在");
        }
        Integer commentId = ((Number) raw).intValue();
        jdbcTemplate.update("delete from aix.t_pikai_timeline_comment where id = ?", commentId);
        return ApiResponse.success("已删除被举报评论");
    }
}
