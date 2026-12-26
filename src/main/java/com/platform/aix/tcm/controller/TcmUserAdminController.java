package com.platform.aix.tcm.controller;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.PikaiRole;
import com.platform.aix.security.RequirePermission;
import com.platform.aix.tcm.model.TcmUser;
import com.platform.aix.tcm.service.TcmAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** TCM 自己的账号角色管理；仅 ADMIN。 */
@RestController
@RequestMapping("/api/tcm/consultation/admin")
@RequiredArgsConstructor
@RequirePermission("rbac:manage")
@Tag(name = "中医问诊-角色管理", description = "管理员查看 TCM 账号并调整角色")
public class TcmUserAdminController {

    private final TcmAuthService tcmAuthService;

    @Operation(summary = "TCM 用户列表（不含密码哈希）")
    @GetMapping("users")
    public ApiResponse<List<Map<String, Object>>> users() {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (TcmUser u : tcmAuthService.listUsers()) {
            result.add(view(u));
        }
        return ApiResponse.success(result);
    }

    @PutMapping("users/{userId}/role")
    @Operation(summary = "设置 TCM 用户角色")
    public ApiResponse<Map<String, Object>> setRole(@PathVariable String userId,
                                                    @RequestBody Map<String, String> body,
                                                    HttpServletRequest request) {
        String role = body == null ? null : body.get("role");
        if (PikaiRole.parse(role) == null) {
            throw new BusinessException(400, "role 必须是 USER / CLINICIAN / REVIEWER / ADMIN");
        }
        String current = (String) request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (current != null && current.equals(userId) && !"ADMIN".equalsIgnoreCase(role)) {
            throw new BusinessException(400, "不能降低自己的管理员角色");
        }
        tcmAuthService.changeRole(userId, role);
        TcmUser u = tcmAuthService.get(userId);
        return ApiResponse.success(u == null ? null : view(u));
    }

    @PutMapping("users/{userId}/enabled")
    @Operation(summary = "启用/停用 TCM 用户（同时撤销旧 token）")
    public ApiResponse<Map<String, Object>> setEnabled(@PathVariable String userId,
                                                      @RequestBody Map<String, Boolean> body,
                                                      HttpServletRequest request) {
        Boolean enabled = body == null ? null : body.get("enabled");
        if (enabled == null) throw new BusinessException(400, "enabled 不能为空");
        String current = (String) request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (current != null && current.equals(userId) && !enabled) {
            throw new BusinessException(400, "不能停用自己的账号");
        }
        tcmAuthService.setEnabled(userId, enabled);
        TcmUser u = tcmAuthService.get(userId);
        return ApiResponse.success(u == null ? null : view(u));
    }

    @PostMapping("users/{userId}/reset-password")
    @Operation(summary = "管理员重置 TCM 用户密码（同时撤销旧 token）")
    public ApiResponse<String> resetPassword(@PathVariable String userId,
                                             @RequestBody Map<String, String> body) {
        tcmAuthService.resetPassword(userId, body == null ? null : body.get("newPassword"));
        return ApiResponse.success("密码已重置，旧 token 已失效");
    }

    @DeleteMapping("users/{userId}")
    @Operation(summary = "删除 TCM 账号（不能删自己；历史问诊保留给管理员）")
    public ApiResponse<String> deleteUser(@PathVariable String userId, HttpServletRequest request) {
        String current = (String) request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (current != null && current.equals(userId)) {
            throw new BusinessException(400, "不能删除自己的账号");
        }
        tcmAuthService.deleteUser(userId);
        return ApiResponse.success("账号已删除，旧 token 已失效");
    }

    private Map<String, Object> view(TcmUser u) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("userId", u.getUserId());
        row.put("email", u.getEmail());
        row.put("displayName", u.getDisplayName());
        row.put("role", u.getRole());
        row.put("enabled", u.getEnabled());
        row.put("createdAt", u.getCreatedAt());
        return row;
    }
}
