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
import java.util.UUID;

/** 协作时间线：情侣 / 家庭 / 朋友的共享空间。 */
@RestController
@RequestMapping("pikai/api/collab")
@RequirePermission("timeline:self")
@Tag(name = "协作时间线", description = "共享空间：邀请码加入 + 共享记录")
public class TimelineCollabController {
    private final JdbcTemplate jdbcTemplate;

    public TimelineCollabController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private String currentUser(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) throw new BusinessException(401, "未登录或登录已过期");
        return id.toString();
    }

    private boolean isMember(Integer groupId, String uid) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*)::int from aix.t_pikai_timeline_collab_member where group_id = ? and user_id = ?",
                Integer.class, groupId, uid);
        return count != null && count > 0;
    }

    private void requireMember(Integer groupId, String uid) {
        if (!isMember(groupId, uid)) throw new BusinessException(403, "你不是这个协作空间的成员");
    }

    @Operation(summary = "我参与的协作空间列表")
    @GetMapping("groups")
    public ApiResponse<List<Map<String, Object>>> groups(HttpServletRequest request) {
        String uid = currentUser(request);
        return ApiResponse.success(jdbcTemplate.queryForList(
                "select g.id as \"id\", g.name as \"name\", g.owner_id as \"ownerId\", g.invite_code as \"inviteCode\", "
                        + "g.create_time as \"createTime\", "
                        + "(select count(*)::int from aix.t_pikai_timeline_collab_member m where m.group_id = g.id) as \"memberCount\", "
                        + "(select count(*)::int from aix.t_pikai_timeline_collab_item i where i.group_id = g.id) as \"itemCount\" "
                        + "from aix.t_pikai_timeline_collab_group g "
                        + "join aix.t_pikai_timeline_collab_member me on me.group_id = g.id and me.user_id = ? "
                        + "order by g.create_time desc limit 100", uid));
    }

    @Operation(summary = "创建协作空间")
    @PostMapping("groups")
    public ApiResponse<Map<String, Object>> createGroup(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        String uid = currentUser(request);
        String name = body == null || body.get("name") == null ? "" : String.valueOf(body.get("name")).trim();
        if (name.isEmpty()) throw new BusinessException(400, "协作空间名称不能为空");
        if (name.length() > 80) throw new BusinessException(400, "协作空间名称不能超过 80 字");
        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        Integer id = jdbcTemplate.queryForObject(
                "insert into aix.t_pikai_timeline_collab_group(name, owner_id, invite_code) values (?, ?, ?) returning id",
                Integer.class, name, uid, code);
        jdbcTemplate.update("insert into aix.t_pikai_timeline_collab_member(group_id, user_id) values (?, ?) on conflict do nothing", id, uid);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("name", name);
        data.put("inviteCode", code);
        return ApiResponse.success(data);
    }

    @Operation(summary = "用邀请码加入协作空间")
    @PostMapping("groups/join")
    public ApiResponse<Map<String, Object>> joinGroup(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        String uid = currentUser(request);
        String code = body == null || body.get("inviteCode") == null ? "" : String.valueOf(body.get("inviteCode")).trim().toUpperCase();
        if (code.isEmpty()) throw new BusinessException(400, "邀请码不能为空");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select id, name from aix.t_pikai_timeline_collab_group where upper(invite_code) = ? limit 1", code);
        if (rows.isEmpty()) throw new BusinessException(404, "邀请码不存在");
        Integer gid = ((Number) rows.get(0).get("id")).intValue();
        jdbcTemplate.update("insert into aix.t_pikai_timeline_collab_member(group_id, user_id) values (?, ?) on conflict do nothing", gid, uid);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", gid);
        data.put("name", rows.get(0).get("name"));
        data.put("joined", true);
        return ApiResponse.success(data);
    }

    @Operation(summary = "协作空间详情（版本信息 + 成员）")
    @GetMapping("groups/{id}")
    public ApiResponse<Map<String, Object>> groupDetail(@PathVariable Integer id, HttpServletRequest request) {
        String uid = currentUser(request);
        requireMember(id, uid);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select g.id as \"id\", g.name as \"name\", g.owner_id as \"ownerId\", g.invite_code as \"inviteCode\", g.create_time as \"createTime\" "
                        + "from aix.t_pikai_timeline_collab_group g where g.id = ?", id);
        if (rows.isEmpty()) throw new BusinessException(404, "协作空间不存在");
        Map<String, Object> data = new LinkedHashMap<>(rows.get(0));
        data.put("members", jdbcTemplate.queryForList(
                "select m.user_id as \"userId\", coalesce(nullif(btrim(u.user_name), ''), '时光用户') as \"userName\", "
                        + "coalesce(u.user_info->>'avatarUrl', '') as \"avatarUrl\", (m.user_id = g.owner_id) as \"isOwner\" "
                        + "from aix.t_pikai_timeline_collab_member m "
                        + "left join aix.t_pikai_user u on u.user_id = m.user_id "
                        + "join aix.t_pikai_timeline_collab_group g on g.id = m.group_id "
                        + "where m.group_id = ? order by m.joined_time asc", id));
        return ApiResponse.success(data);
    }

    @Operation(summary = "协作空间里的共享记录")
    @GetMapping("groups/{id}/items")
    public ApiResponse<List<Map<String, Object>>> groupItems(@PathVariable Integer id, HttpServletRequest request) {
        String uid = currentUser(request);
        requireMember(id, uid);
        return ApiResponse.success(jdbcTemplate.queryForList(
                "select i.id as \"shareId\", i.content_id as \"contentId\", i.added_by as \"addedBy\", i.added_time as \"addedTime\", "
                        + "c.title as \"title\", c.content as \"content\", c.tag as \"tag\", c.content_date as \"contentDate\", "
                        + "coalesce(nullif(btrim(u.user_name), ''), '时光用户') as \"userName\", c.user_id as \"userId\" "
                        + "from aix.t_pikai_timeline_collab_item i "
                        + "join aix.t_pikai_timeline_content c on c.id = i.content_id and c.deleted_at is null "
                        + "left join aix.t_pikai_user u on u.user_id = c.user_id "
                        + "where i.group_id = ? order by i.added_time desc limit 200", id));
    }

    @Operation(summary = "把自己的记录共享到协作空间")
    @PostMapping("groups/{id}/items")
    public ApiResponse<Map<String, Object>> shareItem(@PathVariable Integer id, @RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        String uid = currentUser(request);
        requireMember(id, uid);
        Object raw = body == null ? null : body.get("contentId");
        if (raw == null) throw new BusinessException(400, "contentId 不能为空");
        Integer contentId;
        try { contentId = Integer.valueOf(String.valueOf(raw)); } catch (Exception e) { throw new BusinessException(400, "contentId 无效"); }
        Integer owned = jdbcTemplate.queryForObject(
                "select count(*)::int from aix.t_pikai_timeline_content where id = ? and user_id = ? and deleted_at is null",
                Integer.class, contentId, uid);
        if (owned == null || owned == 0) throw new BusinessException(404, "内容不存在或不是你的记录");
        jdbcTemplate.update("insert into aix.t_pikai_timeline_collab_item(group_id, content_id, added_by) values (?, ?, ?) on conflict do nothing", id, contentId, uid);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("shared", true);
        data.put("contentId", contentId);
        return ApiResponse.success(data);
    }

    @Operation(summary = "删除协作空间（仅创建者）")
    @DeleteMapping("groups/{id}")
    public ApiResponse<String> deleteGroup(@PathVariable Integer id, HttpServletRequest request) {
        String uid = currentUser(request);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select owner_id from aix.t_pikai_timeline_collab_group where id = ?", id);
        if (rows.isEmpty()) throw new BusinessException(404, "协作空间不存在");
        if (!uid.equals(String.valueOf(rows.get(0).get("owner_id")))) throw new BusinessException(403, "只有创建者可以删除协作空间");
        jdbcTemplate.update("delete from aix.t_pikai_timeline_collab_group where id = ?", id);
        return ApiResponse.success("已删除协作空间");
    }
}
