package com.denmentor.config;

import com.denmentor.entity.Role;
import com.denmentor.entity.User;
import com.denmentor.repository.RoleRepository;
import com.denmentor.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SuperAdminBootstrapper implements ApplicationRunner {

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        String email = appProperties.getBootstrap().getSuperAdminEmail();
        String password = appProperties.getBootstrap().getSuperAdminPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.info("Super Admin bootstrap credentials not configured; skipping bootstrap.");
            return;
        }
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            return;
        }
        Role superAdminRole = roleRepository.findByCode("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException("SUPER_ADMIN role missing from database"));

        User admin = new User();
        admin.setEmail(email.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setFullName(appProperties.getBootstrap().getSuperAdminName());
        admin.setRole(superAdminRole);
        admin.setStatus("ACTIVE");
        admin.setEmailVerified(true);
        userRepository.save(admin);
        log.info("Bootstrapped Super Admin account: {}", admin.getEmail());
    }
}

