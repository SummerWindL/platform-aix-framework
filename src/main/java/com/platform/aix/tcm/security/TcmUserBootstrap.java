package com.platform.aix.tcm.security;

import com.platform.aix.tcm.mapper.TcmUserMapper;
import com.platform.aix.tcm.model.TcmUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** 仅当 tcm_user 为空且设置了环境变量时创建首个管理员；不会重置已有账号。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TcmUserBootstrap implements ApplicationRunner {

    private final TcmUserMapper tcmUserMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${tcm.bootstrap.admin-email:}")
    private String adminEmail;
    @Value("${tcm.bootstrap.admin-password:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.trim().isEmpty()
                || adminPassword == null || adminPassword.isEmpty()) {
            return;
        }
        try {
            if (tcmUserMapper.countAll() > 0) {
                return;
            }
            TcmUser u = new TcmUser();
            u.setUserId(UUID.randomUUID().toString().replace("-", ""));
            u.setEmail(adminEmail.trim());
            u.setDisplayName("TCM 管理员");
            u.setPasswordHash(passwordEncoder.encode(adminPassword));
            u.setRole("ADMIN");
            u.setEnabled(Boolean.TRUE);
            tcmUserMapper.insert(u);
            log.info("TCM bootstrap admin created: {}", adminEmail.trim());
        } catch (Exception e) {
            log.warn("TCM bootstrap admin failed (did you run tcm_user migration?): {}", e.toString());
        }
    }
}
