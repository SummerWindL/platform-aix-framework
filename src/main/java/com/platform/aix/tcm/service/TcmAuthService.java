package com.platform.aix.tcm.service;

import com.platform.aix.common.constants.Constants;
import com.platform.aix.common.util.SecurityUtil;
import com.platform.aix.controller.pikai.common.AuthResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiRole;
import com.platform.aix.tcm.mapper.TcmUserMapper;
import com.platform.aix.tcm.model.TcmLoginRequest;
import com.platform.aix.tcm.model.TcmUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TcmAuthService {

    private final TcmUserMapper tcmUserMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthResponse login(TcmLoginRequest request) {
        if (request == null || request.getEmail() == null || request.getEmail().trim().isEmpty()
                || request.getPassword() == null || request.getPassword().isEmpty()) {
            throw new BusinessException(400, "请输入邮箱和密码");
        }
        TcmUser user = tcmUserMapper.selectByEmail(request.getEmail().trim());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            // 不区分邮箱不存在 / 密码错误，避免账号枚举。
            throw new BusinessException(401, "邮箱或密码错误");
        }
        return issue(user);
    }

    private AuthResponse issue(TcmUser user) {
        String token = SecurityUtil.generateTcmJwtToken(user.getUserId(), user.getEmail(), user.getDisplayName(),
                user.getRole(), user.getTokenVersion() == null ? 0 : user.getTokenVersion());
        AuthResponse response = new AuthResponse();
        response.setUserId(user.getUserId());
        response.setToken(token);
        response.setEmail(user.getEmail());
        response.setUserName(user.getDisplayName());
        response.setRole(user.getRole());
        response.setExpireTime(System.currentTimeMillis() + Constants.TOKEN_EXPIRE_TIME);
        return response;
    }

    public AuthResponse register(String email, String displayName, String password) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!normalizedEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessException(400, "邮箱格式不正确");
        }
        validateNewPassword(password);
        if (tcmUserMapper.selectByEmail(normalizedEmail) != null) {
            throw new BusinessException(409, "邮箱已注册");
        }
        TcmUser user = new TcmUser();
        user.setUserId(UUID.randomUUID().toString().replace("-", ""));
        user.setEmail(normalizedEmail);
        String name = displayName == null ? "" : displayName.trim();
        if (name.isEmpty()) name = normalizedEmail.substring(0, normalizedEmail.indexOf('@'));
        if (name.length() > 80) throw new BusinessException(400, "显示名不能超过 80 字");
        user.setDisplayName(name);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(PikaiRole.USER.name());
        user.setEnabled(Boolean.TRUE);
        user.setTokenVersion(0);
        if (tcmUserMapper.insert(user) != 1) {
            throw new BusinessException(500, "注册失败");
        }
        return issue(user);
    }

    public void changePassword(String userId, String oldPassword, String newPassword) {
        TcmUser user = tcmUserMapper.selectById(userId);
        if (user == null) throw new BusinessException(404, "TCM 用户不存在");
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(400, "原密码错误");
        }
        validateNewPassword(newPassword);
        if (tcmUserMapper.updatePasswordHash(userId, passwordEncoder.encode(newPassword)) != 1) {
            throw new BusinessException(500, "密码修改失败");
        }
    }

    public void resetPassword(String userId, String newPassword) {
        TcmUser user = tcmUserMapper.selectById(userId);
        if (user == null) throw new BusinessException(404, "TCM 用户不存在");
        validateNewPassword(newPassword);
        if (tcmUserMapper.updatePasswordHash(userId, passwordEncoder.encode(newPassword)) != 1) {
            throw new BusinessException(500, "密码重置失败");
        }
    }

    public void setEnabled(String userId, boolean enabled) {
        TcmUser user = tcmUserMapper.selectById(userId);
        if (user == null) throw new BusinessException(404, "TCM 用户不存在");
        if (tcmUserMapper.updateEnabled(userId, enabled) != 1) {
            throw new BusinessException(500, "账号状态更新失败");
        }
    }

    public void deleteUser(String userId) {
        TcmUser user = tcmUserMapper.selectById(userId);
        if (user == null) throw new BusinessException(404, "TCM 用户不存在");
        if (tcmUserMapper.deleteById(userId) != 1) throw new BusinessException(500, "账号删除失败");
    }

    public void logout(String userId) {
        if (tcmUserMapper.incrementTokenVersion(userId) != 1) {
            throw new BusinessException(404, "TCM 用户不存在");
        }
    }

    private void validateNewPassword(String password) {
        if (password == null || password.length() < 8) {
            throw new BusinessException(400, "密码至少 8 位");
        }
        if (password.length() > 72) {
            throw new BusinessException(400, "密码不能超过 72 位");
        }
    }

    public List<TcmUser> listUsers() {
        return tcmUserMapper.selectAll();
    }

    public TcmUser get(String userId) {
        return tcmUserMapper.selectById(userId);
    }

    public void changeRole(String userId, String roleName) {
        PikaiRole role = PikaiRole.parse(roleName);
        if (role == null) {
            throw new BusinessException(400, "role 必须是 USER / CLINICIAN / REVIEWER / ADMIN");
        }
        TcmUser user = tcmUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "TCM 用户不存在");
        }
        if (tcmUserMapper.updateRole(userId, role.name()) != 1) {
            throw new BusinessException(500, "角色更新失败");
        }
    }
}
