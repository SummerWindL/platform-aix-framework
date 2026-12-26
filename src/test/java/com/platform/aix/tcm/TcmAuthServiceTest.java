package com.platform.aix.tcm;

import com.platform.aix.common.constants.Constants;
import com.platform.aix.controller.pikai.common.AuthResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.tcm.mapper.TcmUserMapper;
import com.platform.aix.tcm.model.TcmLoginRequest;
import com.platform.aix.tcm.model.TcmUser;
import com.platform.aix.tcm.service.TcmAuthService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TcmAuthServiceTest {

    private TcmUser user(String role) {
        TcmUser u = new TcmUser();
        u.setUserId("tcm-u1");
        u.setEmail("doctor@example.com");
        u.setDisplayName("李医生");
        u.setRole(role);
        u.setEnabled(Boolean.TRUE);
        u.setPasswordHash(new BCryptPasswordEncoder().encode("Correct#2026"));
        return u;
    }

    @Test
    void loginIssuesTcmAudienceJwtWithRole() {
        TcmUserMapper mapper = mock(TcmUserMapper.class);
        TcmUser u = user("ADMIN");
        when(mapper.selectByEmail("doctor@example.com")).thenReturn(u);
        TcmAuthService service = new TcmAuthService(mapper, new BCryptPasswordEncoder());
        TcmLoginRequest req = new TcmLoginRequest();
        req.setEmail("doctor@example.com");
        req.setPassword("Correct#2026");
        AuthResponse response = service.login(req);
        assertNotNull(response.getToken());
        assertEquals("ADMIN", response.getRole());
        assertEquals("tcm-u1", response.getUserId());
        Claims claims = Jwts.parser().setSigningKey(Constants.JWT_SECRET).parseClaimsJws(response.getToken()).getBody();
        assertEquals("tcm", claims.get("aud"));
        assertEquals("ADMIN", claims.get("role"));
        assertEquals("tcm-u1", claims.getSubject());
    }

    @Test
    void wrongPasswordIsRejectedWithSameMessageAsUnknownEmail() {
        TcmUserMapper mapper = mock(TcmUserMapper.class);
        when(mapper.selectByEmail("doctor@example.com")).thenReturn(user("USER"));
        TcmAuthService service = new TcmAuthService(mapper, new BCryptPasswordEncoder());
        TcmLoginRequest req = new TcmLoginRequest();
        req.setEmail("doctor@example.com");
        req.setPassword("wrong");
        BusinessException ex = assertThrows(BusinessException.class, () -> service.login(req));
        assertEquals(401, ex.getRcode());
        assertEquals("邮箱或密码错误", ex.getMessage());
    }

    @Test
    void disabledUserCannotLoginEvenWithCorrectPassword() {
        TcmUserMapper mapper = mock(TcmUserMapper.class);
        TcmUser u = user("USER");
        u.setEnabled(Boolean.FALSE);
        when(mapper.selectByEmail("doctor@example.com")).thenReturn(u);
        TcmAuthService service = new TcmAuthService(mapper, new BCryptPasswordEncoder());
        TcmLoginRequest req = new TcmLoginRequest();
        req.setEmail("doctor@example.com");
        req.setPassword("Correct#2026");
        BusinessException ex = assertThrows(BusinessException.class, () -> service.login(req));
        assertEquals(401, ex.getRcode());
    }
}
