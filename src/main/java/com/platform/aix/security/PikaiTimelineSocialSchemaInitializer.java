package com.platform.aix.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

/** 时间线的点赞 / 收藏 / 评论相关表（若不存在则自动创建）。 */
@Component
public class PikaiTimelineSocialSchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(PikaiTimelineSocialSchemaInitializer.class);
    private final JdbcTemplate jdbcTemplate;

    public PikaiTimelineSocialSchemaInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void init() {
        try {
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_like ("
                    + "id serial NOT NULL,"
                    + "content_id integer NOT NULL,"
                    + "user_id varchar(255) NOT NULL,"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_like_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_like_uk UNIQUE (content_id, user_id),"
                    + "CONSTRAINT t_pikai_timeline_like_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_like_user_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_favorite ("
                    + "id serial NOT NULL,"
                    + "content_id integer NOT NULL,"
                    + "user_id varchar(255) NOT NULL,"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_favorite_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_favorite_uk UNIQUE (content_id, user_id),"
                    + "CONSTRAINT t_pikai_timeline_favorite_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_favorite_user_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_comment ("
                    + "id serial NOT NULL,"
                    + "content_id integer NOT NULL,"
                    + "user_id varchar(255) NOT NULL,"
                    + "content text NOT NULL,"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_comment_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_comment_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_comment_user_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_comment_content_idx ON aix.t_pikai_timeline_comment(content_id)");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_comment_report ("
                    + "id serial NOT NULL,"
                    + "comment_id integer NOT NULL,"
                    + "reporter_id varchar(255) NOT NULL,"
                    + "reason varchar(500) NOT NULL,"
                    + "status varchar(20) NOT NULL DEFAULT 'PENDING',"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "handled_time timestamp,"
                    + "handler_id varchar(255),"
                    + "CONSTRAINT t_pikai_timeline_comment_report_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_comment_report_uk UNIQUE (comment_id, reporter_id),"
                    + "CONSTRAINT t_pikai_timeline_comment_report_comment_fk FOREIGN KEY (comment_id) REFERENCES aix.t_pikai_timeline_comment(id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_comment_report_user_fk FOREIGN KEY (reporter_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_comment_report_status_idx ON aix.t_pikai_timeline_comment_report(status, create_time DESC)");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_follow ("
                    + "id serial NOT NULL,"
                    + "follower_id varchar(255) NOT NULL,"
                    + "author_id varchar(255) NOT NULL,"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_follow_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_follow_uk UNIQUE (follower_id, author_id),"
                    + "CONSTRAINT t_pikai_timeline_follow_follower_fk FOREIGN KEY (follower_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_follow_author_fk FOREIGN KEY (author_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_follow_author_idx ON aix.t_pikai_timeline_follow(author_id)");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_content_report ("
                    + "id serial NOT NULL,"
                    + "content_id integer NOT NULL,"
                    + "reporter_id varchar(255) NOT NULL,"
                    + "reason varchar(500) NOT NULL,"
                    + "status varchar(20) NOT NULL DEFAULT 'PENDING',"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "handled_time timestamp,"
                    + "handler_id varchar(255),"
                    + "CONSTRAINT t_pikai_timeline_content_report_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_content_report_uk UNIQUE (content_id, reporter_id),"
                    + "CONSTRAINT t_pikai_timeline_content_report_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_content_report_user_fk FOREIGN KEY (reporter_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_content_report_status_idx ON aix.t_pikai_timeline_content_report(status, create_time DESC)");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_user_block ("
                    + "id serial NOT NULL,"
                    + "blocker_id varchar(255) NOT NULL,"
                    + "blocked_id varchar(255) NOT NULL,"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_user_block_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_user_block_uk UNIQUE (blocker_id, blocked_id),"
                    + "CONSTRAINT t_pikai_timeline_user_block_blocker_fk FOREIGN KEY (blocker_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_user_block_blocked_fk FOREIGN KEY (blocked_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_user_block_blocker_idx ON aix.t_pikai_timeline_user_block(blocker_id)");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_collab_group ("
                    + "id serial NOT NULL,"
                    + "name varchar(80) NOT NULL,"
                    + "owner_id varchar(255) NOT NULL,"
                    + "invite_code varchar(16) NOT NULL,"
                    + "create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_collab_group_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_collab_group_code_uk UNIQUE (invite_code),"
                    + "CONSTRAINT t_pikai_timeline_collab_group_owner_fk FOREIGN KEY (owner_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_collab_member ("
                    + "id serial NOT NULL,"
                    + "group_id integer NOT NULL,"
                    + "user_id varchar(255) NOT NULL,"
                    + "joined_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_collab_member_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_collab_member_uk UNIQUE (group_id, user_id),"
                    + "CONSTRAINT t_pikai_timeline_collab_member_group_fk FOREIGN KEY (group_id) REFERENCES aix.t_pikai_timeline_collab_group(id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_collab_member_user_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_collab_item ("
                    + "id serial NOT NULL,"
                    + "group_id integer NOT NULL,"
                    + "content_id integer NOT NULL,"
                    + "added_by varchar(255) NOT NULL,"
                    + "added_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_timeline_collab_item_pk PRIMARY KEY (id),"
                    + "CONSTRAINT t_pikai_timeline_collab_item_uk UNIQUE (group_id, content_id),"
                    + "CONSTRAINT t_pikai_timeline_collab_item_group_fk FOREIGN KEY (group_id) REFERENCES aix.t_pikai_timeline_collab_group(id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_timeline_collab_item_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE"
                    + ")");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_collab_member_user_idx ON aix.t_pikai_timeline_collab_member(user_id)");
            // 可见范围：默认仅自己可见，用户主动设置为 PUBLIC 后才进入公开看板
            jdbcTemplate.execute("ALTER TABLE aix.t_pikai_timeline_content ADD COLUMN IF NOT EXISTS visibility varchar(20) NOT NULL DEFAULT 'PRIVATE'");
            // 标签管理允许 30 字，原 tag 列为 varchar(10)，启动时扩容避免长标签保存 500
            jdbcTemplate.execute("ALTER TABLE aix.t_pikai_timeline_content ALTER COLUMN tag TYPE varchar(30)");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_content_visibility_idx ON aix.t_pikai_timeline_content (visibility, create_time DESC)");
            // 回收站：软删除时间，null 表示正常
            jdbcTemplate.execute("ALTER TABLE aix.t_pikai_timeline_content ADD COLUMN IF NOT EXISTS deleted_at timestamp");
            // 记录附加信息：地点 / 天气 / 心情 / 评分（0 = 未评分）
            jdbcTemplate.execute("ALTER TABLE aix.t_pikai_timeline_content ADD COLUMN IF NOT EXISTS location varchar(200)");
            jdbcTemplate.execute("ALTER TABLE aix.t_pikai_timeline_content ADD COLUMN IF NOT EXISTS weather varchar(30)");
            jdbcTemplate.execute("ALTER TABLE aix.t_pikai_timeline_content ADD COLUMN IF NOT EXISTS mood varchar(30)");
            jdbcTemplate.execute("ALTER TABLE aix.t_pikai_timeline_content ADD COLUMN IF NOT EXISTS rating integer");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS t_pikai_timeline_content_deleted_at_idx ON aix.t_pikai_timeline_content (user_id, deleted_at)");
            log.info("Timeline visibility column ready (default PRIVATE)");
            // 清理历史重复 content_uid：保留 id 最小的一条，把互动数据迁移过去，再建唯一索引。
            // 注意：content_uid 是 NOT NULL，空字符串表示旧数据的「无 UUID」，不能改 NULL，用部分唯一索引排除。
            List<Map<String, Object>> duplicateGroups = jdbcTemplate.queryForList(
                    "select content_uid, min(id) as keep_id from aix.t_pikai_timeline_content "
                            + "where content_uid is not null and content_uid <> '' group by content_uid having count(*) > 1");
            for (Map<String, Object> group : duplicateGroups) {
                String contentUid = String.valueOf(group.get("content_uid"));
                int keepId = ((Number) group.get("keep_id")).intValue();
                List<Integer> duplicateIds = jdbcTemplate.queryForList(
                        "select id from aix.t_pikai_timeline_content where content_uid = ? and id <> ? order by id",
                        Integer.class, contentUid, keepId);
                for (Integer duplicateId : duplicateIds) {
                    for (String table : new String[]{"t_pikai_timeline_like", "t_pikai_timeline_favorite"}) {
                        jdbcTemplate.update("insert into aix." + table + " (content_id, user_id, create_time) "
                                        + "select ?, user_id, create_time from aix." + table + " where content_id = ? "
                                        + "on conflict do nothing",
                                keepId, duplicateId);
                        jdbcTemplate.update("delete from aix." + table + " where content_id = ?", duplicateId);
                    }
                    jdbcTemplate.update("update aix.t_pikai_timeline_comment set content_id = ? where content_id = ?",
                            keepId, duplicateId);
                    jdbcTemplate.update("delete from aix.t_pikai_timeline_content where id = ?", duplicateId);
                }
                log.warn("Deduplicated timeline content_uid={}, kept id={}, removed ids={}", contentUid, keepId, duplicateIds);
            }

            jdbcTemplate.execute("CREATE UNIQUE INDEX IF NOT EXISTS t_pikai_timeline_content_uid_uk "
                    + "ON aix.t_pikai_timeline_content(content_uid) WHERE content_uid <> ''");
            log.info("Timeline social schema ready: like / favorite / comment; content_uid unique index ready");
        } catch (Exception e) {
            log.warn("Timeline social schema init failed: {}", e.toString());
        }
    }
}