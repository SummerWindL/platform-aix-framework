package com.platform.aix.security;

import java.util.Locale;

/** Pikai 账号角色与权限。权限是服务端硬编码矩阵，角色分配存于 aix.t_pikai_user_role。 */
public enum PikaiRole {
    USER("普通用户", "account:self,timeline:self,tcm:consult"),
    CLINICIAN("临床医师", "account:self,timeline:self,tcm:consult,tcm:view_all"),
    REVIEWER("质控审阅", "account:self,timeline:self,tcm:consult,tcm:view_all,tcm:review"),
    ADMIN("管理员", "*");

    private final String label;
    private final String permissions;

    PikaiRole(String label, String permissions) {
        this.label = label;
        this.permissions = permissions;
    }

    public String getLabel() { return label; }
    public String getPermissions() { return permissions; }

    public boolean allows(String permission) {
        if (permission == null || permission.trim().isEmpty()) return false;
        if ("*".equals(permissions)) return true;
        for (String p : permissions.split(",")) {
            if (p.trim().equals(permission)) return true;
        }
        return false;
    }

    public static PikaiRole parse(String value) {
        if (value == null) return null;
        try {
            return PikaiRole.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
