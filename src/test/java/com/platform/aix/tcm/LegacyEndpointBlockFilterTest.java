package com.platform.aix.tcm;

import com.platform.aix.config.LegacyEndpointBlockFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LegacyEndpointBlockFilterTest {

    @Test
    void blocksLegacyUnverifiedEndpointsByDefaultButLeavesCurrentApiRoutes() throws Exception {
        LegacyEndpointBlockFilter filter = new LegacyEndpointBlockFilter();
        ReflectionTestUtils.setField(filter, "legacyApiEnabled", false);

        assertEquals(404, call(filter, "/hello/world").getStatus());
        assertEquals(404, call(filter, "/api/v1/weixin/portal/receive").getStatus());
        assertEquals(404, call(filter, "/redis/writePipeline").getStatus());
        assertEquals(404, call(filter, "/api/puzzle/history").getStatus());

        assertEquals(200, call(filter, "/api/tcm/consultation/stats").getStatus());
        assertEquals(200, call(filter, "/pikai/api/user/profile/u1").getStatus());
    }

    @Test
    void canBeReEnabledExplicitly() throws Exception {
        LegacyEndpointBlockFilter filter = new LegacyEndpointBlockFilter();
        ReflectionTestUtils.setField(filter, "legacyApiEnabled", true);
        assertEquals(200, call(filter, "/hello/world").getStatus());
    }

    private MockHttpServletResponse call(LegacyEndpointBlockFilter filter, String uri) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertNotNull(chain.getRequest() == null ? "blocked" : "passed");
        return response;
    }
}
