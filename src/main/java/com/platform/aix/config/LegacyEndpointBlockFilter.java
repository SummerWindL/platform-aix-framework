package com.platform.aix.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 第 0 阶段：把 /hello /redis /user /api/puzzle /api/v1/weixin/portal 这些演示或未验签的遗留入口默认关掉。
 * 需要时显式 LEGACY_API_ENABLED=true（或 legacy.api.enabled=true）。
 */
@Component
public class LegacyEndpointBlockFilter extends OncePerRequestFilter {

    @Value("${legacy.api.enabled:false}")
    private boolean legacyApiEnabled;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (legacyApiEnabled) {
            return true;
        }
        String path = request.getRequestURI();
        return !(path.equals("/hello") || path.startsWith("/hello/")
                || path.equals("/redis") || path.startsWith("/redis/")
                || path.equals("/user") || path.startsWith("/user/")
                || path.equals("/api/puzzle") || path.startsWith("/api/puzzle/")
                || path.equals("/api/v1/weixin/portal") || path.startsWith("/api/v1/weixin/portal/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }
}
