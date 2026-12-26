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
 * 关闭 springdoc 的 JSON 端点后，knife4j 仍会把 doc.html 静态壳发出来。
 * 文档默认全部 404；只有显式 SPRINGDOC_ENABLED=true 才放行。
 */
@Component
public class DocsAccessFilter extends OncePerRequestFilter {

    @Value("${springdoc.api-docs.enabled:false}")
    private boolean docsEnabled;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (docsEnabled) {
            return true;
        }
        String path = request.getRequestURI();
        return !(path.equals("/doc.html")
                || path.startsWith("/doc.html/")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/swagger-resources")
                || path.startsWith("/webjars/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }
}
