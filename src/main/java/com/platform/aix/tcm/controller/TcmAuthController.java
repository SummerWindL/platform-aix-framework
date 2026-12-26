package com.platform.aix.tcm.controller;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.AuthResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.tcm.model.TcmLoginRequest;
import com.platform.aix.tcm.service.TcmAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** TCM 自己的登录入口；账号存 zysj.tcm_user，不用 PikaiUser 表。 */
@RestController
@RequestMapping("/api/tcm/auth")
@RequiredArgsConstructor
@Tag(name = "中医问诊-登录", description = "TCM 账号密码登录，返回带角色 claim 的 JWT")
public class TcmAuthController {

    private final TcmAuthService tcmAuthService;

    @Operation(summary = "TCM 邮箱密码登录")
    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@RequestBody TcmLoginRequest request) {
        return ApiResponse.success(tcmAuthService.login(request));
    }

    @Operation(summary = "TCM 自助注册（默认 USER）")
    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@RequestBody Map<String, String> body) {
        return ApiResponse.success(tcmAuthService.register(
                body == null ? null : body.get("email"),
                body == null ? null : body.get("displayName"),
                body == null ? null : body.get("password")));
    }

    @Operation(summary = "退出登录并吊销该用户所有旧 TCM token")
    @PostMapping("/logout")
    public ApiResponse<String> logout(HttpServletRequest request) {
        tcmAuthService.logout(currentUser(request));
        return ApiResponse.success("已退出");
    }

    @Operation(summary = "修改自己的密码（成功后所有旧 token 失效）")
    @PostMapping("/change-password")
    public ApiResponse<String> changePassword(@RequestBody Map<String, String> body, HttpServletRequest request) {
        tcmAuthService.changePassword(currentUser(request),
                body == null ? null : body.get("oldPassword"),
                body == null ? null : body.get("newPassword"));
        return ApiResponse.success("密码已修改，请重新登录");
    }

    private String currentUser(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) throw new BusinessException(401, "未登录或登录已过期");
        return id.toString();
    }
}
