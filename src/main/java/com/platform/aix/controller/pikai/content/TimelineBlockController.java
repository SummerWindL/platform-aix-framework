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

/** 屏蔽作者：屏蔽后，该作者的公开纪事不再出现在当前用户的看板中。 */
@RestController
@RequestMapping("pikai/api/timeline/blocks")
@RequirePermission("timeline:self")
@Tag(name = "屏蔽作者", description = "屏蔽 / 解除屏蔽公开作者")
public class TimelineBlockController {
    private final JdbcTemplate jdbcTemplate;

    public TimelineBlockController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private String currentUser(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) throw new BusinessException(401, "未登录或登录已过期");
        return id.toString();
    }

    @Operation(summary = "屏蔽 / 解除屏蔽作者（toggle）")
    @PostMapping("{userId}")
    public ApiResponse<Map<String, Object>> toggleBlock(@PathVariable String userId, HttpServletRequest request) {
        String uid = currentUser(request);
        if (uid.equals(userId)) throw new BusinessException(400, "不能屏蔽自己");
        Integer userCount = jdbcTemplate.queryForObject("select count(*)::int from aix.t_pikai_user where user_id = ?", Integer.class, userId);
        if (userCount == null || userCount == 0) throw new BusinessException(404, "作者不存在");
        Integer exists = jdbcTemplate.queryForObject("select count(*)::int from aix.t_pikai_timeline_user_block where blocker_id = ? and blocked_id = ?", Integer.class, uid, userId);
        boolean blocked = exists == null || exists == 0;
        if (blocked) {
            jdbcTemplate.update("insert into aix.t_pikai_timeline_user_block(blocker_id, blocked_id) values (?, ?) on conflict do nothing", uid, userId);
        } else {
            jdbcTemplate.update("delete from aix.t_pikai_timeline_user_block where blocker_id = ? and blocked_id = ?", uid, userId);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("blocked", blocked);
        return ApiResponse.success(data);
    }

    @Operation(summary = "我屏蔽的作者列表")
    @GetMapping("list")
    public ApiResponse<List<Map<String, Object>>> listBlocked(HttpServletRequest request) {
        String uid = currentUser(request);
        return ApiResponse.success(jdbcTemplate.queryForList(
                "select b.blocked_id as \"userId\", coalesce(u.user_name, '时光用户') as \"userName\", "
                        + "coalesce(u.user_info->>'avatarUrl', '') as \"avatarUrl\" "
                        + "from aix.t_pikai_timeline_user_block b left join aix.t_pikai_user u on u.user_id = b.blocked_id "
                        + "where b.blocker_id = ? order by b.create_time desc limit 200", uid));
    }
}
