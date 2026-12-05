package com.stride.fitness.security;

import com.stride.fitness.persistence.AccountRole;
import com.stride.fitness.persistence.AdminAuditEntity;
import com.stride.fitness.persistence.AdminAuditRepository;
import com.stride.fitness.persistence.FitnessAccountEntity;
import com.stride.fitness.persistence.FitnessAccountRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(AdminBootstrap.class);

    private final FitnessAccountRepository accountRepository;
    private final AdminAuditRepository auditRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminBootstrap(
        FitnessAccountRepository accountRepository,
        AdminAuditRepository auditRepository,
        PasswordEncoder passwordEncoder,
        @Value("${stride.admin.bootstrap.email:}") String email,
        @Value("${stride.admin.bootstrap.password:}") String password
    ) {
        this.accountRepository = accountRepository;
        this.auditRepository = auditRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (email.isBlank() && password.isBlank()) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                "Set both STRIDE_ADMIN_BOOTSTRAP_EMAIL and STRIDE_ADMIN_BOOTSTRAP_PASSWORD to bootstrap the first administrator.");
        }
        if (accountRepository.existsByRole(AccountRole.ADMIN)) {
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.length() > 254 || !normalizedEmail.contains("@")) {
            throw new IllegalStateException("STRIDE_ADMIN_BOOTSTRAP_EMAIL must be a valid email address.");
        }
        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException(
                "The configured administrator email already belongs to a non-admin account; choose a different email.");
        }
        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.length() < 12 || passwordBytes > 72) {
            throw new IllegalStateException(
                "STRIDE_ADMIN_BOOTSTRAP_PASSWORD must be at least 12 characters and no more than 72 UTF-8 bytes.");
        }

        FitnessAccountEntity admin = accountRepository.saveAndFlush(new FitnessAccountEntity(
            normalizedEmail, passwordEncoder.encode(password), AccountRole.ADMIN));
        auditRepository.save(new AdminAuditEntity(
            null, "SYSTEM", admin.getId(), admin.getEmail(), "ADMIN_BOOTSTRAPPED"));
        LOGGER.info("Bootstrapped the first administrator account.");
    }
}
