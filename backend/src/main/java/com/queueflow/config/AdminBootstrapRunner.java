package com.queueflow.config;

import com.queueflow.entity.Role;
import com.queueflow.entity.User;
import com.queueflow.repository.RoleRepository;
import com.queueflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Securely bootstraps an initial ADMIN user ONLY when explicitly enabled
 * and credentials are supplied through environment variables.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final boolean enabled;
    private final String name;
    private final String email;
    private final String password;

    public AdminBootstrapRunner(
        UserRepository users,
        RoleRepository roles,
        PasswordEncoder encoder,
        @Value("${app.bootstrap.admin.enabled:false}") boolean enabled,
        @Value("${app.bootstrap.admin.name:QueueFlow Administrator}") String name,
        @Value("${app.bootstrap.admin.email:}") String email,
        @Value("${app.bootstrap.admin.password:}") String password
    ) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.enabled = enabled;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        if (email == null || email.isBlank() || password == null || password.length() < 8) {
            log.warn("Admin bootstrap is enabled, but ADMIN_BOOTSTRAP_EMAIL or valid ADMIN_BOOTSTRAP_PASSWORD (min 8 chars) is missing. Skipping.");
            return;
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            log.info("Bootstrap admin account {} already exists. Skipping creation.", normalizedEmail);
            return;
        }
        User admin = new User();
        admin.setFullName(name.trim());
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(encoder.encode(password));
        admin.setRole(Role.ADMIN);
        roles.findByName(Role.ADMIN.name()).ifPresent(admin::setRoleEntity);
        admin.setDepartment("Administration");
        admin.setActive(true);
        users.save(admin);
        log.info("Initial ADMIN account provisioned for {}", normalizedEmail);
    }
}
