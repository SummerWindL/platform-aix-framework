-- 时间线社交：点赞 / 收藏 / 评论（应用启动时 PikaiTimelineSocialSchemaInitializer 也会自动建表）
CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_like (
    id serial NOT NULL,
    content_id integer NOT NULL,
    user_id varchar(255) NOT NULL,
    create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT t_pikai_timeline_like_pk PRIMARY KEY (id),
    CONSTRAINT t_pikai_timeline_like_uk UNIQUE (content_id, user_id),
    CONSTRAINT t_pikai_timeline_like_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE,
    CONSTRAINT t_pikai_timeline_like_user_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_favorite (
    id serial NOT NULL,
    content_id integer NOT NULL,
    user_id varchar(255) NOT NULL,
    create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT t_pikai_timeline_favorite_pk PRIMARY KEY (id),
    CONSTRAINT t_pikai_timeline_favorite_uk UNIQUE (content_id, user_id),
    CONSTRAINT t_pikai_timeline_favorite_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE,
    CONSTRAINT t_pikai_timeline_favorite_user_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS aix.t_pikai_timeline_comment (
    id serial NOT NULL,
    content_id integer NOT NULL,
    user_id varchar(255) NOT NULL,
    content text NOT NULL,
    create_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT t_pikai_timeline_comment_pk PRIMARY KEY (id),
    CONSTRAINT t_pikai_timeline_comment_content_fk FOREIGN KEY (content_id) REFERENCES aix.t_pikai_timeline_content(id) ON DELETE CASCADE,
    CONSTRAINT t_pikai_timeline_comment_user_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS t_pikai_timeline_comment_content_idx ON aix.t_pikai_timeline_comment(content_id);
