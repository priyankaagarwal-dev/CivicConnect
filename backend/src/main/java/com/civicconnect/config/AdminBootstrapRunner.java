package com.civicconnect.config;

import com.civicconnect.entity.Role;
import com.civicconnect.entity.User;
import com.civicconnect.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Optionally provisions a single ROLE_ADMIN account at startup when all three
 * environment variables are explicitly configured. Never uses hardcoded defaults.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrapRunner(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.bootstrap.admin.name:}") String adminName,
        @Value("${app.bootstrap.admin.email:}") String adminEmail,
        @Value("${app.bootstrap.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminName = adminName == null ? "" : adminName.trim();
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim().toLowerCase();
        this.adminPassword = adminPassword == null ? "" : adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail.isEmpty() || adminPassword.isEmpty() || adminName.isEmpty()) {
            log.info("No bootstrap admin configured (set CIVIC_BOOTSTRAP_ADMIN_NAME/EMAIL/PASSWORD to provision one).");
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(adminEmail)) {
            log.info("Bootstrap admin '{}' already exists; skipping.", adminEmail);
            return;
        }
        if (adminPassword.length() < 8) {
            throw new IllegalStateException("CIVIC_BOOTSTRAP_ADMIN_PASSWORD must be at least 8 characters.");
        }
        User admin = new User(
            adminName,
            adminEmail,
            passwordEncoder.encode(adminPassword),
            Role.ROLE_ADMIN,
            null
        );
        userRepository.save(admin);
        log.info("Provisioned bootstrap ROLE_ADMIN account for '{}'.", adminEmail);
    }
}
