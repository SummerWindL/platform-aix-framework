package com.platform.aix.tcm;

import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent;
import com.platform.aix.common.datacommon.db.service.pikai.PikaiTimelineContentService;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.controller.pikai.content.TimelineContentController;
import com.platform.aix.security.PikaiJwtAuthFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TimelineOwnershipTest {

    @Test
    void deleteOtherUsersTimelineContentIsForbidden() {
        PikaiTimelineContentService service = mock(PikaiTimelineContentService.class);
        TimelineContentController controller = new TimelineContentController();
        ReflectionTestUtils.setField(controller, "pikaiTimelineContentService", service);
        PikaiTimelineContent other = new PikaiTimelineContent();
        other.setUserId("u2");
        when(service.queryPikaiTimelineContentOne(7)).thenReturn(other);
        MockHttpServletRequest http = new MockHttpServletRequest();
        http.setAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR, "u1");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> controller.deleteContent(7, http));
        assertEquals(403, ex.getRcode());
        verify(service, never()).deletPikaiTimelineContent(7);
    }

    @Test
    void keywordSearchIsScopedToJwtSubject() {
        PikaiTimelineContentService service = mock(PikaiTimelineContentService.class);
        TimelineContentController controller = new TimelineContentController();
        ReflectionTestUtils.setField(controller, "pikaiTimelineContentService", service);
        MockHttpServletRequest http = new MockHttpServletRequest();
        http.setAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR, "u1");
        Map<String, String> params = new HashMap<String, String>();
        params.put("keyword", "肺");

        controller.searchContent(params, http);
        verify(service).queryContentByKeyword("肺", "u1");
    }
}
