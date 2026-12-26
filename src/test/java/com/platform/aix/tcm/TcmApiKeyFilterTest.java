package com.platform.aix.tcm;

import com.platform.aix.tcm.security.TcmApiKeyFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TcmApiKeyFilterTest {

    @Test
    void rejectsMissingOrWrongKeyAndAcceptsRightKey() throws Exception {
        TcmApiKeyFilter filter = new TcmApiKeyFilter();
        ReflectionTestUtils.setField(filter, "expectedKey", "test-key");

        MockHttpServletResponse missing = run(filter, "/api/tcm/consultation/stats", null);
        assertEquals(401, missing.getStatus());
        assertNotNull(missing.getContentAsString());

        MockHttpServletResponse wrong = run(filter, "/api/tcm/consultation/stats", "wrong");
        assertEquals(401, wrong.getStatus());

        MockHttpServletResponse right = run(filter, "/api/tcm/consultation/stats", "test-key");
        assertEquals(200, right.getStatus());

        MockHttpServletResponse otherPath = run(filter, "/pikai/api/auth/login", null);
        assertEquals(200, otherPath.getStatus());
    }

    @Test
    void failsClosedWhenNoServerKeyConfigured() throws Exception {
        TcmApiKeyFilter filter = new TcmApiKeyFilter();
        ReflectionTestUtils.setField(filter, "expectedKey", "");
        MockHttpServletResponse response = run(filter, "/api/tcm/consultation/stats", "anything");
        assertEquals(503, response.getStatus());
    }

    @Test
    void rateLimitsRepeatedWritesButNotReads() throws Exception {
        TcmApiKeyFilter filter = new TcmApiKeyFilter();
        ReflectionTestUtils.setField(filter, "expectedKey", "test-key");
        ReflectionTestUtils.setField(filter, "writeLimitPerMinute", 2);

        String writeUri = "/api/tcm/consultation/sessions";
        assertEquals(200, run(filter, "POST", writeUri, "test-key").getStatus());
        assertEquals(200, run(filter, "POST", writeUri, "test-key").getStatus());
        MockHttpServletResponse limited = run(filter, "POST", writeUri, "test-key");
        assertEquals(429, limited.getStatus());
        assertEquals("60", limited.getHeader("Retry-After"));
        assertEquals(200, run(filter, "GET", writeUri, "test-key").getStatus());
    }

    private MockHttpServletResponse run(TcmApiKeyFilter filter, String uri, String key) throws Exception {
        return run(filter, "GET", uri, key);
    }

    private MockHttpServletResponse run(TcmApiKeyFilter filter, String method, String uri, String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setRequestURI(uri);
        if (key != null) request.addHeader("X-TCM-API-Key", key);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
