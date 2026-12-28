package com.platform.aix.controller.pikai.content;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 关注 / 订阅作者。 */
@RestController
@RequestMapping("pikai/api/timeline/follow")
@RequirePermission("timeline:self")
@Tag(name = "关注作者", description = "关注 / 取消关注公开作者")
public class TimelineFollowController {

    private final JdbcTemplate jdbcTemplate;

    public TimelineFollowController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private String currentUser(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return id.toString();
    }

    @Operation(summary = "关注 / 取消关注作者（toggle）")
    @PostMapping("{authorId}")
    public ApiResponse<Map<String, Object>> toggleFollow(@PathVariable String authorId, HttpServletRequest request) {
        String uid = currentUser(request);
        if (uid.equals(authorId)) {
            throw new BusinessException(400, "不能关注自己");
        }
        Integer userCount = jdbcTemplate.queryForObject(
                "select count(*)::int from aix.t_pikai_user where user_id = ?", Integer.class, authorId);
        if (userCount == null || userCount == 0) {
            throw new BusinessException(404, "作者不存在");
        }
        Integer existing = jdbcTemplate.queryForObject(
                "select count(*)::int from aix.t_pikai_timeline_follow where follower_id = ? and author_id = ?",
                Integer.class, uid, authorId);
        boolean following = existing == null || existing == 0;
        if (following) {
            jdbcTemplate.update("insert into aix.t_pikai_timeline_follow(follower_id, author_id) values (?, ?) on conflict do nothing", uid, authorId);
        } else {
            jdbcTemplate.update("delete from aix.t_pikai_timeline_follow where follower_id = ? and author_id = ?", uid, authorId);
        }
        Integer count = jdbcTemplate.queryForObject(
                "select count(*)::int from aix.t_pikai_timeline_follow where author_id = ?", Integer.class, authorId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("following", following);
        data.put("followerCount", count == null ? 0 : count);
        return ApiResponse.success(data);
    }

    @Operation(summary = "我关注的作者列表")
    @GetMapping("list")
    public ApiResponse<List<Map<String, Object>>> listFollowing(HttpServletRequest request) {
        String uid = currentUser(request);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select f.author_id as \"userId\", coalesce(nullif(btrim(u.user_name), ''), '时光用户') as \"userName\", "
                        + "coalesce(u.user_info->>'avatarUrl', '') as \"avatarUrl\", "
                        + "(select count(*)::int from aix.t_pikai_timeline_follow ff where ff.author_id = f.author_id) as \"followerCount\", "
                        + "(select count(*)::int from aix.t_pikai_timeline_content c where c.user_id = f.author_id "
                        + "and c.deleted_at is null and c.visibility in ('PUBLIC', 'LOGIN')) as \"publicCount\", "
                        + "f.create_time as \"followTime\" "
                        + "from aix.t_pikai_timeline_follow f left join aix.t_pikai_user u on u.user_id = f.author_id "
                        + "where f.follower_id = ? order by f.create_time desc limit 200", uid);
        return ApiResponse.success(rows);
    }
}
