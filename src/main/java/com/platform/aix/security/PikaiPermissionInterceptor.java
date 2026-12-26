package com.platform.aix.security;

import com.platform.aix.controller.pikai.common.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 角色级权限校验；认证（JWT）由 PikaiJwtAuthFilter 先完成。 */
@Component
public class PikaiPermissionInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(PikaiPermissionInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        HandlerMethod method = (HandlerMethod) handler;
        RequirePermission required = method.getMethodAnnotation(RequirePermission.class);
        if (required == null) {
            required = method.getBeanType().getAnnotation(RequirePermission.class);
        }
        Object roleName = request.getAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR);
        log.debug("RBAC preHandle path={} required={} role={}", request.getRequestURI(),
                required == null ? null : required.value(), roleName);
        if (required == null) {
            return true;
        }
        PikaiRole role = PikaiRole.parse(roleName == null ? null : roleName.toString());
        if (role == null || !role.allows(required.value())) {
            throw new BusinessException(403, "无权执行该操作");
        }
        return true;
    }
}
