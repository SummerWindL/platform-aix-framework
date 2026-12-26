package com.platform.aix.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/** 启动时确保角色表存在；不自动给任何账号 ADMIN。管理员由部署步骤显式提升。 */
@Component
public class PikaiRbacSchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(PikaiRbacSchemaInitializer.class);
    private final JdbcTemplate jdbcTemplate;

    @Value("${pikai.rbac.auto-migrate:true}")
    private boolean autoMigrate;

    public PikaiRbacSchemaInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void init() {
        if (!autoMigrate) return;
        try {
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS aix.t_pikai_user_role ("
                    + "user_id varchar(255) NOT NULL,"
                    + "role_code varchar(32) NOT NULL DEFAULT 'USER',"
                    + "updated_time timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "CONSTRAINT t_pikai_user_role_pk PRIMARY KEY (user_id),"
                    + "CONSTRAINT t_pikai_user_role_fk FOREIGN KEY (user_id) REFERENCES aix.t_pikai_user(user_id) ON DELETE CASCADE,"
                    + "CONSTRAINT t_pikai_user_role_ck CHECK (role_code IN ('USER','ADMIN'))"
                    + ")");
            log.info("RBAC schema ready: aix.t_pikai_user_role");
        } catch (Exception e) {
            log.warn("RBAC schema init failed (role falls back to USER): {}", e.toString());
        }
    }
}
