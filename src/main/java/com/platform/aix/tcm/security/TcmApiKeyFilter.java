package com.platform.aix.tcm.security;

import com.platform.aix.common.constants.Constants;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.PikaiRole;
import com.platform.aix.tcm.mapper.TcmUserMapper;
import com.platform.aix.tcm.model.TcmUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 第 0 阶段紧急访问闸：TCM 问诊接口必须带 X-TCM-API-Key。
 * 它不是代替用户级认证的方案：调用方仍应通过内网反向代理注入该 key；
 * TCM_API_KEY 未配置时直接 503（fail closed），不再匿名放行。
 */
@Component
public class TcmApiKeyFilter extends OncePerRequestFilter {

    @Value("${tcm.api-key:}")
    private String expectedKey;

    @Value("${tcm.write-limit-per-minute:20}")
    private int writeLimitPerMinute = 20;

    @Autowired(required = false)
    private TcmUserMapper tcmUserMapper;

    private final ConcurrentHashMap<String, long[]> writeWindows = new ConcurrentHashMap<String, long[]>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path.equals("/api/tcm/auth/login") || path.equals("/api/tcm/auth/register")) {
            return true;
        }
        return !(path.equals("/api/tcm") || path.startsWith("/api/tcm/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                Claims claims = Jwts.parser()
                        .setSigningKey(Constants.JWT_SECRET)
                        .parseClaimsJws(authorization.substring(7))
                        .getBody();
                if (!"tcm".equals(claims.get("aud", String.class))) {
                    writeJson(response, 401, "未登录或登录已过期");
                    return;
                }
                String userId = claims.getSubject();
                if (userId == null || userId.trim().isEmpty()) {
                    writeJson(response, 401, "未登录或登录已过期");
                    return;
                }
                PikaiRole role = PikaiRole.parse(claims.get("role", String.class));
                if (tcmUserMapper != null) {
                    TcmUser dbUser = tcmUserMapper.selectById(userId);
                    Number tv = (Number) claims.get("tv");
                    int claimedVersion = tv == null ? 0 : tv.intValue();
                    int storedVersion = dbUser == null || dbUser.getTokenVersion() == null
                            ? -1 : dbUser.getTokenVersion();
                    if (dbUser == null || !Boolean.TRUE.equals(dbUser.getEnabled())
                            || claimedVersion != storedVersion) {
                        writeJson(response, 401, "未登录或登录已过期");
                        return;
                    }
                    role = PikaiRole.parse(dbUser.getRole());
                }
                request.setAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR, userId);
                request.setAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR,
                        (role == null ? PikaiRole.USER : role).name());
            } catch (Exception ex) {
                writeJson(response, 401, "未登录或登录已过期");
                return;
            }
        } else {
            String expected = expectedKey == null ? "" : expectedKey.trim();
            if (expected.isEmpty()) {
                writeJson(response, 503, "TCM API_KEY 未配置；请登录或配置 X-TCM-API-Key");
                return;
            }
            String supplied = request.getHeader("X-TCM-API-Key");
            boolean matches = supplied != null
                    && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                            supplied.getBytes(StandardCharsets.UTF_8));
            if (!matches) {
                writeJson(response, 401, "未授权：请先登录，或提供有效的 X-TCM-API-Key");
                return;
            }
            // 共享 API key 是服务端自动化凭据：按服务管理员处理，不作为某个真实用户。
            request.setAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR, "api-key");
            request.setAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR, PikaiRole.ADMIN.name());
        }
        if (isWrite(request) && !allowWrite(request.getRemoteAddr())) {
            response.setHeader("Retry-After", "60");
            writeJson(response, 429, "操作过于频繁，请稍后再试");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isWrite(HttpServletRequest request) {
        String method = request.getMethod();
        return "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method) || "PATCH".equals(method);
    }

    private boolean allowWrite(String client) {
        if (writeLimitPerMinute <= 0) {
            return true;
        }
        long now = System.currentTimeMillis();
        long[] window = writeWindows.computeIfAbsent(client, key -> new long[]{now, 0L});
        synchronized (window) {
            if (now - window[0] >= 60_000L) {
                window[0] = now;
                window[1] = 0L;
            }
            if (window[1] >= writeLimitPerMinute) {
                return false;
            }
            window[1]++;
            return true;
        }
    }

    private void writeJson(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + status + ",\"message\":\"" + message
                + "\",\"data\":null,\"timestamp\":" + System.currentTimeMillis() + "}");
    }
}
