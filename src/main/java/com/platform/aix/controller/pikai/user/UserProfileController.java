package com.platform.aix.controller.pikai.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import cn.hutool.core.map.MapBuilder;
import cn.hutool.core.map.MapUtil;
import com.google.common.collect.Maps;
import com.platform.aix.common.datacommon.db.domain.PikaiUser;
import com.platform.aix.common.datacommon.db.service.pikai.PikaiUserService;
import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.security.RequirePermission;
import com.platform.aix.controller.pikai.common.enums.ResponseCode;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.controller.pikai.common.request.PikaiPasswordReq;
import com.platform.aix.controller.pikai.common.request.PikaiUserReq;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.common.util.BeanUtil;
import com.platform.common.util.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 个人信息接口
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年05月09日 17:46
 */
@RestController
@RequirePermission("account:self")
@RequestMapping("/pikai/api/user")
@Tag(name = "小程序-用户资料", description = "小程序用户资料与密码接口")
public class UserProfileController {
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private PikaiUserService pikaiUserService;
    @Operation(summary = "查询用户资料")
    @GetMapping("profile/{userId}")
    public ApiResponse<PikaiUser> getPikaiUser(@PathVariable String userId){
        return ApiResponse.success(pikaiUserService.selectOne(userId));
    }

    /**
     * 头像上传
     * @author fuyanliang
     * @date 2025/5/29 14:29
     * @param file
     * @param userId
     * @return ResponseEntity<Map<String,Object>>
     */
    @Operation(summary = "上传用户头像")
    @PostMapping("/avatar")
    public ApiResponse<Map<String, Object>> uploadAvatar(
            @RequestParam("avatar") MultipartFile file,
            @RequestParam("userId") String userId,
            HttpServletRequest request) {

        requireOwner(request, userId);
        try {
            // 1. 验证文件类型和大小
            if (file.isEmpty()) {
                return ApiResponse.error(400,"请选择有效的头像文件");
            }

            // 2. 生成唯一文件名
            String originalFilename = file.getOriginalFilename();
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String newFilename = UUID.randomUUID().toString() + fileExtension;

            // 3. 保存文件到指定目录
            byte[] fileBytes = file.getBytes();
            String base64Image = Base64.getEncoder().encodeToString(fileBytes);
            // 4. 更新用户头像URL到数据库 (存储Base64字符串)
            String avatarUrl = "data:image/" + fileExtension.substring(1) + ";base64," + base64Image;
            HashMap<String, Object> avatarJson = MapUtil.of("avatarUrl", avatarUrl);
            PikaiUserReq pikaiUserReq = new PikaiUserReq();
            pikaiUserReq.setUserId(userId);
            pikaiUserReq.setUserInfo(avatarJson);
            pikaiUserService.updateUserInfo(pikaiUserReq);
            // 5. 返回成功响应
            return ApiResponse.success(avatarJson);

        } catch (Exception e) {
            e.printStackTrace();
            throw new BusinessException(ResponseCode.INTERNAL_ERROR.getCode(), "服务器内部错误");
        }
    }
    @Operation(summary = "更新用户资料")
    @PostMapping("profile")
    public ApiResponse<String> getPikaiUser(@RequestBody PikaiUserReq pikaiUserReq, HttpServletRequest request){
        requireOwner(request, pikaiUserReq.getUserId());
        pikaiUserReq.setUserId(currentUser(request));
        PikaiUser user = new PikaiUser();
        BeanUtil.copyPropertiesIgnoreNull(user,pikaiUserReq);
        pikaiUserService.doUpdate(user);
        return ApiResponse.success("成功");
    }
    @Operation(summary = "修改用户密码")
    @PostMapping("password")
    public ApiResponse<String> updatePassword(@RequestBody PikaiPasswordReq pikaiPasswordReq, HttpServletRequest request){
        requireOwner(request, pikaiPasswordReq.getUserId());
        pikaiPasswordReq.setUserId(currentUser(request));
        if (!StringUtil.equals(pikaiPasswordReq.getNewPassword(),pikaiPasswordReq.getConfirmPassword())){
            throw new BusinessException(ResponseCode.PASSWORD_ARE_NOT_EQUALS.getCode(), "两次密码输入不匹配");
        }
        PikaiUser user = pikaiUserService.selectOne(pikaiPasswordReq.getUserId());
        boolean isPasswordValid = validatePassword(
                pikaiPasswordReq.getOldPassword(),
                user.getPassword(),
                user.getSalt(),
                user.getEncrypType()
        );

        if (!isPasswordValid) {
            throw new BusinessException(ResponseCode.PASSWORD_ARE_NOT_MATCH.getCode(), "原密码错误");
        }

        pikaiUserService.updatePassword(pikaiPasswordReq);
        return ApiResponse.success("成功");
    }

    private String currentUser(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) {
            throw new BusinessException(ResponseCode.UNAUTHORIZED.getCode(), "未登录或登录已过期");
        }
        return id.toString();
    }

    private void requireOwner(HttpServletRequest request, String requestedUserId) {
        String current = currentUser(request);
        if (requestedUserId != null && !current.equals(requestedUserId)) {
            throw new BusinessException(403, "无权操作其他用户的数据");
        }
    }

    private boolean validatePassword(String rawPassword, String storedPassword, String salt, String encrypType) {
        if ("BCRYPT".equals(encrypType)) {
            return passwordEncoder.matches(rawPassword + salt, storedPassword);
        }
        throw new UnsupportedOperationException("不支持的加密类型: " + encrypType);
    }
}
