package com.platform.aix.tcm;

import com.platform.aix.common.datacommon.db.domain.PikaiUser;
import com.platform.aix.common.util.SecurityUtil;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.tcm.mapper.TcmUserMapper;
import com.platform.aix.tcm.model.TcmUser;
import com.platform.aix.tcm.security.TcmApiKeyFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TcmJwtFilterTest {

    @Test
    void tcmJwtIsAcceptedWithoutApiKeyAndSetsActor() throws Exception {
        TcmApiKeyFilter filter = new TcmApiKeyFilter();
        ReflectionTestUtils.setField(filter, "expectedKey", "");
        String token = SecurityUtil.generateTcmJwtToken("u1", "u1@example.com", "用户一", "USER");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tcm/consultation/stats");
        request.setRequestURI("/api/tcm/consultation/stats");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(200, response.getStatus());
        assertEquals("u1", request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR));
        assertEquals("USER", request.getAttribute(PikaiJwtAuthFilter.REQUEST_ROLE_ATTR));
    }

    @Test
    void pikaiAudienceTokenCannotAccessTcm() throws Exception {
        TcmApiKeyFilter filter = new TcmApiKeyFilter();
        ReflectionTestUtils.setField(filter, "expectedKey", "");
        PikaiUser user = new PikaiUser();
        user.setUserId("p1");
        user.setRole("ADMIN");
        String token = SecurityUtil.generateJwtToken(user);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tcm/consultation/stats");
        request.setRequestURI("/api/tcm/consultation/stats");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(401, response.getStatus());
    }

    @Test
    void loginPathIsPublicEvenWithoutKey() throws Exception {
        TcmApiKeyFilter filter = new TcmApiKeyFilter();
        ReflectionTestUtils.setField(filter, "expectedKey", "");
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/tcm/auth/login");
        request.setRequestURI("/api/tcm/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(200, response.getStatus());
    }

    @Test
    void staleTokenVersionIsRejectedWhenUserMapperIsPresent() throws Exception {
        TcmApiKeyFilter filter = new TcmApiKeyFilter();
        ReflectionTestUtils.setField(filter, "expectedKey", "");
        TcmUserMapper mapper = mock(TcmUserMapper.class);
        TcmUser db = new TcmUser();
        db.setUserId("u1");
        db.setRole("USER");
        db.setEnabled(Boolean.TRUE);
        db.setTokenVersion(2);
        when(mapper.selectById("u1")).thenReturn(db);
        ReflectionTestUtils.setField(filter, "tcmUserMapper", mapper);

        String stale = SecurityUtil.generateTcmJwtToken("u1", "u1@example.com", "用户一", "USER", 1);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tcm/consultation/stats");
        request.setRequestURI("/api/tcm/consultation/stats");
        request.addHeader("Authorization", "Bearer " + stale);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(401, response.getStatus());

        String fresh = SecurityUtil.generateTcmJwtToken("u1", "u1@example.com", "用户一", "USER", 2);
        MockHttpServletRequest request2 = new MockHttpServletRequest("GET", "/api/tcm/consultation/stats");
        request2.setRequestURI("/api/tcm/consultation/stats");
        request2.addHeader("Authorization", "Bearer " + fresh);
        MockHttpServletResponse response2 = new MockHttpServletResponse();
        filter.doFilter(request2, response2, new MockFilterChain());
        assertEquals(200, response2.getStatus());
    }
}
