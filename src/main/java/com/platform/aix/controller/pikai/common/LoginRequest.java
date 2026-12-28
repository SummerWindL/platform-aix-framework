package com.platform.aix.controller.pikai.common;

/**
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年04月17日 15:22
 */
public class LoginRequest {
    private String email;
    private String password;
    private String captcha;
    private String uuid; // 新增
    // 前端「暂不校验，直接登录」按钮使用：为 true 时跳过邮箱验证状态检查（仍会校验密码）
    private Boolean skipEmailVerification;

    public String getCaptcha() {
        return captcha;
    }

    public void setCaptcha(String captcha) {
        this.captcha = captcha;
    }

    public String getUuid() {
        return uuid;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public Boolean getSkipEmailVerification() {
        return skipEmailVerification;
    }

    public void setSkipEmailVerification(Boolean skipEmailVerification) {
        this.skipEmailVerification = skipEmailVerification;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
