package com.platform.aix.security;

import com.platform.aix.common.constants.Constants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 对已有的 Pikai 用户/时间线接口强制 Bearer JWT；auth/email 的公开入口除外。
 * 只做认证与 subject 绑定，具体资源所有权校验仍需各 controller 继续补齐。
 */
@Component
public class PikaiJwtAuthFilter extends OncePerRequestFilter {

    public static final String REQUEST_USER_ID_ATTR = "pikaiUserId";
    public static final String REQUEST_ROLE_ATTR = "pikaiRole";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!path.startsWith("/pikai/api/")) {
            return true;
        }
        return path.startsWith("/pikai/api/auth/")
                || path.startsWith("/pikai/api/email/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        boolean publicBoard = request.getRequestURI().startsWith("/pikai/api/board/");
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            if (publicBoard) {
                filterChain.doFilter(request, response);
            } else {
                unauthorized(response);
            }
            return;
        }
        try {
            Claims claims = Jwts.parser()
                    .setSigningKey(Constants.JWT_SECRET)
                    .parseClaimsJws(header.substring(7))
                    .getBody();
            if ("tcm".equals(claims.get("aud", String.class))) {
                unauthorized(response);
                return;
            }
            String userId = claims.getSubject();
            if (userId == null || userId.trim().isEmpty()) {
                unauthorized(response);
                return;
            }
            PikaiRole role = PikaiRole.parse(claims.get("role", String.class));
            request.setAttribute(REQUEST_ROLE_ATTR, (role == null ? PikaiRole.USER : role).name());
            String path = request.getRequestURI();
            if (isUserIdPath(path)) {
                String requested = requestedUserId(path);
                if (!userId.equals(requested)) {
                    respond(response, 403, "无权访问其他用户的数据");
                    return;
                }
            }
            request.setAttribute(REQUEST_USER_ID_ATTR, userId);
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            if (publicBoard) {
                filterChain.doFilter(request, response);
            } else {
                unauthorized(response);
            }
        }
    }

    private boolean isUserIdPath(String path) {
        return path.startsWith("/pikai/api/user/profile/") || path.startsWith("/pikai/api/user/config/");
    }

    private String requestedUserId(String path) {
        if (path.startsWith("/pikai/api/user/profile/")) {
            return path.substring("/pikai/api/user/profile/".length()).split("/")[0];
        }
        return path.substring("/pikai/api/user/config/".length()).split("/")[0];
    }

    private void unauthorized(HttpServletResponse response) throws IOException {
        respond(response, 401, "未登录或登录已过期");
    }

    private void respond(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + message + "\",\"data\":null}");
    }
}