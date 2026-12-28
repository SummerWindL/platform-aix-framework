package com.platform.aix.controller.pikai.content;

import com.platform.aix.controller.pikai.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.platform.aix.security.PikaiJwtAuthFilter;

import javax.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 公开「时光纪事」看板。
 * 这个控制器在 PikaiJwtAuthFilter 中属于公开路径，游客（无 Bearer）也可以访问；
 * 但只返回用户主动设置为 PUBLIC 的记录，PRIVATE 内容永远不会出现在这里。
 */
@RestController
@RequestMapping("pikai/api/board")
@Tag(name = "公开时光看板", description = "游客可访问的公开时光纪事")
public class TimelineBoardController {

    private static final int DEFAULT_PAGE_SIZE = 9;
    private static final int MAX_PAGE_SIZE = 50;

    private final JdbcTemplate jdbcTemplate;

    public TimelineBoardController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Operation(summary = "公开看板：所有用户设为 PUBLIC 的时光纪事（游客可访问，分页）")
    @GetMapping("contents")
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(value = "id", required = false) Integer id,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "authorId", required = false) String authorId,
            @RequestParam(value = "sort", required = false, defaultValue = "latest") String sort,
            @RequestParam(value = "tag", required = false) String tag,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "9") int size,
            HttpServletRequest request) {

        int safeSize = Math.max(1, Math.min(size <= 0 ? DEFAULT_PAGE_SIZE : size, MAX_PAGE_SIZE));
        int safePage = Math.max(page, 0);
        String trimmedKeyword = keyword == null ? null : keyword.trim();
        String trimmedAuthorId = authorId == null ? null : authorId.trim();
        String normalizedSort = "popular".equalsIgnoreCase(sort == null ? "" : sort.trim()) ? "popular" : "latest";
        String trimmedTag = tag == null ? null : tag.trim();

        boolean loggedIn = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR) != null;
        String visibilityPredicate = loggedIn ? "c.visibility in ('PUBLIC', 'LOGIN')" : "c.visibility = 'PUBLIC'";
        String viewerUserId = loggedIn ? String.valueOf(request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR)) : null;
        StringBuilder where = new StringBuilder("where " + visibilityPredicate + " and c.deleted_at is null ");
        List<Object> filterParams = new ArrayList<>();
        if (loggedIn) {
            where.append("and c.user_id not in (select blocked_id from aix.t_pikai_timeline_user_block where blocker_id = ?) ");
            filterParams.add(viewerUserId);
        }
        if (id != null) {
            where.append("and c.id = ? ");
            filterParams.add(id);
        }
        if (trimmedAuthorId != null && !trimmedAuthorId.isEmpty()) {
            where.append("and c.user_id = ? ");
            filterParams.add(trimmedAuthorId);
        }
        if (trimmedKeyword != null && !trimmedKeyword.isEmpty()) {
            String like = "%" + trimmedKeyword + "%";
            where.append("and (c.title ilike ? or c.content ilike ? or c.tag ilike ?) ");
            filterParams.add(like);
            filterParams.add(like);
            filterParams.add(like);
        }
        if (trimmedTag != null && !trimmedTag.isEmpty()) {
            where.append("and coalesce(nullif(btrim(c.tag), ''), 'default') = ? ");
            filterParams.add(trimmedTag);
        }

        Integer totalObj = jdbcTemplate.queryForObject(
                "select count(*)::int from aix.t_pikai_timeline_content c " + where,
                Integer.class, filterParams.toArray());
        int total = totalObj == null ? 0 : totalObj;
        int totalPages = total == 0 ? 0 : (total + safeSize - 1) / safeSize;
        int effectivePage = totalPages == 0 ? 0 : Math.min(safePage, totalPages - 1);

        StringBuilder sql = new StringBuilder();
        sql.append("select c.id as \"id\", c.title as \"title\", c.content as \"content\", c.tag as \"tag\", c.visibility as \"visibility\", ");
        sql.append("c.content_date as \"contentDate\", c.create_time as \"createTime\", c.update_time as \"updateTime\", ");
        sql.append("c.user_id as \"userId\", ");
        sql.append("coalesce(nullif(btrim(u.user_name), ''), '时光用户') as \"userName\", ");
        sql.append("coalesce(u.user_info->>'avatarUrl', '') as \"avatarUrl\", ");
        sql.append("(select count(*)::int from aix.t_pikai_timeline_like l where l.content_id = c.id) as \"likeCount\", ");
        sql.append("(select count(*)::int from aix.t_pikai_timeline_comment cm where cm.content_id = c.id) as \"commentCount\", ");
        sql.append("(select count(*)::int from aix.t_pikai_timeline_favorite f where f.content_id = c.id) as \"favoriteCount\" ");
        sql.append("from aix.t_pikai_timeline_content c ");
        sql.append("left join aix.t_pikai_user u on u.user_id = c.user_id ");
        sql.append(where);
        if ("popular".equals(normalizedSort)) {
            sql.append("order by ((select count(*)::int from aix.t_pikai_timeline_like l where l.content_id = c.id) * 2 + (select count(*)::int from aix.t_pikai_timeline_comment cm where cm.content_id = c.id)) desc, c.create_time desc nulls last, c.id desc");
        } else {
            sql.append("order by c.create_time desc nulls last, c.id desc");
        }
        sql.append(" limit ? offset ?");

        List<Object> pageParams = new ArrayList<>(filterParams);
        pageParams.add(safeSize);
        pageParams.add(effectivePage * safeSize);
        List<Map<String, Object>> items = jdbcTemplate.queryForList(sql.toString(), pageParams.toArray());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("total", total);
        result.put("page", effectivePage);
        result.put("size", safeSize);
        result.put("totalPages", totalPages);
        result.put("hasNext", effectivePage + 1 < totalPages);
        result.put("hasPrevious", effectivePage > 0);
        result.put("sort", normalizedSort);
        if (trimmedKeyword != null && !trimmedKeyword.isEmpty()) {
            result.put("keyword", trimmedKeyword);
        }
        if (trimmedTag != null && !trimmedTag.isEmpty()) {
            result.put("tag", trimmedTag);
        }
        if (trimmedAuthorId != null && !trimmedAuthorId.isEmpty()) {
            result.put("authorId", trimmedAuthorId);
            List<Map<String, Object>> authorRows = jdbcTemplate.queryForList(
                    "select u.user_id as \"userId\", coalesce(nullif(btrim(u.user_name), ''), '时光用户') as \"userName\", " +
                    "coalesce(u.user_info->>'avatarUrl', '') as \"avatarUrl\" " +
                    "from aix.t_pikai_user u where u.user_id = ? limit 1", trimmedAuthorId);
            if (authorRows.isEmpty()) {
                result.put("author", null);
            } else {
                Map<String, Object> author = new LinkedHashMap<>(authorRows.get(0));
                Integer followerCount = jdbcTemplate.queryForObject(
                        "select count(*)::int from aix.t_pikai_timeline_follow where author_id = ?", Integer.class, trimmedAuthorId);
                author.put("followerCount", followerCount == null ? 0 : followerCount);
                Object currentUid = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
                boolean followingByMe = false;
                if (currentUid != null) {
                    Integer followCount = jdbcTemplate.queryForObject(
                            "select count(*)::int from aix.t_pikai_timeline_follow where follower_id = ? and author_id = ?",
                            Integer.class, currentUid.toString(), trimmedAuthorId);
                    followingByMe = followCount != null && followCount > 0;
                }
                author.put("followingByMe", followingByMe);
                boolean blockedByMe = false;
                if (viewerUserId != null) {
                    Integer blockCount = jdbcTemplate.queryForObject(
                            "select count(*)::int from aix.t_pikai_timeline_user_block where blocker_id = ? and blocked_id = ?",
                            Integer.class, viewerUserId, trimmedAuthorId);
                    blockedByMe = blockCount != null && blockCount > 0;
                }
                author.put("blockedByMe", blockedByMe);
                result.put("author", author);
            }
        }
        String blockClause = loggedIn ? "and c.user_id not in (select blocked_id from aix.t_pikai_timeline_user_block where blocker_id = ?) " : "";
        List<Object> tagParams = new ArrayList<>();
        if (loggedIn) tagParams.add(viewerUserId);
        List<Map<String, Object>> tagRows = jdbcTemplate.queryForList(
                "select coalesce(nullif(btrim(c.tag), ''), 'default') as \"tag\", count(*)::int as \"count\" " +
                "from aix.t_pikai_timeline_content c " +
                "where " + visibilityPredicate + " and c.deleted_at is null " + blockClause +
                "group by coalesce(nullif(btrim(c.tag), ''), 'default') " +
                "order by count(*) desc, \"tag\" asc limit 50", tagParams.toArray());
        result.put("tags", tagRows);
        return ApiResponse.success(result);
    }
}