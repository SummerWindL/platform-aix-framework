package com.platform.aix.controller.pikai.admin;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.PikaiRole;
import com.platform.aix.security.PikaiRoleService;
import com.platform.aix.security.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/pikai/api/admin")
@RequiredArgsConstructor
@Tag(name = "小程序-角色管理", description = "管理员调整用户角色")
@RequirePermission("rbac:manage")
public class PikaiRoleAdminController {

    private final PikaiRoleService pikaiRoleService;

    @RequirePermission("rbac:manage")
    @Operation(summary = "列出可选角色及权限")
    @GetMapping("roles")
    public ApiResponse<List<Map<String, Object>>> roles() {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (PikaiRole role : PikaiRole.values()) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("role", role.name());
            row.put("label", role.getLabel());
            row.put("permissions", role.getPermissions());
            result.add(row);
        }
        return ApiResponse.success(result);
    }

    @RequirePermission("rbac:manage")
    @Operation(summary = "查看用户角色")
    @GetMapping("users/{userId}/role")
    public ApiResponse<Map<String, Object>> getRole(@PathVariable String userId) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("userId", userId);
        row.put("role", pikaiRoleService.roleOf(userId).name());
        return ApiResponse.success(row);
    }

    @RequirePermission("rbac:manage")
    @Operation(summary = "设置用户角色（仅 ADMIN）")
    @PutMapping("users/{userId}/role")
    public ApiResponse<Map<String, Object>> setRole(@PathVariable String userId,
                                                    @RequestBody Map<String, String> body,
                                                    HttpServletRequest request) {
        PikaiRole role = PikaiRole.parse(body == null ? null : body.get("role"));
        if (role == null) {
            throw new BusinessException(400, "role 必须是 USER 或 ADMIN");
        }
        String current = (String) request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (current != null && current.equals(userId) && role != PikaiRole.ADMIN) {
            throw new BusinessException(400, "不能降低自己的管理员角色");
        }
        pikaiRoleService.setRole(userId, role);
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("userId", userId);
        row.put("role", role.name());
        return ApiResponse.success(row);
    }
}
