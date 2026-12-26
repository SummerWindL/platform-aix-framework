package com.platform.aix.tcm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.aix.common.datacommon.db.domain.PikaiUser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PikaiUserSerializationTest {

    @Test
    void profileJsonDoesNotContainPasswordOrSalt() throws Exception {
        PikaiUser u = new PikaiUser();
        u.setUserId("u1");
        u.setAccountId("a@example.com");
        u.setUserName("alice");
        u.setPassword("secret-hash");
        u.setSalt("secret-salt");

        String json = new ObjectMapper().writeValueAsString(u);
        assertTrue(json.contains("u1"));
        assertFalse(json.contains("password"));
        assertFalse(json.contains("salt"));
        assertFalse(json.contains("secret-hash"));
    }
}
