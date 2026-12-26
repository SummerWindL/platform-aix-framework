package com.platform.aix.tcm;

import com.platform.aix.common.datacommon.db.domain.PikaiUser;
import com.platform.aix.common.util.SecurityUtil;
import com.platform.aix.controller.pikai.admin.PikaiRoleAdminController;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.PikaiPermissionInterceptor;
import com.platform.aix.security.PikaiRole;
import com.platform.aix.security.PikaiRoleService;
import com.platform.aix.security.RequirePermission;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PikaiRbacTest {

    @RequirePermission("admin:test")
    static class RestrictedHandler {
        public void adminOnly() { }
    }

    @Test
    void rolePermissionMatrixIsDenyByDefaultForUser() {
        assertTrue(PikaiRole.ADMIN.allows("rbac:manage"));
        assertTrue(PikaiRole.ADMIN.allows("account:self"));
        assertTrue(PikaiRole.USER.allows("account:self"));
        assertTrue(PikaiRole.USER.allows("timeline:self"));
        assertFalse(PikaiRole.USER.allows("rbac:manage"));
        assertFalse(PikaiRole.USER.allows("anything:else"));
        assertEquals(PikaiRole.USER, PikaiRole.parse(null) == null ? PikaiRole.USER : PikaiRole.parse(null));
    }

    @Test
    void jwtCarriesRoleClaimAndFilterExposesIt() throws Exception {
        PikaiUser user = new PikaiUser();
        user.setUserId("u1");
        user.setAccountId("a@example.com");
        user.setUserName("alice");
        user.setRole("ADMIN");
        String token = SecurityUtil.generateJwtToken(user);

        Claims claims = Jwts.parser().setSigningKey(com.platform.aix.common.constants.Constants.JWT_SECRET)
                .parseClaimsJws(token).getBody();
        assertEquals("ADMIN", claims.get("role"));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/pikai/api/timeline/countUserContentNum");
        request.setRequestURI("/pikai/api/timeline/countUserContentNum");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        new PikaiJwtAuthFilter().doFilter(request, response, new org.springframework.mock.web.MockFilterChain());
        assertEquals(200, response.getStatus());
        assertEquals("ADMIN", request.getAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR));
    }

    @Test
    void adminRoleControllerRejectsSelfDemotionAndInvalidRole() {
        PikaiRoleService service = mock(PikaiRoleService.class);
        PikaiRoleAdminController controller = new PikaiRoleAdminController(service);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR, "u1");

        Map<String, String> down = new HashMap<String, String>();
        down.put("role", "USER");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> controller.setRole("u1", down, request));
        assertEquals(400, ex.getRcode());
        verify(service, never()).setRole("u1", PikaiRole.USER);

        Map<String, String> bad = new HashMap<String, String>();
        bad.put("role", "ROOT");
        BusinessException invalid = assertThrows(BusinessException.class,
                () -> controller.setRole("u2", bad, request));
        assertEquals(400, invalid.getRcode());

        Map<String, String> promote = new HashMap<String, String>();
        promote.put("role", "ADMIN");
        controller.setRole("u2", promote, request);
        verify(service).setRole("u2", PikaiRole.ADMIN);
    }

    @Test
    void interceptorBlocksUserAndAllowsAdminForAnnotatedHandler() throws Exception {
        PikaiPermissionInterceptor interceptor = new PikaiPermissionInterceptor();
        Method method = RestrictedHandler.class.getMethod("adminOnly");
        HandlerMethod handler = new HandlerMethod(new RestrictedHandler(), method);

        MockHttpServletRequest userReq = new MockHttpServletRequest();
        userReq.setAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR, "USER");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(userReq, new MockHttpServletResponse(), handler));
        assertEquals(403, ex.getRcode());

        MockHttpServletRequest adminReq = new MockHttpServletRequest();
        adminReq.setAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR, "ADMIN");
        assertTrue(interceptor.preHandle(adminReq, new MockHttpServletResponse(), handler));
    }
}
