package com.platform.aix.tcm.security;

import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.PikaiRole;

import javax.servlet.http.HttpServletRequest;

/** 从 TCM JWT filter 绑定的 request attribute 读取当前操作者。 */
public final class TcmAccessContext {
    private final String userId;
    private final boolean admin;
    private final boolean viewAll;

    public TcmAccessContext(String userId, boolean admin) {
        this(userId, admin, admin);
    }

    public TcmAccessContext(String userId, boolean admin, boolean viewAll) {
        this.userId = userId;
        this.admin = admin;
        this.viewAll = viewAll;
    }

    public static TcmAccessContext from(HttpServletRequest request) {
        Object id = request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR);
        if (id == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        PikaiRole role = PikaiRole.parse(String.valueOf(request.getAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR)));
        return new TcmAccessContext(id.toString(), role == PikaiRole.ADMIN,
                role != null && role.allows("tcm:view_all"));
    }

    public String getUserId() { return userId; }
    public boolean isAdmin() { return admin; }
    public boolean canViewAll() { return admin || viewAll; }

    public boolean canView(String ownerId) {
        return canViewAll() || (ownerId != null && ownerId.equals(userId));
    }

    public boolean canMutate(String ownerId) {
        return admin || (ownerId != null && ownerId.equals(userId));
    }
}
