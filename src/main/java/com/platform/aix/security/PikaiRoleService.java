package com.platform.aix.security;

import com.platform.aix.common.datacommon.db.domain.PikaiUser;
import com.platform.aix.common.datacommon.db.service.pikai.PikaiUserService;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PikaiRoleService {

    private final JdbcTemplate jdbcTemplate;
    private final PikaiUserService pikaiUserService;

    /** 未分配角色时按最小权限 USER，不因缺记录而 fail-open 成 ADMIN。 */
    public PikaiRole roleOf(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return PikaiRole.USER;
        }
        try {
            List<String> rows = jdbcTemplate.queryForList(
                    "SELECT role_code FROM aix.t_pikai_user_role WHERE user_id = ?", String.class, userId);
            if (rows.isEmpty()) return PikaiRole.USER;
            PikaiRole role = PikaiRole.parse(rows.get(0));
            return role == null ? PikaiRole.USER : role;
        } catch (DataAccessException e) {
            log.warn("RBAC role lookup failed, falling back to USER: {}", e.getClass().getSimpleName());
            return PikaiRole.USER;
        }
    }

    public void setRole(String userId, PikaiRole role) {
        if (role == null) {
            throw new BusinessException(400, "角色不能为空");
        }
        PikaiUser user = pikaiUserService.selectOne(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        try {
            jdbcTemplate.update("INSERT INTO aix.t_pikai_user_role (user_id, role_code) VALUES (?, ?) "
                            + "ON CONFLICT (user_id) DO UPDATE SET role_code = EXCLUDED.role_code, updated_time = CURRENT_TIMESTAMP",
                    userId, role.name());
        } catch (DataAccessException e) {
            throw new BusinessException(500, "角色存储不可用，请先应用 RBAC 迁移");
        }
    }
}
