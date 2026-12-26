package com.platform.aix.tcm;

import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.controller.pikai.common.request.PikaiUserConfReq;
import com.platform.aix.controller.pikai.common.request.PikaiUserReq;
import com.platform.aix.controller.pikai.user.UserConfController;
import com.platform.aix.controller.pikai.user.UserProfileController;
import com.platform.aix.security.PikaiJwtAuthFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PikaiOwnershipTest {

    @Test
    void profileUpdateRejectsAnotherUsersId() {
        UserProfileController controller = new UserProfileController();
        PikaiUserReq req = new PikaiUserReq();
        req.setUserId("u2");
        MockHttpServletRequest http = new MockHttpServletRequest();
        http.setAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR, "u1");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> controller.getPikaiUser(req, http));
        assertEquals(403, ex.getRcode());
    }

    @Test
    void userConfigSaveRejectsAnotherUsersId() {
        UserConfController controller = new UserConfController();
        PikaiUserConfReq req = new PikaiUserConfReq();
        req.setUserId("u2");
        MockHttpServletRequest http = new MockHttpServletRequest();
        http.setAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR, "u1");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> controller.registerUser(req, http));
        assertEquals(403, ex.getRcode());
    }
}
