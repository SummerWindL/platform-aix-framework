package com.platform.aix.tcm;

import com.platform.aix.common.datacommon.db.domain.PikaiUser;
import com.platform.aix.common.util.SecurityUtil;
import com.platform.aix.security.PikaiJwtAuthFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PikaiJwtAuthFilterTest {

    @Test
    void protectedPikaiApiRequiresValidBearerToken() throws Exception {
        PikaiJwtAuthFilter filter = new PikaiJwtAuthFilter();

        MockFilterChain noTokenChain = new MockFilterChain();
        MockHttpServletResponse noToken = call(filter, "/pikai/api/user/profile/u1", null, noTokenChain);
        assertEquals(401, noToken.getStatus());
        assertNull(noTokenChain.getRequest());

        MockHttpServletResponse badToken = call(filter, "/pikai/api/user/profile/u1", "Bearer not-a-jwt", new MockFilterChain());
        assertEquals(401, badToken.getStatus());
    }

    @Test
    void validJwtBindsSubjectAndLetsProtectedApiThrough() throws Exception {
        PikaiJwtAuthFilter filter = new PikaiJwtAuthFilter();
        PikaiUser user = new PikaiUser();
        user.setUserId("u1");
        user.setAccountId("a@example.com");
        user.setUserName("alice");
        String token = SecurityUtil.generateJwtToken(user);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/pikai/api/user/profile/u1");
        request.setRequestURI("/pikai/api/user/profile/u1");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(200, response.getStatus());
        assertEquals("u1", request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR));

        MockHttpServletRequest other = new MockHttpServletRequest("GET", "/pikai/api/user/profile/u2");
        other.setRequestURI("/pikai/api/user/profile/u2");
        other.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse forbidden = new MockHttpServletResponse();
        filter.doFilter(other, forbidden, new MockFilterChain());
        assertEquals(403, forbidden.getStatus());
    }

    @Test
    void authEntryPointsStayPublic() throws Exception {
        MockHttpServletResponse response = call(new PikaiJwtAuthFilter(), "/pikai/api/auth/login", null, new MockFilterChain());
        assertEquals(200, response.getStatus());
    }

    private MockHttpServletResponse call(PikaiJwtAuthFilter filter, String uri, String authorization, MockFilterChain chain) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        if (authorization != null) request.addHeader("Authorization", authorization);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        return response;
    }
}
