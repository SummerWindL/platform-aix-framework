package com.platform.aix.controller.pikai.content;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.RequirePermission;
import com.platform.aix.security.PikaiSensitiveWordFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 时间线的点赞 / 收藏 / 评论（轻量社交互动）。 */
@RestController
@RequirePermission("timeline:self")
@RequestMapping("pikai/api/timeline")
@Tag(name = "时间线社交", description = "点赞、收藏、评论")
public class TimelineSocialController {

    private final JdbcTemplate jdbcTemplate;

    public TimelineSocialController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private String currentUser(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return id.toString();
    }

    private void ensureContentExists(Integer id) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*)::int from aix.t_pikai_timeline_content where id = ?",
                Integer.class, id);
        if (count == null || count == 0) {
            throw new BusinessException(404, "内容不存在");
        }
    }

    private int countByContent(String table, Integer contentId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*)::int from aix." + table + " where content_id = ?",
                Integer.class, contentId);
        return count == null ? 0 : count;
    }

    private boolean existsByUser(String table, Integer contentId, String userId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*)::int from aix." + table + " where content_id = ? and user_id = ?",
                Integer.class, contentId, userId);
        return count != null && count > 0;
    }

    @Operation(summary = "删除自己的评论（管理员可删除任意评论）")
    @DeleteMapping("comments/{commentId}")
    public ApiResponse<List<Map<String, Object>>> deleteComment(@PathVariable Integer commentId, HttpServletRequest request) {
        String uid = currentUser(request);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select content_id, user_id from aix.t_pikai_timeline_comment where id = ?", commentId);
        if (rows.isEmpty()) {
            throw new BusinessException(404, "评论不存在");
        }
        if (rows.get(0).get("content_id") == null) {
            throw new BusinessException(404, "评论不存在");
        }
        Integer contentId = ((Number) rows.get(0).get("content_id")).intValue();
        String owner = String.valueOf(rows.get(0).get("user_id"));
        Object roleAttr = request.getAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR);
        boolean admin = "ADMIN".equals(String.valueOf(roleAttr));
        if (!admin && !uid.equals(owner)) {
            throw new BusinessException(403, "只能删除自己的评论");
        }
        jdbcTemplate.update("delete from aix.t_pikai_timeline_comment where id = ?", commentId);
        return ApiResponse.success(queryComments(contentId, uid));
    }

    @Operation(summary = "举报公开内容")
    @PostMapping("content/{id}/report")
    public ApiResponse<Map<String, Object>> reportContent(@PathVariable Integer id,
                                                           @RequestBody(required = false) Map<String, Object> body,
                                                           HttpServletRequest request) {
        String uid = currentUser(request);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select user_id from aix.t_pikai_timeline_content where id = ? and deleted_at is null", id);
        if (rows.isEmpty()) {
            throw new BusinessException(404, "内容不存在");
        }
        if (uid.equals(String.valueOf(rows.get(0).get("user_id")))) {
            throw new BusinessException(400, "不能举报自己的内容");
        }
        Object rawReason = body == null ? null : body.get("reason");
        String reason = rawReason == null ? "" : String.valueOf(rawReason).trim();
        if (reason.isEmpty()) {
            throw new BusinessException(400, "举报原因不能为空");
        }
        if (reason.length() > 500) {
            throw new BusinessException(400, "举报原因不能超过 500 字");
        }
        Integer reportId = jdbcTemplate.queryForObject(
                "insert into aix.t_pikai_timeline_content_report (content_id, reporter_id, reason) values (?, ?, ?) "
                        + "on conflict (content_id, reporter_id) do update set reason = excluded.reason, status = 'PENDING', "
                        + "handled_time = null, handler_id = null, create_time = CURRENT_TIMESTAMP returning id",
                Integer.class, id, uid, reason);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reportId", reportId);
        data.put("status", "PENDING");
        return ApiResponse.success(data);
    }

    @Operation(summary = "举报评论（同一用户对同一条评论重复举报会更新原因）")
    @PostMapping("comments/{commentId}/report")
    public ApiResponse<Map<String, Object>> reportComment(@PathVariable Integer commentId,
                                                            @RequestBody(required = false) Map<String, Object> body,
                                                            HttpServletRequest request) {
        String uid = currentUser(request);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select content_id, user_id from aix.t_pikai_timeline_comment where id = ?", commentId);
        if (rows.isEmpty()) {
            throw new BusinessException(404, "评论不存在");
        }
        if (uid.equals(String.valueOf(rows.get(0).get("user_id")))) {
            throw new BusinessException(400, "不能举报自己的评论");
        }
        Object rawReason = body == null ? null : body.get("reason");
        String reason = rawReason == null ? "" : String.valueOf(rawReason).trim();
        if (reason.isEmpty()) {
            throw new BusinessException(400, "举报原因不能为空");
        }
        if (reason.length() > 500) {
            throw new BusinessException(400, "举报原因不能超过 500 字");
        }
        Integer reportId = jdbcTemplate.queryForObject(
                "insert into aix.t_pikai_timeline_comment_report (comment_id, reporter_id, reason) values (?, ?, ?) "
                        + "on conflict (comment_id, reporter_id) do update set "
                        + "reason = excluded.reason, status = 'PENDING', handled_time = null, handler_id = null, "
                        + "create_time = CURRENT_TIMESTAMP returning id",
                Integer.class, commentId, uid, reason);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reportId", reportId);
        data.put("status", "PENDING");
        return ApiResponse.success(data);
    }

    @Operation(summary = "查询一条内容的互动统计")
    @GetMapping("content/{id}/social")
    public ApiResponse<Map<String, Object>> getSocial(@PathVariable Integer id, HttpServletRequest request) {
        ensureContentExists(id);
        String uid = currentUser(request);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("likeCount", countByContent("t_pikai_timeline_like", id));
        data.put("likedByMe", existsByUser("t_pikai_timeline_like", id, uid));
        data.put("favoriteCount", countByContent("t_pikai_timeline_favorite", id));
        data.put("favoritedByMe", existsByUser("t_pikai_timeline_favorite", id, uid));
        data.put("commentCount", countByContent("t_pikai_timeline_comment", id));
        return ApiResponse.success(data);
    }

    @Operation(summary = "点赞 / 取消点赞")
    @PostMapping("content/{id}/like")
    public ApiResponse<Map<String, Object>> toggleLike(@PathVariable Integer id, HttpServletRequest request) {
        ensureContentExists(id);
        String uid = currentUser(request);
        boolean liked = !existsByUser("t_pikai_timeline_like", id, uid);
        if (liked) {
            jdbcTemplate.update("insert into aix.t_pikai_timeline_like(content_id, user_id) values (?, ?) on conflict do nothing", id, uid);
        } else {
            jdbcTemplate.update("delete from aix.t_pikai_timeline_like where content_id = ? and user_id = ?", id, uid);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("liked", liked);
        data.put("likeCount", countByContent("t_pikai_timeline_like", id));
        return ApiResponse.success(data);
    }

    @Operation(summary = "收藏 / 取消收藏")
    @PostMapping("content/{id}/favorite")
    public ApiResponse<Map<String, Object>> toggleFavorite(@PathVariable Integer id, HttpServletRequest request) {
        ensureContentExists(id);
        String uid = currentUser(request);
        boolean favorited = !existsByUser("t_pikai_timeline_favorite", id, uid);
        if (favorited) {
            jdbcTemplate.update("insert into aix.t_pikai_timeline_favorite(content_id, user_id) values (?, ?) on conflict do nothing", id, uid);
        } else {
            jdbcTemplate.update("delete from aix.t_pikai_timeline_favorite where content_id = ? and user_id = ?", id, uid);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("favorited", favorited);
        data.put("favoriteCount", countByContent("t_pikai_timeline_favorite", id));
        return ApiResponse.success(data);
    }

    @Operation(summary = "喜欢的记录 ID 列表")
    @GetMapping("favorites")
    public ApiResponse<List<Integer>> favorites(HttpServletRequest request) {
        String uid = currentUser(request);
        return ApiResponse.success(jdbcTemplate.queryForList(
                "select content_id from aix.t_pikai_timeline_favorite where user_id = ? order by create_time desc",
                Integer.class, uid));
    }

    private List<Map<String, Object>> queryComments(Integer contentId, String currentUserId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select c.id as \"id\", c.content as \"content\", c.user_id as \"userId\", "
                        + "coalesce(u.user_name, '用户') as \"userName\", c.create_time as \"createTime\" "
                        + "from aix.t_pikai_timeline_comment c "
                        + "left join aix.t_pikai_user u on u.user_id = c.user_id "
                        + "where c.content_id = ? order by c.create_time asc, c.id asc",
                contentId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.put("mine", currentUserId.equals(row.get("userId")));
            result.add(item);
        }
        return result;
    }

    @Operation(summary = "获取评论列表")
    @GetMapping("content/{id}/comments")
    public ApiResponse<List<Map<String, Object>>> getComments(@PathVariable Integer id, HttpServletRequest request) {
        ensureContentExists(id);
        return ApiResponse.success(queryComments(id, currentUser(request)));
    }

    @Operation(summary = "发表评论")
    @PostMapping("content/{id}/comments")
    public ApiResponse<List<Map<String, Object>>> addComment(@PathVariable Integer id,
                                                              @RequestBody Map<String, String> body,
                                                              HttpServletRequest request) {
        ensureContentExists(id);
        String uid = currentUser(request);
        String text = body == null ? null : body.get("content");
        if (text == null || text.trim().isEmpty()) {
            throw new BusinessException(400, "评论内容不能为空");
        }
        text = text.trim();
        if (text.length() > 1000) {
            throw new BusinessException(400, "评论内容不能超过 1000 字");
        }
        String sensitiveWord = PikaiSensitiveWordFilter.findFirst(text);
        if (sensitiveWord != null) {
            throw new BusinessException(400, "评论包含敏感词「" + sensitiveWord + "」，请修改后再发表");
        }
        jdbcTemplate.update("insert into aix.t_pikai_timeline_comment(content_id, user_id, content) values (?, ?, ?)",
                id, uid, text);
        return ApiResponse.success(queryComments(id, uid));
    }
}